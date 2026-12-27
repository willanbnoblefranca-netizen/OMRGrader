package com.example.omrgrader.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.omrgrader.data.AnswerKey
import com.example.omrgrader.data.AppDatabase
import com.example.omrgrader.data.Exam
import com.example.omrgrader.data.PaperItem
import com.example.omrgrader.data.Question
import com.example.omrgrader.data.ScanRecord
import com.example.omrgrader.data.Student
import com.example.omrgrader.data.Tos
import com.example.omrgrader.data.config
import com.example.omrgrader.data.encodeConfig
import com.example.omrgrader.data.optionCount
import com.example.omrgrader.scan.ScanOutcome
import com.example.omrgrader.template.SheetConfig
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A freshly scanned sheet waiting for the teacher to review and accept. */
class PendingScan(val examId: Long, val outcome: ScanOutcome) {
    val answers = mutableStateListOf<Char>().apply { addAll(outcome.answers) }
    var setCode by mutableStateOf<String?>(null)
    var student by mutableStateOf<Student?>(null)
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val db = AppDatabase.get(app)

    private val prefs = app.getSharedPreferences("omr_prefs", Context.MODE_PRIVATE)

    /** "system", "light" or "dark" */
    var themeMode by mutableStateOf(prefs.getString("theme", "system") ?: "system")
        private set

    fun setTheme(mode: String) {
        themeMode = mode
        prefs.edit().putString("theme", mode).apply()
    }

    val students = db.students().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val exams = db.exams().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val allResults = db.results().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val questions = db.questions().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val toses = db.tos().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    var pending by mutableStateOf<PendingScan?>(null)

    // ---- exams -------------------------------------------------------------

    fun createExam(
        title: String, year: Int, section: String, subject: String,
        config: SheetConfig, onDone: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = db.exams().insert(
                Exam(title = title, yearLevel = year, section = section, subject = subject, configJson = encodeConfig(config))
            )
            onDone(id)
        }
    }

    /** Builds an exam from drawn questions: one shuffled order per set, each with its own answer key. */
    fun createExamFromQuestions(
        title: String, year: Int, section: String, subject: String,
        setCodes: List<String>, picked: List<Question>, onDone: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val choices = picked.maxOf { it.optionCount() }.coerceIn(2, 5)
            val cfg = SheetConfig(
                title = title, questionCount = picked.size, choicesPerQuestion = choices, setCodes = setCodes,
            )
            val id = db.withTransaction {
                val examId = db.exams().insert(
                    Exam(title = title, yearLevel = year, section = section, subject = subject, configJson = encodeConfig(cfg))
                )
                val items = ArrayList<PaperItem>()
                val keys = ArrayList<AnswerKey>()
                setCodes.forEach { set ->
                    val order = picked.shuffled()
                    order.forEachIndexed { pos, q ->
                        items.add(
                            PaperItem(
                                examId = examId, setCode = set, position = pos, topic = q.topic, difficulty = q.difficulty,
                                text = q.text, optA = q.optA, optB = q.optB, optC = q.optC, optD = q.optD, optE = q.optE,
                                answer = q.answer,
                            )
                        )
                    }
                    keys.add(AnswerKey(examId, set, order.joinToString("") { it.answer }))
                }
                db.paper().insertAll(items)
                db.keys().upsertAll(keys)
                examId
            }
            onDone(id)
        }
    }

    fun deleteExam(examId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            db.withTransaction {
                db.results().deleteForExam(examId)
                db.keys().deleteForExam(examId)
                db.paper().deleteForExam(examId)
                db.exams().delete(examId)
            }
            onDone()
        }
    }

    fun saveKeys(examId: Long, keys: Map<String, String>, onDone: () -> Unit) {
        viewModelScope.launch {
            db.keys().upsertAll(keys.map { AnswerKey(examId, it.key, it.value) })
            onDone()
        }
    }

    // ---- students ----------------------------------------------------------

    fun saveStudent(s: Student, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            db.students().upsert(s)
            onDone()
        }
    }

    /** Edits a student. Changing the ID relinks scanned results; onDone gets an error message or null. */
    fun updateStudent(oldId: String, s: Student, updatePastResults: Boolean, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            if (oldId != s.studentId && db.students().find(s.studentId) != null) {
                onDone("That Student ID already belongs to another student.")
                return@launch
            }
            db.withTransaction {
                if (oldId != s.studentId) {
                    db.students().deleteIds(listOf(oldId))
                    db.results().relink(oldId, s.studentId)
                }
                db.students().upsert(s)
                if (updatePastResults) db.results().refreshNames(s.studentId, s.name, s.section)
            }
            onDone(null)
        }
    }

    fun deleteStudent(s: Student) {
        viewModelScope.launch { db.students().delete(s) }
    }

    fun deleteStudents(ids: List<String>) {
        viewModelScope.launch { ids.chunked(500).forEach { db.students().deleteIds(it) } }
    }

    /** onDone(added, updated, skipped) */
    fun importStudents(rows: List<Student>, updateExisting: Boolean, onDone: (Int, Int, Int) -> Unit) {
        viewModelScope.launch {
            val existing = db.students().ids().toSet()
            var added = 0
            var updated = 0
            var skipped = 0
            val write = ArrayList<Student>()
            for (s in rows) {
                if (s.studentId in existing) {
                    if (updateExisting) {
                        write.add(s)
                        updated++
                    } else {
                        skipped++
                    }
                } else {
                    write.add(s)
                    added++
                }
            }
            db.students().upsertAll(write)
            onDone(added, updated, skipped)
        }
    }

    // ---- scans -------------------------------------------------------------

    fun saveScan(record: ScanRecord, onDone: () -> Unit) {
        viewModelScope.launch {
            db.results().upsert(record)
            onDone()
        }
    }

    fun deleteResult(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            db.results().delete(id)
            onDone()
        }
    }

    // ---- question bank and TOS --------------------------------------------

    fun saveQuestion(q: Question, onDone: () -> Unit) {
        viewModelScope.launch {
            db.questions().upsert(q)
            onDone()
        }
    }

    fun importQuestions(list: List<Question>, onDone: () -> Unit) {
        viewModelScope.launch {
            db.questions().insertAll(list)
            onDone()
        }
    }

    fun deleteQuestion(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            db.questions().delete(id)
            onDone()
        }
    }

    fun saveTos(t: Tos, onDone: (Long) -> Unit) {
        viewModelScope.launch { onDone(db.tos().upsert(t)) }
    }

    fun deleteTos(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            db.tos().delete(id)
            onDone()
        }
    }

    // ---- question paper edits ---------------------------------------------

    private fun sig(i: PaperItem) = listOf(i.text, i.optA, i.optB, i.optC, i.optD, i.optE, i.answer).joinToString("\u0001")

    /** Recomputes every set's answer key from the paper, and widens the answer sheet if a question gained a choice. */
    private suspend fun rebuildKeys(examId: Long) {
        val items = db.paper().forExamOnce(examId)
        db.keys().upsertAll(
            items.groupBy { it.setCode }.map { (set, list) ->
                AnswerKey(examId, set, list.sortedBy { it.position }.joinToString("") { it.answer })
            }
        )
        val exam = db.exams().get(examId) ?: return
        val needed = items.maxOfOrNull { it.options().indexOfLast { o -> o.isNotBlank() } + 1 }?.coerceIn(2, 5) ?: return
        val cfg = exam.config()
        if (needed > cfg.choicesPerQuestion) {
            db.exams().update(exam.copy(configJson = encodeConfig(cfg.copy(choicesPerQuestion = needed))))
        }
    }

    /** Edits one question everywhere it appears (all sets). */
    fun editPaperQuestion(examId: Long, old: PaperItem, text: String, opts: List<String>, answer: String, onDone: () -> Unit) {
        viewModelScope.launch {
            db.withTransaction {
                val s = sig(old)
                val changed = db.paper().forExamOnce(examId).filter { sig(it) == s }.map {
                    it.copy(text = text, optA = opts[0], optB = opts[1], optC = opts[2], optD = opts[3], optE = opts[4], answer = answer)
                }
                db.paper().updateAll(changed)
                rebuildKeys(examId)
            }
            onDone()
        }
    }

    /** Swaps one question for another from the bank, in every set. */
    fun replacePaperQuestion(examId: Long, old: PaperItem, q: Question, onDone: () -> Unit) {
        viewModelScope.launch {
            db.withTransaction {
                val s = sig(old)
                val changed = db.paper().forExamOnce(examId).filter { sig(it) == s }.map {
                    it.copy(
                        topic = q.topic, difficulty = q.difficulty, text = q.text,
                        optA = q.optA, optB = q.optB, optC = q.optC, optD = q.optD, optE = q.optE, answer = q.answer,
                    )
                }
                db.paper().updateAll(changed)
                rebuildKeys(examId)
            }
            onDone()
        }
    }

    fun reshuffleSet(examId: Long, set: String, onDone: () -> Unit) {
        viewModelScope.launch {
            db.withTransaction {
                val items = db.paper().forExamOnce(examId).filter { it.setCode == set }.shuffled()
                db.paper().updateAll(items.mapIndexed { i, it -> it.copy(position = i) })
                rebuildKeys(examId)
            }
            onDone()
        }
    }
}

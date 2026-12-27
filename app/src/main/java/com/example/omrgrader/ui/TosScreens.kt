package com.example.omrgrader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.omrgrader.data.Gap
import com.example.omrgrader.data.Shortage
import com.example.omrgrader.data.Tos
import com.example.omrgrader.data.TosRow
import com.example.omrgrader.data.autoTos
import com.example.omrgrader.data.decodeRows
import com.example.omrgrader.data.drawQuestions
import com.example.omrgrader.data.encodeRows
import com.example.omrgrader.data.findGaps
import com.example.omrgrader.data.safeName
import com.example.omrgrader.data.topicKey
import com.example.omrgrader.data.yearLabel
import com.example.omrgrader.template.PdfExports
import kotlin.math.roundToInt

@Composable
fun TosListScreen(vm: AppViewModel, nav: NavController) {
    val toses by vm.toses.collectAsState()
    Screen(
        "Tables of specifications", onBack = { nav.popBackStack() },
        fab = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate("tos/0") },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New TOS") },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (toses.isEmpty()) EmptyState("No TOS yet", "A table of specifications sets how many questions come from each chapter and difficulty.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(toses, key = { it.id }) { t ->
                    GlassCard(onClick = { nav.navigate("tos/${t.id}") }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium)
                            val rows = decodeRows(t.rowsJson)
                            Text("${t.subject} · ${rows.sumOf { it.total() }} items · ${rows.size} chapters",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
        }
    }
}

/** Editable row: every field is text so typing never fights the keyboard. */
private class RowState(topic: String, hours: String, easy: Int, moderate: Int, difficult: Int) {
    var topic by mutableStateOf(topic)
    var hours by mutableStateOf(hours)
    var easy by mutableStateOf(easy.toString())
    var moderate by mutableStateOf(moderate.toString())
    var difficult by mutableStateOf(difficult.toString())

    fun toRow() = TosRow(topic.trim(), hours.toDoubleOrNull() ?: 0.0, easy.toIntOrNull() ?: 0, moderate.toIntOrNull() ?: 0, difficult.toIntOrNull() ?: 0)
}

private class ExamSpec(val title: String, val year: Int, val section: String, val sets: List<String>)

private fun fmtHours(h: Double) = if (h % 1.0 == 0.0) h.toInt().toString() else "%.1f".format(h)

@Composable
fun TosEditorScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val questions by vm.questions.collectAsState()
    val saver = rememberFileSaver("application/pdf")

    var tosId by remember { mutableLongStateOf(id) }
    var name by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("100") }
    var easyP by remember { mutableStateOf("30") }
    var modP by remember { mutableStateOf("50") }
    var hardP by remember { mutableStateOf("20") }
    val rows = remember { mutableStateListOf<RowState>() }
    var msg by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var pendingSpec by remember { mutableStateOf<ExamSpec?>(null) }
    var gaps by remember { mutableStateOf<List<Gap>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id != 0L) {
            vm.db.tos().find(id)?.let { t ->
                name = t.name; subject = t.subject; totalText = t.totalItems.toString()
                easyP = t.easyPct.toString(); modP = t.modPct.toString(); hardP = t.hardPct.toString()
                rows.clear()
                decodeRows(t.rowsJson).forEach { r -> rows.add(RowState(r.topic, fmtHours(r.hours), r.easy, r.moderate, r.difficult)) }
            }
        }
    }

    val subjects = questions.map { it.subject }.distinct().sorted()
    val pool = questions.filter { it.subject.trim().equals(subject.trim(), ignoreCase = true) }
    fun have(topic: String, diff: String) = pool.count { topicKey(it.topic) == topicKey(topic) && it.difficulty == diff }

    val parsed = rows.map { it.toRow() }
    val total = totalText.toIntOrNull() ?: 0
    val grand = parsed.sumOf { it.total() }
    val sumP = (easyP.toIntOrNull() ?: 0) + (modP.toIntOrNull() ?: 0) + (hardP.toIntOrNull() ?: 0)
    val totalHours = parsed.sumOf { it.hours }

    fun currentTos() = Tos(
        id = tosId, name = name.trim(), subject = subject.trim(), totalItems = total,
        easyPct = easyP.toIntOrNull() ?: 0, modPct = modP.toIntOrNull() ?: 0, hardPct = hardP.toIntOrNull() ?: 0,
        rowsJson = encodeRows(parsed),
    )

    fun finish(spec: ExamSpec, mode: Shortage) {
        val picked = drawQuestions(pool, parsed, mode)
        when {
            picked.isEmpty() -> msg = "No questions could be drawn for this table."
            picked.size > 100 -> msg = "That is ${picked.size} questions. One answer sheet holds up to 100."
            else -> vm.createExamFromQuestions(spec.title, spec.year, spec.section, subject.trim(), spec.sets, picked) { examId ->
                nav.navigate("exam/$examId") { popUpTo("exams") }
            }
        }
    }

    Screen(
        if (id == 0L && tosId == 0L) "New TOS" else "Table of specifications", onBack = { nav.popBackStack() },
        actions = {
            if (tosId != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete TOS") }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, placeholder = { Text("Physical Pharmacy Midterm") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subject, { subject = it }, label = { Text("Class (subject or course)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Questions are drawn from this class in your bank (${pool.size} available).") })
            if (subjects.isNotEmpty()) ChipRow(subjects, { it == subject }, { subject = it })
            OutlinedTextField(totalText, { totalText = it.filter(Char::isDigit).take(3) }, label = { Text("Total items") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Difficulty split", style = MaterialTheme.typography.labelLarge)
            ChipRow(listOf("30 / 50 / 20", "Equal thirds"), { false }, {
                if (it.startsWith("30")) { easyP = "30"; modP = "50"; hardP = "20" } else { easyP = "34"; modP = "33"; hardP = "33" }
            })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple("Easy %", easyP, { v: String -> easyP = v }), Triple("Moderate %", modP, { v: String -> modP = v }),
                    Triple("Difficult %", hardP, { v: String -> hardP = v })).forEach { (label, value, set) ->
                    OutlinedTextField(value, { set(it.filter(Char::isDigit).take(3)) }, label = { Text(label) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            if (sumP != 100) Text("The split adds up to $sumP%. It should be 100%.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

            Text("Chapters and contact hours", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { rows.add(RowState("", "1", 0, 0, 0)) }) { Text("Add chapter") }
                OutlinedButton(onClick = {
                    pool.map { it.topic.trim() }.distinct().sorted()
                        .filter { t -> rows.none { topicKey(it.topic) == topicKey(t) } }
                        .forEach { rows.add(RowState(it, "1", 0, 0, 0)) }
                }) { Text("Load from bank") }
            }

            rows.forEachIndexed { i, r ->
                val row = parsed[i]
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(r.topic, { r.topic = it }, label = { Text("Chapter or topic") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(r.hours, { r.hours = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, label = { Text("Hours") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.45f))
                            IconButton(onClick = { rows.removeAt(i) }) { Icon(Icons.Default.Delete, contentDescription = "Remove chapter") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("Easy", r.easy, { v: String -> r.easy = v }),
                                Triple("Moderate", r.moderate, { v: String -> r.moderate = v }),
                                Triple("Difficult", r.difficult, { v: String -> r.difficult = v }),
                            ).forEach { (label, value, set) ->
                                val need = value.toIntOrNull() ?: 0
                                val avail = have(r.topic, label)
                                OutlinedTextField(
                                    value, { set(it.filter(Char::isDigit).take(3)) }, label = { Text(label) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                                    isError = need > avail, modifier = Modifier.weight(1f),
                                    supportingText = { Text("have $avail") },
                                )
                            }
                        }
                        val hoursShare = if (totalHours > 0) (row.hours * 100.0 / totalHours).roundToInt() else 0
                        Text("${row.total()} items · $hoursShare% of contact hours", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (rows.isNotEmpty()) {
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    val calc = autoTos(parsed.map { it.topic to it.hours }, total, easyP.toIntOrNull() ?: 0, modP.toIntOrNull() ?: 0, hardP.toIntOrNull() ?: 0)
                    calc.forEachIndexed { i, c -> rows[i].easy = c.easy.toString(); rows[i].moderate = c.moderate.toString(); rows[i].difficult = c.difficult.toString() }
                    msg = "Calculated from contact hours. You can adjust any cell."
                }) { Text("Auto-calculate from contact hours") }

                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Total: $grand of $total items", style = MaterialTheme.typography.titleSmall,
                            color = if (grand == total) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
                        val e = parsed.sumOf { it.easy }
                        val m = parsed.sumOf { it.moderate }
                        val d = parsed.sumOf { it.difficult }
                        fun pct(n: Int) = if (grand == 0) 0 else (n * 100.0 / grand).roundToInt()
                        Text("Easy $e (${pct(e)}%) · Moderate $m (${pct(m)}%) · Difficult $d (${pct(d)}%)", style = MaterialTheme.typography.bodySmall)
                        Text("Contact hours: ${fmtHours(totalHours)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            msg?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }

            Button(modifier = Modifier.fillMaxWidth(), onClick = {
                if (name.isBlank() || subject.isBlank()) msg = "Enter a name and a class first."
                else vm.saveTos(currentTos()) { newId -> tosId = newId; msg = "Saved." }
            }) { Text("Save TOS") }
            OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                if (parsed.isEmpty()) msg = "Add at least one chapter first."
                else saver.save((name.ifBlank { "table_of_specifications" }).safeName() + "_TOS.pdf") { out -> PdfExports.tos(currentTos(), parsed, out) }
            }) { Text("Download TOS (PDF)") }
            OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                when {
                    grand == 0 -> msg = "Set the number of items per cell first."
                    pool.isEmpty() -> msg = "Your bank has no questions for this class."
                    else -> showCreate = true
                }
            }) { Text("Create exam from this TOS") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this TOS?") },
            text = { Text("Exams already created from it stay as they are.") },
            confirmButton = { TextButton(onClick = { vm.deleteTos(tosId) { nav.popBackStack() } }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }

    if (showCreate) {
        var title by remember { mutableStateOf(name) }
        var year by remember { mutableStateOf(1) }
        var section by remember { mutableStateOf("") }
        val sets = remember { mutableStateListOf("A", "B") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create exam") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Exam title") }, singleLine = true)
                    ChipRow((1..4).map { yearLabel(it) }, { it == yearLabel(year) }, { c -> year = (1..4).first { yearLabel(it) == c } })
                    OutlinedTextField(section, { section = it }, label = { Text("Section") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEach { s ->
                            FilterChip(selected = s in sets, onClick = { if (s in sets) { if (sets.size > 1) sets.remove(s) } else sets.add(s) }, label = { Text("Set $s") })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank() && section.isNotBlank()) {
                        val spec = ExamSpec(title.trim(), year, section.trim(), listOf("A", "B", "C", "D").filter { it in sets })
                        showCreate = false
                        val g = findGaps(pool, parsed.filter { it.total() > 0 })
                        if (g.isEmpty()) finish(spec, Shortage.LOWER) else { pendingSpec = spec; gaps = g }
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }

    pendingSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { pendingSpec = null },
            title = { Text("Not enough questions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    gaps.take(8).forEach { Text("${it.topic} · ${it.difficulty}: need ${it.need}, have ${it.have}", style = MaterialTheme.typography.bodySmall) }
                    if (gaps.size > 8) Text("and ${gaps.size - 8} more", style = MaterialTheme.typography.bodySmall)
                    Text("What should the app do?", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                    TextButton(onClick = { pendingSpec = null; finish(spec, Shortage.WITHIN) }) { Text("Borrow from other difficulties in the chapter") }
                    TextButton(onClick = { pendingSpec = null; finish(spec, Shortage.OTHER) }) { Text("Also borrow from other chapters") }
                    TextButton(onClick = { pendingSpec = null; finish(spec, Shortage.LOWER) }) { Text("Lower to what's available") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pendingSpec = null }) { Text("Cancel and add questions") } },
        )
    }
}

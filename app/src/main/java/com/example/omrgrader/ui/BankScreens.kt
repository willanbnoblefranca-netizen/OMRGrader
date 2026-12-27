package com.example.omrgrader.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.omrgrader.data.Csv
import com.example.omrgrader.data.DIFFICULTIES
import com.example.omrgrader.data.QUESTION_TEMPLATE
import com.example.omrgrader.data.Question
import com.example.omrgrader.data.parseQuestions

@Composable
fun QuestionsScreen(vm: AppViewModel, nav: NavController) {
    val questions by vm.questions.collectAsState()
    var pickedSubject by remember { mutableStateOf<String?>(null) }
    var topic by remember { mutableStateOf<String?>(null) }
    var diff by remember { mutableStateOf<String?>(null) }

    val subjects = questions.map { it.subject }.distinct().sorted()
    val current = pickedSubject?.takeIf { it in subjects } ?: subjects.firstOrNull()
    val inClass = questions.filter { it.subject == current }
    val topics = inClass.map { it.topic }.distinct().sorted()
    val shown = inClass.filter { (topic == null || it.topic == topic) && (diff == null || it.difficulty == diff) }

    Screen(
        "Question bank",
        actions = {
            IconButton(onClick = { nav.navigate("toslist") }) { Icon(Icons.Default.TableChart, contentDescription = "Table of specifications") }
            IconButton(onClick = { nav.navigate("qimport") }) { Icon(Icons.Default.Upload, contentDescription = "Import CSV") }
        },
        fab = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate("question/0") },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add question") },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (subjects.isEmpty()) {
                EmptyState("Build your question bank", "Add questions one by one, or import a CSV. Each question gets a chapter and a difficulty.")
            } else {
                ChipRow(subjects, { it == current }, { pickedSubject = it; topic = null })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DIFFICULTIES.forEach { d ->
                        Metric(d, "${inClass.count { it.difficulty == d }}", Modifier.weight(1f))
                    }
                }
                ChipRow(listOf("All topics") + topics, { (it == "All topics" && topic == null) || it == topic },
                    { topic = if (it == "All topics") null else it })
                ChipRow(listOf("All levels") + DIFFICULTIES, { (it == "All levels" && diff == null) || it == diff },
                    { diff = if (it == "All levels") null else it })
                Text("${shown.size} questions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(shown, key = { it.id }) { q ->
                        GlassCard(onClick = { nav.navigate("question/${q.id}") }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(q.text, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                Text("${q.topic} · ${q.difficulty} · Answer ${q.answer}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(88.dp)) }
                }
            }
        }
    }
}

@Composable
fun QuestionEditScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val all by vm.questions.collectAsState()
    var subject by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var diff by remember { mutableStateOf("Moderate") }
    var text by remember { mutableStateOf("") }
    val opts = remember { mutableStateListOf("", "", "", "", "") }
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (id != 0L) {
            vm.db.questions().find(id)?.let { q ->
                subject = q.subject; topic = q.topic; diff = q.difficulty; text = q.text; answer = q.answer
                q.options().forEachIndexed { i, o -> opts[i] = o }
            }
        } else if (subject.isEmpty()) {
            subject = vm.questions.value.firstOrNull()?.subject.orEmpty()
        }
    }

    val subjects = all.map { it.subject }.distinct().sorted()
    val topics = all.filter { it.subject == subject }.map { it.topic }.distinct().sorted()

    Screen(
        if (id == 0L) "Add question" else "Edit question", onBack = { nav.popBackStack() },
        actions = {
            if (id != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete question") }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(subject, { subject = it }, label = { Text("Class (subject or course)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (subjects.isNotEmpty()) ChipRow(subjects, { it == subject }, { subject = it })
            OutlinedTextField(topic, { topic = it }, label = { Text("Topic or chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (topics.isNotEmpty()) ChipRow(topics, { it == topic }, { topic = it })
            Text("Difficulty", style = MaterialTheme.typography.labelLarge)
            ChipRow(DIFFICULTIES, { it == diff }, { diff = it })
            OutlinedTextField(text, { text = it }, label = { Text("Question") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            listOf("A", "B", "C", "D", "E").forEachIndexed { i, letter ->
                OutlinedTextField(
                    opts[i], { opts[i] = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (i == 4) "Choice E (optional)" else "Choice $letter") },
                )
            }
            Text("Correct answer", style = MaterialTheme.typography.labelLarge)
            ChipRow(listOf("A", "B", "C", "D", "E").filterIndexed { i, _ -> opts[i].isNotBlank() }, { it == answer }, { answer = it })
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val ai = "ABCDE".indexOf(answer)
                    error = when {
                        subject.isBlank() -> "Enter a class."
                        topic.isBlank() -> "Enter a topic or chapter."
                        text.isBlank() -> "Enter the question."
                        opts[0].isBlank() || opts[1].isBlank() -> "Choices A and B are required."
                        ai < 0 || opts[ai].isBlank() -> "Pick the correct answer."
                        else -> null
                    }
                    if (error == null) {
                        vm.saveQuestion(
                            Question(id, subject.trim(), topic.trim(), diff, text.trim(),
                                opts[0].trim(), opts[1].trim(), opts[2].trim(), opts[3].trim(), opts[4].trim(), answer)
                        ) { nav.popBackStack() }
                    }
                },
            ) { Text("Save question") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this question?") },
            text = { Text("Exams already printed keep their own copy.") },
            confirmButton = { TextButton(onClick = { vm.deleteQuestion(id) { nav.popBackStack() } }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun QuestionImportScreen(vm: AppViewModel, nav: NavController) {
    val context = LocalContext.current
    val saver = rememberFileSaver("text/csv")
    val existing by vm.questions.collectAsState()
    var rows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var defaultClass by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val parsed = Csv.parse(text)
            if (parsed.size < 2) {
                message = "That file has no question rows."
            } else {
                rows = parsed
                message = null
                fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "questions"
            }
        }
    }
    val result = remember(rows, defaultClass, existing) {
        if (rows.isEmpty()) null else parseQuestions(rows, defaultClass.trim(), existing)
    }

    Screen("Import questions", onBack = { nav.popBackStack() }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    saver.save("question_bank_template.csv") { out ->
                        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        out.write(QUESTION_TEMPLATE.toByteArray(Charsets.UTF_8))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Text("  Download template", Modifier.padding(start = 4.dp))
            }
            Text(
                "Columns: Class, Topic, Difficulty, Question, A to E, Answer. The Answer letter becomes the answer key. " +
                    "Difficulty is Easy, Moderate, or Difficult. Leave E empty for four-choice questions.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                defaultClass, { defaultClass = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("Class for rows without one") },
                supportingText = { Text("Used when the file has no Class column or a row leaves it empty.") },
            )
            OutlinedButton({ picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) { Text(fileName ?: "Choose CSV file") }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            if (result != null) {
                if (result.missingColumns.isNotEmpty()) {
                    Text("Missing columns: ${result.missingColumns.joinToString(", ")}", color = MaterialTheme.colorScheme.error)
                } else {
                    Text("${result.valid.size} questions ready to import", style = MaterialTheme.typography.titleMedium)
                    if (result.duplicates > 0) Text("${result.duplicates} duplicates skipped", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (result.errors.isNotEmpty()) {
                        Text("${result.errors.size} rows need fixing", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                        result.errors.take(8).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (result.errors.size > 8) Text("and ${result.errors.size - 8} more", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { vm.importQuestions(result.valid) { nav.popBackStack() } },
                        enabled = result.valid.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                    ) { Text("Import ${result.valid.size} questions") }
                }
            }
        }
    }
}

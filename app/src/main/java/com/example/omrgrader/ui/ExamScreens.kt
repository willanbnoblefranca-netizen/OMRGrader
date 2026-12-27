package com.example.omrgrader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.omrgrader.data.Csv
import com.example.omrgrader.data.Exam
import com.example.omrgrader.data.PaperItem
import com.example.omrgrader.data.ScanRecord
import com.example.omrgrader.data.Share
import com.example.omrgrader.data.config
import com.example.omrgrader.data.percent
import com.example.omrgrader.data.safeName
import com.example.omrgrader.data.yearLabel
import com.example.omrgrader.template.PdfExports
import com.example.omrgrader.template.SheetConfig
import com.example.omrgrader.template.SheetPdfGenerator
import com.example.omrgrader.template.TemplateBuilder
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun ExamsScreen(vm: AppViewModel, nav: NavController) {
    val exams by vm.exams.collectAsState()
    val results by vm.allResults.collectAsState()
    var year by remember { mutableStateOf<Int?>(null) }
    var section by remember { mutableStateOf<String?>(null) }

    val sections = exams.map { it.section }.distinct().sorted()
    val shown = exams.filter { (year == null || it.yearLevel == year) && (section == null || it.section == section) }
    val groups = shown.groupBy { it.yearLevel to it.section }.entries
        .sortedWith(compareBy<Map.Entry<Pair<Int, String>, List<Exam>>>({ it.key.first }, { it.key.second }))

    Screen(
        "Exams",
        actions = {
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.BrightnessMedium, contentDescription = "Theme")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { if (vm.themeMode == mode) Icon(Icons.Default.Check, contentDescription = null) },
                            onClick = { vm.setTheme(mode); menuOpen = false },
                        )
                    }
                }
            }
        },
        fab = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate("newexam") },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New exam") },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChipRow(
                        listOf("All years", "1st year", "2nd year", "3rd year", "4th year"),
                        isSelected = { (it == "All years" && year == null) || (year != null && it == yearLabel(year!!)) },
                        onClick = { c -> year = if (c == "All years") null else (1..4).first { yearLabel(it) == c } },
                    )
                    if (sections.isNotEmpty()) {
                        ChipRow(
                            listOf("All sections") + sections,
                            isSelected = { (it == "All sections" && section == null) || it == section },
                            onClick = { c -> section = if (c == "All sections") null else c },
                        )
                    }
                }
            }
            if (exams.isEmpty()) {
                item { EmptyState("Start your first exam", "Create an answer sheet, print it, then scan it to grade.") }
            }
            groups.forEach { (key, list) ->
                item(key = "h${key.first}-${key.second}") {
                    Text(
                        "${yearLabel(key.first)} · Section ${key.second}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(list, key = { it.id }) { ex ->
                    ExamCard(ex, results.filter { it.examId == ex.id }) { nav.navigate("exam/${ex.id}") }
                }
            }
            item { Spacer(Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun ExamCard(ex: Exam, results: List<ScanRecord>, onClick: () -> Unit) {
    val cfg = ex.config()
    val avg = if (results.isEmpty()) null else results.map { it.percent() }.average()
    GlassCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(ex.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "${cfg.questionCount} items · ${results.size} scanned" + (avg?.let { " · Avg ${it.roundToInt()}%" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun NewExamScreen(vm: AppViewModel, nav: NavController) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var year by remember { mutableIntStateOf(1) }
    var section by remember { mutableStateOf("") }
    var questions by remember { mutableIntStateOf(50) }
    var choices by remember { mutableIntStateOf(5) }
    var idDigits by remember { mutableIntStateOf(8) }
    val sets = remember { mutableStateListOf("A", "B", "C", "D") }
    var showName by remember { mutableStateOf(true) }
    var showSection by remember { mutableStateOf(true) }
    var showDate by remember { mutableStateOf(true) }
    var showScore by remember { mutableStateOf(true) }
    var showRemarks by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    Screen("New answer sheet", onBack = { nav.popBackStack() }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(title, { title = it }, label = { Text("Title of answer sheet") },
                placeholder = { Text("Physical Pharmacy Exam 2026") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subject, { subject = it }, label = { Text("Subject (optional)") },
                singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Year level", style = MaterialTheme.typography.labelLarge)
            ChipRow((1..4).map { yearLabel(it) }, { it == yearLabel(year) }, { c -> year = (1..4).first { yearLabel(it) == c } })
            OutlinedTextField(section, { section = it }, label = { Text("Section") },
                placeholder = { Text("2A") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Number of questions", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { questions = (questions - 5).coerceAtLeast(1) }) { Text("-5") }
                OutlinedButton(onClick = { questions = (questions - 1).coerceAtLeast(1) }) { Text("-1") }
                Text("$questions", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                OutlinedButton(onClick = { questions = (questions + 1).coerceAtMost(100) }) { Text("+1") }
                OutlinedButton(onClick = { questions = (questions + 5).coerceAtMost(100) }) { Text("+5") }
            }
            val cols = ceil(questions / 25.0).toInt()
            Text(
                "Fits on one A4 page in $cols column${if (cols > 1) "s" else ""} of up to 25 (max 100).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Choices per question", style = MaterialTheme.typography.labelLarge)
            ChipRow(listOf("A-B", "A-C", "A-D", "A-E"), { it == "A-" + ('A' + choices - 1) },
                { c -> choices = c.last() - 'A' + 1 })

            Text("Exam sets (each gets its own answer key)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A", "B", "C", "D").forEach { s ->
                    FilterChip(
                        selected = s in sets,
                        onClick = { if (s in sets) { if (sets.size > 1) sets.remove(s) } else sets.add(s) },
                        label = { Text("Set $s") },
                    )
                }
            }

            Text("Student ID digits", style = MaterialTheme.typography.labelLarge)
            ChipRow(listOf("6", "8", "10"), { it == idDigits.toString() }, { idDigits = it.toInt() })

            Text("Print on the sheet", style = MaterialTheme.typography.labelLarge)
            CheckRow("Name", showName) { showName = it }
            CheckRow("Section", showSection) { showSection = it }
            CheckRow("Date", showDate) { showDate = it }
            CheckRow("Score", showScore) { showScore = it }
            CheckRow("Remarks", showRemarks) { showRemarks = it }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (title.isBlank() || section.isBlank()) {
                        error = "Enter a title and a section."
                        return@Button
                    }
                    try {
                        val cfg = SheetConfig(
                            title = title.trim(), questionCount = questions, choicesPerQuestion = choices,
                            idDigits = idDigits, setCodes = listOf("A", "B", "C", "D").filter { it in sets },
                            showName = showName, showSection = showSection, showDate = showDate,
                            showScore = showScore, showRemarks = showRemarks,
                        )
                        vm.createExam(title.trim(), year, section.trim(), subject.trim(), cfg) { id ->
                            nav.navigate("exam/$id") { popUpTo("exams") }
                        }
                    } catch (e: IllegalArgumentException) {
                        error = e.message
                    }
                },
            ) { Text("Create exam") }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = onChange)
        Text(label)
    }
}

@Composable
fun ExamDetailScreen(vm: AppViewModel, nav: NavController, examId: Long) {
    val context = LocalContext.current
    val exam by remember(examId) { vm.db.exams().observe(examId) }.collectAsState(initial = null)
    val results by remember(examId) { vm.db.results().forExam(examId) }.collectAsState(initial = emptyList<ScanRecord>())
    val paper by remember(examId) { vm.db.paper().forExam(examId) }.collectAsState(initial = emptyList<PaperItem>())
    val saver = rememberFileSaver("application/pdf")
    var confirmDelete by remember { mutableStateOf(false) }

    val ex = exam
    if (ex == null) {
        Screen("Exam", onBack = { nav.popBackStack() }) { }
        return
    }
    val cfg = ex.config()
    val avg = if (results.isEmpty()) "-" else "${results.map { it.percent() }.average().roundToInt()}%"
    val pass = if (results.isEmpty()) "-" else "${(results.count { it.percent() >= ex.passPercent } * 100.0 / results.size).roundToInt()}%"

    Screen(
        ex.title, onBack = { nav.popBackStack() },
        actions = { IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete exam") } },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${yearLabel(ex.yearLevel)} · Section ${ex.section}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric("Scanned", "${results.size}", Modifier.weight(1f))
                Metric("Average", avg, Modifier.weight(1f))
                Metric("Passed (${ex.passPercent}%)", pass, Modifier.weight(1f))
            }
            NavRow(Icons.Default.Print, "Answer sheet (PDF)") {
                val file = Share.sharedDir(context).resolve(ex.title.safeName() + ".pdf")
                file.outputStream().use { SheetPdfGenerator().write(TemplateBuilder.build(cfg), it) }
                Share.file(context, file, "application/pdf")
            }
            if (paper.isNotEmpty()) {
                val bySet = cfg.setCodes.associateWith { set -> paper.filter { it.setCode == set }.sortedBy { it.position } }
                    .filterValues { it.isNotEmpty() }
                NavRow(Icons.Default.Description, "Question paper (preview and download)") { nav.navigate("paper/$examId") }
                NavRow(Icons.Default.Key, "Answer key (PDF)") {
                    saver.save(ex.title.safeName() + "_answer_key.pdf") { out -> PdfExports.key(ex, bySet, out) }
                }
            }
            NavRow(Icons.Default.Key, "Answer keys (${cfg.setCodes.joinToString(", ") { "Set $it" }})") { nav.navigate("keys/$examId") }
            NavRow(Icons.Default.CameraAlt, "Scan sheets") { nav.navigate("camera/$examId") }
            NavRow(Icons.AutoMirrored.Filled.FactCheck, "Results (${results.size})") { nav.navigate("results/$examId") }
            NavRow(Icons.Default.BarChart, "Statistics") { nav.navigate("stats") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this exam?") },
            text = { Text("Its answer keys and ${results.size} scanned results will be deleted too.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteExam(examId) { nav.popBackStack("exams", false) } }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun KeysScreen(vm: AppViewModel, nav: NavController, examId: Long) {
    val exam by remember(examId) { vm.db.exams().observe(examId) }.collectAsState(initial = null)
    val ex = exam
    if (ex == null) {
        Screen("Answer keys", onBack = { nav.popBackStack() }) { }
        return
    }
    val cfg = remember(ex.id) { ex.config() }
    val keys = remember(examId) { mutableStateMapOf<String, SnapshotStateList<Char>>() }
    var current by remember(examId) { mutableStateOf(cfg.setCodes.first()) }

    LaunchedEffect(examId) {
        val saved = vm.db.keys().forExamOnce(examId).associate { it.setCode to it.answers }
        cfg.setCodes.forEach { s ->
            val a = saved[s].orEmpty()
            keys[s] = mutableStateListOf<Char>().apply { for (i in 0 until cfg.questionCount) add(a.getOrElse(i) { '-' }) }
        }
    }

    Screen("Answer keys", onBack = { nav.popBackStack() }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp)) {
            ChipRow(cfg.setCodes.map { "Set $it" }, { it == "Set $current" }, { current = it.removePrefix("Set ") })
            val list = keys[current]
            if (list == null) {
                Text("Loading…", Modifier.padding(16.dp))
            } else {
                Text(
                    "${list.count { it != '-' }} of ${cfg.questionCount} answered · 1 point each",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(cfg.questionCount) { i ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${i + 1}", Modifier.width(32.dp), textAlign = TextAlign.End)
                            for (c in 0 until cfg.choicesPerQuestion) {
                                val letter = 'A' + c
                                Bubble(letter, list[i] == letter) { list[i] = if (list[i] == letter) '-' else letter }
                            }
                        }
                    }
                }
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val first = cfg.setCodes.first()
                    if (current != first) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { keys[first]?.let { src -> for (i in src.indices) list[i] = src[i] } },
                        ) { Text("Copy from Set $first") }
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            vm.saveKeys(examId, keys.mapValues { it.value.joinToString("") }) { nav.popBackStack() }
                        },
                    ) { Text("Save keys") }
                }
            }
        }
    }
}

@Composable
private fun Bubble(letter: Char, selected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(34.dp).clip(CircleShape)
            .background(if (selected) primary else MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, if (selected) primary else MaterialTheme.colorScheme.outline), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter.toString(),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun ResultsScreen(vm: AppViewModel, nav: NavController, examId: Long) {
    val context = LocalContext.current
    val exam by remember(examId) { vm.db.exams().observe(examId) }.collectAsState(initial = null)
    val results by remember(examId) { vm.db.results().forExam(examId) }.collectAsState(initial = emptyList<ScanRecord>())
    var sort by remember { mutableStateOf("Score") }

    val sorted = when (sort) {
        "Name" -> results.sortedBy { it.studentName }
        "Section" -> results.sortedWith(compareBy({ it.section }, { it.studentName }))
        else -> results.sortedByDescending { it.score }
    }

    Screen(
        "Results", onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = {
                val ex = exam ?: return@IconButton
                val sb = StringBuilder("Student ID,Name,Section,Set,Score,Total,Percent,Answers\n")
                sorted.forEach { r ->
                    sb.append(
                        listOf(r.studentId, r.studentName, r.section, r.setCode, r.score.toString(), r.total.toString(),
                            "%.1f".format(r.percent()), r.answers).joinToString(",") { Csv.escape(it) }
                    ).append('\n')
                }
                val file = Share.sharedDir(context).resolve(ex.title.safeName() + "_results.csv")
                file.writeText(sb.toString())
                Share.file(context, file, "text/csv")
            }) { Icon(Icons.Default.Download, contentDescription = "Export CSV") }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipRow(listOf("Score", "Name", "Section"), { it == sort }, { sort = it })
            if (results.isEmpty()) EmptyState("No scans yet", "Scan a few answer sheets and they'll show up here.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sorted, key = { it.id }) { r ->
                    GlassCard(onClick = { nav.navigate("review/${r.id}") }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.studentName, style = MaterialTheme.typography.titleSmall)
                                Text("Section ${r.section} · Set ${r.setCode}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${r.score}/${r.total}", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewScreen(vm: AppViewModel, nav: NavController, resultId: Long) {
    val rec by remember(resultId) { vm.db.results().observe(resultId) }.collectAsState(initial = null)
    val r = rec
    var key by remember { mutableStateOf("") }
    LaunchedEffect(r?.id) {
        if (r != null) key = vm.db.keys().find(r.examId, r.setCode)?.answers.orEmpty()
    }
    if (r == null) {
        Screen("Sheet", onBack = { nav.popBackStack() }) { }
        return
    }
    Screen(
        r.studentName, onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = { vm.deleteResult(r.id) { nav.popBackStack() } }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete scan")
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ID ${r.studentId} · Section ${r.section} · Set ${r.setCode}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${r.score} / ${r.total}  (${r.percent().roundToInt()}%)", style = MaterialTheme.typography.headlineSmall)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(r.answers.length) { i ->
                    val a = r.answers[i]
                    val k = key.getOrNull(i) ?: '-'
                    val ok = a != '-' && a != '*' && a == k
                    val shown = when (a) { '-' -> "blank"; '*' -> "double"; else -> a.toString() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", Modifier.width(36.dp), textAlign = TextAlign.End)
                        Text(shown, Modifier.width(72.dp).padding(start = 12.dp))
                        Text(
                            if (ok) "correct" else "key: $k",
                            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

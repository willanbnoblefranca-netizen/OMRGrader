package com.example.omrgrader.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.omrgrader.data.CLASS_LIST_TEMPLATE
import com.example.omrgrader.data.Csv
import com.example.omrgrader.data.Student

private fun classesOf(s: Student): List<String> =
    s.className.split(';').map { it.trim() }.filter { it.isNotEmpty() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RosterScreen(vm: AppViewModel, nav: NavController) {
    val students by vm.students.collectAsState()
    var query by remember { mutableStateOf("") }
    var section by remember { mutableStateOf<String?>(null) }
    var cls by remember { mutableStateOf<String?>(null) }
    var groupBy by remember { mutableStateOf("None") }
    val selected = remember { mutableStateListOf<String>() }
    var confirmIds by remember { mutableStateOf<List<String>?>(null) }
    val selecting = selected.isNotEmpty()

    val sections = students.map { it.section }.filter { it.isNotBlank() }.distinct().sorted()
    val classes = students.flatMap { classesOf(it) }.distinct().sorted()
    val shown = students.filter { s ->
        (section == null || s.section == section) &&
            (cls == null || cls in classesOf(s)) &&
            (query.isBlank() || s.name.contains(query, true) || s.studentId.contains(query, true) || s.code.contains(query, true))
    }
    val groups: List<Pair<String, List<Student>>> = when (groupBy) {
        "Section" -> shown.groupBy { it.section.ifBlank { "No section" } }.toSortedMap().toList()
        "Class" -> shown
            .flatMap { s -> classesOf(s).ifEmpty { listOf("No class") }.map { it to s } }
            .groupBy({ it.first }, { it.second })
            .toSortedMap().toList()
        else -> listOf("" to shown)
    }

    val back: (() -> Unit)? = if (selecting) ({ selected.clear() }) else null
    Screen(
        if (selecting) "${selected.size} selected" else "Roster",
        onBack = back,
        actions = {
            if (selecting) {
                IconButton(onClick = { confirmIds = selected.toList() }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete selected")
                }
            }
        },
        fab = {
            if (!selecting) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallFloatingActionButton(onClick = { nav.navigate("import") }) {
                        Icon(Icons.Default.Upload, contentDescription = "Import CSV")
                    }
                    ExtendedFloatingActionButton(
                        onClick = { nav.navigate("addstudent") },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Add student") },
                    )
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search name, ID or code") },
            )
            Text("Group by", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ChipRow(listOf("None", "Section", "Class"), { it == groupBy }, { groupBy = it })
            if (sections.isNotEmpty()) {
                ChipRow(listOf("All sections") + sections, { (it == "All sections" && section == null) || it == section },
                    { section = if (it == "All sections") null else it })
            }
            if (classes.isNotEmpty()) {
                ChipRow(listOf("All classes") + classes, { (it == "All classes" && cls == null) || it == cls },
                    { cls = if (it == "All classes") null else it })
            }
            Text(
                if (selecting) "Tap students to select. Tap the arrow to cancel." else "${shown.size} students · tap to edit, press and hold to select",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (students.isEmpty()) EmptyState("Add your students", "Type them in one by one, or import a class list from CSV.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                groups.forEach { (name, list) ->
                    if (groupBy != "None") {
                        item(key = "header-$groupBy-$name") {
                            val title = if (groupBy == "Section" && name != "No section") "Section $name" else name
                            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("$title · ${list.size}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary)
                                if (!selecting) {
                                    TextButton(onClick = { confirmIds = list.map { it.studentId } }) { Text("Delete group") }
                                }
                            }
                        }
                    }
                    items(list, key = { "$groupBy-$name-${it.studentId}" }) { s ->
                        val details = buildList {
                            add(s.studentId)
                            if (s.code.isNotBlank()) add(s.code)
                            if (groupBy != "Section" && s.section.isNotBlank()) add(s.section)
                            if (groupBy != "Class" && classesOf(s).isNotEmpty()) add(classesOf(s).joinToString(", "))
                        }
                        GlassCard(
                            Modifier.fillMaxWidth().combinedClickable(
                                onClick = {
                                    if (selecting) {
                                        if (s.studentId in selected) selected.remove(s.studentId) else selected.add(s.studentId)
                                    } else nav.navigate("editstudent/${Uri.encode(s.studentId)}")
                                },
                                onLongClick = { if (s.studentId !in selected) selected.add(s.studentId) },
                            )
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (selecting) {
                                    Checkbox(s.studentId in selected, onCheckedChange = null)
                                    Spacer(Modifier.padding(end = 8.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(s.name, style = MaterialTheme.typography.titleSmall)
                                    Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(140.dp)) }
            }
        }
    }

    confirmIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { confirmIds = null },
            title = { Text("Delete ${ids.size} student${if (ids.size > 1) "s" else ""}?") },
            text = { Text("Scanned results keep the names they were saved with.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteStudents(ids); selected.clear(); confirmIds = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmIds = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AddStudentScreen(vm: AppViewModel, nav: NavController) {
    val students by vm.students.collectAsState()
    var id by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun save(andBack: Boolean) {
        val sid = id.trim()
        when {
            sid.isEmpty() || name.isBlank() -> error = "Enter a Student ID and a name."
            students.any { it.studentId == sid } -> error = "That Student ID already exists."
            else -> vm.saveStudent(Student(sid, code.trim(), name.trim(), section.trim(), className.trim())) {
                if (andBack) nav.popBackStack() else {
                    id = ""; code = ""; name = ""; error = null
                }
            }
        }
    }

    Screen("Add student", onBack = { nav.popBackStack() }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(id, { id = it }, label = { Text("Student ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(code, { code = it }, label = { Text("Student code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(name, { name = it }, label = { Text("Student name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(section, { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                className, { className = it }, label = { Text("Class (subject or course)") }, singleLine = true,
                supportingText = { Text("Optional. Separate several with ;  e.g. Physical Pharmacy; Pharmaceutics") },
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button({ save(true) }, Modifier.fillMaxWidth()) { Text("Save student") }
            OutlinedButton({ save(false) }, Modifier.fillMaxWidth()) { Text("Save and add another") }
        }
    }
}

@Composable
fun EditStudentScreen(vm: AppViewModel, nav: NavController, studentId: String) {
    val original = remember(studentId) { vm.students.value.find { it.studentId == studentId } }
    if (original == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    var id by remember { mutableStateOf(original.studentId) }
    var code by remember { mutableStateOf(original.code) }
    var name by remember { mutableStateOf(original.name) }
    var section by remember { mutableStateOf(original.section) }
    var className by remember { mutableStateOf(original.className) }
    var updatePast by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Screen(
        "Edit student", onBack = { nav.popBackStack() },
        actions = { IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete student") } },
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(id, { id = it }, label = { Text("Student ID") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("Changing the ID keeps this student's scanned results.") })
            OutlinedTextField(code, { code = it }, label = { Text("Student code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(name, { name = it }, label = { Text("Student name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(section, { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                className, { className = it }, label = { Text("Class (subject or course)") }, singleLine = true,
                supportingText = { Text("Separate several with ;") }, modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(updatePast, { updatePast = it })
                Text("Also update the name and section on past results")
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (id.isBlank() || name.isBlank()) {
                        error = "Enter a Student ID and a name."
                    } else {
                        vm.updateStudent(
                            original.studentId,
                            Student(id.trim(), code.trim(), name.trim(), section.trim(), className.trim()),
                            updatePast,
                        ) { err -> if (err != null) error = err else nav.popBackStack() }
                    }
                },
            ) { Text("Save changes") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${original.name}?") },
            text = { Text("Scanned results keep the name they were saved with.") },
            confirmButton = { TextButton(onClick = { vm.deleteStudent(original); nav.popBackStack() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

private fun readText(context: android.content.Context, uri: Uri): String =
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()

private val FIELDS = listOf("Student ID", "Student code", "Student name", "Section", "Class (optional)")

private fun guessColumn(header: List<String>, field: String): Int {
    fun has(h: String, vararg words: String) = words.any { h.contains(it, ignoreCase = true) }
    return header.indexOfFirst { h ->
        when (field) {
            "Student ID" -> h.trim().equals("id", true) ||
                has(h, "student id", "studentid", "student no", "student number", "id number", "id no")
            "Student code" -> has(h, "code")
            "Student name" -> has(h, "name")
            "Section" -> h.trim().equals("sec", true) || has(h, "section")
            else -> has(h, "subject", "course", "class")
        }
    }
}

@Composable
fun ImportCsvScreen(vm: AppViewModel, nav: NavController) {
    val context = LocalContext.current
    val saver = rememberFileSaver("text/csv")
    var fileName by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    val mapping = remember { mutableStateListOf(-1, -1, -1, -1, -1) }
    var update by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    val existing by vm.students.collectAsState()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val parsed = Csv.parse(readText(context, uri))
            if (parsed.size < 2) {
                message = "That file has no student rows."
            } else {
                rows = parsed
                fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "class list"
                message = null
                FIELDS.forEachIndexed { i, f -> mapping[i] = guessColumn(parsed[0], f) }
            }
        }
    }

    Screen("Import CSV", onBack = { nav.popBackStack() }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    saver.save("class_list_template.csv") { out ->
                        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        out.write(CLASS_LIST_TEMPLATE.toByteArray(Charsets.UTF_8))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Text("  Download template", Modifier.padding(start = 4.dp))
            }
            Text(
                "Open the template in Excel or Sheets, replace the example rows with your class, and save it as CSV.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton({ picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                Text(fileName ?: "Choose CSV file")
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            if (rows.isNotEmpty()) {
                val header = rows[0]
                val data = rows.drop(1)
                Text("${data.size} rows found", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Match columns", style = MaterialTheme.typography.labelLarge)
                FIELDS.forEachIndexed { i, field ->
                    var open by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(field, Modifier.weight(1f))
                        Column {
                            OutlinedButton({ open = true }) {
                                Text(if (mapping[i] in header.indices) header[mapping[i]] else "Not set")
                            }
                            DropdownMenu(open, { open = false }) {
                                DropdownMenuItem(text = { Text("Not set") }, onClick = { mapping[i] = -1; open = false })
                                header.forEachIndexed { c, h ->
                                    DropdownMenuItem(text = { Text(h) }, onClick = { mapping[i] = c; open = false })
                                }
                            }
                        }
                    }
                }

                fun cell(r: List<String>, field: Int) = mapping[field].let { if (it in r.indices) r[it] else "" }
                val students = data.map { r -> Student(cell(r, 0), cell(r, 1), cell(r, 2), cell(r, 3), cell(r, 4)) }
                    .filter { it.studentId.isNotEmpty() && it.name.isNotEmpty() }
                val existingIds = existing.map { it.studentId }.toSet()
                val dupes = students.count { it.studentId in existingIds }

                Text("Preview", style = MaterialTheme.typography.labelLarge)
                students.take(3).forEach {
                    Text(listOf(it.studentId, it.code, it.name, it.section, it.className).filter { v -> v.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall)
                }
                if (students.isEmpty()) Text("Match at least Student ID and Student name.", color = MaterialTheme.colorScheme.error)

                if (dupes > 0) {
                    Text("$dupes already in your roster", style = MaterialTheme.typography.labelLarge)
                    ChipRow(listOf("Update", "Skip"), { (it == "Update") == update }, { update = it == "Update" })
                }
                Button(
                    onClick = { vm.importStudents(students, update) { _, _, _ -> nav.popBackStack() } },
                    enabled = students.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Import ${students.size} students") }
            }
        }
    }
}

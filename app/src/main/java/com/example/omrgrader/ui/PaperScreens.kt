package com.example.omrgrader.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.omrgrader.data.PaperItem
import com.example.omrgrader.data.ScanRecord
import com.example.omrgrader.data.Share
import com.example.omrgrader.data.config
import com.example.omrgrader.data.safeName
import com.example.omrgrader.data.topicKey
import com.example.omrgrader.template.PdfExports
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Renders the paper for one set exactly as it will print, so the preview matches the PDF. */
private fun renderPages(context: Context, exam: com.example.omrgrader.data.Exam, set: String, items: List<PaperItem>): List<Bitmap> {
    val file = File(Share.sharedDir(context), "preview_${exam.id}.pdf")
    file.outputStream().use { PdfExports.paper(exam, exam.config(), mapOf(set to items), it) }
    val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = PdfRenderer(pfd)
    val pages = ArrayList<Bitmap>()
    for (i in 0 until renderer.pageCount) {
        val page = renderer.openPage(i)
        val w = 1000
        val h = (w * page.height.toFloat() / page.width).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        pages.add(bmp)
    }
    renderer.close()
    pfd.close()
    return pages
}

@Composable
fun PaperPreviewScreen(vm: AppViewModel, nav: NavController, examId: Long) {
    val context = LocalContext.current
    val saver = rememberFileSaver("application/pdf")
    val exam by remember(examId) { vm.db.exams().observe(examId) }.collectAsState(initial = null)
    val paper by remember(examId) { vm.db.paper().forExam(examId) }.collectAsState(initial = emptyList<PaperItem>())
    val allResults by vm.allResults.collectAsState()
    val bank by vm.questions.collectAsState()

    var chosen by remember { mutableStateOf<String?>(null) }
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var editing by remember { mutableStateOf<PaperItem?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val ex = exam
    val setsWith = ex?.config()?.setCodes?.filter { s -> paper.any { it.setCode == s } }.orEmpty()
    val set = chosen?.takeIf { it in setsWith } ?: setsWith.firstOrNull()
    val items = if (set == null) emptyList() else paper.filter { it.setCode == set }.sortedBy { it.position }

    LaunchedEffect(ex?.configJson, set, items) {
        if (ex != null && set != null && items.isNotEmpty()) {
            pages = withContext(Dispatchers.IO) { renderPages(context, ex, set, items) }
        }
    }

    if (ex == null || set == null) {
        Screen("Question paper", onBack = { nav.popBackStack() }) { }
        return
    }
    val cfg = ex.config()
    val scanned = allResults.count { it.examId == examId }

    Screen(
        "Preview · Set $set", onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = {
                val all = cfg.setCodes.associateWith { s -> paper.filter { it.setCode == s }.sortedBy { it.position } }
                    .filterValues { it.isNotEmpty() }
                saver.save(ex.title.safeName() + "_questions.pdf") { out -> PdfExports.paper(ex, cfg, all, out) }
            }) { Icon(Icons.Default.Download, contentDescription = "Download PDF") }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (setsWith.size > 1) ChipRow(setsWith.map { "Set $it" }, { it == "Set $set" }, { chosen = it.removePrefix("Set ") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(modifier = Modifier.weight(1f), onClick = {
                            val all = cfg.setCodes.associateWith { s -> paper.filter { it.setCode == s }.sortedBy { it.position } }
                                .filterValues { it.isNotEmpty() }
                            saver.save(ex.title.safeName() + "_questions.pdf") { out -> PdfExports.paper(ex, cfg, all, out) }
                        }) { Text("Download PDF") }
                        OutlinedButton(modifier = Modifier.weight(1f), onClick = {
                            vm.reshuffleSet(examId, set) { message = "Set $set reshuffled." }
                        }) { Text("Reshuffle Set $set") }
                    }
                    Text(
                        "This is how Set $set will print. Edit or replace any question below, and the preview updates. " +
                            "Changes apply to every set. The download includes all sets.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (scanned > 0) {
                        Text(
                            "$scanned sheets are already scanned for this exam. Changing answers or the order only affects sheets you scan from now on.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                    message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                }
            }

            if (pages.isEmpty()) {
                item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            }
            items(pages.size) { i ->
                Image(
                    bitmap = pages[i].asImageBitmap(), contentDescription = "Page ${i + 1} of Set $set",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().shadow(8.dp),
                )
            }

            item { Text("Questions in Set $set", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp)) }
            itemsIndexed(items, key = { _, it -> it.id }) { index, item ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${index + 1}. ${item.text}", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${item.topic} · ${item.difficulty} · Answer ${item.answer}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editing = item }) { Text("Edit") }
                            TextButton(onClick = {
                                val onPaper = paper.map { it.text }.toSet()
                                val candidates = bank.filter {
                                    it.subject.trim().equals(ex.subject.trim(), true) &&
                                        topicKey(it.topic) == topicKey(item.topic) &&
                                        it.difficulty == item.difficulty && it.text !in onPaper
                                }
                                if (candidates.isEmpty()) {
                                    message = "No other ${item.difficulty} question for ${item.topic} in your bank."
                                } else {
                                    vm.replacePaperQuestion(examId, item, candidates.random()) { message = "Question ${index + 1} replaced." }
                                }
                            }) { Text("Replace from bank") }
                        }
                    }
                }
            }
            item { Box(Modifier.padding(bottom = 32.dp)) }
        }
    }

    editing?.let { item ->
        var text by remember(item.id) { mutableStateOf(item.text) }
        val opts = remember(item.id) { mutableStateListOf(*item.options().toTypedArray()) }
        var answer by remember(item.id) { mutableStateOf(item.answer) }
        var error by remember(item.id) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit question") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(text, { text = it }, label = { Text("Question") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    listOf("A", "B", "C", "D", "E").forEachIndexed { i, l ->
                        OutlinedTextField(opts[i], { opts[i] = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (i == 4) "Choice E (optional)" else "Choice $l") })
                    }
                    Text("Correct answer", style = MaterialTheme.typography.labelLarge)
                    ChipRow(listOf("A", "B", "C", "D", "E").filterIndexed { i, _ -> opts[i].isNotBlank() }, { it == answer }, { answer = it })
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val ai = "ABCDE".indexOf(answer)
                    error = when {
                        text.isBlank() -> "The question can't be empty."
                        opts[0].isBlank() || opts[1].isBlank() -> "Choices A and B are required."
                        ai < 0 || opts[ai].isBlank() -> "Pick the correct answer."
                        else -> null
                    }
                    if (error == null) {
                        vm.editPaperQuestion(examId, item, text.trim(), opts.map { it.trim() }, answer) {
                            editing = null
                            message = "Question updated in all sets."
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
}

package com.example.omrgrader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.omrgrader.data.AnswerKey
import com.example.omrgrader.data.Exam
import com.example.omrgrader.data.ItemStat
import com.example.omrgrader.data.ScanRecord
import com.example.omrgrader.data.Share
import com.example.omrgrader.data.analyzeItems
import com.example.omrgrader.data.computeStats
import com.example.omrgrader.data.config
import com.example.omrgrader.data.percent
import com.example.omrgrader.data.safeName
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun StatsScreen(vm: AppViewModel) {
    val exams by vm.exams.collectAsState()
    var pick by remember { mutableStateOf<Long?>(null) }
    val ex = exams.find { it.id == pick } ?: exams.firstOrNull()

    Screen("Statistics") { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (ex == null) {
                EmptyState("Nothing to show yet", "Create an exam and scan some sheets to see statistics.")
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    exams.forEach { e ->
                        FilterChip(selected = e.id == ex.id, onClick = { pick = e.id }, label = { Text("${e.title} · ${e.section}") })
                    }
                }
                StatsBody(vm, ex)
            }
        }
    }
}

@Composable
private fun StatsBody(vm: AppViewModel, ex: Exam) {
    val all by remember(ex.id) { vm.db.results().forExam(ex.id) }.collectAsState(initial = emptyList<ScanRecord>())
    val keys by remember(ex.id) { vm.db.keys().forExam(ex.id) }.collectAsState(initial = emptyList<AnswerKey>())
    var section by remember(ex.id) { mutableStateOf<String?>(null) }
    var view by remember { mutableStateOf("Scores") }

    val sections = all.map { it.section }.distinct().sorted()
    val rs = all.filter { section == null || it.section == section }
    val stats = computeStats(rs.map { it.percent() }, ex.passPercent)

    if (sections.size > 1) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf<String?>(null).plus(sections).forEach { s ->
                FilterChip(selected = section == s, onClick = { section = s }, label = { Text(s ?: "All sections") })
            }
        }
    }

    if (stats == null) {
        EmptyState("No scanned sheets", "Scan this exam's answer sheets to see the numbers.")
        return
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Mean", "%.1f".format(stats.mean), Modifier.weight(1f))
        Metric("Median", "%.1f".format(stats.median), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Std. deviation", "%.1f".format(stats.sd), Modifier.weight(1f))
        Metric("Pass rate (${ex.passPercent}%)", "${stats.passRate.roundToInt()}%", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Highest", "${stats.high.roundToInt()}%", Modifier.weight(1f))
        Metric("Lowest", "${stats.low.roundToInt()}%", Modifier.weight(1f))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Scores", "Analysis", "Sections").forEach { v ->
            FilterChip(selected = view == v, onClick = { view = v }, label = { Text(v) })
        }
    }

    when (view) {
        "Scores" -> {
            val labels = listOf("0-49", "50-59", "60-69", "70-79", "80-89", "90+")
            val top = max(1, stats.bins.max())
            Row(Modifier.fillMaxWidth().height(120.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.bins.forEach { n ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$n", style = MaterialTheme.typography.labelSmall)
                        Box(
                            Modifier.fillMaxWidth().height((90f * n / top).dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
            }
        }
        "Analysis" -> AnalysisView(ex, rs, keys)
        else -> {
            Text("Average score by section", style = MaterialTheme.typography.labelLarge)
            all.groupBy { it.section }.toSortedMap().forEach { (sec, list) ->
                val avg = list.map { it.percent() }.average()
                BarRow(sec, (avg / 100).toFloat(), "${avg.roundToInt()}%")
            }
        }
    }
}

@Composable
private fun AnalysisView(ex: Exam, rs: List<ScanRecord>, keys: List<AnswerKey>) {
    val context = LocalContext.current
    val cfg = ex.config()
    val setsWithData = cfg.setCodes.filter { s -> rs.any { it.setCode == s } }
    var chosen by remember(ex.id) { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf("Question") }
    val set = chosen?.takeIf { it in setsWithData } ?: setsWithData.firstOrNull()
    if (set == null) {
        Text("No scanned sheets yet.")
        return
    }
    if (setsWithData.size > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            setsWithData.forEach { s -> FilterChip(selected = s == set, onClick = { chosen = s }, label = { Text("Set $s") }) }
        }
        Text("Each set is analysed on its own, because the question order differs.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val key = keys.find { it.setCode == set }?.answers
    if (key == null) {
        Text("Set $set has no answer key yet.", color = MaterialTheme.colorScheme.error)
        return
    }
    val subset = rs.filter { it.setCode == set }
    val (items, rel) = analyzeItems(subset, key, cfg.questionCount)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Cronbach's alpha", rel.alpha?.let { "%.2f".format(it) } ?: "n/a", Modifier.weight(1f))
        Metric("Reliability", rel.rating(), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric("Std. error of measurement", rel.sem?.let { "%.1f pts".format(it) } ?: "n/a", Modifier.weight(1f))
        Metric("Students", "${rel.n}", Modifier.weight(1f))
    }
    if (rel.n < 30) {
        Text("Only ${rel.n} students. Treat these numbers as a rough guide; about 30 or more gives steadier results.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    val review = items.count { it.flag() != null }
    Text("$review of ${items.size} questions are flagged for review (discrimination below 0.20).", style = MaterialTheme.typography.bodySmall)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Question", "Difficulty", "Discrimination").forEach { v ->
            FilterChip(selected = sort == v, onClick = { sort = v }, label = { Text(v) })
        }
    }
    val sorted = when (sort) {
        "Difficulty" -> items.sortedBy { it.p }
        "Discrimination" -> items.sortedBy { it.d }
        else -> items
    }

    val cw = listOf(34.dp, 34.dp, 46.dp, 46.dp, 46.dp, 30.dp, 30.dp, 30.dp, 30.dp, 30.dp, 70.dp)
    val heads = listOf("Q", "Key", "Diff", "Disc", "r", "A", "B", "C", "D", "E", "Flag")
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        Row {
            heads.forEachIndexed { i, h -> Text(h, Modifier.width(cw[i]), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center) }
        }
        sorted.forEach { it -> ItemRow(it, cfg.choicesPerQuestion, cw) }
    }
    Text("Diff = share who got it right (under 0.30 hard, over 0.80 easy). Disc = upper 27% minus lower 27%. r = point-biserial. A to E = how many chose each option.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

    Button(modifier = Modifier.fillMaxWidth(), onClick = {
        val sb = StringBuilder("Question,Key,Difficulty index,Level,Discrimination,Point-biserial,A,B,C,D,E,Blank,Double,Flag\n")
        items.forEach { i ->
            sb.append("${i.number},${i.key},%.2f,${i.level()},%.2f,${i.rpb?.let { v -> "%.2f".format(v) } ?: ""},".format(i.p, i.d))
            sb.append(i.counts.joinToString(",")).append(",${i.blank},${i.double},${i.flag() ?: ""}\n")
        }
        sb.append("\nCronbach's alpha,${rel.alpha?.let { "%.3f".format(it) } ?: ""}\nStandard error of measurement,${rel.sem?.let { "%.2f".format(it) } ?: ""}\nStudents,${rel.n}\n")
        val file = Share.sharedDir(context).resolve(ex.title.safeName() + "_set${set}_item_analysis.csv")
        file.writeText(sb.toString())
        Share.file(context, file, "text/csv")
    }) { Text("Export item analysis (CSV)") }
}

@Composable
private fun ItemRow(i: ItemStat, choices: Int, cw: List<androidx.compose.ui.unit.Dp>) {
    val bad = i.flag() != null
    val color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val cells = listOf(
        "${i.number}", "${i.key}", "%.2f".format(i.p), "%.2f".format(i.d), i.rpb?.let { "%.2f".format(it) } ?: "-",
    ) + (0 until 5).map { c -> if (c < choices) "${i.counts[c]}" else "" } + listOf(i.flag() ?: i.level())
    Row {
        cells.forEachIndexed { idx, t ->
            val isKey = idx in 5..9 && ('A' + (idx - 5)) == i.key
            Text(
                t, Modifier.width(cw[idx]), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = if (idx == 10 && !bad) MaterialTheme.colorScheme.onSurfaceVariant else if (isKey) MaterialTheme.colorScheme.primary else color,
            )
        }
    }
}

@Composable
private fun BarRow(label: String, fraction: Float, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.width(48.dp))
        Box(
            Modifier.weight(1f).height(10.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(3.dp))
        ) {
            Box(
                Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
            )
        }
        Text(value, Modifier.width(48.dp), textAlign = TextAlign.End)
    }
}

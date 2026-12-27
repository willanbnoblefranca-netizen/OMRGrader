package com.example.omrgrader.data

import com.example.omrgrader.template.SheetConfig
import kotlinx.serialization.json.Json
import kotlin.math.sqrt

private val json = Json { ignoreUnknownKeys = true }

fun Exam.config(): SheetConfig = json.decodeFromString(SheetConfig.serializer(), configJson)
fun encodeConfig(c: SheetConfig): String = json.encodeToString(SheetConfig.serializer(), c)

fun yearLabel(y: Int): String = when (y) {
    1 -> "1st year"
    2 -> "2nd year"
    3 -> "3rd year"
    else -> "${y}th year"
}

fun ScanRecord.percent(): Double = if (total == 0) 0.0 else score * 100.0 / total

data class ExamStats(
    val n: Int,
    val mean: Double,
    val median: Double,
    val sd: Double,
    val passRate: Double,
    val high: Double,
    val low: Double,
    val bins: List<Int>,     // 0-49, 50-59, 60-69, 70-79, 80-89, 90-100
)

fun computeStats(percents: List<Double>, passPercent: Int): ExamStats? {
    if (percents.isEmpty()) return null
    val sorted = percents.sorted()
    val n = sorted.size
    val mean = sorted.average()
    val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2
    val sd = if (n > 1) sqrt(sorted.sumOf { (it - mean) * (it - mean) } / (n - 1)) else 0.0
    val bins = MutableList(6) { 0 }
    for (p in sorted) {
        val idx = when {
            p < 50 -> 0
            p < 60 -> 1
            p < 70 -> 2
            p < 80 -> 3
            p < 90 -> 4
            else -> 5
        }
        bins[idx]++
    }
    return ExamStats(
        n, mean, median, sd,
        sorted.count { it >= passPercent } * 100.0 / n,
        sorted.last(), sorted.first(), bins,
    )
}

/** Percent of students who got each question right, in question order. */
fun itemAnalysis(results: List<ScanRecord>, keys: Map<String, String>, questionCount: Int): List<Double> {
    if (results.isEmpty()) return List(questionCount) { 0.0 }
    return List(questionCount) { q ->
        val correct = results.count { r ->
            val a = r.answers.getOrNull(q)
            val k = keys[r.setCode]?.getOrNull(q)
            a != null && k != null && a == k && a != '-' && a != '*'
        }
        correct * 100.0 / results.size
    }
}

fun gradeAnswers(answers: List<Char>, key: String, questionCount: Int): Int =
    (0 until questionCount).count { i ->
        val a = answers.getOrNull(i)
        val k = key.getOrNull(i)
        a != null && k != null && a == k && a != '-' && a != '*'
    }

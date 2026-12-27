package com.example.omrgrader.data

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

class ItemStat(
    val number: Int,
    val key: Char,
    val p: Double,            // difficulty index: share who got it right
    val d: Double,            // discrimination: upper 27% minus lower 27%
    val rpb: Double?,         // point-biserial correlation with total score
    val counts: IntArray,     // how many chose A..E
    val blank: Int,
    val double: Int,
) {
    fun level(): String = when {
        p < 0.30 -> "Hard"
        p > 0.80 -> "Easy"
        else -> "Moderate"
    }

    fun flag(): String? = when {
        d < 0.0 -> "Negative"
        d < 0.20 -> "Review"
        else -> null
    }
}

class Reliability(
    val n: Int,
    val k: Int,
    val mean: Double,
    val sd: Double,
    val alpha: Double?,       // Cronbach's alpha (equals KR-20 for right/wrong items)
    val sem: Double?,         // standard error of measurement, in points
) {
    fun rating(): String = alpha?.let {
        when {
            it >= 0.9 -> "Excellent"
            it >= 0.8 -> "Good"
            it >= 0.7 -> "Acceptable"
            it >= 0.6 -> "Questionable"
            else -> "Poor"
        }
    } ?: "Not enough data"
}

/** Analyses one exam set. [results] must all belong to the set that [key] describes. */
fun analyzeItems(results: List<ScanRecord>, key: String, k: Int): Pair<List<ItemStat>, Reliability> {
    val n = results.size
    fun right(r: ScanRecord, q: Int): Boolean {
        val a = r.answers.getOrNull(q)
        val kk = key.getOrNull(q)
        return a != null && kk != null && kk != '-' && a == kk
    }

    val totals = results.map { r -> (0 until k).count { right(r, it) } }
    val mean = if (n == 0) 0.0 else totals.average()
    val variance = if (n == 0) 0.0 else totals.sumOf { (it - mean) * (it - mean) } / n
    val sd = sqrt(variance)

    val order = results.indices.sortedByDescending { totals[it] }
    val g = max(1, ceil(0.27 * n).toInt())
    val upper = if (n >= 2) order.take(g) else emptyList()
    val lower = if (n >= 2) order.takeLast(g) else emptyList()

    val items = (0 until k).map { q ->
        val isRight = BooleanArray(n) { right(results[it], q) }
        val rightCount = isRight.count { it }
        val p = if (n == 0) 0.0 else rightCount.toDouble() / n
        val d = if (n < 2) 0.0 else (upper.count { isRight[it] } - lower.count { isRight[it] }).toDouble() / g
        val rpb = if (sd == 0.0 || rightCount == 0 || rightCount == n) null else {
            val m1 = totals.indices.filter { isRight[it] }.map { totals[it] }.average()
            val m0 = totals.indices.filter { !isRight[it] }.map { totals[it] }.average()
            (m1 - m0) / sd * sqrt(p * (1 - p))
        }
        val counts = IntArray(5)
        var blank = 0
        var dbl = 0
        results.forEach { r ->
            when (val a = r.answers.getOrNull(q)) {
                '-', null -> blank++
                '*' -> dbl++
                else -> if (a in 'A'..'E') counts[a - 'A']++ else blank++
            }
        }
        ItemStat(q + 1, key.getOrElse(q) { '-' }, p, d, rpb, counts, blank, dbl)
    }

    val alpha = if (k < 2 || n < 2 || variance == 0.0) null
    else k / (k - 1.0) * (1 - items.sumOf { it.p * (1 - it.p) } / variance)
    val sem = alpha?.let { sd * sqrt(max(0.0, 1 - it)) }
    return items to Reliability(n, k, mean, sd, alpha, sem)
}

package com.example.omrgrader.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.math.floor

val DIFFICULTIES = listOf("Easy", "Moderate", "Difficult")

@Serializable
data class TosRow(
    val topic: String,
    val hours: Double,
    val easy: Int = 0,
    val moderate: Int = 0,
    val difficult: Int = 0,
) {
    fun total() = easy + moderate + difficult
    fun cells() = listOf("Easy" to easy, "Moderate" to moderate, "Difficult" to difficult)
}

private val json = Json { ignoreUnknownKeys = true }

fun encodeRows(rows: List<TosRow>): String = json.encodeToString(ListSerializer(TosRow.serializer()), rows)

fun decodeRows(s: String): List<TosRow> =
    runCatching { json.decodeFromString(ListSerializer(TosRow.serializer()), s) }.getOrDefault(emptyList())

fun topicKey(t: String) = t.trim().lowercase()

/** Highest filled option letter decides how many choices the question needs. */
fun Question.optionCount(): Int = options().indexOfLast { it.isNotBlank() } + 1

fun normDifficulty(s: String): String? = when (s.trim().lowercase()) {
    "easy", "e" -> "Easy"
    "moderate", "medium", "average", "m" -> "Moderate"
    "difficult", "hard", "d", "h" -> "Difficult"
    else -> null
}

/** Largest-remainder rounding: the parts always add up to exactly [total]. */
fun apportion(weights: List<Double>, total: Int): List<Int> {
    val sum = weights.sum()
    if (weights.isEmpty() || sum <= 0.0 || total <= 0) return List(weights.size) { 0 }
    val exact = weights.map { it / sum * total }
    val base = exact.map { floor(it).toInt() }.toMutableList()
    var left = total - base.sum()
    val order = exact.indices.sortedByDescending { exact[it] - base[it] }
    var i = 0
    while (left > 0) {
        base[order[i % order.size]]++
        left--
        i++
    }
    return base
}

/** Chapter totals follow contact hours; each chapter is then split by the Easy/Moderate/Difficult percentages. */
fun autoTos(topics: List<Pair<String, Double>>, total: Int, easyPct: Int, modPct: Int, hardPct: Int): List<TosRow> {
    val perChapter = apportion(topics.map { it.second }, total)
    val split = listOf(easyPct.toDouble(), modPct.toDouble(), hardPct.toDouble())
    return topics.mapIndexed { i, (topic, hours) ->
        val s = apportion(split, perChapter[i])
        TosRow(topic, hours, s[0], s[1], s[2])
    }
}

class Gap(val topic: String, val difficulty: String, val need: Int, val have: Int)

fun findGaps(pool: List<Question>, rows: List<TosRow>): List<Gap> =
    rows.flatMap { r ->
        r.cells().filter { it.second > 0 }.mapNotNull { (d, n) ->
            val have = pool.count { topicKey(it.topic) == topicKey(r.topic) && it.difficulty == d }
            if (have < n) Gap(r.topic, d, n, have) else null
        }
    }

enum class Shortage { LOWER, WITHIN, OTHER }

private val NEAREST = mapOf(
    "Easy" to listOf("Moderate", "Difficult"),
    "Moderate" to listOf("Easy", "Difficult"),
    "Difficult" to listOf("Moderate", "Easy"),
)

/**
 * Random draw that follows the TOS cell by cell.
 * LOWER: take only what exists. WITHIN: fill gaps from other difficulties in the same chapter.
 * OTHER: after that, fill remaining gaps from the same difficulty in other chapters.
 */
fun drawQuestions(pool: List<Question>, rows: List<TosRow>, mode: Shortage): List<Question> {
    val bucket = HashMap<Pair<String, String>, ArrayDeque<Question>>()
    pool.shuffled().forEach { bucket.getOrPut(topicKey(it.topic) to it.difficulty) { ArrayDeque() }.add(it) }
    val picked = ArrayList<Question>()

    fun take(topic: String, diff: String, n: Int): Int {
        val q = bucket[topic to diff] ?: return 0
        var c = 0
        while (c < n && q.isNotEmpty()) {
            picked.add(q.removeFirst())
            c++
        }
        return c
    }

    class Miss(val topic: String, val diff: String, var count: Int)
    val misses = ArrayList<Miss>()
    for (r in rows) {
        val t = topicKey(r.topic)
        for ((d, n) in r.cells()) {
            if (n <= 0) continue
            val got = take(t, d, n)
            if (got < n) misses.add(Miss(t, d, n - got))
        }
    }
    if (mode != Shortage.LOWER) {
        for (m in misses) for (alt in NEAREST.getValue(m.diff)) if (m.count > 0) m.count -= take(m.topic, alt, m.count)
    }
    if (mode == Shortage.OTHER) {
        for (m in misses) {
            for (alt in listOf(m.diff) + NEAREST.getValue(m.diff)) {
                for (key in bucket.keys.toList()) {
                    if (m.count > 0 && key.second == alt) m.count -= take(key.first, key.second, m.count)
                }
            }
        }
    }
    return picked
}

class QuestionImport(
    val valid: List<Question>,
    val errors: List<String>,
    val duplicates: Int,
    val missingColumns: List<String>,
)

private fun normText(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")

fun parseQuestions(rows: List<List<String>>, defaultSubject: String, existing: List<Question>): QuestionImport {
    if (rows.isEmpty()) return QuestionImport(emptyList(), emptyList(), 0, listOf("Question"))
    val header = rows[0].map { it.trim().lowercase() }
    fun find(vararg names: String) = header.indexOfFirst { it in names }
    val cSubject = find("class", "subject", "course")
    val cTopic = find("topic", "chapter", "topic/chapter")
    val cDiff = find("difficulty", "level", "quality")
    val cQ = find("question", "item", "question text")
    val cOpt = listOf("a", "b", "c", "d", "e").map { find(it, "option $it", "choice $it") }
    val cAns = find("answer", "correct", "key", "correct answer")

    val missing = ArrayList<String>()
    if (cTopic < 0) missing.add("Topic")
    if (cDiff < 0) missing.add("Difficulty")
    if (cQ < 0) missing.add("Question")
    if (cOpt[0] < 0 || cOpt[1] < 0) missing.add("A and B")
    if (cAns < 0) missing.add("Answer")
    if (missing.isNotEmpty()) return QuestionImport(emptyList(), emptyList(), 0, missing)

    fun cell(r: List<String>, i: Int) = if (i in r.indices) r[i].trim() else ""
    val seen = HashSet<String>()
    existing.forEach { seen.add(normText(it.subject) + "|" + normText(it.text)) }

    val valid = ArrayList<Question>()
    val errors = ArrayList<String>()
    var dupes = 0
    for (i in 1 until rows.size) {
        val r = rows[i]
        val rowNo = i + 1
        val text = cell(r, cQ)
        val topic = cell(r, cTopic)
        val subject = cell(r, cSubject).ifEmpty { defaultSubject }
        val diff = normDifficulty(cell(r, cDiff))
        val opts = cOpt.map { cell(r, it) }
        var ans = cell(r, cAns).uppercase().take(1)
        if (ans in listOf("1", "2", "3", "4", "5")) ans = ('A' + (ans.toInt() - 1)).toString()
        val ansIdx = "ABCDE".indexOf(ans)

        val problem = when {
            text.isEmpty() -> "question is empty"
            topic.isEmpty() -> "topic is empty"
            subject.isEmpty() -> "no class given (add a Class column or type one above)"
            diff == null -> "difficulty must be Easy, Moderate, or Difficult"
            opts[0].isEmpty() || opts[1].isEmpty() -> "choices A and B are required"
            ansIdx < 0 -> "answer must be a letter from A to E"
            opts[ansIdx].isEmpty() -> "the answer points to an empty choice"
            else -> null
        }
        if (problem != null) {
            errors.add("Row $rowNo: $problem")
            continue
        }
        val key = normText(subject) + "|" + normText(text)
        if (!seen.add(key)) {
            dupes++
            continue
        }
        valid.add(Question(0, subject, topic, diff!!, text, opts[0], opts[1], opts[2], opts[3], opts[4], ans))
    }
    return QuestionImport(valid, errors, dupes, emptyList())
}

const val CLASS_LIST_TEMPLATE = "Student ID,Student code,Student name,Section,Class\n" +
    "20240101,S-101,\"Dela Cruz, Juan\",2A,Physical Pharmacy\n" +
    "20240102,S-102,\"Reyes, Ana\",2A,Physical Pharmacy; Pharmaceutics\n" +
    "20240103,S-103,\"Santos, Mark\",2B,Physical Pharmacy\n"

const val QUESTION_TEMPLATE = "Class,Topic,Difficulty,Question,A,B,C,D,E,Answer\n" +
    "Physical Pharmacy,Chapter 1 - Solutions,Easy,Which of the following behaves as a Newtonian fluid?,Toothpaste,Ketchup,Water,Wet cornstarch,,C\n" +
    "Physical Pharmacy,Chapter 1 - Solutions,Moderate,A weak acid with a pKa of 4.4 is mostly un-ionized at a pH of:,2.0,4.4,6.8,9.0,,A\n" +
    "Physical Pharmacy,Chapter 2 - Kinetics,Difficult,\"For a first-order reaction, the t90 equals:\",0.105 / k,0.693 / k,1 / k,0.5 / k,,A\n"

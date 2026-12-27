package com.example.omrgrader.template

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.example.omrgrader.data.Exam
import com.example.omrgrader.data.PaperItem
import com.example.omrgrader.data.Tos
import com.example.omrgrader.data.TosRow
import com.example.omrgrader.data.yearLabel
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val W = 595
private const val H = 842
private const val M = 40f
private const val GAP = 18f
private const val INDENT = 14f
private val INK = Color.rgb(28, 28, 28)
private val GRAY = Color.rgb(110, 110, 110)

private fun text(size: Float, bold: Boolean = false, color: Int = INK, italic: Boolean = false) =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.DEFAULT, if (bold && italic) Typeface.BOLD_ITALIC else if (bold) Typeface.BOLD else if (italic) Typeface.ITALIC else Typeface.NORMAL)
    }

private fun line(width: Float = 0.8f, color: Int = INK) =
    Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = width; this.color = color }

private fun layoutOf(s: String, p: TextPaint, width: Float): StaticLayout =
    StaticLayout.Builder.obtain(s, 0, s.length, p, width.toInt().coerceAtLeast(10))
        .setLineSpacing(0f, 1.05f).build()

private fun drawLayout(c: Canvas, l: StaticLayout, x: Float, y: Float) {
    c.save()
    c.translate(x, y)
    l.draw(c)
    c.restore()
}

object PdfExports {

    /** Question paper. Every set starts on a new page; long choices go one per line, short ones in a 2x2 grid. */
    fun paper(exam: Exam, cfg: SheetConfig, sets: Map<String, List<PaperItem>>, out: OutputStream) {
        val doc = PdfDocument()
        val counter = intArrayOf(0)
        for ((set, items) in sets) {
            val pages = PaperSet(null, exam, cfg, set, items, 0, counter).run()
            PaperSet(doc, exam, cfg, set, items, pages, counter).run()
        }
        doc.writeTo(out)
        doc.close()
    }

    /** Answer key: one page per set. */
    fun key(exam: Exam, sets: Map<String, List<PaperItem>>, out: OutputStream) {
        val doc = PdfDocument()
        var n = 0
        val mono = text(11f).apply { typeface = Typeface.MONOSPACE }
        for ((set, items) in sets) {
            n++
            val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, n).create())
            val c = page.canvas
            c.drawText("Answer key", M, 60f, text(18f, bold = true))
            c.drawText(exam.title, M, 80f, text(11f))
            c.drawText("Set $set · ${items.size} items · ${yearLabel(exam.yearLevel)} · Section ${exam.section}", M, 96f, text(9f, color = GRAY))
            c.drawLine(M, 106f, W - M, 106f, line(0.6f))
            items.forEachIndexed { i, it ->
                val x = M + (i / 25) * 125f
                val y = 132f + (i % 25) * 22f
                c.drawText("${(i + 1).toString().padStart(3)}.  ${it.answer}", x, y, mono)
            }
            doc.finishPage(page)
        }
        doc.writeTo(out)
        doc.close()
    }

    /** Table of specifications with contact hours, item counts, and percentages. */
    fun tos(t: Tos, rows: List<TosRow>, out: OutputStream) {
        val doc = PdfDocument()
        var pageNo = 0
        lateinit var page: PdfDocument.Page
        lateinit var c: Canvas
        val cols = listOf(190f, 45f, 40f, 58f, 66f, 66f, 50f)
        val heads = listOf(
            "Chapter / topic", "Hours", "% hours",
            "Easy (${t.easyPct}%)", "Moderate (${t.modPct}%)", "Difficult (${t.hardPct}%)", "Total",
        )
        val rowH = 20f
        val cellPaint = text(8.5f)
        val boldPaint = text(8.5f, bold = true)
        val grid = line(0.6f)
        val shade = Paint().apply { color = Color.rgb(235, 235, 235) }

        fun fmt(h: Double) = if (h % 1.0 == 0.0) h.toInt().toString() else "%.1f".format(h)
        fun pct(n: Number, total: Number) = if (total.toDouble() <= 0.0) "0%" else "${(n.toDouble() * 100.0 / total.toDouble()).roundToInt()}%"

        fun drawRow(values: List<String>, y: Float, bold: Boolean, fill: Boolean) {
            var x = M
            values.forEachIndexed { i, v ->
                if (fill) c.drawRect(x, y, x + cols[i], y + rowH, shade)
                c.drawRect(x, y, x + cols[i], y + rowH, grid)
                val p = if (bold) boldPaint else cellPaint
                val s = TextUtils.ellipsize(v, p, cols[i] - 8f, TextUtils.TruncateAt.END).toString()
                if (i == 0) {
                    c.drawText(s, x + 4f, y + 13.5f, p)
                } else {
                    c.drawText(s, x + (cols[i] - p.measureText(s)) / 2f, y + 13.5f, p)
                }
                x += cols[i]
            }
        }

        fun newPage(first: Boolean): Float {
            if (pageNo > 0) doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            c = page.canvas
            var y = 50f
            if (first) {
                c.drawText("Table of specifications", M, y, text(18f, bold = true))
                y += 20f
                c.drawText(t.name, M, y, text(12f, bold = true))
                y += 16f
                val hours = rows.sumOf { it.hours }
                c.drawText("Class: ${t.subject}   ·   Total items: ${rows.sumOf { it.total() }}   ·   Contact hours: ${fmt(hours)}", M, y, text(9f, color = GRAY))
                y += 13f
                c.drawText("Prepared ${SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())}", M, y, text(9f, color = GRAY))
                y += 20f
            }
            drawRow(heads, y, bold = true, fill = true)
            return y + rowH
        }

        val totalHours = rows.sumOf { it.hours }
        val grand = rows.sumOf { it.total() }
        var y = newPage(true)
        for (r in rows) {
            if (y + rowH > H - 50f) y = newPage(false)
            drawRow(listOf(r.topic, fmt(r.hours), pct(r.hours, totalHours), "${r.easy}", "${r.moderate}", "${r.difficult}", "${r.total()}"), y, false, false)
            y += rowH
        }
        if (y + rowH * 2 > H - 50f) y = newPage(false)
        val e = rows.sumOf { it.easy }
        val m = rows.sumOf { it.moderate }
        val d = rows.sumOf { it.difficult }
        drawRow(listOf("Total", fmt(totalHours), "100%", "$e", "$m", "$d", "$grand"), y, true, true)
        y += rowH
        drawRow(listOf("Percent of items", "", "", pct(e, grand), pct(m, grand), pct(d, grand), "100%"), y, true, true)
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    private class Block(val q: StaticLayout, val opts: List<StaticLayout>, val grid: Boolean, val half: Float, val rowH: Int, val height: Float)

    private class PaperSet(
        val doc: PdfDocument?,
        val exam: Exam,
        val cfg: SheetConfig,
        val set: String,
        val items: List<PaperItem>,
        val total: Int,
        val counter: IntArray,
    ) {
        private val qPaint = text(9.5f)
        private val cPaint = text(9f)
        private val colW = (W - 2 * M - GAP) / 2f
        private val bottom = H - 48f
        private var canvas: Canvas? = null
        private var page: PdfDocument.Page? = null
        private var inSet = 0
        private var top = 0f

        private fun block(index: Int, item: PaperItem): Block {
            val filled = item.options().filter { it.isNotBlank() }
            val labeled = item.options().withIndex().filter { it.value.isNotBlank() }
                .map { "${'A' + it.index}. ${it.value.trim()}" }
            val grid = filled.all { it.trim().length <= 18 }
            val q = layoutOf("${index + 1}. ${item.text.trim()}", qPaint, colW)
            return if (grid) {
                val half = (colW - INDENT) / 2f
                val ls = labeled.map { layoutOf(it, cPaint, half) }
                val rowH = ls.maxOfOrNull { it.height } ?: 0
                Block(q, ls, true, half, rowH, q.height + 2f + ((ls.size + 1) / 2) * rowH + 9f)
            } else {
                val ls = labeled.map { layoutOf(it, cPaint, colW - INDENT) }
                Block(q, ls, false, 0f, 0, q.height + 2f + ls.sumOf { it.height } + 9f)
            }
        }

        private fun header(c: Canvas?): Float {
            val title = TextUtils.ellipsize(exam.title, text(14f, bold = true), W - 2 * M - 110f, TextUtils.TruncateAt.END).toString()
            c?.drawRect(M, 36f, W - M, 78f, Paint().apply { color = INK })
            c?.drawText(title, M + 12f, 54f, text(14f, bold = true, color = Color.WHITE))
            val sub = "${yearLabel(exam.yearLevel)} · Section ${exam.section}" + if (exam.subject.isNotBlank()) " · ${exam.subject}" else ""
            c?.drawText(sub, M + 12f, 68f, text(8f, color = Color.rgb(210, 210, 210)))
            c?.drawRoundRect(RectF(W - M - 76f, 44f, W - M - 12f, 70f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            val badge = text(12f, bold = true).apply { textAlign = Paint.Align.CENTER }
            c?.drawText("Set $set", W - M - 44f, 61f, badge)

            var y = 86f
            val cells = buildList {
                if (cfg.showName) add("Name" to 2f)
                if (cfg.showSection) add("Section" to 1f)
                if (cfg.showDate) add("Date" to 1f)
                if (cfg.showScore) add("Score  / ${items.size}" to 1f)
            }
            if (cells.isNotEmpty()) {
                val tw = cells.sumOf { it.second.toDouble() }.toFloat()
                var x = M
                for ((label, w) in cells) {
                    val cw = (W - 2 * M) * w / tw
                    c?.drawRect(x, y, x + cw, y + 28f, line())
                    c?.drawText(label, x + 5f, y + 10f, text(7.5f, color = GRAY))
                    x += cw
                }
                y += 36f
            }
            val ins = layoutOf(
                "Choose the best answer for each item and shade the matching circle on your answer sheet. ${items.size} items, 1 point each.",
                text(8.5f, italic = true, color = GRAY), W - 2 * M,
            )
            if (c != null) drawLayout(c, ins, M, y)
            return y + ins.height + 12f
        }

        private fun startPage(first: Boolean): Float {
            inSet++
            val d = doc
            if (d != null) {
                counter[0]++
                val p = d.startPage(PdfDocument.PageInfo.Builder(W, H, counter[0]).create())
                page = p
                canvas = p.canvas
            }
            val c = canvas
            top = if (first) header(if (d != null) c else null) else {
                if (d != null) c?.drawText("${exam.title} · Set $set", M, 30f, text(8f, color = GRAY))
                46f
            }
            if (d != null) c?.drawLine(M + colW + GAP / 2f, top, M + colW + GAP / 2f, bottom, line(0.4f, GRAY))
            return top
        }

        private fun endPage() {
            val d = doc ?: return
            val c = canvas ?: return
            val label = "Set $set · Page $inSet of $total"
            c.drawText(label, (W - text(8f).measureText(label)) / 2f, H - 26f, text(8f, color = GRAY))
            d.finishPage(page)
        }

        fun run(): Int {
            var y = startPage(true)
            var col = 0
            items.forEachIndexed { i, item ->
                val b = block(i, item)
                if (y + b.height > bottom) {
                    if (col == 0) {
                        col = 1
                        y = top
                    } else {
                        endPage()
                        y = startPage(false)
                        col = 0
                    }
                }
                val c = canvas
                if (doc != null && c != null) {
                    val x = M + col * (colW + GAP)
                    drawLayout(c, b.q, x, y)
                    val oy = y + b.q.height + 2f
                    if (b.grid) {
                        b.opts.forEachIndexed { k, l -> drawLayout(c, l, x + INDENT + (k % 2) * b.half, oy + (k / 2) * b.rowH) }
                    } else {
                        var yy = oy
                        b.opts.forEach { l -> drawLayout(c, l, x + INDENT, yy); yy += l.height }
                    }
                }
                y += b.height
            }
            endPage()
            return inSet
        }
    }
}

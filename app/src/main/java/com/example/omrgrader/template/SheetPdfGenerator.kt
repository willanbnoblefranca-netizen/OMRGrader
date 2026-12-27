package com.example.omrgrader.template

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Renders a SheetTemplate to a print-ready A4 PDF.
 * The canvas is scaled so every coordinate below is in millimeters.
 * Print at 100% scale (no "fit to page").
 */
class SheetPdfGenerator {

    private val ptPerMm = 72f / 25.4f

    fun write(template: SheetTemplate, out: OutputStream) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        draw(page.canvas, template)
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }


    /** Draws text at a position given in mm, but at true point size so letter spacing stays correct. */
    private fun Canvas.label(s: String, xMm: Float, yMm: Float, p: Paint) {
        save()
        scale(1f / ptPerMm, 1f / ptPerMm)
        drawText(s, xMm * ptPerMm, yMm * ptPerMm, p)
        restore()
    }

    private fun text(
        pt: Float,
        bold: Boolean = false,
        color: Int = Color.BLACK,
        align: Paint.Align = Paint.Align.LEFT,
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = pt                       // real points: tiny scaled sizes made letters collide
        isLinearText = true
        isSubpixelText = true
        this.color = color
        textAlign = align
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun stroke(widthMm: Float, color: Int = Color.BLACK) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = widthMm
            this.color = color
        }

    private fun draw(c: Canvas, t: SheetTemplate) {
        val cfg = t.config
        val inset = SheetSpec.MARKER_INSET
        c.scale(ptPerMm, ptPerMm)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        val bubbleLine = stroke(0.3f)
        val hair = stroke(0.25f)
        val gray = Color.rgb(150, 150, 150)

        // --- Corner markers (pure black) ---------------------------------
        val h = SheetSpec.MARKER_SIZE / 2
        fun square(cx: Float, cy: Float) = c.drawRect(cx - h, cy - h, cx + h, cy + h, fill)
        square(inset, inset)
        square(SheetSpec.PAGE_W - inset, inset)
        square(inset, SheetSpec.PAGE_H - inset)
        c.drawCircle(SheetSpec.PAGE_W - inset, SheetSpec.PAGE_H - inset, h, fill)   // orientation

        // --- Title ---------------------------------------------------------
        c.label(cfg.title, SheetSpec.PAGE_W / 2, 26f, text(16f, bold = true, align = Paint.Align.CENTER))

        // --- Info fields (each can be switched off) -----------------------
        val fieldPaint = text(8f)
        fun field(name: String, x0: Float, x1: Float, y: Float) {
            c.label(name, x0, y - 0.8f, fieldPaint)
            c.drawLine(x0 + fieldPaint.measureText(name) / ptPerMm + 1.5f, y, x1, y, hair)
        }
        if (cfg.showName) field("Name:", 21f, 125f, 39f)
        if (cfg.showSection) field("Section:", 129f, 189f, 39f)
        if (cfg.showDate) field("Date:", 21f, 80f, 49f)
        if (cfg.showScore) field("Score:", 84f, 135f, 49f)
        if (cfg.showRemarks) field("Remarks:", 139f, 189f, 49f)

        // --- Student ID grid ----------------------------------------------
        val digitText = text(5f, color = gray, align = Paint.Align.CENTER)
        val idR = SheetSpec.ID_BUBBLE_D / 2
        t.idColumns.forEachIndexed { col, bubbles ->
            val cx = bubbles[0].x + inset
            c.drawRect(cx - 2.5f, 53f, cx + 2.5f, 59f, hair)                 // write-in box
            bubbles.forEachIndexed { digit, p ->
                val x = p.x + inset
                val y = p.y + inset
                c.drawCircle(x, y, idR, bubbleLine)
                c.label(digit.toString(), x, y + 0.9f, digitText)
            }
        }
        c.label(
            "STUDENT ID",
            SheetSpec.ID_X0 - 3f, 110.5f, text(7f, bold = true)
        )

        // --- Exam set (A/B/C/D) -------------------------------------------
        c.label("SET", SheetSpec.SET_X0 - 2f, 58f, text(7f, bold = true))
        cfg.setCodes.forEachIndexed { i, code ->
            val x = t.setBubbles[i].x + inset
            val y = t.setBubbles[i].y + inset
            c.drawCircle(x, y, SheetSpec.BUBBLE_D / 2, bubbleLine)
            c.label(code, x, y + 0.9f, text(5.5f, color = gray, align = Paint.Align.CENTER))
        }

        // --- Marking instructions -----------------------------------------
        c.drawRect(130f, 53f, 189f, 110f, hair)
        val ins = text(6.5f)
        c.label("INSTRUCTIONS", 133f, 59f, text(7f, bold = true))
        listOf(
            "Use a black pen or dark 2B pencil.",
            "Fill the circle completely.",
            "One answer per question.",
            "Erase changes cleanly.",
            "Do not fold, staple or stain.",
        ).forEachIndexed { i, line -> c.label(line, 133f, 66f + i * 5.5f, ins) }
        c.label("Correct:", 133f, 100f, ins)
        c.drawCircle(153f, 99.2f, 2.25f, fill)
        c.label("Wrong:", 160f, 100f, ins)
        c.drawCircle(176f, 99.2f, 2.25f, bubbleLine)
        c.drawLine(174.5f, 97.7f, 177.5f, 100.7f, bubbleLine)

        // --- Divider -------------------------------------------------------
        c.drawLine(21f, 115f, 189f, 115f, hair)

        // --- Answer bubbles -----------------------------------------------
        val qNum = text(7f, align = Paint.Align.RIGHT)
        val letter = text(5.5f, color = gray, align = Paint.Align.CENTER)
        t.questions.forEach { q ->
            val col = (q.number - 1) / SheetSpec.ROWS_PER_COLUMN
            val y = q.choices[0].y + inset
            c.label(q.number.toString(), SheetSpec.COLUMN_X[col] + 6f, y + 1.2f, qNum)
            q.choices.forEachIndexed { i, p ->
                val x = p.x + inset
                c.drawCircle(x, y, SheetSpec.BUBBLE_D / 2, bubbleLine)
                c.label(('A' + i).toString(), x, y + 0.9f, letter)
            }
        }

        // --- Footer --------------------------------------------------------
        c.label(
            "${cfg.title}  |  ${t.id}  |  Page 1/1",
            SheetSpec.PAGE_W / 2, 274f, text(6f, color = gray, align = Paint.Align.CENTER)
        )
    }
}

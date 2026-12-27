package com.example.omrgrader.scan

import android.graphics.Bitmap
import com.example.omrgrader.template.SheetTemplate
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max

/**
 * @param id       Student ID digits; '?' where a column was blank or double-marked
 * @param setIndex index into the template's set codes, or null if not read
 * @param answers  one char per question: 'A'.. answer, '-' blank, '*' double mark
 */
class ScanOutcome(val id: String, val setIndex: Int?, val answers: List<Char>)

object Scanner {
    private const val PX_PER_MM = 8.0
    private const val MARK_THRESHOLD = 0.45
    private const val BLANK = -1
    private const val DOUBLE = -2

    /** Returns null if the four corner markers can't be found. */
    fun scan(source: Bitmap, template: SheetTemplate): ScanOutcome? {
        val argb = if (source.config == Bitmap.Config.ARGB_8888) source else source.copy(Bitmap.Config.ARGB_8888, false)
        val rgba = Mat()
        Utils.bitmapToMat(argb, rgba)
        var gray = Mat()
        Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
        rgba.release()

        val maxDim = max(gray.cols(), gray.rows())
        if (maxDim > 3200) {
            val s = 3200.0 / maxDim
            val small = Mat()
            Imgproc.resize(gray, small, Size(), s, s, Imgproc.INTER_AREA)
            gray.release()
            gray = small
        }

        val corners = findMarkers(gray)
        if (corners == null) {
            gray.release()
            return null
        }

        val w = (template.frameWidthMm * PX_PER_MM).toInt()
        val h = (template.frameHeightMm * PX_PER_MM).toInt()
        val src = MatOfPoint2f(corners[0], corners[1], corners[2], corners[3])
        val dst = MatOfPoint2f(
            Point(0.0, 0.0), Point(w.toDouble(), 0.0),
            Point(w.toDouble(), h.toDouble()), Point(0.0, h.toDouble())
        )
        val transform = Imgproc.getPerspectiveTransform(src, dst)
        val warped = Mat()
        Imgproc.warpPerspective(gray, warped, transform, Size(w.toDouble(), h.toDouble()), Imgproc.INTER_LINEAR)
        gray.release()

        val pixels = ByteArray(w * h)
        warped.get(0, 0, pixels)
        warped.release()

        val paper = median(pixels)
        val threshold = paper * 0.58

        fun fill(p: com.example.omrgrader.template.Point, radiusMm: Double): Double {
            val cx = p.x * PX_PER_MM
            val cy = p.y * PX_PER_MM
            val r = radiusMm * PX_PER_MM
            var total = 0
            var dark = 0
            for (y in (cy - r).toInt()..(cy + r).toInt()) {
                if (y < 0 || y >= h) continue
                for (x in (cx - r).toInt()..(cx + r).toInt()) {
                    if (x < 0 || x >= w) continue
                    val dx = x - cx
                    val dy = y - cy
                    if (dx * dx + dy * dy > r * r) continue
                    total++
                    if ((pixels[y * w + x].toInt() and 0xFF) < threshold) dark++
                }
            }
            return if (total == 0) 0.0 else dark.toDouble() / total
        }

        val bubbleR = template.bubbleDiameterMm / 2.0 - 0.65
        val idR = template.idBubbleDiameterMm / 2.0 - 0.65

        val answers = template.questions.map { q ->
            val idx = choose(q.choices.map { fill(it, bubbleR) })
            when (idx) {
                BLANK -> '-'
                DOUBLE -> '*'
                else -> 'A' + idx
            }
        }

        val id = template.idColumns.joinToString("") { col ->
            val idx = choose(col.map { fill(it, idR) })
            if (idx >= 0) idx.toString() else "?"
        }

        val setIdx = choose(template.setBubbles.map { fill(it, bubbleR) }).takeIf { it >= 0 }
        return ScanOutcome(id, setIdx, answers)
    }

    private fun choose(fills: List<Double>): Int {
        val marked = fills.indices.filter { fills[it] >= MARK_THRESHOLD }
        if (marked.isEmpty()) return BLANK
        if (marked.size == 1) return marked[0]
        val sorted = marked.sortedByDescending { fills[it] }
        return if (fills[sorted[0]] - fills[sorted[1]] > 0.25) sorted[0] else DOUBLE
    }

    private fun median(pixels: ByteArray): Double {
        val counts = IntArray(256)
        for (b in pixels) counts[b.toInt() and 0xFF]++
        var acc = 0
        val half = pixels.size / 2
        for (v in 0..255) {
            acc += counts[v]
            if (acc >= half) return v.toDouble()
        }
        return 255.0
    }

    /** Corner markers (TL, TR, BR, BL) in this grayscale image, or null. Used for the live frame check. */
    fun findCorners(gray: Mat): List<Point>? = findMarkers(gray)

    private class Candidate(val center: Point, val area: Double, val circularity: Double)

    /** Returns marker centers ordered TL, TR, BR, BL (BR is the circle), or null. */
    private fun findMarkers(gray: Mat): List<Point>? {
        val blur = Mat()
        Imgproc.GaussianBlur(gray, blur, Size(5.0, 5.0), 0.0)
        val bin = Mat()
        Imgproc.adaptiveThreshold(
            blur, bin, 255.0, Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C, Imgproc.THRESH_BINARY_INV, 151, 15.0
        )
        blur.release()

        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()
        Imgproc.findContours(bin, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
        hierarchy.release()

        val imgArea = gray.cols().toDouble() * gray.rows()
        val cands = ArrayList<Candidate>()
        for (c in contours) {
            val area = Imgproc.contourArea(c)
            if (area < imgArea * 0.0002 || area > imgArea * 0.01) continue
            val r = Imgproc.boundingRect(c)
            val aspect = r.width.toDouble() / r.height
            if (aspect < 0.75 || aspect > 1.33) continue
            if (area / (r.width.toDouble() * r.height) < 0.7) continue

            val roi = Rect(r.x + r.width / 4, r.y + r.height / 4, r.width / 2, r.height / 2)
            val center = Mat(bin, roi)
            val solid = Core.mean(center).`val`[0]
            center.release()
            if (solid < 230) continue

            val perimeter = Imgproc.arcLength(MatOfPoint2f(*c.toArray()), true)
            val circularity = 4 * PI * area / (perimeter * perimeter)
            val m = Imgproc.moments(c)
            if (m.m00 == 0.0) continue
            cands.add(Candidate(Point(m.m10 / m.m00, m.m01 / m.m00), area, circularity))
        }
        bin.release()

        if (cands.size < 4) return null
        val top = cands.sortedByDescending { it.area }.take(4)
        if (top.first().area / top.last().area > 4.0) return null

        val circle = top.maxByOrNull { it.circularity }!!
        val br = circle.center
        val squares = top.filter { it !== circle }.map { it.center }
        val tl = squares.maxByOrNull { hypot(it.x - br.x, it.y - br.y) }!!
        val rest = squares.filter { it !== tl }
        fun cross(a: Point, b: Point, c: Point) = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
        val tr = if (cross(tl, rest[0], br) > 0) rest[0] else rest[1]
        val bl = if (tr === rest[0]) rest[1] else rest[0]
        return listOf(tl, tr, br, bl)
    }
}

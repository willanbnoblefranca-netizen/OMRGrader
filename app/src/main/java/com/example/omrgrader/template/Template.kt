package com.example.omrgrader.template

import kotlinx.serialization.Serializable

/**
 * Fixed A4 geometry, all values in millimeters measured from the TOP-LEFT
 * corner of the paper. This is the single source of truth: the PDF generator
 * draws from it and the scanner reads bubble positions built from it.
 */
object SheetSpec {
    const val PAGE_W = 210f
    const val PAGE_H = 297f

    // Corner markers: 3 squares (TL, TR, BL) + 1 circle (BR) for orientation.
    const val MARKER_INSET = 14f          // marker CENTER distance from each paper edge
    const val MARKER_SIZE = 8f
    const val FRAME_W = PAGE_W - 2 * MARKER_INSET   // 182 mm between marker centers
    const val FRAME_H = PAGE_H - 2 * MARKER_INSET   // 269 mm

    // Answer grid
    const val BUBBLE_D = 4.5f
    const val ROWS_PER_COLUMN = 25
    const val MAX_QUESTIONS = 100
    val COLUMN_X = floatArrayOf(21f, 63f, 105f, 147f)   // left edge of each 42 mm column
    const val CHOICE_X0 = 12f             // first bubble center, offset from column edge
    const val CHOICE_PITCH = 6.5f
    const val FIRST_ROW_Y = 121f
    const val ROW_PITCH = 6f

    // Student ID grid (digits 0-9 down, one column per digit)
    const val ID_BUBBLE_D = 4f
    const val ID_X0 = 24f
    const val ID_PITCH = 6f
    const val ID_Y0 = 62f
    const val ID_ROW_PITCH = 4.8f

    // Exam set (A/B/C/D) row
    const val SET_X0 = 96f
    const val SET_PITCH = 8f
    const val SET_Y = 62f
}

/** What the user picks in the "New answer sheet" form. */
@Serializable
data class SheetConfig(
    val title: String,
    val questionCount: Int,
    val choicesPerQuestion: Int = 5,          // 2..5 (A-E)
    val idDigits: Int = 8,
    val setCodes: List<String> = listOf("A", "B", "C", "D"),
    val showName: Boolean = true,
    val showSection: Boolean = true,
    val showDate: Boolean = true,
    val showScore: Boolean = true,
    val showRemarks: Boolean = true,
) {
    init {
        require(title.isNotBlank()) { "Title is required" }
        require(questionCount in 1..SheetSpec.MAX_QUESTIONS) { "1-${SheetSpec.MAX_QUESTIONS} questions per page" }
        require(choicesPerQuestion in 2..5) { "2-5 choices" }
        require(idDigits in 4..10) { "ID must be 4-10 digits" }
        require(setCodes.size in 1..4) { "1-4 exam sets" }
    }
}

/** A bubble center in FRAME coordinates: origin = center of the top-left marker, mm. */
@Serializable
data class Point(val x: Float, val y: Float)

@Serializable
data class QuestionBubbles(val number: Int, val choices: List<Point>)

/** Saved as JSON with each exam; the scanner uses it to sample bubbles. */
@Serializable
data class SheetTemplate(
    val id: String,
    val config: SheetConfig,
    val frameWidthMm: Float,
    val frameHeightMm: Float,
    val bubbleDiameterMm: Float,
    val idBubbleDiameterMm: Float,
    val questions: List<QuestionBubbles>,
    val idColumns: List<List<Point>>,   // idColumns[column][digit 0..9]
    val setBubbles: List<Point>,        // one per entry in config.setCodes
)

object TemplateBuilder {

    private fun frame(paperX: Float, paperY: Float) =
        Point(paperX - SheetSpec.MARKER_INSET, paperY - SheetSpec.MARKER_INSET)

    fun build(config: SheetConfig): SheetTemplate {
        val questions = (0 until config.questionCount).map { i ->
            val col = i / SheetSpec.ROWS_PER_COLUMN
            val row = i % SheetSpec.ROWS_PER_COLUMN
            val y = SheetSpec.FIRST_ROW_Y + row * SheetSpec.ROW_PITCH
            QuestionBubbles(
                number = i + 1,
                choices = (0 until config.choicesPerQuestion).map { c ->
                    frame(
                        SheetSpec.COLUMN_X[col] + SheetSpec.CHOICE_X0 + c * SheetSpec.CHOICE_PITCH,
                        y
                    )
                }
            )
        }

        val idColumns = (0 until config.idDigits).map { col ->
            (0..9).map { digit ->
                frame(
                    SheetSpec.ID_X0 + col * SheetSpec.ID_PITCH,
                    SheetSpec.ID_Y0 + digit * SheetSpec.ID_ROW_PITCH
                )
            }
        }

        val setBubbles = config.setCodes.indices.map { i ->
            frame(SheetSpec.SET_X0 + i * SheetSpec.SET_PITCH, SheetSpec.SET_Y)
        }

        return SheetTemplate(
            id = "T" + "%08x".format(config.hashCode()),
            config = config,
            frameWidthMm = SheetSpec.FRAME_W,
            frameHeightMm = SheetSpec.FRAME_H,
            bubbleDiameterMm = SheetSpec.BUBBLE_D,
            idBubbleDiameterMm = SheetSpec.ID_BUBBLE_D,
            questions = questions,
            idColumns = idColumns,
            setBubbles = setBubbles,
        )
    }
}

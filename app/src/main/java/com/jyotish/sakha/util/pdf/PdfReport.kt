package com.jyotish.sakha.util.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.jyotish.sakha.R

/**
 * The report sheet.
 *
 * The exported PDF used to be drawn the way the screens were before the
 * revamp: every page filled with cream, every group of four facts wrapped in
 * a white card with a one-point border and a four-point gold bar down its
 * left edge, every table striped, and every value tinted green, orange or
 * red. Ten pages of that is ten pages of furniture, and none of it survives
 * a black-and-white printer — which is where an exported chart usually ends
 * up.
 *
 * So the sheet is monochrome and the structure is typographic. Paper is
 * white. Ink runs down one ramp — heading, body, label, rule — and a value
 * that matters is set in a heavier weight rather than a different hue. There
 * is one line weight, [HAIRLINE], and one exception, [GRIDLINE], for the
 * interior of the ashtakavarga grid, exactly as the app allows one on screen.
 * There are no cards, no fills, no bars and no marker dots: a section is a
 * tracked caps label over a rule, and that is the whole vocabulary.
 *
 * The type is the app's own — Space Grotesk for anything structural, Poppins
 * for running prose — loaded straight out of `res/font`, so the report and
 * the screen it was exported from are set in the same voice.
 *
 * The sheet also flows. The old pages were fixed canvases with hard-coded
 * card heights, so a long prediction was cut off at a hundred characters and
 * a chart with fourteen yogas printed ten. Text wraps here, and a section
 * that runs past the last baseline continues onto a new page.
 */
internal class PdfReport(
    appContext: Context,
    private val document: PdfDocument,
    private val pageWidth: Int,
    private val pageHeight: Int,
    private val subject: String,
    private val footerNote: String,
    private val pageLabel: (Int) -> String
) {

    companion object {
        // The light ramp from ui/theme/Color.kt, with no chroma at all.
        val INK = Color.rgb(0x14, 0x14, 0x14)
        val BODY = Color.rgb(0x52, 0x52, 0x5E)
        val MUTED = Color.rgb(0x7A, 0x7A, 0x88)
        val FAINT = Color.rgb(0x9A, 0x9A, 0xA8)
        val LINE = Color.rgb(0xE5, 0xE5, 0xEB)
        val LINE_STRONG = Color.rgb(0xD4, 0xD4, 0xDE)
        val WASH = Color.rgb(0xF2, 0xF2, 0xF6)

        const val HAIRLINE = 0.6f
        const val GRIDLINE = 0.35f

        const val MARGIN = 46f
        const val MARGIN_TOP = 44f
        const val MARGIN_BOTTOM = 44f

        // Sizes in points. The ramp sits a step under the screen's, the way
        // the screen's sits a step under Material's.
        const val SIZE_NAME = 19f
        const val SIZE_FIGURE = 13f
        const val SIZE_SUBHEAD = 10f
        const val SIZE_ROW = 8.5f
        const val SIZE_BODY = 8.5f
        const val SIZE_DATA = 8f
        const val SIZE_LABEL = 6.8f

        const val LINE_HEIGHT = 12f
        const val ROW_HEIGHT = 15f
    }

    private val resources = appContext

    private fun font(id: Int): Typeface =
        runCatching { ResourcesCompat.getFont(resources, id) }.getOrNull() ?: Typeface.SANS_SERIF

    /** Headings, values, labels — anything structural. */
    private val grotesk = font(R.font.space_grotesk_regular)
    private val groteskMedium = font(R.font.space_grotesk_medium)
    private val groteskSemi = font(R.font.space_grotesk_semibold)

    /** Running prose. Nothing else. */
    private val poppins = font(R.font.poppins_regular)

    val left = MARGIN
    val right = pageWidth - MARGIN
    val contentWidth = right - left

    /** The last baseline a section may use before the footer claims the page. */
    private val floor = pageHeight - MARGIN_BOTTOM - 20f

    private var page: PdfDocument.Page? = null
    private var pageCanvas: Canvas? = null
    private var section: String = ""

    /** Redraws the open table's head after a page break. Null between tables. */
    private var repeatHead: (() -> Unit)? = null

    var pageNumber = 0
        private set

    /** The cursor. A section reads it, advances it, and never resets it. */
    var y = 0f

    // ---- paints -----------------------------------------------------------

    private val text = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
    }

    private val fill = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val stroke = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = HAIRLINE
    }

    private fun style(
        size: Float,
        color: Int = BODY,
        face: Typeface = grotesk,
        tracking: Float = 0f,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint = text.apply {
        textSize = size
        this.color = color
        typeface = face
        letterSpacing = tracking
        textAlign = align
    }

    // ---- page furniture ---------------------------------------------------

    val canvas: Canvas
        get() = pageCanvas ?: error("no page started")

    /** Opens the first page. Call once, before anything is drawn. */
    fun open() {
        newPage(head = false)
    }

    private fun newPage(head: Boolean = true) {
        closePage()
        pageNumber += 1
        val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        val started = document.startPage(info)
        page = started
        pageCanvas = started.canvas

        fill.color = Color.WHITE
        started.canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), fill)

        y = MARGIN_TOP
        if (head) drawRunningHead()
        repeatHead?.let { redraw ->
            repeatHead = null
            redraw()
            repeatHead = redraw
        }
    }

    private fun drawRunningHead() {
        val canvas = canvas
        canvas.drawText(subject.uppercase(), left, y, style(SIZE_LABEL, MUTED, groteskMedium, 0.14f))
        if (section.isNotBlank()) {
            canvas.drawText(
                section.uppercase(),
                right,
                y,
                style(SIZE_LABEL, FAINT, groteskMedium, 0.14f, Paint.Align.RIGHT)
            )
        }
        style(SIZE_LABEL, MUTED, groteskMedium, 0f, Paint.Align.LEFT)
        y += 7f
        hairline()
        y += 18f
    }

    private fun drawFooter() {
        val canvas = pageCanvas ?: return
        val baseline = pageHeight - MARGIN_BOTTOM
        stroke.color = LINE
        stroke.strokeWidth = HAIRLINE
        canvas.drawLine(left, baseline - 11f, right, baseline - 11f, stroke)
        canvas.drawText(footerNote, left, baseline, style(SIZE_LABEL, FAINT, grotesk, 0.06f))
        canvas.drawText(
            pageLabel(pageNumber),
            right,
            baseline,
            style(SIZE_LABEL, MUTED, groteskMedium, 0.06f, Paint.Align.RIGHT)
        )
        style(SIZE_LABEL, MUTED, grotesk, 0f, Paint.Align.LEFT)
    }

    private fun closePage() {
        val open = page ?: return
        drawFooter()
        document.finishPage(open)
        page = null
        pageCanvas = null
    }

    /** Finishes the document. Returns the number of pages written. */
    fun finish(): Int {
        closePage()
        return pageNumber
    }

    // ---- flow -------------------------------------------------------------

    /** Breaks the page if [needed] points will not fit under the cursor. */
    fun ensure(needed: Float) {
        if (y + needed > floor) newPage()
    }

    fun space(points: Float) {
        y += points
    }

    /** Room left on this page. */
    fun remaining(): Float = floor - y

    // ---- primitives -------------------------------------------------------

    fun hairline(color: Int = LINE, width: Float = HAIRLINE, inset: Float = 0f) {
        stroke.color = color
        stroke.strokeWidth = width
        canvas.drawLine(left + inset, y, right - inset, y, stroke)
    }

    /**
     * A section head: the name in tracked caps over a rule. This is the only
     * way a section announces itself — there is no box and no colour.
     */
    fun section(title: String, breakPage: Boolean = false) {
        repeatHead = null
        if (breakPage && pageNumber > 0) {
            section = title
            newPage()
        } else {
            if (pageNumber == 0) open()
            ensure(64f)
            y += 22f
            section = title
        }
        canvas.drawText(title.uppercase(), left, y, style(SIZE_LABEL + 1f, INK, groteskSemi, 0.14f))
        y += 6f
        hairline(LINE_STRONG)
        y += 15f
    }

    /** A heading inside a section. */
    fun subhead(title: String) {
        repeatHead = null
        ensure(30f)
        canvas.drawText(title, left, y, style(SIZE_SUBHEAD, INK, groteskMedium))
        y += 14f
    }

    /** A tracked caps label, for a figure or a column of facts. */
    fun label(text: String, x: Float = left, align: Paint.Align = Paint.Align.LEFT) {
        canvas.drawText(text.uppercase(), x, y, style(SIZE_LABEL, MUTED, groteskMedium, 0.12f, align))
        style(SIZE_LABEL, MUTED, groteskMedium, 0f, Paint.Align.LEFT)
    }

    /** Running prose, wrapped to the content width and flowed across pages. */
    fun prose(
        body: String,
        indent: Float = 0f,
        color: Int = BODY,
        size: Float = SIZE_BODY,
        width: Float = contentWidth - indent
    ) {
        if (body.isBlank()) return
        val paint = style(size, color, poppins)
        wrap(body, paint, width).forEach { line ->
            ensure(LINE_HEIGHT)
            canvas.drawText(line, left + indent, y, style(size, color, poppins))
            y += LINE_HEIGHT
        }
    }

    /** One line of prose, ellipsised rather than wrapped. For a table cell. */
    fun clip(body: String, paint: Paint, width: Float): String {
        if (paint.measureText(body) <= width) return body
        var cut = body.length
        while (cut > 1 && paint.measureText(body.substring(0, cut) + "…") > width) cut--
        return body.substring(0, cut).trimEnd() + "…"
    }

    fun wrap(body: String, paint: Paint, width: Float): List<String> {
        val lines = mutableListOf<String>()
        body.split('\n').forEach { paragraph ->
            var line = StringBuilder()
            paragraph.split(' ').filter { it.isNotEmpty() }.forEach { word ->
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= width || line.isEmpty()) {
                    line = StringBuilder(candidate)
                } else {
                    lines += line.toString()
                    line = StringBuilder(word)
                }
            }
            if (line.isNotEmpty()) lines += line.toString()
        }
        return lines
    }

    /**
     * A row of figures across the content width: a tracked caps label with
     * the value under it. Replaces the four-up summary card.
     */
    fun figures(
        items: List<Pair<String, String>>,
        meta: List<String> = emptyList(),
        valueSize: Float = SIZE_FIGURE
    ) {
        if (items.isEmpty()) return
        ensure(if (meta.isEmpty()) 36f else 48f)
        val slot = contentWidth / items.size
        val labelY = y
        items.forEachIndexed { index, (name, _) ->
            label(name, left + slot * index)
        }
        y = labelY + 14f
        items.forEachIndexed { index, (_, value) ->
            val paint = style(valueSize, INK, groteskMedium)
            canvas.drawText(clip(value, paint, slot - 6f), left + slot * index, y, paint)
        }
        if (meta.isNotEmpty()) {
            y += 11f
            meta.forEachIndexed { index, note ->
                if (note.isNotBlank()) {
                    val paint = style(SIZE_LABEL + 0.4f, MUTED, grotesk)
                    canvas.drawText(clip(note, paint, slot - 6f), left + slot * index, y, paint)
                }
            }
        }
        y += 10f
    }

    /**
     * A titled entry in a list of readings: the name, a note beside it, and
     * whatever prose follows underneath.
     */
    fun entry(title: String, note: String = "") {
        ensure(24f)
        val titlePaint = style(SIZE_ROW + 0.5f, INK, groteskMedium)
        canvas.drawText(title, left, y, titlePaint)
        if (note.isNotBlank()) {
            val x = left + titlePaint.measureText(title) + 7f
            val notePaint = style(SIZE_DATA, MUTED, grotesk)
            canvas.drawText(clip(note, notePaint, right - x), x, y, notePaint)
        }
        y += 12f
    }

    /**
     * A two-column list of facts. The label sits in the ink ramp's quiet end
     * and the value in its loud one; nothing is boxed.
     */
    fun facts(items: List<Pair<String, String>>, columns: Int = 2, labelWidth: Float = 86f) {
        if (items.isEmpty()) return
        val slot = contentWidth / columns
        val rows = (items.size + columns - 1) / columns
        for (row in 0 until rows) {
            ensure(ROW_HEIGHT)
            for (column in 0 until columns) {
                val item = items.getOrNull(row * columns + column) ?: continue
                val x = left + slot * column
                canvas.drawText(item.first, x, y, style(SIZE_DATA, MUTED, grotesk))
                val valuePaint = style(SIZE_DATA, INK, groteskMedium)
                canvas.drawText(
                    clip(item.second, valuePaint, slot - labelWidth - 8f),
                    x + labelWidth,
                    y,
                    valuePaint
                )
            }
            y += ROW_HEIGHT
        }
    }

    // ---- tables -----------------------------------------------------------

    /**
     * Column widths as fractions of the content width, so a table re-fits
     * itself when the page size or the language changes.
     */
    fun columns(vararg weights: Float): FloatArray {
        val total = weights.sum()
        return FloatArray(weights.size) { contentWidth * weights[it] / total }
    }

    /**
     * A table that runs past the foot of the page picks its own head back up
     * on the next one, so a column of nine numbers is never orphaned from
     * the words that say what they count.
     */
    fun tableHead(headers: List<String>, widths: FloatArray, alignRight: Set<Int> = emptySet()) {
        repeatHead = null
        ensure(28f)
        drawTableHead(headers, widths, alignRight)
        repeatHead = { drawTableHead(headers, widths, alignRight) }
    }

    private fun drawTableHead(headers: List<String>, widths: FloatArray, alignRight: Set<Int>) {
        var x = left
        headers.forEachIndexed { index, header ->
            val toRight = index in alignRight
            canvas.drawText(
                header.uppercase(),
                if (toRight) x + widths[index] - 2f else x,
                y,
                style(SIZE_LABEL, MUTED, groteskMedium, 0.1f, if (toRight) Paint.Align.RIGHT else Paint.Align.LEFT)
            )
            x += widths[index]
        }
        style(SIZE_LABEL, MUTED, groteskMedium, 0f, Paint.Align.LEFT)
        y += 6f
        hairline(LINE_STRONG)
        y += 12f
    }

    /**
     * One table row. The first cell carries the subject and is set a weight
     * heavier; a row that needs to stand out takes a wash behind it rather
     * than a colour on its text.
     */
    fun tableRow(
        cells: List<String>,
        widths: FloatArray,
        alignRight: Set<Int> = emptySet(),
        emphasise: Boolean = false,
        wash: Boolean = false
    ) {
        ensure(ROW_HEIGHT + 2f)
        if (wash) {
            fill.color = WASH
            canvas.drawRect(left - 4f, y - 9f, right + 4f, y + 5f, fill)
        }
        var x = left
        cells.forEachIndexed { index, value ->
            val toRight = index in alignRight
            val face = if (index == 0 || emphasise) groteskMedium else grotesk
            val colour = if (index == 0) INK else BODY
            val paint = style(SIZE_ROW, colour, face, 0f, if (toRight) Paint.Align.RIGHT else Paint.Align.LEFT)
            val room = widths[index] - 6f
            canvas.drawText(
                clip(value, paint, room),
                if (toRight) x + widths[index] - 2f else x,
                y,
                paint
            )
            x += widths[index]
        }
        style(SIZE_ROW, BODY, grotesk, 0f, Paint.Align.LEFT)
        y += 5f
        hairline()
        y += ROW_HEIGHT - 5f
    }

    /**
     * A strength meter. A proportion still needs a shape to be read at a
     * glance, so this is the one graphic on the sheet: a hairline-thin
     * capsule, ink on wash, with no scale printed under it.
     */
    fun meter(fraction: Float, x: Float, width: Float, baseline: Float = y) {
        val clamped = fraction.coerceIn(0f, 1f)
        val top = baseline - 5f
        val height = 3f
        fill.color = WASH
        canvas.drawRoundRect(RectF(x, top, x + width, top + height), height / 2f, height / 2f, fill)
        if (clamped <= 0f) return
        fill.color = INK
        canvas.drawRoundRect(
            RectF(x, top, x + width * clamped, top + height),
            height / 2f,
            height / 2f,
            fill
        )
    }

    /** A twelve-across grid of counts — the ashtakavarga sheet. */
    fun grid(
        headers: List<String>,
        rows: List<Pair<String, List<String>>>,
        rowLabelWidth: Float = 34f,
        totals: List<String>? = null,
        totalHeader: String? = null
    ) {
        repeatHead = null
        val trailing = if (totals != null || totalHeader != null) 32f else 0f
        val cell = (contentWidth - rowLabelWidth - trailing) / headers.size
        ensure(26f + rows.size * 14f)

        var x = left + rowLabelWidth
        headers.forEach { header ->
            canvas.drawText(header, x + cell / 2f, y, style(SIZE_LABEL, MUTED, groteskMedium, 0f, Paint.Align.CENTER))
            x += cell
        }
        if (totalHeader != null) {
            canvas.drawText(
                totalHeader.uppercase(),
                right,
                y,
                style(SIZE_LABEL, MUTED, groteskMedium, 0.08f, Paint.Align.RIGHT)
            )
        }
        style(SIZE_LABEL, MUTED, groteskMedium, 0f, Paint.Align.LEFT)
        y += 6f
        hairline(LINE_STRONG)
        y += 11f

        rows.forEachIndexed { index, (name, values) ->
            canvas.drawText(name, left, y, style(SIZE_DATA, INK, groteskMedium))
            var cx = left + rowLabelWidth
            values.forEach { value ->
                canvas.drawText(value, cx + cell / 2f, y, style(SIZE_DATA, BODY, grotesk, 0f, Paint.Align.CENTER))
                cx += cell
            }
            totals?.getOrNull(index)?.let { total ->
                canvas.drawText(total, right, y, style(SIZE_DATA, INK, groteskMedium, 0f, Paint.Align.RIGHT))
            }
            style(SIZE_DATA, BODY, grotesk, 0f, Paint.Align.LEFT)
            y += 4f
            hairline(LINE, GRIDLINE)
            y += 10f
        }
    }

    /**
     * A verdict line: the question on the left, the answer on the right in
     * ink. Present or absent, active or not — the sort of fact the old sheet
     * spent a hundred-point card and a coloured bar on.
     */
    fun verdict(question: String, answer: String) {
        ensure(22f)
        canvas.drawText(question, left, y, style(SIZE_ROW, BODY, grotesk))
        canvas.drawText(answer, right, y, style(SIZE_ROW, INK, groteskSemi, 0f, Paint.Align.RIGHT))
        style(SIZE_ROW, BODY, grotesk, 0f, Paint.Align.LEFT)
        y += 6f
        hairline()
        y += 10f
    }

    // ---- the masthead -----------------------------------------------------

    /**
     * Page one. A name, what was cast, and where — set as a title page is
     * set, not as a card with a gold bar down its edge.
     */
    fun masthead(eyebrow: String, name: String, lines: List<String>) {
        if (pageNumber == 0) open()
        canvas.drawText(eyebrow.uppercase(), left, y, style(SIZE_LABEL, MUTED, groteskMedium, 0.16f))
        y += 26f
        canvas.drawText(name, left, y, style(SIZE_NAME, INK, groteskSemi, (-0.2f) / SIZE_NAME))
        y += 16f
        lines.filter { it.isNotBlank() }.forEach { line ->
            canvas.drawText(line, left, y, style(SIZE_BODY, BODY, poppins))
            y += 12f
        }
        y += 6f
        hairline(LINE_STRONG)
        y += 20f
    }
}

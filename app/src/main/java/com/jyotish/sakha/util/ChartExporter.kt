package com.jyotish.sakha.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyExport
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.AspectCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.HoroscopeCalculator
import com.jyotish.sakha.ephemeris.ManglikDoshaCalculator
import com.jyotish.sakha.ephemeris.PitraDoshaCalculator
import com.jyotish.sakha.ephemeris.remedy.*
import com.jyotish.sakha.ephemeris.remedy.RemediesCalculator
import com.jyotish.sakha.ephemeris.SadeSatiCalculator
import com.jyotish.sakha.ephemeris.ShadbalaCalculator
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.YogaCalculator
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ephemeris.yoga.YogaAnalysis
import com.jyotish.sakha.ephemeris.yoga.YogaCategory
import com.jyotish.sakha.ephemeris.yoga.YogaStrength
import com.jyotish.sakha.ui.chart.ChartColorConfig
import com.jyotish.sakha.ui.chart.ChartRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.io.FileOutputStream
import java.io.FileWriter
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Comprehensive Chart Export System
 *
 * Provides multiple export formats:
 * 1. PDF Report - Complete professional report with charts and analysis
 * 2. JSON Export - Full data in structured JSON format
 * 3. CSV Export - Tabular data for research purposes
 * 4. Printable Chart Sheets - A4/Letter format ready to print
 * 5. Plain Text Report - Interpretive reports
 * 6. Share-ready Images - With optional watermark
 *
 * @author JyotishSakha - Ultra-Precision Vedic Astrology
 */
@Singleton
class ChartExporter @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val locManager: LocalizationManager,
    private val ephemerisEngine: com.jyotish.sakha.ephemeris.SwissEphemerisEngine
) {

    // Use Print-optimized color configuration for high-quality PDF output
    private val chartRenderer = ChartRenderer(context, ChartColorConfig.Print)

    companion object {
        private const val PDF_PAGE_WIDTH = 595 // A4 width in points (72 dpi)
        private const val PDF_PAGE_HEIGHT = 842 // A4 height in points
        private const val PDF_MARGIN = 36
        private const val PDF_MARGIN_TOP = 48
        private const val PDF_MARGIN_BOTTOM = 36
        // Chart display sizes in PDF (in points)
        private const val CHART_DISPLAY_SIZE = 260 // Display size for main chart
        private const val NAVAMSA_DISPLAY_SIZE = 200 // Display size for Navamsa
        // Render at higher resolution for crisp quality, then scale down
        private const val CHART_RENDER_SCALE = 3 // 3x resolution for crisp rendering
        // Actual render sizes (for high quality)
        private const val CHART_RENDER_SIZE = CHART_DISPLAY_SIZE * CHART_RENDER_SCALE
        private const val NAVAMSA_RENDER_SIZE = NAVAMSA_DISPLAY_SIZE * CHART_RENDER_SCALE

        private const val WATERMARK_TEXT = "JyotishSakha"
        private const val WATERMARK_ALPHA = 80

        private val dateFormatter = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
        private val displayDateFormatter = SimpleDateFormat("MMMM dd, yyyy 'at' hh:mm a", Locale.US)

        // Professional color palette (warm brown theme)
        private val COLOR_PRIMARY = Color.rgb(107, 93, 77)       // #6B5D4D - Dark brown
        private val COLOR_SECONDARY = Color.rgb(139, 115, 85)    // #8B7355 - Medium brown
        private val COLOR_ACCENT = Color.rgb(212, 175, 55)       // #D4AF37 - Gold
        private val COLOR_BACKGROUND = Color.rgb(250, 248, 245)  // #FAF8F5 - Cream
        private val COLOR_CARD_BG = Color.rgb(255, 255, 255)     // White
        private val COLOR_BORDER = Color.rgb(212, 200, 184)      // #D4C8B8 - Light brown
        private val COLOR_TEXT = Color.rgb(44, 36, 24)           // #2C2418 - Dark text
        private val COLOR_TEXT_MUTED = Color.rgb(122, 109, 93)   // #7A6D5D - Muted text
        private val COLOR_SUCCESS = Color.rgb(46, 125, 50)       // Green
        private val COLOR_WARNING = Color.rgb(237, 108, 2)       // Orange
        private val COLOR_ERROR = Color.rgb(211, 47, 47)         // Red
    }

    /**
     * Export format options
     */
    enum class ExportFormat {
        PDF,
        JSON,
        CSV,
        PNG,
        TEXT
    }

    /**
     * Export result
     */
    sealed class ExportResult {
        data class Success(val path: String, val format: ExportFormat) : ExportResult()
        data class Error(val message: String) : ExportResult()
    }

    /**
     * PDF export options - comprehensive by default for full Vedic astrology reports
     */
    data class PdfExportOptions(
        val includeChart: Boolean = true,
        val includeNavamsa: Boolean = true,
        val includePlanetaryPositions: Boolean = true,
        val includeAspects: Boolean = true,
        val includeShadbala: Boolean = true,
        val includeYogas: Boolean = true,
        val includeAshtakavarga: Boolean = true,
        val includeDashas: Boolean = true, // Now enabled by default
        val includeNakshatraAnalysis: Boolean = true, // Nakshatra details
        val includeDoshaAnalysis: Boolean = true, // Manglik, Pitra, Sade Sati
        val includePredictions: Boolean = true, // Life area predictions
        val includeDivisionalCharts: Boolean = true, // Key divisional charts
        val includeRemedies: Boolean = true, // Gemstones, mantras
        val pageSize: PageSize = PageSize.A4
    )

    enum class PageSize(val width: Int, val height: Int) {
        A4(595, 842),
        LETTER(612, 792)
    }

    /**
     * Image export options
     */
    data class ImageExportOptions(
        val width: Int = 2048,
        val height: Int = 2048,
        val addWatermark: Boolean = false,
        val watermarkText: String = WATERMARK_TEXT,
        val includeTitle: Boolean = true,
        val includeLegend: Boolean = true
    )

    // ==================== PDF EXPORT ====================

    /**
     * Generate comprehensive PDF report
     */
    suspend fun exportToPdf(
        chart: VedicChart,
        options: PdfExportOptions = PdfExportOptions(),
        density: Density
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val document = PdfDocument()
            var pageNumber = 1

            // Page 1: Chart and Basic Info
            pageNumber = addChartPage(document, chart, options, density, pageNumber)

            // Page 2: Planetary Positions
            if (options.includePlanetaryPositions) {
                pageNumber = addPlanetaryPositionsPage(document, chart, options, pageNumber)
            }

            // Page 3: Aspects and Yogas
            if (options.includeAspects || options.includeYogas) {
                pageNumber = addAspectsYogasPage(document, chart, options, pageNumber)
            }

            // Page 4: Shadbala
            if (options.includeShadbala) {
                pageNumber = addShadbalaPage(document, chart, options, pageNumber)
            }

            // Page 5: Ashtakavarga
            if (options.includeAshtakavarga) {
                pageNumber = addAshtakavargaPage(document, chart, options, pageNumber)
            }

            // Page 6: Vimshottari Dasha Timeline
            if (options.includeDashas) {
                pageNumber = addDashaPage(document, chart, options, pageNumber)
            }

            // Page 7: Nakshatra Analysis
            if (options.includeNakshatraAnalysis) {
                pageNumber = addNakshatraPage(document, chart, options, pageNumber)
            }

            // Page 8: Dosha Analysis (Manglik, Pitra, Sade Sati)
            if (options.includeDoshaAnalysis) {
                pageNumber = addDoshaAnalysisPage(document, chart, options, pageNumber)
            }

            // Page 9: Life Predictions
            if (options.includePredictions) {
                pageNumber = addPredictionsPage(document, chart, options, pageNumber)
            }

            // Page 10: Remedies
            if (options.includeRemedies) {
                pageNumber = addRemediesPage(document, chart, options, pageNumber)
            }

            // Save the document
            val fileName = "JyotishSakha_${chart.birthData.name.replace(" ", "_")}_${dateFormatter.format(Date())}.pdf"
            val path = saveDocument(document, fileName)

            document.close()

            ExportResult.Success(path, ExportFormat.PDF)
        } catch (e: Exception) {
            ExportResult.Error("Failed to export PDF: ${e.message}")
        }
    }

    private fun addChartPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        density: Density,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()
        val contentWidth = pageWidth - (PDF_MARGIN * 2)

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Header with decorative line
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyAnalysis.EXPORT_VEDIC_REPORT))
        yPos += 40f

        // Birth Information Card
        yPos = drawBirthInfoCard(canvas, paint, chart, yPos, contentWidth)
        yPos += 24f

        // Charts side by side if both are included
        if (options.includeChart && options.includeNavamsa) {
            val navamsaData = DivisionalChartCalculator.calculateNavamsa(chart)
            
            // Position charts side by side
            val totalChartsWidth = CHART_DISPLAY_SIZE + NAVAMSA_DISPLAY_SIZE + 24
            val startX = (pageWidth - totalChartsWidth) / 2f

            // Draw chart labels
            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.color = COLOR_PRIMARY
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(locManager.getString(StringKeyAnalysis.CHART_RASHI), startX + CHART_DISPLAY_SIZE / 2f, yPos, paint)
            canvas.drawText(locManager.getString(StringKeyAnalysis.CHART_NAVAMSA), startX + CHART_DISPLAY_SIZE + 24 + NAVAMSA_DISPLAY_SIZE / 2f, yPos, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 12f

            // Direct vector-based rendering to PDF canvas
            val drawScope = CanvasDrawScope()
            val canvasWrapper = androidx.compose.ui.graphics.Canvas(canvas)
            
            drawScope.draw(density, LayoutDirection.Ltr, canvasWrapper, Size(pageWidth, options.pageSize.height.toFloat())) {
                translate(left = startX, top = yPos) {
                    chartRenderer.drawNorthIndianChart(this, chart, CHART_DISPLAY_SIZE.toFloat(), language = locManager.currentLanguage)
                }
                
                val navamsaY = yPos + (CHART_DISPLAY_SIZE - NAVAMSA_DISPLAY_SIZE) / 2f
                translate(left = startX + CHART_DISPLAY_SIZE + 24, top = navamsaY) {
                    chartRenderer.drawDivisionalChart(
                        this,
                        navamsaData.planetPositions,
                        navamsaData.ascendantLongitude,
                        NAVAMSA_DISPLAY_SIZE.toFloat(),
                        locManager.getString(StringKeyAnalysis.CHART_NAVAMSA),
                        chart,
                        language = locManager.currentLanguage
                    )
                }
            }

            yPos += CHART_DISPLAY_SIZE + 20f
        } else if (options.includeChart) {
            val chartX = (pageWidth - CHART_DISPLAY_SIZE) / 2f

            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.color = COLOR_PRIMARY
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(locManager.getString(StringKeyAnalysis.CHART_RASHI), pageWidth / 2f, yPos, paint)
            paint.textAlign = Paint.Align.LEFT
            yPos += 12f

            // Direct vector-based rendering to PDF canvas
            val drawScope = CanvasDrawScope()
            val canvasWrapper = androidx.compose.ui.graphics.Canvas(canvas)
            
            drawScope.draw(density, LayoutDirection.Ltr, canvasWrapper, Size(pageWidth, options.pageSize.height.toFloat())) {
                translate(left = chartX, top = yPos) {
                    chartRenderer.drawNorthIndianChart(this, chart, CHART_DISPLAY_SIZE.toFloat(), language = locManager.currentLanguage)
                }
            }
            
            yPos += CHART_DISPLAY_SIZE + 20f
        }

        // Quick Summary Card
        yPos = drawQuickSummaryCard(canvas, paint, chart, yPos, contentWidth)

        // Footer
        addPageFooter(canvas, options.pageSize, pageNumber, paint)

        document.finishPage(page)
        return pageNumber + 1
    }

    private fun drawPageHeader(canvas: Canvas, paint: Paint, pageWidth: Float, yPos: Float, title: String) {
        // Title
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(title, pageWidth / 2f, yPos + 18f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Decorative line under title
        val linePaint = Paint().apply {
            color = COLOR_ACCENT
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        val lineWidth = 120f
        val lineX = (pageWidth - lineWidth) / 2f
        canvas.drawLine(lineX, yPos + 28f, lineX + lineWidth, yPos + 28f, linePaint)
    }

    private fun drawBirthInfoCard(canvas: Canvas, paint: Paint, chart: VedicChart, startY: Float, contentWidth: Float): Float {
        var yPos = startY
        val cardLeft = PDF_MARGIN.toFloat()
        val cardRight = cardLeft + contentWidth
        val cardPadding = 12f

        // Card background
        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val cardHeight = 76f
        canvas.drawRect(cardLeft, yPos, cardRight, yPos + cardHeight, cardPaint)
        canvas.drawRect(cardLeft, yPos, cardRight, yPos + cardHeight, borderPaint)

        // Accent bar on left
        val accentPaint = Paint().apply {
            color = COLOR_ACCENT
            style = Paint.Style.FILL
        }
        canvas.drawRect(cardLeft, yPos, cardLeft + 4f, yPos + cardHeight, accentPaint)

        yPos += cardPadding

        // Name (larger, bold)
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_TEXT
        canvas.drawText(chart.birthData.name, cardLeft + cardPadding + 8f, yPos + 12f, paint)
        yPos += 20f

        // Birth details in two columns
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT_MUTED

        val col1X = cardLeft + cardPadding + 8f
        val col2X = cardLeft + contentWidth / 2f

        // Column 1
        canvas.drawText("${chart.birthData.dateTime.toLocalDate()} | ${chart.birthData.dateTime.toLocalTime()}", col1X, yPos + 10f, paint)
        yPos += 14f
        canvas.drawText(chart.birthData.location, col1X, yPos + 10f, paint)

        // Column 2 (same row as column 1 items)
        val col2Y = startY + cardPadding + 20f
        canvas.drawText("${formatCoordinate(chart.birthData.latitude.toDouble(), true)}, ${formatCoordinate(chart.birthData.longitude.toDouble(), false)}", col2X, col2Y + 10f, paint)
        canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_TIMEZONE)}: ${chart.birthData.timezone}", col2X, col2Y + 24f, paint)

        return startY + cardHeight
    }

    private fun drawQuickSummaryCard(canvas: Canvas, paint: Paint, chart: VedicChart, startY: Float, contentWidth: Float): Float {
        var yPos = startY
        val cardLeft = PDF_MARGIN.toFloat()
        val cardRight = cardLeft + contentWidth

        // Section title
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_CHART_SUMMARY), cardLeft, yPos + 12f, paint)
        yPos += 24f

        // Card background
        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val cardHeight = 70f
        canvas.drawRect(cardLeft, yPos, cardRight, yPos + cardHeight, cardPaint)
        canvas.drawRect(cardLeft, yPos, cardRight, yPos + cardHeight, borderPaint)

        // Summary items in row
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT_MUTED

        val itemWidth = contentWidth / 4f
        val itemY = yPos + 12f
        val valueY = itemY + 20f

        val ascSign = ZodiacSign.fromLongitude(chart.ascendant)
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }

        // Item 1: Ascendant
        val item1X = cardLeft + itemWidth * 0.5f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(locManager.getString(StringKeyAnalysis.CHART_ASCENDANT_LAGNA), item1X, itemY, paint)
        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(ascSign.getLocalizedName(locManager.currentLanguage), item1X, valueY, paint)

        // Item 2: Moon Sign
        val item2X = cardLeft + itemWidth * 1.5f
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_MOON_SIGN), item2X, itemY, paint)
        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(moonPos?.sign?.getLocalizedName(locManager.currentLanguage) ?: "-", item2X, valueY, paint)

        // Item 3: Sun Sign
        val item3X = cardLeft + itemWidth * 2.5f
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_SUN_SIGN), item3X, itemY, paint)
        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(sunPos?.sign?.getLocalizedName(locManager.currentLanguage) ?: "-", item3X, valueY, paint)

        // Item 4: Nakshatra
        val item4X = cardLeft + itemWidth * 3.5f
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_BIRTH_NAKSHATRA).take(10), item4X, itemY, paint)
        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val nakshatra = moonPos?.nakshatra?.getLocalizedName(locManager.currentLanguage)?.take(8) ?: "-"
        canvas.drawText(nakshatra, item4X, valueY, paint)

        paint.textAlign = Paint.Align.LEFT

        // Second row with more details
        val row2Y = valueY + 22f
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText("${formatDegree(chart.ascendant)}", item1X, row2Y, paint)
        canvas.drawText(moonPos?.let { "Pada ${it.nakshatraPada}" } ?: "", item2X, row2Y, paint)
        canvas.drawText(sunPos?.let { formatDegree(it.longitude) } ?: "", item3X, row2Y, paint)
        canvas.drawText(moonPos?.let { "H${it.house}" } ?: "", item4X, row2Y, paint)

        paint.textAlign = Paint.Align.LEFT

        return yPos + cardHeight
    }

    private fun addPlanetaryPositionsPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()
        val contentWidth = pageWidth - (PDF_MARGIN * 2)

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title with decorative line
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyAnalysis.EXPORT_PLANETARY_POSITIONS))
        yPos += 48f

        // Table Header
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_CARD_BG

        val columns = listOf(
            locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
            locManager.getString(StringKeyAnalysis.EXPORT_SIGN),
            locManager.getString(StringKeyAnalysis.EXPORT_DEGREE),
            locManager.getString(StringKeyAnalysis.EXPORT_NAKSHATRA),
            locManager.getString(StringKeyAnalysis.EXPORT_PADA),
            locManager.getString(StringKeyAnalysis.EXPORT_HOUSE),
            locManager.getString(StringKeyAnalysis.EXPORT_STATUS)
        )
        val columnWidths = listOf(55f, 75f, 65f, 95f, 35f, 45f, 85f)
        var xPos = PDF_MARGIN.toFloat()

        // Draw header background with rounded appearance
        val headerPaint = Paint().apply {
            color = COLOR_PRIMARY
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + 22f, headerPaint)

        columns.forEachIndexed { index, column ->
            canvas.drawText(column, xPos + 4f, yPos + 15f, paint)
            xPos += columnWidths[index]
        }
        yPos += 26f

        // Table Data
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 9f

        chart.planetPositions.forEachIndexed { rowIndex, position ->
            xPos = PDF_MARGIN.toFloat()

            // Alternating row background
            if (rowIndex % 2 == 0) {
                val rowBgPaint = Paint().apply {
                    color = COLOR_CARD_BG
                    style = Paint.Style.FILL
                }
                canvas.drawRect(PDF_MARGIN.toFloat(), yPos - 2f, (pageWidth - PDF_MARGIN), yPos + 18f, rowBgPaint)
            }

            val degreeInSign = position.longitude % 30.0
            val deg = degreeInSign.toInt()
            val min = ((degreeInSign - deg) * 60).toInt()
            val sec = ((((degreeInSign - deg) * 60) - min) * 60).toInt()

            val isExaltedPlanet = isExalted(position.planet, position.sign)
            val isDebilitatedPlanet = isDebilitated(position.planet, position.sign)

            val status = buildString {
                if (position.isRetrograde) append("R ")
                if (isExaltedPlanet) append("${locManager.getString(StringKeyMatch.PLANETARY_STATUS_EXALTED)} ")
                if (isDebilitatedPlanet) append("${locManager.getString(StringKeyMatch.PLANETARY_STATUS_DEBILITATED)} ")
            }.trim().ifEmpty { "-" }

            val data = listOf(
                position.planet.getLocalizedName(locManager.currentLanguage),
                position.sign.getLocalizedName(locManager.currentLanguage),
                "$deg° $min' $sec\"",
                position.nakshatra.getLocalizedName(locManager.currentLanguage),
                position.nakshatraPada.toString(),
                position.house.toString(),
                status
            )

            data.forEachIndexed { index, value ->
                // Special colors for planet name and status
                paint.color = when {
                    index == 0 -> COLOR_PRIMARY // Planet name
                    index == 6 && isExaltedPlanet -> COLOR_SUCCESS
                    index == 6 && isDebilitatedPlanet -> COLOR_ERROR
                    index == 6 && position.isRetrograde -> COLOR_WARNING
                    else -> COLOR_TEXT
                }
                paint.typeface = if (index == 0) {
                    Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                } else {
                    Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }

                val displayValue = if (locManager.currentLanguage == Language.NEPALI && index in listOf(2, 4, 5)) {
                    BikramSambatConverter.toNepaliNumerals(value)
                } else value

                canvas.drawText(displayValue, xPos + 4f, yPos + 12f, paint)
                xPos += columnWidths[index]
            }

            // Draw row separator
            val linePaint = Paint().apply {
                color = COLOR_BORDER
                strokeWidth = 0.5f
            }
            canvas.drawLine(PDF_MARGIN.toFloat(), yPos + 18f, (pageWidth - PDF_MARGIN), yPos + 18f, linePaint)

            yPos += 20f
        }

        // Astronomical Data Section
        yPos += 24f
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_ASTRONOMICAL_DATA), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // Card background for astro data
        val astroCardHeight = 100f
        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + astroCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + astroCardHeight, borderPaint)

        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT

        val astroDataY = yPos + 14f
        val col1 = PDF_MARGIN.toFloat() + 8f
        val col2 = pageWidth / 2f + 8f

        // Column 1
        canvas.drawText("${locManager.getString(StringKeyAnalysis.CHART_JULIAN_DAY)}: ${String.format("%.6f", chart.julianDay)}", col1, astroDataY, paint)
        canvas.drawText("${locManager.getString(StringKeyAnalysis.CHART_AYANAMSA)}: ${chart.ayanamsaName} (${formatDegree(chart.ayanamsa)})", col1, astroDataY + 16f, paint)
        canvas.drawText("${locManager.getString(StringKeyAnalysis.CHART_ASCENDANT_LAGNA)}: ${formatDegree(chart.ascendant)} (${ZodiacSign.fromLongitude(chart.ascendant).getLocalizedName(locManager.currentLanguage)})", col1, astroDataY + 32f, paint)

        // Column 2
        canvas.drawText("${locManager.getString(StringKeyAnalysis.CHART_MIDHEAVEN)}: ${formatDegree(chart.midheaven)} (${ZodiacSign.fromLongitude(chart.midheaven).getLocalizedName(locManager.currentLanguage)})", col2, astroDataY, paint)
        canvas.drawText("${locManager.getString(StringKeyAnalysis.CHART_HOUSE_SYSTEM)}: ${chart.houseSystem.displayName}", col2, astroDataY + 16f, paint)

        yPos += astroCardHeight + 24f

        // House Cusps Table
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_HOUSE_CUSPS), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // House cusps in a 4-column grid
        val houseCellWidth = contentWidth / 4f
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT

        chart.houseCusps.forEachIndexed { index, cusp ->
            val houseNum = index + 1
            val sign = ZodiacSign.fromLongitude(cusp)
            val row = index / 4
            val col = index % 4
            val cellX = PDF_MARGIN.toFloat() + (col * houseCellWidth) + 8f
            val cellY = yPos + (row * 18f) + 10f

            paint.color = COLOR_ACCENT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val houseAbbr = locManager.getString(StringKeyUIExtra.HOUSE_PREFIX_SHORT)
            canvas.drawText("$houseAbbr$houseNum", cellX, cellY, paint)

            paint.color = COLOR_TEXT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            canvas.drawText("${sign.abbreviation} ${formatDegree(cusp % 30.0)}", cellX + 28f, cellY, paint)
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    private fun addAspectsYogasPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()
        val contentWidth = pageWidth - (PDF_MARGIN * 2)

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        if (options.includeYogas) {
            // Title with decorative line
            drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyAnalysis.EXPORT_YOGA_ANALYSIS))
            yPos += 48f

            val yogaAnalysis = YogaCalculator.calculateYogas(chart)

            // Summary card
            val summaryCardHeight = 50f
            val cardPaint = Paint().apply {
                color = COLOR_CARD_BG
                style = Paint.Style.FILL
            }
            val borderPaint = Paint().apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + summaryCardHeight, cardPaint)
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + summaryCardHeight, borderPaint)

            // Accent bar
            val accentPaint = Paint().apply {
                color = COLOR_ACCENT
                style = Paint.Style.FILL
            }
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + summaryCardHeight, accentPaint)

            paint.textSize = 10f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            paint.color = COLOR_TEXT

            // Summary items
            val summaryY = yPos + 20f
            canvas.drawText("${locManager.getString(StringKeyAnalysis.EXPORT_TOTAL_YOGAS)} ${yogaAnalysis.allYogas.size}", PDF_MARGIN.toFloat() + 16f, summaryY, paint)
            canvas.drawText("${locManager.getString(StringKeyAnalysis.EXPORT_OVERALL_YOGA_STRENGTH)} ${String.format("%.1f", yogaAnalysis.overallYogaStrength)}%", pageWidth / 2f, summaryY, paint)

            paint.color = COLOR_SUCCESS
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_YOGA_AUSPICIOUS)}: ${yogaAnalysis.allYogas.count { it.isAuspicious }}", PDF_MARGIN.toFloat() + 16f, summaryY + 16f, paint)
            paint.color = COLOR_WARNING
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_YOGA_CHALLENGING)}: ${yogaAnalysis.negativeYogas.size}", pageWidth / 2f, summaryY + 16f, paint)

            yPos += summaryCardHeight + 20f

            // List top yogas
            val topYogas = yogaAnalysis.allYogas
                .filter { it.isAuspicious }
                .sortedByDescending { it.strengthPercentage }
                .take(10)

            if (topYogas.isNotEmpty()) {
                paint.textSize = 11f
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                paint.color = COLOR_PRIMARY
                canvas.drawText("${locManager.getString(StringKeyAnalysis.EXPORT_KEY_YOGAS)}", PDF_MARGIN.toFloat(), yPos + 12f, paint)
                yPos += 20f

                paint.textSize = 9f

                topYogas.forEach { yoga ->
                    val planets = yoga.planets.joinToString(", ") { it.getLocalizedName(locManager.currentLanguage) }

                    // Yoga name with dot indicator
                    paint.color = COLOR_SUCCESS
                    canvas.drawCircle(PDF_MARGIN.toFloat() + 6f, yPos + 6f, 3f, paint)

                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    paint.color = COLOR_TEXT
                    canvas.drawText("${yoga.name}", PDF_MARGIN.toFloat() + 16f, yPos + 10f, paint)

                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    paint.color = COLOR_TEXT_MUTED
                    canvas.drawText("${locManager.getString(StringKeyUIExtra.PAREN_START)}$planets${locManager.getString(StringKeyUIExtra.PAREN_END)}", PDF_MARGIN.toFloat() + 16f + paint.measureText("${yoga.name} "), yPos + 10f, paint)
                    yPos += 14f

                    val effectText = if (yoga.effects.length > 90) yoga.effects.substring(0, 87) + "..." else yoga.effects
                    canvas.drawText("${yoga.strength.displayName}${locManager.getString(StringKeyUIExtra.COLON_SPACE)}$effectText", PDF_MARGIN.toFloat() + 16f, yPos + 10f, paint)
                    yPos += 18f

                    if (yPos > options.pageSize.height - 100) return@forEach
                }
            }

            // Negative Yogas if any
            if (yogaAnalysis.negativeYogas.isNotEmpty() && yPos < options.pageSize.height - 150) {
                yPos += 16f
                paint.textSize = 11f
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                paint.color = COLOR_ERROR
                canvas.drawText("${locManager.getString(StringKeyAnalysis.EXPORT_CHALLENGING_YOGAS)}", PDF_MARGIN.toFloat(), yPos + 12f, paint)
                yPos += 20f

                paint.textSize = 9f
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

                yogaAnalysis.negativeYogas.take(3).forEach { yoga ->
                    // Warning dot indicator
                    paint.color = COLOR_WARNING
                    canvas.drawCircle(PDF_MARGIN.toFloat() + 6f, yPos + 6f, 3f, paint)

                    paint.color = COLOR_TEXT
                    canvas.drawText("${yoga.name}", PDF_MARGIN.toFloat() + 16f, yPos + 10f, paint)
                    yPos += 14f

                    if (yoga.cancellationFactors.isNotEmpty()) {
                        paint.color = COLOR_SUCCESS
                        canvas.drawText("${locManager.getString(StringKeyAnalysis.EXPORT_MITIGATED_BY)} ${yoga.cancellationFactors.first()}", PDF_MARGIN.toFloat() + 16f, yPos + 10f, paint)
                        yPos += 14f
                    }
                }
            }
        }

        if (options.includeAspects && yPos < options.pageSize.height - 200) {
            yPos += 24f

            // Aspects Section
            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.color = COLOR_PRIMARY
            canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_PLANETARY_ASPECTS), PDF_MARGIN.toFloat(), yPos + 12f, paint)
            yPos += 24f

            val aspectMatrix = AspectCalculator.calculateAspectMatrix(chart)

            paint.textSize = 9f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

            // Show significant aspects
            val significantAspects = aspectMatrix.aspects
                .filter { it.drishtiBala > 0.5 }
                .sortedByDescending { it.drishtiBala }
                .take(12)

            significantAspects.forEachIndexed { index, aspect ->
                // Alternating background for readability
                if (index % 2 == 0) {
                    val rowBgPaint = Paint().apply {
                        color = COLOR_CARD_BG
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(PDF_MARGIN.toFloat(), yPos - 2f, (pageWidth - PDF_MARGIN), yPos + 12f, rowBgPaint)
                }

                val applying = if (aspect.isApplying) locManager.getString(StringKeyAnalysis.TRANSIT_APPLYING) else locManager.getString(StringKeyAnalysis.TRANSIT_SEPARATING)

                // Planet names in accent color
                paint.color = COLOR_PRIMARY
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                canvas.drawText("${aspect.aspectingPlanet.getLocalizedName(locManager.currentLanguage)}", PDF_MARGIN.toFloat() + 4f, yPos + 10f, paint)

                paint.color = COLOR_TEXT
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                canvas.drawText("${aspect.aspectType.displayName}", PDF_MARGIN.toFloat() + 65f, yPos + 10f, paint)

                paint.color = COLOR_PRIMARY
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                canvas.drawText("${aspect.aspectedPlanet.getLocalizedName(locManager.currentLanguage)}", PDF_MARGIN.toFloat() + 145f, yPos + 10f, paint)

                paint.color = COLOR_TEXT_MUTED
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                canvas.drawText("(${String.format("%.1f°", aspect.exactOrb)} $applying)", PDF_MARGIN.toFloat() + 210f, yPos + 10f, paint)

                yPos += 16f

                if (yPos > options.pageSize.height - 60) return@forEachIndexed
            }
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    private fun addShadbalaPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()
        val contentWidth = pageWidth - (PDF_MARGIN * 2)

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title with decorative line
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyAnalysis.EXPORT_SHADBALA_ANALYSIS))
        yPos += 48f

        val shadbala = ShadbalaCalculator.calculateShadbala(context, chart)

        // Summary Card
        val summaryCardHeight = 70f
        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + summaryCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + summaryCardHeight, borderPaint)

        // Accent bar
        val accentPaint = Paint().apply {
            color = COLOR_ACCENT
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + summaryCardHeight, accentPaint)

        // Summary items in row
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT_MUTED

        val itemWidth = contentWidth / 3f
        val itemY = yPos + 18f
        val valueY = itemY + 22f

        // Item 1: Overall Strength
        val item1X = PDF_MARGIN.toFloat() + itemWidth * 0.5f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_OVERALL_CHART_STRENGTH), item1X, itemY, paint)
        paint.textSize = 16f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("${String.format("%.1f", shadbala.overallStrengthScore)}%", item1X, valueY, paint)

        // Item 2: Strongest Planet
        val item2X = PDF_MARGIN.toFloat() + itemWidth * 1.5f
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_STRONGEST_PLANET), item2X, itemY, paint)
        paint.textSize = 14f
        paint.color = COLOR_SUCCESS
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(shadbala.strongestPlanet.getLocalizedName(locManager.currentLanguage), item2X, valueY, paint)

        // Item 3: Weakest Planet
        val item3X = PDF_MARGIN.toFloat() + itemWidth * 2.5f
        paint.textSize = 9f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_WEAKEST_PLANET), item3X, itemY, paint)
        paint.textSize = 14f
        paint.color = COLOR_ERROR
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(shadbala.weakestPlanet.getLocalizedName(locManager.currentLanguage), item3X, valueY, paint)

        paint.textAlign = Paint.Align.LEFT
        yPos += summaryCardHeight + 24f

        // Section title
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_PLANET) + " " + locManager.getString(StringKeyAnalysis.EXPORT_STRENGTH_BREAKDOWN), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // Detailed Table Header
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_CARD_BG

        val columns = listOf(
            locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
            locManager.getString(StringKeyAnalysis.EXPORT_TOTAL_RUPAS),
            locManager.getString(StringKeyAnalysis.EXPORT_REQUIRED),
            locManager.getString(StringKeyAnalysis.EXPORT_PERCENT),
            locManager.getString(StringKeyAnalysis.EXPORT_RATING)
        )
        val columnWidths = listOf(70f, 85f, 75f, 65f, 130f)
        var xPos = PDF_MARGIN.toFloat()

        // Header background
        val headerPaint = Paint().apply {
            color = COLOR_PRIMARY
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + 22f, headerPaint)

        columns.forEachIndexed { index, column ->
            canvas.drawText(column, xPos + 4f, yPos + 15f, paint)
            xPos += columnWidths[index]
        }
        yPos += 26f

        // Data rows
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        shadbala.getPlanetsByStrength().forEachIndexed { rowIndex, planetShadbala ->
            xPos = PDF_MARGIN.toFloat()

            // Alternating row background
            if (rowIndex % 2 == 0) {
                val rowBgPaint = Paint().apply {
                    color = COLOR_CARD_BG
                    style = Paint.Style.FILL
                }
                canvas.drawRect(PDF_MARGIN.toFloat(), yPos - 2f, (pageWidth - PDF_MARGIN), yPos + 18f, rowBgPaint)
            }

            val data = listOf(
                planetShadbala.planet.getLocalizedName(locManager.currentLanguage),
                String.format("%.2f", planetShadbala.totalRupas),
                String.format("%.2f", planetShadbala.requiredRupas),
                String.format("%.0f%%", planetShadbala.percentageOfRequired),
                planetShadbala.strengthRating.getLocalizedName(locManager.currentLanguage)
            )

            data.forEachIndexed { index, value ->
                // Color code based on strength and column
                paint.color = when {
                    index == 0 -> COLOR_PRIMARY // Planet name
                    index == 3 && planetShadbala.percentageOfRequired >= 100 -> COLOR_SUCCESS
                    index == 3 && planetShadbala.percentageOfRequired < 80 -> COLOR_ERROR
                    index == 4 && planetShadbala.percentageOfRequired >= 100 -> COLOR_SUCCESS
                    index == 4 && planetShadbala.percentageOfRequired < 80 -> COLOR_ERROR
                    else -> COLOR_TEXT
                }
                paint.typeface = if (index == 0) {
                    Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                } else {
                    Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                canvas.drawText(value, xPos + 4f, yPos + 12f, paint)
                xPos += columnWidths[index]
            }

            // Row separator
            val linePaint = Paint().apply {
                color = COLOR_BORDER
                strokeWidth = 0.5f
            }
            canvas.drawLine(PDF_MARGIN.toFloat(), yPos + 18f, (pageWidth - PDF_MARGIN), yPos + 18f, linePaint)

            yPos += 20f
        }

        // Detailed breakdown for strongest planet
        yPos += 24f
        val strongest = shadbala.planetaryStrengths[shadbala.strongestPlanet]
        if (strongest != null) {
            paint.textSize = 11f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.color = COLOR_PRIMARY
            canvas.drawText("${strongest.planet.getLocalizedName(locManager.currentLanguage)} ${locManager.getString(StringKeyAnalysis.EXPORT_STRENGTH_BREAKDOWN)}", PDF_MARGIN.toFloat(), yPos + 12f, paint)
            yPos += 24f

            // Breakdown card
            val breakdownCardHeight = 110f
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + breakdownCardHeight, cardPaint)
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + breakdownCardHeight, borderPaint)

            paint.textSize = 9f
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

            val breakdown = listOf(
                Pair(locManager.getString(StringKeyAnalysis.DIALOG_STHANA_BALA), strongest.sthanaBala.total),
                Pair(locManager.getString(StringKeyAnalysis.DIALOG_DIG_BALA), strongest.digBala),
                Pair(locManager.getString(StringKeyAnalysis.DIALOG_KALA_BALA), strongest.kalaBala.total),
                Pair(locManager.getString(StringKeyAnalysis.DIALOG_CHESTA_BALA), strongest.chestaBala),
                Pair(locManager.getString(StringKeyAnalysis.DIALOG_NAISARGIKA_BALA), strongest.naisargikaBala),
                Pair(locManager.getString(StringKeyAnalysis.DIALOG_DRIK_BALA), strongest.drikBala)
            )

            val col1X = PDF_MARGIN.toFloat() + 12f
            val col2X = pageWidth / 2f + 12f
            var breakdownY = yPos + 16f

            breakdown.forEachIndexed { index, (label, value) ->
                val drawX = if (index % 2 == 0) col1X else col2X
                if (index % 2 == 0 && index > 0) breakdownY += 16f

                paint.color = COLOR_TEXT_MUTED
                canvas.drawText(label, drawX, breakdownY + 10f, paint)
                paint.color = COLOR_PRIMARY
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                canvas.drawText("${String.format("%.1f", value)} ${locManager.getString(StringKeyAnalysis.EXPORT_VIRUPAS)}", drawX + 100f, breakdownY + 10f, paint)
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    private fun addAshtakavargaPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()
        val contentWidth = pageWidth - (PDF_MARGIN * 2)

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title with decorative line
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyAnalysis.EXPORT_ASHTAKAVARGA_ANALYSIS))
        yPos += 48f

        val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)

        // SAV Section Title
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_SARVASHTAKAVARGA), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // SAV Card
        val savCardHeight = 55f
        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + savCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + savCardHeight, borderPaint)

        // SAV Table Header - zodiac signs
        val signWidth = (contentWidth - 35f) / 12f
        var xPos = PDF_MARGIN.toFloat() + 35f

        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_TEXT_MUTED

        ZodiacSign.entries.forEach { sign ->
            canvas.drawText(sign.abbreviation, xPos + 2f, yPos + 16f, paint)
            xPos += signWidth
        }

        // SAV Values row
        xPos = PDF_MARGIN.toFloat() + 8f
        paint.color = COLOR_ACCENT
        canvas.drawText(locManager.getString(StringKeyAnalysis.ASHTAK_SAV_ABBR), xPos, yPos + 38f, paint)
        xPos = PDF_MARGIN.toFloat() + 35f

        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        ZodiacSign.entries.forEach { sign ->
            val bindus = ashtakavarga.sarvashtakavarga.getBindusForSign(sign)
            paint.color = when {
                bindus >= 30 -> COLOR_SUCCESS
                bindus >= 25 -> COLOR_TEXT
                else -> COLOR_ERROR
            }
            canvas.drawText(bindus.toString(), xPos + 4f, yPos + 38f, paint)
            xPos += signWidth
        }

        yPos += savCardHeight + 24f

        // BAV Section Title
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_BHINNASHTAKAVARGA), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // BAV Card
        val bavRowHeight = 18f
        val bavCardHeight = bavRowHeight * ashtakavarga.bhinnashtakavarga.size + 30f
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + bavCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + bavCardHeight, borderPaint)

        // BAV Header row
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_TEXT_MUTED

        xPos = PDF_MARGIN.toFloat() + 35f
        ZodiacSign.entries.forEach { sign ->
            canvas.drawText(sign.abbreviation, xPos + 2f, yPos + 14f, paint)
            xPos += signWidth
        }
        canvas.drawText(locManager.getString(StringKeyAnalysis.ASHTAK_TOTAL), xPos + 2f, yPos + 14f, paint)

        yPos += 18f

        // BAV Data rows
        paint.textSize = 9f

        ashtakavarga.bhinnashtakavarga.entries.forEachIndexed { rowIndex, (planet, bav) ->
            xPos = PDF_MARGIN.toFloat() + 8f

            // Alternating row background
            if (rowIndex % 2 == 0) {
                val rowBgPaint = Paint().apply {
                    color = COLOR_BACKGROUND
                    style = Paint.Style.FILL
                }
                canvas.drawRect(PDF_MARGIN.toFloat() + 1f, yPos, (pageWidth - PDF_MARGIN) - 1f, yPos + bavRowHeight, rowBgPaint)
            }

            // Planet symbol
            paint.color = COLOR_PRIMARY
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(planet.getLocalizedAbbr(locManager.currentLanguage), xPos, yPos + 13f, paint)
            xPos = PDF_MARGIN.toFloat() + 35f

            // Bindus for each sign
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            paint.color = COLOR_TEXT

            ZodiacSign.entries.forEach { sign ->
                val bindus = bav.getBindusForSign(sign)
                // Color code: high bindus green, low bindus red
                paint.color = when {
                    bindus >= 5 -> COLOR_SUCCESS
                    bindus <= 2 -> COLOR_ERROR
                    else -> COLOR_TEXT
                }
                canvas.drawText(bindus.toString(), xPos + 4f, yPos + 13f, paint)
                xPos += signWidth
            }

            // Total
            paint.color = COLOR_ACCENT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(bav.totalBindus.toString(), xPos + 4f, yPos + 13f, paint)

            yPos += bavRowHeight
        }

        yPos += 30f

        // Transit Interpretation Guide
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_TRANSIT_GUIDE), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // Guide Card
        val guideCardHeight = 130f
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + guideCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + guideCardHeight, borderPaint)

        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        val col1X = PDF_MARGIN.toFloat() + 12f
        val col2X = pageWidth / 2f + 12f

        // SAV Guide (left column)
        paint.color = COLOR_ACCENT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("SAV ${locManager.getString(StringKeyAnalysis.EXPORT_TRANSIT_GUIDE)}", col1X, yPos + 16f, paint)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT

        val savGuide = listOf(
            locManager.getString(StringKeyAnalysis.EXPORT_SAV_EXCELLENT),
            locManager.getString(StringKeyAnalysis.EXPORT_SAV_GOOD),
            locManager.getString(StringKeyAnalysis.EXPORT_SAV_AVERAGE),
            locManager.getString(StringKeyAnalysis.EXPORT_SAV_CHALLENGING)
        )

        savGuide.forEachIndexed { index, line ->
            // Add colored dot indicator
            val dotColor = when (index) {
                0 -> COLOR_SUCCESS
                1 -> COLOR_SUCCESS
                2 -> COLOR_WARNING
                else -> COLOR_ERROR
            }
            val dotPaint = Paint().apply {
                color = dotColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(col1X + 4f, yPos + 32f + (index * 14f), 3f, dotPaint)
            canvas.drawText(line, col1X + 14f, yPos + 36f + (index * 14f), paint)
        }

        // BAV Guide (right column)
        paint.color = COLOR_ACCENT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("BAV ${locManager.getString(StringKeyAnalysis.EXPORT_TRANSIT_GUIDE)}", col2X, yPos + 16f, paint)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT

        val bavGuide = listOf(
            locManager.getString(StringKeyAnalysis.EXPORT_BAV_EXCELLENT),
            locManager.getString(StringKeyAnalysis.EXPORT_BAV_GOOD),
            locManager.getString(StringKeyAnalysis.EXPORT_BAV_AVERAGE),
            locManager.getString(StringKeyAnalysis.EXPORT_BAV_CHALLENGING)
        )

        bavGuide.forEachIndexed { index, line ->
            val dotColor = when (index) {
                0 -> COLOR_SUCCESS
                1 -> COLOR_SUCCESS
                2 -> COLOR_WARNING
                else -> COLOR_ERROR
            }
            val dotPaint = Paint().apply {
                color = dotColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(col2X + 4f, yPos + 32f + (index * 14f), 3f, dotPaint)
            canvas.drawText(line, col2X + 14f, yPos + 36f + (index * 14f), paint)
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    /**
     * Page: Vimshottari Dasha Timeline
     * Shows current Mahadasha, Antardasha, and upcoming periods
     */
    private fun addDashaPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()
        val contentWidth = pageWidth - (PDF_MARGIN * 2)

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyExport.EXPORT_DASHA_TIMELINE))
        yPos += 48f

        // Calculate dasha periods
        val dashaTimeline = DashaCalculator.calculateDashaTimeline(chart)
        val mahadashas = dashaTimeline.mahadashas
        val currentMahadasha = dashaTimeline.currentMahadasha
        val currentAntardasha = dashaTimeline.currentAntardasha
        val currentPratyantardasha = dashaTimeline.currentPratyantardasha
        val asOf = dashaTimeline.nowInTimelineZone()

        // Current Period Summary Card
        val cardHeight = 100f
        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val accentPaint = Paint().apply {
            color = COLOR_ACCENT
            style = Paint.Style.FILL
        }

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + cardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + cardHeight, borderPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + cardHeight, accentPaint)

        // Current period info
        paint.textSize = 10f
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_CURRENT_PERIODS), PDF_MARGIN.toFloat() + 16f, yPos + 18f, paint)

        if (currentMahadasha != null) {
            paint.textSize = 12f
            paint.color = COLOR_PRIMARY
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText("${locManager.getString(StringKey.DASHA_MAHADASHA)}: ${currentMahadasha.planet.getLocalizedName(locManager.currentLanguage)}", PDF_MARGIN.toFloat() + 16f, yPos + 38f, paint)

            paint.textSize = 10f
            paint.color = COLOR_TEXT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            val yrsLabel = locManager.getString(StringKeyMatch.MISC_YEARS)
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_DURATION)}: ${currentMahadasha.durationYears.toInt()} $yrsLabel", PDF_MARGIN.toFloat() + 200f, yPos + 38f, paint)

            if (currentAntardasha != null) {
                paint.color = COLOR_SECONDARY
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                canvas.drawText("${locManager.getString(StringKey.DASHA_ANTARDASHA)}: ${currentAntardasha.planet.getLocalizedName(locManager.currentLanguage)}", PDF_MARGIN.toFloat() + 16f, yPos + 56f, paint)

                paint.color = COLOR_TEXT
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_ENDS)}: ${currentAntardasha.endDate}", PDF_MARGIN.toFloat() + 200f, yPos + 56f, paint)
            }

            if (currentPratyantardasha != null) {
                paint.color = COLOR_TEXT_MUTED
                canvas.drawText("${locManager.getString(StringKey.DASHA_PRATYANTARDASHA)}: ${currentPratyantardasha.planet.getLocalizedName(locManager.currentLanguage)}", PDF_MARGIN.toFloat() + 16f, yPos + 74f, paint)
            }
        }

        yPos += cardHeight + 24f

        // Mahadasha Timeline
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_MAHADASHAS), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // Timeline table
        val rowHeight = 22f
        paint.textSize = 9f

        mahadashas.forEachIndexed { index, dasha ->
            if (yPos > options.pageSize.height - 80) return@forEachIndexed

            // Highlight current dasha
            val isCurrentDasha = dasha.isActiveOn(asOf)
            if (isCurrentDasha) {
                val highlightPaint = Paint().apply {
                    color = Color.argb(30, 212, 175, 55) // Light gold
                    style = Paint.Style.FILL
                }
                canvas.drawRect(PDF_MARGIN.toFloat(), yPos - 2f, (pageWidth - PDF_MARGIN), yPos + rowHeight - 2f, highlightPaint)
            }

            // Alternating background
            if (index % 2 == 0 && !isCurrentDasha) {
                val rowBgPaint = Paint().apply {
                    color = COLOR_CARD_BG
                    style = Paint.Style.FILL
                }
                canvas.drawRect(PDF_MARGIN.toFloat(), yPos - 2f, (pageWidth - PDF_MARGIN), yPos + rowHeight - 2f, rowBgPaint)
            }

            // Planet name
            paint.color = if (isCurrentDasha) COLOR_ACCENT else COLOR_PRIMARY
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(dasha.planet.getLocalizedName(locManager.currentLanguage), PDF_MARGIN.toFloat() + 8f, yPos + 14f, paint)

            // Duration
            paint.color = COLOR_TEXT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            val yrsLabel = locManager.getString(StringKeyMatch.MISC_YEARS)
            canvas.drawText("${dasha.durationYears.toInt()} $yrsLabel", PDF_MARGIN.toFloat() + 80f, yPos + 14f, paint)

            // Date range
            paint.color = COLOR_TEXT_MUTED
            val toLabel = locManager.getString(StringKeyExport.EXPORT_TO)
            canvas.drawText("${dasha.startDate} $toLabel ${dasha.endDate}", PDF_MARGIN.toFloat() + 150f, yPos + 14f, paint)

            // Status
            val status = when {
                isCurrentDasha -> StringKeyExport.EXPORT_STATUS_CURRENT
                dasha.startDate.isAfter(asOf) -> StringKeyExport.EXPORT_STATUS_UPCOMING
                else -> StringKeyExport.EXPORT_STATUS_COMPLETED
            }
            val statusText = locManager.getString(status)
            paint.color = when (status) {
                StringKeyExport.EXPORT_STATUS_CURRENT -> COLOR_SUCCESS
                StringKeyExport.EXPORT_STATUS_UPCOMING -> COLOR_WARNING
                else -> COLOR_TEXT_MUTED
            }
            canvas.drawText(statusText, pageWidth - PDF_MARGIN - 60f, yPos + 14f, paint)

            yPos += rowHeight
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    /**
     * Page: Nakshatra Analysis
     * Shows Moon nakshatra, all planet nakshatras, and their significations
     */
    private fun addNakshatraPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyExport.EXPORT_NAKSHATRA_DETAILS))
        yPos += 48f

        // Find Moon position for primary nakshatra
        val moonPosition = chart.planetPositions.find { it.planet == Planet.MOON }

        // Moon Nakshatra Card (Primary)
        if (moonPosition != null) {
            val cardHeight = 80f
            val cardPaint = Paint().apply {
                color = COLOR_CARD_BG
                style = Paint.Style.FILL
            }
            val borderPaint = Paint().apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val accentPaint = Paint().apply {
                color = COLOR_ACCENT
                style = Paint.Style.FILL
            }

            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + cardHeight, cardPaint)
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + cardHeight, borderPaint)
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + cardHeight, accentPaint)

            paint.textSize = 10f
            paint.color = COLOR_TEXT_MUTED
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            canvas.drawText(locManager.getString(StringKeyExport.EXPORT_BIRTH_STAR), PDF_MARGIN.toFloat() + 16f, yPos + 18f, paint)

            paint.textSize = 14f
            paint.color = COLOR_PRIMARY
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(moonPosition.nakshatra.getLocalizedName(locManager.currentLanguage), PDF_MARGIN.toFloat() + 16f, yPos + 40f, paint)

            paint.textSize = 10f
            paint.color = COLOR_TEXT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_PADA)}: ${moonPosition.nakshatraPada + 1} | ${locManager.getString(StringKeyExport.EXPORT_RULER)}: ${moonPosition.nakshatra.ruler.getLocalizedName(locManager.currentLanguage)}", PDF_MARGIN.toFloat() + 16f, yPos + 58f, paint)
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_DEITY)}: ${moonPosition.nakshatra.deity}", PDF_MARGIN.toFloat() + 16f, yPos + 72f, paint)

            yPos += cardHeight + 20f
        }

        // All Planet Nakshatras Table
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.color = COLOR_PRIMARY
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_PLANETARY_POSITIONS), PDF_MARGIN.toFloat(), yPos + 12f, paint)
        yPos += 24f

        // Table header
        val headerPaint = Paint().apply {
            color = COLOR_SECONDARY
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + 18f, headerPaint)

        paint.textSize = 9f
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_PLANET), PDF_MARGIN.toFloat() + 8f, yPos + 13f, paint)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_NAKSHATRA), PDF_MARGIN.toFloat() + 70f, yPos + 13f, paint)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_PADA), PDF_MARGIN.toFloat() + 180f, yPos + 13f, paint)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_RULER), PDF_MARGIN.toFloat() + 230f, yPos + 13f, paint)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_DEITY), PDF_MARGIN.toFloat() + 290f, yPos + 13f, paint)
        yPos += 20f

        // Planet rows
        val mainPlanets = listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN, Planet.RAHU, Planet.KETU)

        mainPlanets.forEachIndexed { index, planet ->
            val position = chart.planetPositions.find { it.planet == planet } ?: return@forEachIndexed

            if (index % 2 == 0) {
                val rowBgPaint = Paint().apply {
                    color = COLOR_CARD_BG
                    style = Paint.Style.FILL
                }
                canvas.drawRect(PDF_MARGIN.toFloat(), yPos - 2f, (pageWidth - PDF_MARGIN), yPos + 16f, rowBgPaint)
            }

            paint.color = COLOR_PRIMARY
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(position.planet.getLocalizedName(locManager.currentLanguage), PDF_MARGIN.toFloat() + 8f, yPos + 11f, paint)

            paint.color = COLOR_TEXT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            canvas.drawText(position.nakshatra.getLocalizedName(locManager.currentLanguage), PDF_MARGIN.toFloat() + 70f, yPos + 11f, paint)
            canvas.drawText("${position.nakshatraPada + 1}", PDF_MARGIN.toFloat() + 180f, yPos + 11f, paint)
            canvas.drawText(position.nakshatra.ruler.getLocalizedName(locManager.currentLanguage), PDF_MARGIN.toFloat() + 230f, yPos + 11f, paint)

            // Truncate deity name if too long
            val deity = if (position.nakshatra.deity.length > 20) position.nakshatra.deity.substring(0, 17) + "..." else position.nakshatra.deity
            canvas.drawText(deity, PDF_MARGIN.toFloat() + 290f, yPos + 11f, paint)

            yPos += 18f
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    /**
     * Page: Dosha Analysis
     * Includes Manglik Dosha, Pitra Dosha, and Sade Sati status
     */
    private fun addDoshaAnalysisPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyExport.EXPORT_DOSHA_ANALYSIS))
        yPos += 48f

        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Manglik Dosha Analysis
        val manglikAnalysis = ManglikDoshaCalculator.calculateManglikDosha(chart)
        val manglikCardHeight = 100f

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + manglikCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + manglikCardHeight, borderPaint)

        val manglikAccent = if (manglikAnalysis.isManglik) COLOR_WARNING else COLOR_SUCCESS
        val manglikAccentPaint = Paint().apply {
            color = manglikAccent
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + manglikCardHeight, manglikAccentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_MANGLIK_TITLE), PDF_MARGIN.toFloat() + 16f, yPos + 22f, paint)

        paint.textSize = 14f
        paint.color = manglikAccent
        canvas.drawText(if (manglikAnalysis.isManglik) locManager.getString(StringKeyExport.EXPORT_VAL_PRESENT) else locManager.getString(StringKeyExport.EXPORT_VAL_NOT_PRESENT), pageWidth - PDF_MARGIN - 100f, yPos + 22f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        if (manglikAnalysis.isManglik) {
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_LEVEL)}: ${manglikAnalysis.effectiveLevel.name}", PDF_MARGIN.toFloat() + 16f, yPos + 42f, paint)
            canvas.drawText("${locManager.getString(StringKeyMatch.MATCH_MARS_PLACEMENT)}: ${locManager.getString(StringKeyMatch.HOUSE_LABEL, manglikAnalysis.marsPosition?.house ?: 0)}", PDF_MARGIN.toFloat() + 16f, yPos + 58f, paint)

            // Cancellation factors
            if (manglikAnalysis.cancellationFactors.isNotEmpty()) {
                paint.color = COLOR_SUCCESS
                val cancellationFactor = manglikAnalysis.cancellationFactors.firstOrNull()
                val cancellation = cancellationFactor?.getTitle(locManager.language.value) ?: ""
                val truncated = if (cancellation.length > 80) cancellation.substring(0, 77) + "..." else cancellation
                canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_CANCELLATION)}: $truncated", PDF_MARGIN.toFloat() + 16f, yPos + 74f, paint)
            }
        } else {
            canvas.drawText(locManager.getString(StringKeyExport.EXPORT_MARS_PLACEMENT_OK), PDF_MARGIN.toFloat() + 16f, yPos + 42f, paint)
        }

        yPos += manglikCardHeight + 20f

        // Pitra Dosha Analysis
        val pitraAnalysis = PitraDoshaCalculator.calculatePitraDosha(chart)
        val pitraCardHeight = 100f

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + pitraCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + pitraCardHeight, borderPaint)

        val pitraAccent = if (pitraAnalysis.isPresent) COLOR_WARNING else COLOR_SUCCESS
        val pitraAccentPaint = Paint().apply {
            color = pitraAccent
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + pitraCardHeight, pitraAccentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_PITRA_TITLE), PDF_MARGIN.toFloat() + 16f, yPos + 22f, paint)

        paint.textSize = 14f
        paint.color = pitraAccent
        canvas.drawText(if (pitraAnalysis.isPresent) locManager.getString(StringKeyExport.EXPORT_VAL_INDICATED) else locManager.getString(StringKeyExport.EXPORT_VAL_NOT_INDICATED), pageWidth - PDF_MARGIN - 100f, yPos + 22f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        if (pitraAnalysis.isPresent) {
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_LEVEL)}: ${pitraAnalysis.level.name}", PDF_MARGIN.toFloat() + 16f, yPos + 42f, paint)
            if (pitraAnalysis.affectedLifeAreas.isNotEmpty()) {
                val factor = pitraAnalysis.affectedLifeAreas.firstOrNull() ?: ""
                val truncatedFactor = if (factor.length > 70) factor.substring(0, 67) + "..." else factor
                canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_AREA)}: $truncatedFactor", PDF_MARGIN.toFloat() + 16f, yPos + 58f, paint)
            }
        } else {
            canvas.drawText(locManager.getString(StringKeyExport.EXPORT_PITRA_OK), PDF_MARGIN.toFloat() + 16f, yPos + 42f, paint)
        }

        yPos += pitraCardHeight + 20f

        // Sade Sati Status
        val saturnPosition = VedicAstrologyUtils.getPlanetPosition(chart, Planet.SATURN)
        val sadeSatiResult = SadeSatiCalculator.calculateSadeSati(
            chart,
            saturnPosition?.longitude ?: 0.0,
            saturnPosition?.speed
        )
        val sadeSatiCardHeight = 100f

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + sadeSatiCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + sadeSatiCardHeight, borderPaint)

        val sadeSatiAccent = if (sadeSatiResult.isActive) COLOR_WARNING else COLOR_SUCCESS
        val sadeSatiAccentPaint = Paint().apply {
            color = sadeSatiAccent
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + sadeSatiCardHeight, sadeSatiAccentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_SADE_SATI_TITLE), PDF_MARGIN.toFloat() + 16f, yPos + 22f, paint)

        paint.textSize = 14f
        paint.color = sadeSatiAccent
        canvas.drawText(if (sadeSatiResult.isActive) locManager.getString(StringKeyExport.EXPORT_VAL_ACTIVE) else locManager.getString(StringKeyExport.EXPORT_VAL_NOT_ACTIVE), pageWidth - PDF_MARGIN - 120f, yPos + 22f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        if (sadeSatiResult.isActive) {
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_PHASE)}: ${sadeSatiResult.currentPhase?.name ?: locManager.getString(StringKeyExport.EXPORT_VAL_NA)}", PDF_MARGIN.toFloat() + 16f, yPos + 42f, paint)
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_SEVERITY)}: ${sadeSatiResult.severity.name}", PDF_MARGIN.toFloat() + 16f, yPos + 58f, paint)
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_ENDS)}: ${sadeSatiResult.approximateEndDate ?: locManager.getString(StringKeyExport.EXPORT_VAL_NA)}", PDF_MARGIN.toFloat() + 200f, yPos + 58f, paint)
        } else {
            canvas.drawText(locManager.getString(StringKeyExport.EXPORT_SADE_SATI_OK), PDF_MARGIN.toFloat() + 16f, yPos + 42f, paint)
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    /**
     * Page: Life Predictions based on planetary placements
     */
    private fun addPredictionsPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        val language = locManager.currentLanguage
        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKey.FEATURE_PREDICTIONS))
        yPos += 48f

        // Calculate horoscope data
        val horoscopeCalculator = HoroscopeCalculator(context, ephemerisEngine)
        val horoscope = horoscopeCalculator.calculateDailyHoroscope(chart)

        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Life Areas with predictions
        val areaColors = mapOf(
            HoroscopeCalculator.LifeArea.CAREER to COLOR_PRIMARY,
            HoroscopeCalculator.LifeArea.LOVE to Color.rgb(233, 30, 99),
            HoroscopeCalculator.LifeArea.HEALTH to COLOR_SUCCESS,
            HoroscopeCalculator.LifeArea.FINANCE to Color.rgb(255, 152, 0),
            HoroscopeCalculator.LifeArea.FAMILY to Color.rgb(0, 150, 136),
            HoroscopeCalculator.LifeArea.SPIRITUALITY to Color.rgb(103, 58, 183)
        )
        val lifeAreas = horoscope.lifeAreas.map { 
            val title = StringResources.get(it.area.displayNameKey, language)
            Triple(title, it, areaColors[it.area] ?: COLOR_PRIMARY) 
        }

        val cardHeight = 70f

        lifeAreas.forEach { (title, insight, accentColor) ->
            if (yPos > options.pageSize.height - 120) return@forEach

            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + cardHeight, cardPaint)
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + cardHeight, borderPaint)

            val accentPaint = Paint().apply {
                color = accentColor
                style = Paint.Style.FILL
            }
            canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + cardHeight, accentPaint)

            paint.textSize = 11f
            paint.color = accentColor
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(title, PDF_MARGIN.toFloat() + 16f, yPos + 18f, paint)

            // Energy indicator
            val energyLevel = insight.rating
            paint.textSize = 9f
            paint.color = when {
                energyLevel >= 7 -> COLOR_SUCCESS
                energyLevel >= 4 -> COLOR_WARNING
                else -> COLOR_ERROR
            }
            canvas.drawText("${locManager.getString(StringKeyAnalysis.TRANSIT_INTENSITY).substringBefore(" ")}: $energyLevel/10", pageWidth - PDF_MARGIN - 70f, yPos + 18f, paint)

            // Prediction text
            paint.textSize = 9f
            paint.color = COLOR_TEXT
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

            val prediction = insight.prediction
            // Split long predictions into multiple lines
            val words = prediction.split(" ")
            var line1 = ""
            var line2 = ""
            val maxWidth = pageWidth - (PDF_MARGIN * 2) - 40f

            for (word in words) {
                val testLine = if (line1.isEmpty()) word else "$line1 $word"
                if (paint.measureText(testLine) < maxWidth && line2.isEmpty()) {
                    line1 = testLine
                } else if (line2.isEmpty() || paint.measureText("$line2 $word") < maxWidth) {
                    line2 = if (line2.isEmpty()) word else "$line2 $word"
                }
            }

            canvas.drawText(line1, PDF_MARGIN.toFloat() + 16f, yPos + 38f, paint)
            if (line2.isNotEmpty()) {
                val truncated = if (line2.length > 100) line2.substring(0, 97) + "..." else line2
                canvas.drawText(truncated, PDF_MARGIN.toFloat() + 16f, yPos + 52f, paint)
            }

            yPos += cardHeight + 12f
        }

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    /**
     * Page: Remedies and Recommendations
     */
    private fun addRemediesPage(
        document: PdfDocument,
        chart: VedicChart,
        options: PdfExportOptions,
        pageNumber: Int
    ): Int {
        val pageInfo = PdfDocument.PageInfo.Builder(options.pageSize.width, options.pageSize.height, pageNumber).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        val pageWidth = options.pageSize.width.toFloat()

        // Draw background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageWidth, options.pageSize.height.toFloat(), bgPaint)

        val paint = Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }

        var yPos = PDF_MARGIN_TOP.toFloat()

        // Title
        drawPageHeader(canvas, paint, pageWidth, yPos, locManager.getString(StringKeyExport.EXPORT_REMEDIES_TITLE))
        yPos += 48f

        // Calculate remedies
        val remedies = RemediesCalculator.calculateRemedies(chart)

        val cardPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val accentPaint = Paint().apply {
            color = COLOR_ACCENT
            style = Paint.Style.FILL
        }

        // Gemstone Recommendations
        val gemstoneCardHeight = 90f
        val gemstones = remedies.prioritizedRemedies.filter { it.category == RemedyCategory.GEMSTONE }

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + gemstoneCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + gemstoneCardHeight, borderPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + gemstoneCardHeight, accentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_GEMSTONES), PDF_MARGIN.toFloat() + 16f, yPos + 20f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        if (gemstones.isNotEmpty()) {
            val primary = gemstones.first()
            val naVal = locManager.getString(StringKeyExport.EXPORT_VAL_NA)
            canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_PRIMARY)}: ${primary.title} (${primary.planet?.getLocalizedName(locManager.currentLanguage) ?: naVal})", PDF_MARGIN.toFloat() + 16f, yPos + 40f, paint)
            canvas.drawText("${primary.method}", PDF_MARGIN.toFloat() + 16f, yPos + 56f, paint)
            if (gemstones.size > 1) {
                val secondary = gemstones.drop(1).take(2).map { it.title }.joinToString(", ")
                canvas.drawText("${locManager.getString(StringKeyExport.EXPORT_ALTERNATIVES)}: $secondary", pageWidth / 2f, yPos + 40f, paint)
            }
        } else {
            canvas.drawText(locManager.getString(StringKeyExport.EXPORT_NO_GEMSTONES), PDF_MARGIN.toFloat() + 16f, yPos + 40f, paint)
        }

        yPos += gemstoneCardHeight + 20f

        // Mantras
        val mantraCardHeight = 80f
        val mantras = remedies.prioritizedRemedies.filter { it.category == RemedyCategory.MANTRA }

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + mantraCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + mantraCardHeight, borderPaint)

        val mantraAccentPaint = Paint().apply {
            color = Color.rgb(156, 39, 176) // Purple for spiritual
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + mantraCardHeight, mantraAccentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_MANTRAS), PDF_MARGIN.toFloat() + 16f, yPos + 20f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        if (mantras.isNotEmpty()) {
            val generalLabel = locManager.getString(StringKeyExport.EXPORT_GENERAL)
            mantras.take(3).forEachIndexed { index, mantra ->
                val mantraText = mantra.mantraText?.let { text ->
                    if (text.length > 60) text.substring(0, 57) + "..." else text
                } ?: mantra.title
                canvas.drawText("${mantra.planet?.getLocalizedName(locManager.currentLanguage) ?: generalLabel}: $mantraText", PDF_MARGIN.toFloat() + 16f, yPos + 38f + (index * 14f), paint)
            }
        }

        yPos += mantraCardHeight + 20f

        // Charitable Activities
        val charityCardHeight = 80f
        val charities = remedies.prioritizedRemedies.filter { it.category == RemedyCategory.CHARITY }

        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + charityCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + charityCardHeight, borderPaint)

        val charityAccentPaint = Paint().apply {
            color = COLOR_SUCCESS
            style = Paint.Style.FILL
        }
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + charityCardHeight, charityAccentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyExport.EXPORT_CHARITY), PDF_MARGIN.toFloat() + 16f, yPos + 20f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        if (charities.isNotEmpty()) {
            val generalLabel = locManager.getString(StringKeyExport.EXPORT_GENERAL)
            charities.take(3).forEachIndexed { index, charity ->
                val charityText = if (charity.description.length > 70) charity.description.substring(0, 67) + "..." else charity.description
                canvas.drawText("${charity.planet?.getLocalizedName(locManager.currentLanguage) ?: generalLabel}: $charityText", PDF_MARGIN.toFloat() + 16f, yPos + 38f + (index * 14f), paint)
            }
        }

        yPos += charityCardHeight + 20f

        // Lucky Elements
        val luckyCardHeight = 70f
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + luckyCardHeight, cardPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, (pageWidth - PDF_MARGIN), yPos + luckyCardHeight, borderPaint)
        canvas.drawRect(PDF_MARGIN.toFloat(), yPos, PDF_MARGIN.toFloat() + 4f, yPos + luckyCardHeight, accentPaint)

        paint.textSize = 12f
        paint.color = COLOR_PRIMARY
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_LUCKY_ELEMENTS), PDF_MARGIN.toFloat() + 16f, yPos + 20f, paint)

        paint.textSize = 10f
        paint.color = COLOR_TEXT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_ASCENDANT_VAL, remedies.ascendantSign.getLocalizedName(locManager.currentLanguage)), PDF_MARGIN.toFloat() + 16f, yPos + 40f, paint)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_MOON_SIGN_VAL, remedies.moonSign.getLocalizedName(locManager.currentLanguage)), PDF_MARGIN.toFloat() + 16f, yPos + 56f, paint)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_TOTAL_REMEDIES_VAL, remedies.totalRemediesCount), pageWidth / 2f, yPos + 40f, paint)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_ESSENTIAL_REMEDIES_VAL, remedies.essentialRemediesCount), pageWidth / 2f, yPos + 56f, paint)

        addPageFooter(canvas, options.pageSize, pageNumber, paint)
        document.finishPage(page)
        return pageNumber + 1
    }

    private fun addPageFooter(canvas: Canvas, pageSize: PageSize, pageNumber: Int, paint: Paint) {
        val footerY = pageSize.height - PDF_MARGIN_BOTTOM.toFloat()

        // Draw separator line
        val linePaint = Paint().apply {
            color = COLOR_BORDER
            strokeWidth = 0.5f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(PDF_MARGIN.toFloat(), footerY - 12f, (pageSize.width - PDF_MARGIN).toFloat(), footerY - 12f, linePaint)

        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = COLOR_TEXT_MUTED

        // Left: Generated by JyotishSakha
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_GENERATED_BY), PDF_MARGIN.toFloat(), footerY, paint)

        // Center: App branding with gold accent
        paint.textAlign = Paint.Align.CENTER
        paint.color = COLOR_ACCENT
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        canvas.drawText(locManager.getString(StringKey.APP_NAME_KEY), pageSize.width / 2f, footerY, paint)

        // Right: Page number
        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_TEXT_MUTED
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText(locManager.getString(StringKeyAnalysis.EXPORT_PAGE, pageNumber), (pageSize.width - PDF_MARGIN).toFloat(), footerY, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun saveDocument(document: PdfDocument, fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/JyotishSakha")
            }

            val uri = context.contentResolver.insert(
                MediaStore.Files.getContentUri("external"),
                contentValues
            ) ?: throw Exception("Failed to create file")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                document.writeTo(outputStream)
            }

            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val appDocsDir = File(documentsDir, "JyotishSakha")
            if (!appDocsDir.exists()) appDocsDir.mkdirs()

            val file = File(appDocsDir, fileName)
            FileOutputStream(file).use { outputStream ->
                document.writeTo(outputStream)
            }

            file.absolutePath
        }
    }

    // ==================== JSON EXPORT ====================

    /**
     * Export complete chart data to JSON
     */
    suspend fun exportToJson(chart: VedicChart): ExportResult = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject()

            // Birth Data
            val birthDataJson = JSONObject().apply {
                put("name", chart.birthData.name)
                put("dateTime", chart.birthData.dateTime.toString())
                put("latitude", chart.birthData.latitude)
                put("longitude", chart.birthData.longitude)
                put("timezone", chart.birthData.timezone)
                put("location", chart.birthData.location)
            }
            json.put("birthData", birthDataJson)

            // Astronomical Data
            val astroJson = JSONObject().apply {
                put("julianDay", chart.julianDay)
                put("ayanamsa", chart.ayanamsa)
                put("ayanamsaName", chart.ayanamsaName)
                put("ascendant", chart.ascendant)
                put("ascendantSign", ZodiacSign.fromLongitude(chart.ascendant).name)
                put("midheaven", chart.midheaven)
                put("midheavenSign", ZodiacSign.fromLongitude(chart.midheaven).name)
                put("houseSystem", chart.houseSystem.name)
            }
            json.put("astronomicalData", astroJson)

            // Planetary Positions
            val planetsArray = JSONArray()
            chart.planetPositions.forEach { pos ->
                val planetJson = JSONObject().apply {
                    put("planet", pos.planet.name)
                    put("longitude", pos.longitude)
                    put("latitude", pos.latitude)
                    put("sign", pos.sign.name)
                    put("signDisplayName", pos.sign.getLocalizedName(locManager.currentLanguage))
                    put("degreeInSign", pos.longitude % 30.0)
                    put("degree", pos.degree)
                    put("minutes", pos.minutes)
                    put("seconds", pos.seconds)
                    put("house", pos.house)
                    put("nakshatra", pos.nakshatra.name)
                    put("nakshatraDisplayName", pos.nakshatra.getLocalizedName(locManager.currentLanguage))
                    put("nakshatraPada", pos.nakshatraPada)
                    put("isRetrograde", pos.isRetrograde)
                    put("speed", pos.speed)
                    put("distance", pos.distance)
                }
                planetsArray.put(planetJson)
            }
            json.put("planetaryPositions", planetsArray)

            // House Cusps
            val cuspsArray = JSONArray()
            chart.houseCusps.forEachIndexed { index, cusp ->
                val cuspJson = JSONObject().apply {
                    put("house", index + 1)
                    put("cusp", cusp)
                    put("sign", ZodiacSign.fromLongitude(cusp).name)
                }
                cuspsArray.put(cuspJson)
            }
            json.put("houseCusps", cuspsArray)

            // Yogas
            val yogaAnalysis = YogaCalculator.calculateYogas(chart)
            val yogasArray = JSONArray()
            yogaAnalysis.allYogas.forEach { yoga ->
                val yogaJson = JSONObject().apply {
                    put("name", yoga.name)
                    put("sanskritName", yoga.sanskritName)
                    put("category", yoga.category.name)
                    put("planets", JSONArray(yoga.planets.map { it.name }))
                    put("houses", JSONArray(yoga.houses))
                    put("description", yoga.description)
                    put("effects", yoga.effects)
                    put("strength", yoga.strength.name)
                    put("strengthPercentage", yoga.strengthPercentage)
                    put("isAuspicious", yoga.isAuspicious)
                    put("activationPeriod", yoga.activationPeriod)
                }
                yogasArray.put(yogaJson)
            }
            json.put("yogas", yogasArray)

            // Shadbala
            val shadbala = ShadbalaCalculator.calculateShadbala(context, chart)
            val shadbalaJson = JSONObject().apply {
                put("overallStrengthScore", shadbala.overallStrengthScore)
                put("strongestPlanet", shadbala.strongestPlanet.name)
                put("weakestPlanet", shadbala.weakestPlanet.name)

                val strengthsArray = JSONArray()
                shadbala.planetaryStrengths.forEach { (planet, strength) ->
                    val strengthJson = JSONObject().apply {
                        put("planet", planet.name)
                        put("totalRupas", strength.totalRupas)
                        put("totalVirupas", strength.totalVirupas)
                        put("requiredRupas", strength.requiredRupas)
                        put("percentageOfRequired", strength.percentageOfRequired)
                        put("strengthRating", strength.strengthRating.name)
                        put("sthanaBala", strength.sthanaBala.total)
                        put("digBala", strength.digBala)
                        put("kalaBala", strength.kalaBala.total)
                        put("chestaBala", strength.chestaBala)
                        put("naisargikaBala", strength.naisargikaBala)
                        put("drikBala", strength.drikBala)
                    }
                    strengthsArray.put(strengthJson)
                }
                put("planetaryStrengths", strengthsArray)
            }
            json.put("shadbala", shadbalaJson)

            // Ashtakavarga
            val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
            val ashtakavargaJson = JSONObject().apply {
                val savJson = JSONObject()
                ZodiacSign.entries.forEach { sign ->
                    savJson.put(sign.name, ashtakavarga.sarvashtakavarga.getBindusForSign(sign))
                }
                put("sarvashtakavarga", savJson)
                put("savTotal", ashtakavarga.sarvashtakavarga.totalBindus)
                put("strongestSign", ashtakavarga.sarvashtakavarga.strongestSign.name)
                put("weakestSign", ashtakavarga.sarvashtakavarga.weakestSign.name)

                val bavJson = JSONObject()
                ashtakavarga.bhinnashtakavarga.forEach { (planet, bav) ->
                    val planetBavJson = JSONObject()
                    ZodiacSign.entries.forEach { sign ->
                        planetBavJson.put(sign.name, bav.getBindusForSign(sign))
                    }
                    planetBavJson.put("total", bav.totalBindus)
                    bavJson.put(planet.name, planetBavJson)
                }
                put("bhinnashtakavarga", bavJson)
            }
            json.put("ashtakavarga", ashtakavargaJson)

            // Metadata
            val metadataJson = JSONObject().apply {
                put("generatedAt", System.currentTimeMillis())
                put("generatedBy", "JyotishSakha")
                put("version", "1.0")
                put("calculationEngine", "Swiss Ephemeris (JPL Mode)")
            }
            json.put("metadata", metadataJson)

            // Save to file
            val fileName = "JyotishSakha_${chart.birthData.name.replace(" ", "_")}_${dateFormatter.format(Date())}.json"
            val path = saveJsonFile(json.toString(2), fileName)

            ExportResult.Success(path, ExportFormat.JSON)
        } catch (e: Exception) {
            ExportResult.Error("Failed to export JSON: ${e.message}")
        }
    }

    private fun saveJsonFile(content: String, fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/JyotishSakha")
            }

            val uri = context.contentResolver.insert(
                MediaStore.Files.getContentUri("external"),
                contentValues
            ) ?: throw Exception("Failed to create file")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(content.toByteArray())
            }

            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val appDocsDir = File(documentsDir, "JyotishSakha")
            if (!appDocsDir.exists()) appDocsDir.mkdirs()

            val file = File(appDocsDir, fileName)
            FileWriter(file).use { writer ->
                writer.write(content)
            }

            file.absolutePath
        }
    }

    // ==================== CSV EXPORT ====================

    /**
     * Export chart data to CSV for research purposes
     */
    suspend fun exportToCsv(chart: VedicChart): ExportResult = withContext(Dispatchers.IO) {
        try {
            val csvBuilder = StringBuilder()

            // Planetary Positions CSV
            csvBuilder.appendLine(locManager.getString(StringKeyAnalysis.EXPORT_PLANETARY_POSITIONS))
            csvBuilder.appendLine("${locManager.getString(StringKeyExport.EXPORT_PLANET)},Longitude,${locManager.getString(StringKeyExport.EXPORT_SIGN)},DegreeInSign,${locManager.getString(StringKeyExport.EXPORT_HOUSE)},${locManager.getString(StringKeyExport.EXPORT_NAKSHATRA)},${locManager.getString(StringKeyExport.EXPORT_PADA)},Retrograde,Speed")

            chart.planetPositions.forEach { pos ->
                csvBuilder.appendLine(
                    "${pos.planet.getLocalizedName(locManager.currentLanguage)},${pos.longitude},${pos.sign.getLocalizedName(locManager.currentLanguage)}," +
                            "${pos.longitude % 30.0},${pos.house},${pos.nakshatra.getLocalizedName(locManager.currentLanguage)}," +
                            "${pos.nakshatraPada},${pos.isRetrograde},${pos.speed}"
                )
            }

            csvBuilder.appendLine()
            csvBuilder.appendLine(locManager.getString(StringKeyAnalysis.EXPORT_HOUSE_CUSPS))
            csvBuilder.appendLine("${locManager.getString(StringKeyExport.EXPORT_HOUSE)},Cusp,${locManager.getString(StringKeyExport.EXPORT_SIGN)}")

            chart.houseCusps.forEachIndexed { index, cusp ->
                csvBuilder.appendLine("${index + 1},$cusp,${ZodiacSign.fromLongitude(cusp).getLocalizedName(locManager.currentLanguage)}")
            }

            csvBuilder.appendLine()
            csvBuilder.appendLine(locManager.getString(StringKeyAnalysis.EXPORT_SHADBALA_ANALYSIS))
            csvBuilder.appendLine("${locManager.getString(StringKeyExport.EXPORT_PLANET)},TotalRupas,RequiredRupas,Percentage,SthanaBala,DigBala,KalaBala,ChestaBala,NaisargikaBala,DrikBala")

            val shadbala = ShadbalaCalculator.calculateShadbala(context, chart)
            shadbala.planetaryStrengths.forEach { (planet, strength) ->
                csvBuilder.appendLine(
                    "${planet.getLocalizedName(locManager.currentLanguage)},${strength.totalRupas},${strength.requiredRupas}," +
                            "${strength.percentageOfRequired},${strength.sthanaBala.total},${strength.digBala}," +
                            "${strength.kalaBala.total},${strength.chestaBala},${strength.naisargikaBala},${strength.drikBala}"
                )
            }

            csvBuilder.appendLine()
            csvBuilder.appendLine(locManager.getString(StringKeyAnalysis.EXPORT_SARVASHTAKAVARGA))
            csvBuilder.append(locManager.getString(StringKeyAnalysis.EXPORT_SIGN))
            ZodiacSign.entries.forEach { csvBuilder.append(",${it.abbreviation}") }
            csvBuilder.appendLine()

            val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
            csvBuilder.append("SAV")
            ZodiacSign.entries.forEach { sign ->
                csvBuilder.append(",${ashtakavarga.sarvashtakavarga.getBindusForSign(sign)}")
            }
            csvBuilder.appendLine()

            csvBuilder.appendLine()
            csvBuilder.appendLine(locManager.getString(StringKeyAnalysis.EXPORT_BHINNASHTAKAVARGA))
            csvBuilder.append(locManager.getString(StringKeyExport.EXPORT_PLANET))
            ZodiacSign.entries.forEach { csvBuilder.append(",${it.abbreviation}") }
            csvBuilder.appendLine(",${locManager.getString(StringKeyAnalysis.ASHTAK_TOTAL)}")

            ashtakavarga.bhinnashtakavarga.forEach { (planet, bav) ->
                csvBuilder.append(planet.symbol)
                ZodiacSign.entries.forEach { sign ->
                    csvBuilder.append(",${bav.getBindusForSign(sign)}")
                }
                csvBuilder.appendLine(",${bav.totalBindus}")
            }

            csvBuilder.appendLine()
            csvBuilder.appendLine(locManager.getString(StringKeyAnalysis.EXPORT_YOGA_ANALYSIS))
            csvBuilder.appendLine("Name,Category,${locManager.getString(StringKeyAnalysis.TRANSIT_PLANETS_COUNT)},Strength,StrengthPercentage,IsAuspicious")

            val yogaAnalysis = YogaCalculator.calculateYogas(chart)
            yogaAnalysis.allYogas.forEach { yoga ->
                val planets = yoga.planets.joinToString(";") { it.getLocalizedName(locManager.currentLanguage) }
                csvBuilder.appendLine(
                    "\"${yoga.name}\",${yoga.category.displayName},\"$planets\"," +
                            "${yoga.strength.displayName},${yoga.strengthPercentage},${yoga.isAuspicious}"
                )
            }

            // Save to file
            val fileName = "JyotishSakha_${chart.birthData.name.replace(" ", "_")}_${dateFormatter.format(Date())}.csv"
            val path = saveCsvFile(csvBuilder.toString(), fileName)

            ExportResult.Success(path, ExportFormat.CSV)
        } catch (e: Exception) {
            ExportResult.Error("Failed to export CSV: ${e.message}")
        }
    }

    private fun saveCsvFile(content: String, fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/JyotishSakha")
            }

            val uri = context.contentResolver.insert(
                MediaStore.Files.getContentUri("external"),
                contentValues
            ) ?: throw Exception("Failed to create file")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(content.toByteArray())
            }

            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val appDocsDir = File(documentsDir, "JyotishSakha")
            if (!appDocsDir.exists()) appDocsDir.mkdirs()

            val file = File(appDocsDir, fileName)
            FileWriter(file).use { writer ->
                writer.write(content)
            }

            file.absolutePath
        }
    }

    // ==================== IMAGE EXPORT ====================

    /**
     * Export chart as image with optional watermark
     */
    suspend fun exportToImage(
        chart: VedicChart,
        options: ImageExportOptions = ImageExportOptions(),
        density: Density
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            var bitmap = chartRenderer.createChartBitmap(chart, options.width, options.height, density)

            if (options.addWatermark) {
                bitmap = addWatermark(bitmap, options.watermarkText)
            }

            if (options.includeTitle) {
                bitmap = addTitle(bitmap, chart)
            }

            val fileName = "JyotishSakha_${chart.birthData.name.replace(" ", "_")}_${dateFormatter.format(Date())}.png"
            val path = saveImageFile(bitmap, fileName)

            ExportResult.Success(path, ExportFormat.PNG)
        } catch (e: Exception) {
            ExportResult.Error("Failed to export image: ${e.message}")
        }
    }

    private fun addWatermark(bitmap: Bitmap, watermarkText: String): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)

        // Extract RGB components from COLOR_PRIMARY for consistent branding
        val r = (COLOR_PRIMARY shr 16) and 0xFF
        val g = (COLOR_PRIMARY shr 8) and 0xFF
        val b = COLOR_PRIMARY and 0xFF

        val paint = Paint().apply {
            color = Color.argb(WATERMARK_ALPHA, r, g, b)
            textSize = bitmap.width / 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
            isSubpixelText = true
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.05f
        }

        // Diagonal watermark - more subtle positioning
        canvas.save()
        canvas.rotate(-25f, bitmap.width / 2f, bitmap.height / 2f)
        canvas.drawText(watermarkText, bitmap.width / 2f, bitmap.height / 2f, paint)
        canvas.restore()

        return result
    }

    private fun addTitle(bitmap: Bitmap, chart: VedicChart): Bitmap {
        val scale = bitmap.width / 2048f // Scale based on standard export size
        val titleHeight = (100 * scale).coerceAtLeast(60f).toInt()
        val padding = (16 * scale).coerceAtLeast(8f)

        val result = Bitmap.createBitmap(bitmap.width, bitmap.height + titleHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Draw full background
        val bgPaint = Paint().apply {
            color = COLOR_BACKGROUND
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), (bitmap.height + titleHeight).toFloat(), bgPaint)

        // Draw title area with accent bar
        val titleBgPaint = Paint().apply {
            color = COLOR_CARD_BG
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), titleHeight.toFloat(), titleBgPaint)

        // Gold accent bar at top
        val accentPaint = Paint().apply {
            color = COLOR_ACCENT
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), (4 * scale).coerceAtLeast(2f), accentPaint)

        // Draw name - larger, centered, professional color
        val nameTextSize = (32 * scale).coerceAtLeast(18f)
        val textPaint = Paint().apply {
            color = COLOR_PRIMARY
            textSize = nameTextSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
            isSubpixelText = true
            textAlign = Paint.Align.CENTER
        }

        // Handle empty or blank names gracefully
        val displayName = chart.birthData.name.takeIf { it.isNotBlank() } ?: locManager.getString(StringKeyAnalysis.CHART_LAGNA)
        val nameY = titleHeight * 0.42f
        canvas.drawText(displayName, bitmap.width / 2f, nameY, textPaint)

        // Draw subtitle with date/location
        val subtitleTextSize = (18 * scale).coerceAtLeast(11f)
        textPaint.textSize = subtitleTextSize
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textPaint.color = COLOR_TEXT_MUTED

        val dateStr = try {
            chart.birthData.dateTime.toLocalDate().toString()
        } catch (_: Exception) {
            ""
        }
        val timeStr = try {
            chart.birthData.dateTime.toLocalTime().toString()
        } catch (_: Exception) {
            ""
        }
        val locationStr = chart.birthData.location.takeIf { it.isNotBlank() } ?: ""

        val subtitle = listOfNotNull(
            dateStr.takeIf { it.isNotBlank() },
            timeStr.takeIf { it.isNotBlank() },
            locationStr.takeIf { it.isNotBlank() }
        ).joinToString(" | ")

        val subtitleY = titleHeight * 0.75f
        canvas.drawText(subtitle, bitmap.width / 2f, subtitleY, textPaint)

        // Draw separator line
        val linePaint = Paint().apply {
            color = COLOR_BORDER
            strokeWidth = (1 * scale).coerceAtLeast(0.5f)
            style = Paint.Style.STROKE
        }
        canvas.drawLine(padding, titleHeight.toFloat() - 1f, bitmap.width - padding, titleHeight.toFloat() - 1f, linePaint)

        // Draw chart below title
        canvas.drawBitmap(bitmap, 0f, titleHeight.toFloat(), null)

        return result
    }

    private fun saveImageFile(bitmap: Bitmap, fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/JyotishSakha")
            }

            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: throw Exception("Failed to create file")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }

            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val appDocsDir = File(picturesDir, "JyotishSakha")
            if (!appDocsDir.exists()) appDocsDir.mkdirs()

            val file = File(appDocsDir, fileName)
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }

            file.absolutePath
        }
    }

    // ==================== TEXT REPORT EXPORT ====================

    /**
     * Export interpretive text report
     */
    suspend fun exportToText(chart: VedicChart): ExportResult = withContext(Dispatchers.IO) {
        try {
            val report = buildString {
                appendLine("═══════════════════════════════════════════════════════════════════════════════")
                appendLine("                         ${locManager.getString(StringKeyAnalysis.EXPORT_VEDIC_REPORT)}")
                appendLine("                              ${locManager.getString(StringKeyAnalysis.EXPORT_GENERATED_BY_SHORT)}")
                appendLine("═══════════════════════════════════════════════════════════════════════════════")
                appendLine()
                appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_GENERATED)}: ${displayDateFormatter.format(Date())}")
                appendLine()

                // Birth Information
                appendLine(locManager.getString(StringKeyAnalysis.EXPORT_BIRTH_INFO))
                appendLine("─────────────────────────────────────────────────────────────────────────────")
                appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_NAME)} ${chart.birthData.name}")
                appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_DATE_TIME)} ${chart.birthData.dateTime}")
                appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_LOCATION)} ${chart.birthData.location}")
                appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_COORDINATES)} ${formatCoordinate(chart.birthData.latitude.toDouble(), true)}, ${formatCoordinate(chart.birthData.longitude.toDouble(), false)}")
                appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_TIMEZONE)}: ${chart.birthData.timezone}")
                appendLine()

                // Chart Summary
                appendLine(locManager.getString(StringKeyAnalysis.EXPORT_CHART_SUMMARY))
                appendLine("─────────────────────────────────────────────────────────────────────────────")
                val ascSign = ZodiacSign.fromLongitude(chart.ascendant)
                val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
                val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }

                appendLine("${locManager.getString(StringKeyAnalysis.CHART_ASCENDANT_LAGNA)}: ${ascSign.getLocalizedName(locManager.currentLanguage)}")
                moonPos?.let { appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_MOON_SIGN)}: ${it.sign.getLocalizedName(locManager.currentLanguage)}") }
                sunPos?.let { appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_SUN_SIGN)}: ${it.sign.getLocalizedName(locManager.currentLanguage)}") }
                moonPos?.let { appendLine("${locManager.getString(StringKeyAnalysis.EXPORT_BIRTH_NAKSHATRA)}: ${it.nakshatra.getLocalizedName(locManager.currentLanguage)} (${locManager.getString(StringKeyAnalysis.PANCHANGA_PADA)} ${it.nakshatraPada})") }
                appendLine()

                // Planetary Positions
                append(chart.toPlainText())
                appendLine()

                // Yogas
                val yogaAnalysis = YogaCalculator.calculateYogas(chart)
                append(yogaAnalysis.toPlainText())
                appendLine()

                // Shadbala Summary
                val shadbala = ShadbalaCalculator.calculateShadbala(context, chart)
                append(shadbala.getSummaryInterpretation(locManager.language.value))
                appendLine()

                // Ashtakavarga Summary
                val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
                append(ashtakavarga.toPlainText())
                appendLine()

                // Footer
                appendLine("═══════════════════════════════════════════════════════════════════════════════")
                appendLine("                    ${locManager.getString(StringKeyAnalysis.EXPORT_GENERATED_BY_SHORT)}")
                appendLine("                  ${locManager.getString(StringKeyAnalysis.EXPORT_ULTRA_PRECISION)}")
                appendLine("                  ${locManager.getString(StringKeyAnalysis.EXPORT_CALC_ENGINE)}")
                appendLine("═══════════════════════════════════════════════════════════════════════════════")
            }

            val fileName = "JyotishSakha_${chart.birthData.name.replace(" ", "_")}_${dateFormatter.format(Date())}.txt"
            val path = saveTextFile(report, fileName)

            ExportResult.Success(path, ExportFormat.TEXT)
        } catch (e: Exception) {
            ExportResult.Error("Failed to export text report: ${e.message}")
        }
    }

    private fun saveTextFile(content: String, fileName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/JyotishSakha")
            }

            val uri = context.contentResolver.insert(
                MediaStore.Files.getContentUri("external"),
                contentValues
            ) ?: throw Exception("Failed to create file")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(content.toByteArray())
            }

            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val appDocsDir = File(documentsDir, "JyotishSakha")
            if (!appDocsDir.exists()) appDocsDir.mkdirs()

            val file = File(appDocsDir, fileName)
            FileWriter(file).use { writer ->
                writer.write(content)
            }

            file.absolutePath
        }
    }

    // ==================== HELPER FUNCTIONS ====================

    private fun formatCoordinate(value: Double, isLatitude: Boolean): String {
        val language = locManager.currentLanguage
        val abs = kotlin.math.abs(value)
        val degrees = abs.toInt()
        val minutes = ((abs - degrees) * 60).toInt()
        val seconds = ((((abs - degrees) * 60) - minutes) * 60).toInt()
        val direction = if (isLatitude) {
            if (value >= 0) locManager.getString(StringKeyUIExtra.DIR_N) else locManager.getString(StringKeyUIExtra.DIR_S)
        } else {
            if (value >= 0) locManager.getString(StringKeyUIExtra.DIR_E) else locManager.getString(StringKeyUIExtra.DIR_W)
        }

        val degSign = locManager.getString(StringKeyUIExtra.DEGREE)
        val minSign = locManager.getString(StringKeyUIExtra.ARC_MINUTE)
        val secSign = locManager.getString(StringKeyUIExtra.ARC_SECOND)

        val result = "$degrees$degSign $minutes$minSign $seconds$secSign $direction"
        return if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(result) else result
    }

    private fun formatDegree(degree: Double): String {
        val language = locManager.currentLanguage
        val normalizedDegree = (degree % 360.0 + 360.0) % 360.0
        val deg = normalizedDegree.toInt()
        val min = ((normalizedDegree - deg) * 60).toInt()
        val sec = ((((normalizedDegree - deg) * 60) - min) * 60).toInt()

        val degSign = locManager.getString(StringKeyUIExtra.DEGREE)
        val minSign = locManager.getString(StringKeyUIExtra.ARC_MINUTE)
        val secSign = locManager.getString(StringKeyUIExtra.ARC_SECOND)

        val result = "$deg$degSign $min$minSign $sec$secSign"
        return if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(result) else result
    }

    private fun isExalted(planet: Planet, sign: ZodiacSign): Boolean {
        return when (planet) {
            Planet.SUN -> sign == ZodiacSign.ARIES
            Planet.MOON -> sign == ZodiacSign.TAURUS
            Planet.MARS -> sign == ZodiacSign.CAPRICORN
            Planet.MERCURY -> sign == ZodiacSign.VIRGO
            Planet.JUPITER -> sign == ZodiacSign.CANCER
            Planet.VENUS -> sign == ZodiacSign.PISCES
            Planet.SATURN -> sign == ZodiacSign.LIBRA
            else -> false
        }
    }

    private fun isDebilitated(planet: Planet, sign: ZodiacSign): Boolean {
        return when (planet) {
            Planet.SUN -> sign == ZodiacSign.LIBRA
            Planet.MOON -> sign == ZodiacSign.SCORPIO
            Planet.MARS -> sign == ZodiacSign.CANCER
            Planet.MERCURY -> sign == ZodiacSign.PISCES
            Planet.JUPITER -> sign == ZodiacSign.CAPRICORN
            Planet.VENUS -> sign == ZodiacSign.VIRGO
            Planet.SATURN -> sign == ZodiacSign.ARIES
            else -> false
        }
    }
}

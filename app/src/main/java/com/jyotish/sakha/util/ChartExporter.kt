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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.jyotish.sakha.data.localization.LocalizationManager
import androidx.core.content.res.ResourcesCompat
import com.jyotish.sakha.R
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyExport
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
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
import com.jyotish.sakha.ui.chart.ChartColorConfig
import com.jyotish.sakha.ui.chart.ChartRenderer
import com.jyotish.sakha.util.pdf.PdfReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.io.FileOutputStream
import java.io.FileWriter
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

    /** The app's own structural family, so an export is set in the app's voice. */
    private val grotesk: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk_regular) }.getOrNull()
            ?: Typeface.SANS_SERIF
    }
    private val groteskSemi: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk_semibold) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    companion object {
        private const val PDF_PAGE_WIDTH = 595 // A4 width in points (72 dpi)
        private const val PDF_PAGE_HEIGHT = 842 // A4 height in points
        private const val PDF_MARGIN = 36
        private const val PDF_MARGIN_TOP = 48
        private const val PDF_MARGIN_BOTTOM = 36
        // Chart display sizes in PDF (in points)
        private const val CHART_DISPLAY_SIZE = 260 // Display size for main chart
        private const val NAVAMSA_DISPLAY_SIZE = 200 // Display size for Navamsa
        private const val WATERMARK_TEXT = "JyotishSakha"
        private const val WATERMARK_ALPHA = 80

        private val dateFormatter = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
        private val displayDateFormatter = SimpleDateFormat("MMMM dd, yyyy 'at' hh:mm a", Locale.US)

        // Exports are monochrome. The old warm-brown-and-gold palette read as
        // a certificate on screen and as four shades of grey on the printer
        // most of these files end up on; the ink ramp below is the app's own
        // light theme with the chroma taken out, so a shared chart and a
        // printed one are the same object.
        private val INK = Color.rgb(0x14, 0x14, 0x14)
        private val INK_MUTED = Color.rgb(0x7A, 0x7A, 0x88)
        private val PAPER = Color.WHITE
        private val PAPER_LINE = Color.rgb(0xE5, 0xE5, 0xEB)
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
     * The exported report.
     *
     * Everything about how a page looks lives in [PdfReport]; everything here
     * is about what goes on it and in what order. Each section writes into a
     * flowing sheet rather than onto a page of its own, so a chart with three
     * yogas does not print seven blank inches and a chart with thirty does
     * not silently lose the last twenty.
     */
    suspend fun exportToPdf(
        chart: VedicChart,
        options: PdfExportOptions = PdfExportOptions(),
        density: Density
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val document = PdfDocument()
            val report = PdfReport(
                appContext = context,
                document = document,
                pageWidth = options.pageSize.width,
                pageHeight = options.pageSize.height,
                subject = chart.birthData.name,
                footerNote = locManager.getString(StringKeyAnalysis.EXPORT_GENERATED_BY),
                pageLabel = { page -> locManager.getString(StringKeyAnalysis.EXPORT_PAGE, page) }
            )

            report.open()
            writeMasthead(report, chart)
            writeCharts(report, chart, options, density)
            writeSummary(report, chart)

            if (options.includePlanetaryPositions) writePositions(report, chart)
            if (options.includeYogas) writeYogas(report, chart)
            if (options.includeAspects) writeAspects(report, chart)
            if (options.includeShadbala) writeShadbala(report, chart)
            if (options.includeAshtakavarga) writeAshtakavarga(report, chart)
            if (options.includeDashas) writeDashas(report, chart)
            if (options.includeNakshatraAnalysis) writeNakshatras(report, chart)
            if (options.includeDoshaAnalysis) writeDoshas(report, chart)
            if (options.includePredictions) writePredictions(report, chart)
            if (options.includeRemedies) writeRemedies(report, chart)

            report.finish()

            val fileName = "JyotishSakha_${chart.birthData.name.replace(" ", "_")}_${dateFormatter.format(Date())}.pdf"
            val path = saveDocument(document, fileName)

            document.close()

            ExportResult.Success(path, ExportFormat.PDF)
        } catch (e: Exception) {
            ExportResult.Error("Failed to export PDF: ${e.message}")
        }
    }

    /** Devanagari digits when the report is being read in Nepali. */
    private fun digits(value: String): String =
        if (locManager.currentLanguage == Language.NEPALI) {
            BikramSambatConverter.toNepaliNumerals(value)
        } else {
            value
        }

    private fun digits(value: Int): String = digits(value.toString())

    private fun signName(sign: ZodiacSign): String = sign.getLocalizedName(locManager.currentLanguage)

    private fun planetName(planet: Planet): String = planet.getLocalizedName(locManager.currentLanguage)

    // ---- page one ---------------------------------------------------------

    private fun writeMasthead(report: PdfReport, chart: VedicChart) {
        val birth = chart.birthData
        report.masthead(
            eyebrow = locManager.getString(StringKeyAnalysis.EXPORT_VEDIC_REPORT),
            name = birth.name,
            lines = listOf(
                digits("${birth.dateTime.toLocalDate()}  ${birth.dateTime.toLocalTime()}"),
                birth.location,
                digits(
                    "${formatCoordinate(birth.latitude.toDouble(), true)}  " +
                        "${formatCoordinate(birth.longitude.toDouble(), false)}  " +
                        "${locManager.getString(StringKeyExport.EXPORT_TIMEZONE)} ${birth.timezone}"
                )
            )
        )
    }

    private fun writeCharts(
        report: PdfReport,
        chart: VedicChart,
        options: PdfExportOptions,
        density: Density
    ) {
        if (!options.includeChart) return

        val withNavamsa = options.includeNavamsa
        val totalWidth =
            if (withNavamsa) CHART_DISPLAY_SIZE + NAVAMSA_DISPLAY_SIZE + 26f else CHART_DISPLAY_SIZE.toFloat()
        val startX = report.left + (report.contentWidth - totalWidth) / 2f

        report.ensure(CHART_DISPLAY_SIZE + 26f)

        report.label(locManager.getString(StringKeyAnalysis.CHART_RASHI), startX)
        if (withNavamsa) {
            report.label(
                locManager.getString(StringKeyAnalysis.CHART_NAVAMSA),
                startX + CHART_DISPLAY_SIZE + 26f
            )
        }
        report.space(10f)

        val top = report.y
        val drawScope = CanvasDrawScope()
        val canvasWrapper = androidx.compose.ui.graphics.Canvas(report.canvas)
        drawScope.draw(
            density,
            LayoutDirection.Ltr,
            canvasWrapper,
            Size(options.pageSize.width.toFloat(), options.pageSize.height.toFloat())
        ) {
            translate(left = startX, top = top) {
                chartRenderer.drawNorthIndianChart(
                    this,
                    chart,
                    CHART_DISPLAY_SIZE.toFloat(),
                    language = locManager.currentLanguage
                )
            }
            if (withNavamsa) {
                val navamsa = DivisionalChartCalculator.calculateNavamsa(chart)
                val navamsaY = top + (CHART_DISPLAY_SIZE - NAVAMSA_DISPLAY_SIZE) / 2f
                translate(left = startX + CHART_DISPLAY_SIZE + 26f, top = navamsaY) {
                    chartRenderer.drawDivisionalChart(
                        this,
                        navamsa.planetPositions,
                        navamsa.ascendantLongitude,
                        NAVAMSA_DISPLAY_SIZE.toFloat(),
                        locManager.getString(StringKeyAnalysis.CHART_NAVAMSA),
                        chart,
                        language = locManager.currentLanguage
                    )
                }
            }
        }

        report.space(CHART_DISPLAY_SIZE + 6f)
    }

    private fun writeSummary(report: PdfReport, chart: VedicChart) {
        val ascendant = ZodiacSign.fromLongitude(chart.ascendant)
        val moon = chart.planetPositions.find { it.planet == Planet.MOON }
        val sun = chart.planetPositions.find { it.planet == Planet.SUN }
        val houseShort = locManager.getString(StringKeyUIExtra.HOUSE_PREFIX_SHORT)

        report.section(locManager.getString(StringKeyAnalysis.EXPORT_CHART_SUMMARY))
        report.figures(
            items = listOf(
                locManager.getString(StringKeyAnalysis.CHART_ASCENDANT_LAGNA) to signName(ascendant),
                locManager.getString(StringKeyAnalysis.EXPORT_MOON_SIGN) to
                    (moon?.let { signName(it.sign) } ?: ""),
                locManager.getString(StringKeyAnalysis.EXPORT_SUN_SIGN) to
                    (sun?.let { signName(it.sign) } ?: ""),
                locManager.getString(StringKeyAnalysis.EXPORT_BIRTH_NAKSHATRA) to
                    (moon?.nakshatra?.getLocalizedName(locManager.currentLanguage) ?: "")
            ),
            meta = listOf(
                digits(formatDegree(chart.ascendant)),
                moon?.let { digits(formatDegree(it.longitude)) } ?: "",
                sun?.let { digits(formatDegree(it.longitude)) } ?: "",
                moon?.let {
                    "${locManager.getString(StringKeyExport.EXPORT_PADA)} ${digits(it.nakshatraPada)}, " +
                        "$houseShort${digits(it.house)}"
                } ?: ""
            )
        )
    }

    // ---- positions --------------------------------------------------------

    private fun writePositions(report: PdfReport, chart: VedicChart) {
        report.section(locManager.getString(StringKeyAnalysis.EXPORT_PLANETARY_POSITIONS), breakPage = true)

        val widths = report.columns(0.15f, 0.15f, 0.16f, 0.19f, 0.07f, 0.07f, 0.21f)
        val rightAligned = setOf(4, 5)
        report.tableHead(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
                locManager.getString(StringKeyAnalysis.EXPORT_SIGN),
                locManager.getString(StringKeyAnalysis.EXPORT_DEGREE),
                locManager.getString(StringKeyAnalysis.EXPORT_NAKSHATRA),
                locManager.getString(StringKeyAnalysis.EXPORT_PADA),
                locManager.getString(StringKeyAnalysis.EXPORT_HOUSE),
                locManager.getString(StringKeyAnalysis.EXPORT_STATUS)
            ),
            widths,
            rightAligned
        )

        chart.planetPositions.forEach { position ->
            val exalted = isExalted(position.planet, position.sign)
            val debilitated = isDebilitated(position.planet, position.sign)
            val status = buildList {
                if (position.isRetrograde) add(locManager.getString(StringKeyMatch.PLANETARY_STATUS_RETROGRADE))
                if (exalted) add(locManager.getString(StringKeyMatch.PLANETARY_STATUS_EXALTED))
                if (debilitated) add(locManager.getString(StringKeyMatch.PLANETARY_STATUS_DEBILITATED))
            }.joinToString(", ")

            report.tableRow(
                listOf(
                    planetName(position.planet),
                    signName(position.sign),
                    digits(position.formattedDegree),
                    position.nakshatra.getLocalizedName(locManager.currentLanguage),
                    digits(position.nakshatraPada),
                    digits(position.house),
                    status
                ),
                widths,
                rightAligned
            )
        }

        report.space(10f)
        report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_ASTRONOMICAL_DATA))
        report.facts(
            listOf(
                locManager.getString(StringKeyAnalysis.CHART_JULIAN_DAY) to
                    digits(String.format(Locale.US, "%.6f", chart.julianDay)),
                locManager.getString(StringKeyAnalysis.CHART_AYANAMSA) to
                    "${chart.ayanamsaName} ${digits(formatDegree(chart.ayanamsa))}",
                locManager.getString(StringKeyAnalysis.CHART_ASCENDANT_LAGNA) to
                    "${signName(ZodiacSign.fromLongitude(chart.ascendant))} ${digits(formatDegree(chart.ascendant))}",
                locManager.getString(StringKeyAnalysis.CHART_MIDHEAVEN) to
                    "${signName(ZodiacSign.fromLongitude(chart.midheaven))} ${digits(formatDegree(chart.midheaven))}",
                locManager.getString(StringKeyAnalysis.CHART_HOUSE_SYSTEM) to chart.houseSystem.displayName
            ),
            columns = 2,
            labelWidth = 96f
        )

        report.space(12f)
        report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_HOUSE_CUSPS))
        val housePrefix = locManager.getString(StringKeyUIExtra.HOUSE_PREFIX_SHORT)
        report.facts(
            chart.houseCusps.mapIndexed { index, cusp ->
                "$housePrefix${digits(index + 1)}" to
                    "${ZodiacSign.fromLongitude(cusp).abbreviation} ${digits(formatDegree(cusp % 30.0))}"
            },
            columns = 4,
            labelWidth = 26f
        )
    }

    // ---- yogas ------------------------------------------------------------

    private fun writeYogas(report: PdfReport, chart: VedicChart) {
        val shadbala = runCatching { ShadbalaCalculator.calculateShadbala(context, chart) }.getOrNull()
        val analysis = YogaCalculator.calculateYogas(chart, shadbala)
        report.section(locManager.getString(StringKeyAnalysis.EXPORT_YOGA_ANALYSIS), breakPage = true)

        report.figures(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_TOTAL_YOGAS) to digits(analysis.allYogas.size),
                locManager.getString(StringKeyExport.EXPORT_YOGA_AUSPICIOUS) to
                    digits(analysis.allYogas.count { it.isAuspicious }),
                locManager.getString(StringKeyExport.EXPORT_YOGA_CHALLENGING) to
                    digits(analysis.negativeYogas.size),
                locManager.getString(StringKeyAnalysis.EXPORT_OVERALL_YOGA_STRENGTH) to
                    digits(String.format(Locale.US, "%.0f%%", analysis.overallYogaStrength))
            )
        )

        val strongest = analysis.allYogas
            .filter { it.isAuspicious }
            .sortedByDescending { it.strengthPercentage }
            .take(10)

        if (strongest.isNotEmpty()) {
            report.space(14f)
            report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_KEY_YOGAS))
            strongest.forEach { yoga ->
                report.space(4f)
                report.entry(yoga.name, yoga.planets.joinToString(", ") { planetName(it) })
                report.prose(yoga.description)
                report.space(2f)
            }
        }

        if (analysis.negativeYogas.isNotEmpty()) {
            report.space(14f)
            report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_CHALLENGING_YOGAS))
            analysis.negativeYogas.take(5).forEach { yoga ->
                report.space(4f)
                report.entry(yoga.name, yoga.planets.joinToString(", ") { planetName(it) })
                report.prose(yoga.description)
                yoga.cancellationFactors.firstOrNull()?.let { factor ->
                    report.prose(
                        "${locManager.getString(StringKeyAnalysis.EXPORT_MITIGATED_BY)} $factor",
                        color = PdfReport.MUTED
                    )
                }
                report.space(2f)
            }
        }
    }

    // ---- aspects ----------------------------------------------------------

    private fun writeAspects(report: PdfReport, chart: VedicChart) {
        val matrix = AspectCalculator.calculateAspectMatrix(chart)
        val significant = matrix.aspects
            .filter { it.drishtiBala > 0.5 }
            .sortedByDescending { it.drishtiBala }
            .take(16)
        if (significant.isEmpty()) return

        report.section(locManager.getString(StringKeyAnalysis.EXPORT_PLANETARY_ASPECTS))

        val widths = report.columns(0.22f, 0.26f, 0.22f, 0.14f, 0.16f)
        val rightAligned = setOf(3)
        report.tableHead(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
                locManager.getString(StringKeyExport.EXPORT_ASPECT),
                locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
                locManager.getString(StringKeyExport.EXPORT_ORB),
                locManager.getString(StringKeyAnalysis.EXPORT_STATUS)
            ),
            widths,
            rightAligned
        )

        significant.forEach { aspect ->
            report.tableRow(
                listOf(
                    planetName(aspect.aspectingPlanet),
                    aspect.aspectType.displayName,
                    planetName(aspect.aspectedPlanet),
                    digits(String.format(Locale.US, "%.1f°", aspect.exactOrb)),
                    if (aspect.isApplying) {
                        locManager.getString(StringKeyAnalysis.TRANSIT_APPLYING)
                    } else {
                        locManager.getString(StringKeyAnalysis.TRANSIT_SEPARATING)
                    }
                ),
                widths,
                rightAligned
            )
        }
    }

    // ---- shadbala ---------------------------------------------------------

    private fun writeShadbala(report: PdfReport, chart: VedicChart) {
        val shadbala = ShadbalaCalculator.calculateShadbala(context, chart)
        report.section(locManager.getString(StringKeyAnalysis.EXPORT_SHADBALA_ANALYSIS), breakPage = true)

        report.figures(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_OVERALL_CHART_STRENGTH) to
                    digits(String.format(Locale.US, "%.0f%%", shadbala.overallStrengthScore)),
                locManager.getString(StringKeyAnalysis.EXPORT_STRONGEST_PLANET) to
                    planetName(shadbala.strongestPlanet),
                locManager.getString(StringKeyAnalysis.EXPORT_WEAKEST_PLANET) to
                    planetName(shadbala.weakestPlanet)
            )
        )

        report.space(14f)
        val widths = report.columns(0.18f, 0.22f, 0.10f, 0.20f, 0.30f)
        val rightAligned = setOf(2)
        report.tableHead(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
                "",
                locManager.getString(StringKeyAnalysis.EXPORT_PERCENT),
                locManager.getString(StringKeyAnalysis.EXPORT_TOTAL_RUPAS),
                locManager.getString(StringKeyAnalysis.EXPORT_RATING)
            ),
            widths,
            rightAligned
        )

        shadbala.getPlanetsByStrength().forEach { planetStrength ->
            val baseline = report.y
            report.tableRow(
                listOf(
                    planetName(planetStrength.planet),
                    "",
                    digits(String.format(Locale.US, "%.0f%%", planetStrength.percentageOfRequired)),
                    digits(
                        String.format(
                            Locale.US,
                            "%.2f / %.2f",
                            planetStrength.totalRupas,
                            planetStrength.requiredRupas
                        )
                    ),
                    planetStrength.strengthRating.getLocalizedName(locManager.currentLanguage)
                ),
                widths,
                rightAligned
            )
            report.meter(
                fraction = (planetStrength.percentageOfRequired / 100.0).toFloat(),
                x = report.left + widths[0],
                width = widths[1] - 10f,
                baseline = baseline
            )
        }

        val strongest = shadbala.planetaryStrengths[shadbala.strongestPlanet] ?: return
        report.space(14f)
        report.subhead(
            "${planetName(strongest.planet)} ${locManager.getString(StringKeyAnalysis.EXPORT_STRENGTH_BREAKDOWN)}"
        )
        val virupas = locManager.getString(StringKeyAnalysis.EXPORT_VIRUPAS)
        report.facts(
            listOf(
                locManager.getString(StringKeyAnalysis.DIALOG_STHANA_BALA) to strongest.sthanaBala.total,
                locManager.getString(StringKeyAnalysis.DIALOG_DIG_BALA) to strongest.digBala,
                locManager.getString(StringKeyAnalysis.DIALOG_KALA_BALA) to strongest.kalaBala.total,
                locManager.getString(StringKeyAnalysis.DIALOG_CHESTA_BALA) to strongest.chestaBala,
                locManager.getString(StringKeyAnalysis.DIALOG_NAISARGIKA_BALA) to strongest.naisargikaBala,
                locManager.getString(StringKeyAnalysis.DIALOG_DRIK_BALA) to strongest.drikBala
            ).map { (label, value) ->
                label to "${digits(String.format(Locale.US, "%.1f", value))} $virupas"
            },
            columns = 2,
            labelWidth = 108f
        )
    }

    // ---- ashtakavarga -----------------------------------------------------

    private fun writeAshtakavarga(report: PdfReport, chart: VedicChart) {
        val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
        report.section(locManager.getString(StringKeyAnalysis.EXPORT_ASHTAKAVARGA_ANALYSIS), breakPage = true)

        val signs = ZodiacSign.entries
        val signHeaders = signs.map { it.abbreviation }

        report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_SARVASHTAKAVARGA))
        report.grid(
            headers = signHeaders,
            rows = listOf(
                locManager.getString(StringKeyAnalysis.ASHTAK_SAV_ABBR) to
                    signs.map { digits(ashtakavarga.sarvashtakavarga.getBindusForSign(it)) }
            ),
            totals = listOf(digits(signs.sumOf { ashtakavarga.sarvashtakavarga.getBindusForSign(it) })),
            totalHeader = locManager.getString(StringKeyAnalysis.ASHTAK_TOTAL)
        )

        report.space(16f)
        report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_BHINNASHTAKAVARGA))
        val bav = ashtakavarga.bhinnashtakavarga.entries.toList()
        report.grid(
            headers = signHeaders,
            rows = bav.map { (planet, values) ->
                planet.getLocalizedAbbr(locManager.currentLanguage) to
                    signs.map { digits(values.getBindusForSign(it)) }
            },
            totals = bav.map { digits(it.value.totalBindus) },
            totalHeader = locManager.getString(StringKeyAnalysis.ASHTAK_TOTAL)
        )

        report.space(16f)
        report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_TRANSIT_GUIDE))
        listOf(
            StringKeyAnalysis.EXPORT_SAV_EXCELLENT,
            StringKeyAnalysis.EXPORT_SAV_GOOD,
            StringKeyAnalysis.EXPORT_SAV_AVERAGE,
            StringKeyAnalysis.EXPORT_SAV_CHALLENGING,
            StringKeyAnalysis.EXPORT_BAV_EXCELLENT,
            StringKeyAnalysis.EXPORT_BAV_GOOD,
            StringKeyAnalysis.EXPORT_BAV_AVERAGE,
            StringKeyAnalysis.EXPORT_BAV_CHALLENGING
        ).forEach { key ->
            report.prose(digits(locManager.getString(key)))
        }
    }

    // ---- dashas -----------------------------------------------------------

    private fun writeDashas(report: PdfReport, chart: VedicChart) {
        val timeline = DashaCalculator.calculateDashaTimeline(chart)
        val asOf = timeline.nowInTimelineZone()
        report.section(locManager.getString(StringKeyExport.EXPORT_DASHA_TIMELINE), breakPage = true)

        val current = timeline.currentMahadasha
        if (current != null) {
            val years = locManager.getString(StringKeyMatch.MISC_YEARS)
            report.figures(
                items = listOf(
                    locManager.getString(StringKey.DASHA_MAHADASHA) to planetName(current.planet),
                    locManager.getString(StringKey.DASHA_ANTARDASHA) to
                        (timeline.currentAntardasha?.let { planetName(it.planet) } ?: ""),
                    locManager.getString(StringKey.DASHA_PRATYANTARDASHA) to
                        (timeline.currentPratyantardasha?.let { planetName(it.planet) } ?: "")
                ),
                meta = listOf(
                    "${digits(current.durationYears.toInt())} $years",
                    timeline.currentAntardasha?.let {
                        "${locManager.getString(StringKeyExport.EXPORT_ENDS)} ${digits(it.endDate.toString())}"
                    } ?: "",
                    timeline.currentPratyantardasha?.let {
                        "${locManager.getString(StringKeyExport.EXPORT_ENDS)} ${digits(it.endDate.toString())}"
                    } ?: ""
                )
            )
            report.space(14f)
        }

        report.subhead(locManager.getString(StringKeyExport.EXPORT_MAHADASHAS))
        val widths = report.columns(0.20f, 0.14f, 0.42f, 0.24f)
        val rightAligned = setOf(3)
        report.tableHead(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_PLANET),
                locManager.getString(StringKeyExport.EXPORT_DURATION),
                "",
                locManager.getString(StringKeyAnalysis.EXPORT_STATUS)
            ),
            widths,
            rightAligned
        )

        val years = locManager.getString(StringKeyMatch.MISC_YEARS)
        val to = locManager.getString(StringKeyExport.EXPORT_TO)
        timeline.mahadashas.forEach { dasha ->
            val isCurrent = dasha.isActiveOn(asOf)
            val status = when {
                isCurrent -> StringKeyExport.EXPORT_STATUS_CURRENT
                dasha.startDate.isAfter(asOf) -> StringKeyExport.EXPORT_STATUS_UPCOMING
                else -> StringKeyExport.EXPORT_STATUS_COMPLETED
            }
            report.tableRow(
                listOf(
                    planetName(dasha.planet),
                    "${digits(dasha.durationYears.toInt())} $years",
                    digits("${dasha.startDate} $to ${dasha.endDate}"),
                    locManager.getString(status)
                ),
                widths,
                rightAligned,
                emphasise = isCurrent,
                wash = isCurrent
            )
        }
    }

    // ---- nakshatras -------------------------------------------------------

    private fun writeNakshatras(report: PdfReport, chart: VedicChart) {
        report.section(locManager.getString(StringKeyExport.EXPORT_NAKSHATRA_DETAILS), breakPage = true)

        chart.planetPositions.find { it.planet == Planet.MOON }?.let { moon ->
            report.figures(
                items = listOf(
                    locManager.getString(StringKeyExport.EXPORT_BIRTH_STAR) to
                        moon.nakshatra.getLocalizedName(locManager.currentLanguage),
                    locManager.getString(StringKeyExport.EXPORT_PADA) to digits(moon.nakshatraPada),
                    locManager.getString(StringKeyExport.EXPORT_RULER) to planetName(moon.nakshatra.ruler),
                    locManager.getString(StringKeyExport.EXPORT_DEITY) to moon.nakshatra.deity
                )
            )
            report.space(14f)
        }

        val widths = report.columns(0.18f, 0.24f, 0.08f, 0.20f, 0.30f)
        val rightAligned = setOf(2)
        report.tableHead(
            listOf(
                locManager.getString(StringKeyExport.EXPORT_PLANET),
                locManager.getString(StringKeyExport.EXPORT_NAKSHATRA),
                locManager.getString(StringKeyExport.EXPORT_PADA),
                locManager.getString(StringKeyExport.EXPORT_RULER),
                locManager.getString(StringKeyExport.EXPORT_DEITY)
            ),
            widths,
            rightAligned
        )

        listOf(
            Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER,
            Planet.VENUS, Planet.SATURN, Planet.RAHU, Planet.KETU
        ).forEach { planet ->
            val position = chart.planetPositions.find { it.planet == planet } ?: return@forEach
            report.tableRow(
                listOf(
                    planetName(position.planet),
                    position.nakshatra.getLocalizedName(locManager.currentLanguage),
                    digits(position.nakshatraPada),
                    planetName(position.nakshatra.ruler),
                    position.nakshatra.deity
                ),
                widths,
                rightAligned
            )
        }
    }

    // ---- doshas -----------------------------------------------------------

    private fun writeDoshas(report: PdfReport, chart: VedicChart) {
        report.section(locManager.getString(StringKeyExport.EXPORT_DOSHA_ANALYSIS), breakPage = true)

        val manglik = ManglikDoshaCalculator.calculateManglikDosha(chart)
        report.verdict(
            locManager.getString(StringKeyExport.EXPORT_MANGLIK_TITLE),
            if (manglik.isManglik) {
                locManager.getString(StringKeyExport.EXPORT_VAL_PRESENT)
            } else {
                locManager.getString(StringKeyExport.EXPORT_VAL_NOT_PRESENT)
            }
        )
        if (manglik.isManglik) {
            report.facts(
                listOfNotNull(
                    locManager.getString(StringKeyExport.EXPORT_LEVEL) to manglik.effectiveLevel.name,
                    manglik.marsPosition?.let {
                        locManager.getString(StringKeyMatch.MATCH_MARS_PLACEMENT) to
                            locManager.getString(StringKeyMatch.HOUSE_LABEL, it.house)
                    }
                ),
                columns = 2,
                labelWidth = 108f
            )
            manglik.cancellationFactors.firstOrNull()?.getTitle(locManager.language.value)?.let { factor ->
                report.prose("${locManager.getString(StringKeyExport.EXPORT_CANCELLATION)}: $factor")
            }
        } else {
            report.prose(locManager.getString(StringKeyExport.EXPORT_MARS_PLACEMENT_OK))
        }

        report.space(16f)
        val pitra = PitraDoshaCalculator.calculatePitraDosha(chart)
        report.verdict(
            locManager.getString(StringKeyExport.EXPORT_PITRA_TITLE),
            if (pitra.isPresent) {
                locManager.getString(StringKeyExport.EXPORT_VAL_INDICATED)
            } else {
                locManager.getString(StringKeyExport.EXPORT_VAL_NOT_INDICATED)
            }
        )
        if (pitra.isPresent) {
            report.facts(
                listOf(locManager.getString(StringKeyExport.EXPORT_LEVEL) to pitra.level.name),
                columns = 2,
                labelWidth = 108f
            )
            pitra.affectedLifeAreas.firstOrNull()?.let { area ->
                report.prose("${locManager.getString(StringKeyExport.EXPORT_AREA)}: $area")
            }
        } else {
            report.prose(locManager.getString(StringKeyExport.EXPORT_PITRA_OK))
        }

        report.space(16f)
        val saturn = VedicAstrologyUtils.getPlanetPosition(chart, Planet.SATURN)
        val sadeSati = SadeSatiCalculator.calculateSadeSati(
            chart,
            saturn?.longitude ?: 0.0,
            saturn?.speed
        )
        report.verdict(
            locManager.getString(StringKeyExport.EXPORT_SADE_SATI_TITLE),
            if (sadeSati.isActive) {
                locManager.getString(StringKeyExport.EXPORT_VAL_ACTIVE)
            } else {
                locManager.getString(StringKeyExport.EXPORT_VAL_NOT_ACTIVE)
            }
        )
        if (sadeSati.isActive) {
            val unknown = locManager.getString(StringKeyExport.EXPORT_VAL_NA)
            report.facts(
                listOf(
                    locManager.getString(StringKeyExport.EXPORT_PHASE) to
                        (sadeSati.currentPhase?.name ?: unknown),
                    locManager.getString(StringKeyExport.EXPORT_SEVERITY) to sadeSati.severity.name,
                    locManager.getString(StringKeyExport.EXPORT_ENDS) to
                        digits(sadeSati.approximateEndDate?.toString() ?: unknown)
                ),
                columns = 2,
                labelWidth = 108f
            )
        } else {
            report.prose(locManager.getString(StringKeyExport.EXPORT_SADE_SATI_OK))
        }
    }

    // ---- predictions ------------------------------------------------------

    private fun writePredictions(report: PdfReport, chart: VedicChart) {
        // The export used to build this in English regardless of the document's
        // language, and to print the 1..5 rating as "n/10".
        val language = locManager.currentLanguage
        val horoscope = HoroscopeCalculator(ephemerisEngine).use { calculator ->
            calculator.calculateDailyHoroscope(chart, language = language)
        }
        if (horoscope.lifeAreas.isEmpty()) return

        report.section(locManager.getString(StringKey.FEATURE_PREDICTIONS), breakPage = true)

        report.prose(horoscope.themeDescription)

        horoscope.lifeAreas.forEach { insight ->
            val title = StringResources.get(insight.area.displayNameKey, language)
            report.space(6f)
            val baseline = report.y
            report.entry(title, digits("${insight.rating}/5"))
            report.meter(insight.rating / 5f, report.right - 56f, 56f, baseline)
            report.prose(insight.prediction)
            report.prose(insight.advice)
        }
    }

    // ---- remedies ---------------------------------------------------------

    private fun writeRemedies(report: PdfReport, chart: VedicChart) {
        val remedies = RemediesCalculator.calculateRemedies(chart)
        val general = locManager.getString(StringKeyExport.EXPORT_GENERAL)
        report.section(locManager.getString(StringKeyExport.EXPORT_REMEDIES_TITLE), breakPage = true)

        report.subhead(locManager.getString(StringKeyExport.EXPORT_GEMSTONES))
        val gemstones = remedies.prioritizedRemedies.filter { it.category == RemedyCategory.GEMSTONE }
        if (gemstones.isEmpty()) {
            report.prose(locManager.getString(StringKeyExport.EXPORT_NO_GEMSTONES))
        } else {
            val primary = gemstones.first()
            report.entry(primary.title, primary.planet?.let { planetName(it) } ?: general)
            report.prose(primary.method)
            if (gemstones.size > 1) {
                report.prose(
                    "${locManager.getString(StringKeyExport.EXPORT_ALTERNATIVES)}: " +
                        gemstones.drop(1).take(3).joinToString(", ") { it.title },
                    color = PdfReport.MUTED
                )
            }
        }

        val mantras = remedies.prioritizedRemedies.filter { it.category == RemedyCategory.MANTRA }
        if (mantras.isNotEmpty()) {
            report.space(16f)
            report.subhead(locManager.getString(StringKeyExport.EXPORT_MANTRAS))
            mantras.take(4).forEach { mantra ->
                report.entry(mantra.planet?.let { planetName(it) } ?: general)
                report.prose(mantra.mantraText ?: mantra.title)
                report.space(2f)
            }
        }

        val charities = remedies.prioritizedRemedies.filter { it.category == RemedyCategory.CHARITY }
        if (charities.isNotEmpty()) {
            report.space(16f)
            report.subhead(locManager.getString(StringKeyExport.EXPORT_CHARITY))
            charities.take(4).forEach { charity ->
                report.entry(charity.planet?.let { planetName(it) } ?: general)
                report.prose(charity.description)
                report.space(2f)
            }
        }

        report.space(16f)
        report.subhead(locManager.getString(StringKeyAnalysis.EXPORT_LUCKY_ELEMENTS))
        report.facts(
            listOf(
                locManager.getString(StringKeyAnalysis.EXPORT_ASCENDANT_VAL, signName(remedies.ascendantSign)) to "",
                locManager.getString(StringKeyAnalysis.EXPORT_MOON_SIGN_VAL, signName(remedies.moonSign)) to "",
                locManager.getString(StringKeyAnalysis.EXPORT_TOTAL_REMEDIES_VAL, remedies.totalRemediesCount) to "",
                locManager.getString(
                    StringKeyAnalysis.EXPORT_ESSENTIAL_REMEDIES_VAL,
                    remedies.essentialRemediesCount
                ) to ""
            ),
            columns = 2,
            labelWidth = 0f
        )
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
            val shadbala = runCatching { ShadbalaCalculator.calculateShadbala(context, chart) }.getOrNull()
            val yogaAnalysis = YogaCalculator.calculateYogas(chart, shadbala)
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

            val shadbala = runCatching { ShadbalaCalculator.calculateShadbala(context, chart) }.getOrNull()
            val yogaAnalysis = YogaCalculator.calculateYogas(chart, shadbala)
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

        val paint = Paint().apply {
            color = Color.argb(
                WATERMARK_ALPHA,
                Color.red(INK_MUTED),
                Color.green(INK_MUTED),
                Color.blue(INK_MUTED)
            )
            textSize = bitmap.width / 12f
            typeface = groteskSemi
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

        // Paper, and nothing else. The title block used to be a white card on
        // cream with a gold rule across the top of it.
        val bgPaint = Paint().apply {
            color = PAPER
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, bitmap.width.toFloat(), (bitmap.height + titleHeight).toFloat(), bgPaint)

        // Draw name - larger, centered, in ink
        val nameTextSize = (32 * scale).coerceAtLeast(18f)
        val textPaint = Paint().apply {
            color = INK
            textSize = nameTextSize
            typeface = groteskSemi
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
        textPaint.typeface = grotesk
        textPaint.color = INK_MUTED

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
            color = PAPER_LINE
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

                // Shadbala Summary
                val shadbala = ShadbalaCalculator.calculateShadbala(context, chart)

                // Yogas
                val yogaAnalysis = YogaCalculator.calculateYogas(chart, shadbala)
                append(yogaAnalysis.toPlainText())
                appendLine()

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

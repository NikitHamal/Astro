package com.jyotish.sakha.ui.chart

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import android.util.TypedValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import com.jyotish.sakha.R
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CautionDark
import com.jyotish.sakha.ui.theme.CautionLight
import com.jyotish.sakha.ui.theme.InfoDark
import com.jyotish.sakha.ui.theme.InfoLight
import com.jyotish.sakha.ui.theme.InkBody
import com.jyotish.sakha.ui.theme.InkBase
import com.jyotish.sakha.ui.theme.InkFaint
import com.jyotish.sakha.ui.theme.InkMuted
import com.jyotish.sakha.ui.theme.MoonBase
import com.jyotish.sakha.ui.theme.MoonFaint
import com.jyotish.sakha.ui.theme.MoonMuted
import com.jyotish.sakha.ui.theme.NegativeDark
import com.jyotish.sakha.ui.theme.NegativeLight
import com.jyotish.sakha.ui.theme.NightCard
import com.jyotish.sakha.ui.theme.NightLine
import com.jyotish.sakha.ui.theme.NightLineStrong
import com.jyotish.sakha.ui.theme.PaperCard
import com.jyotish.sakha.ui.theme.PaperLine
import com.jyotish.sakha.ui.theme.PaperLineStrong
import com.jyotish.sakha.ui.theme.PositiveDark
import com.jyotish.sakha.ui.theme.PositiveLight
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Color configuration for chart rendering.
 */
data class ChartColorConfig(
    val backgroundColor: Color,
    val chartFillColor: Color,
    val borderColor: Color,
    val lineColor: Color,
    val houseNumberColor: Color,
    val lagnaColor: Color,
    val sunColor: Color,
    val moonColor: Color,
    val marsColor: Color,
    val mercuryColor: Color,
    val jupiterColor: Color,
    val venusColor: Color,
    val saturnColor: Color,
    val rahuColor: Color,
    val ketuColor: Color,
    val uranusColor: Color,
    val neptuneColor: Color,
    val plutoColor: Color,
    val exaltedColor: Color,
    val ownSignColor: Color,
    val moolTrikonaColor: Color,
    val debilitatedColor: Color
) {
    companion object {
        /**
         * The chart on paper.
         *
         * The grid is drawn in the app's own ink and hairline so a kundali
         * sits on a screen as one more card rather than as an imported
         * artefact. Only the grahas are allowed colour, and they take it from
         * [AppTheme.planetColor], so a planet is the same hue in the chart, in
         * the legend, and in every list that mentions it.
         */
        val Light = ChartColorConfig(
            backgroundColor = PaperCard,
            chartFillColor = PaperCard,
            borderColor = PaperLineStrong,
            lineColor = PaperLine,
            houseNumberColor = InkFaint,
            lagnaColor = InkBase,
            sunColor = AppTheme.planetColor(Planet.SUN, isDark = false),
            moonColor = AppTheme.planetColor(Planet.MOON, isDark = false),
            marsColor = AppTheme.planetColor(Planet.MARS, isDark = false),
            mercuryColor = AppTheme.planetColor(Planet.MERCURY, isDark = false),
            jupiterColor = AppTheme.planetColor(Planet.JUPITER, isDark = false),
            venusColor = AppTheme.planetColor(Planet.VENUS, isDark = false),
            saturnColor = AppTheme.planetColor(Planet.SATURN, isDark = false),
            rahuColor = AppTheme.planetColor(Planet.RAHU, isDark = false),
            ketuColor = AppTheme.planetColor(Planet.KETU, isDark = false),
            uranusColor = InkMuted,
            neptuneColor = InkMuted,
            plutoColor = InkMuted,
            exaltedColor = PositiveLight,
            ownSignColor = InfoLight,
            moolTrikonaColor = CautionLight,
            debilitatedColor = NegativeLight
        )

        /** The same chart at night: ink ground, lifted grid, brighter grahas. */
        val Dark = ChartColorConfig(
            backgroundColor = NightCard,
            chartFillColor = NightCard,
            borderColor = NightLineStrong,
            lineColor = NightLine,
            houseNumberColor = MoonFaint,
            lagnaColor = MoonBase,
            sunColor = AppTheme.planetColor(Planet.SUN, isDark = true),
            moonColor = AppTheme.planetColor(Planet.MOON, isDark = true),
            marsColor = AppTheme.planetColor(Planet.MARS, isDark = true),
            mercuryColor = AppTheme.planetColor(Planet.MERCURY, isDark = true),
            jupiterColor = AppTheme.planetColor(Planet.JUPITER, isDark = true),
            venusColor = AppTheme.planetColor(Planet.VENUS, isDark = true),
            saturnColor = AppTheme.planetColor(Planet.SATURN, isDark = true),
            rahuColor = AppTheme.planetColor(Planet.RAHU, isDark = true),
            ketuColor = AppTheme.planetColor(Planet.KETU, isDark = true),
            uranusColor = MoonMuted,
            neptuneColor = MoonMuted,
            plutoColor = MoonMuted,
            exaltedColor = PositiveDark,
            ownSignColor = InfoDark,
            moolTrikonaColor = CautionDark,
            debilitatedColor = NegativeDark
        )


        /**
         * The chart on paper, for export.
         *
         * Mono, because an exported chart is read on a printer as often as on
         * a screen — but mono down the app's own ink ramp rather than in flat
         * black. The grid is set a step back from the grahas so the figures
         * sit on top of it instead of fighting it, which is the same
         * relationship the coloured configs get from hue.
         */
        val Print = ChartColorConfig(
            backgroundColor = Color.White,
            chartFillColor = Color.White,
            borderColor = InkBase,
            lineColor = InkBody,
            houseNumberColor = InkMuted,
            lagnaColor = InkBase,
            sunColor = InkBase,
            moonColor = InkBase,
            marsColor = InkBase,
            mercuryColor = InkBase,
            jupiterColor = InkBase,
            venusColor = InkBase,
            saturnColor = InkBase,
            rahuColor = InkBase,
            ketuColor = InkBase,
            uranusColor = InkBody,
            neptuneColor = InkBody,
            plutoColor = InkBody,
            exaltedColor = InkBase,
            ownSignColor = InkBody,
            moolTrikonaColor = InkBody,
            debilitatedColor = InkMuted
        )
    }
}

class ChartRenderer(
    context: Context,
    private val colorConfig: ChartColorConfig = ChartColorConfig.Light
) {

    private val resources = context.resources
    private val displayMetrics = resources.displayMetrics

    // Load dimensions from resources
    private val borderStrokeWidth = resources.getDimension(R.dimen.chart_border_stroke_width)
    private val lineStrokeWidth = resources.getDimension(R.dimen.chart_line_stroke_width)
    
    // Load ratios (use ResourcesCompat.getFloat for minSdk 26 compatibility)
    private val textSizeRatio = androidx.core.content.res.ResourcesCompat.getFloat(resources, R.dimen.chart_text_size_ratio)
    private val lineHeightRatio = androidx.core.content.res.ResourcesCompat.getFloat(resources, R.dimen.chart_line_height_ratio)
    private val paddingRatio = androidx.core.content.res.ResourcesCompat.getFloat(resources, R.dimen.chart_padding_ratio)
    private val arrowSizeRatio = androidx.core.content.res.ResourcesCompat.getFloat(resources, R.dimen.chart_arrow_size_ratio)

    private val textPaint = android.graphics.Paint().apply {
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
        isSubpixelText = true
        hinting = android.graphics.Paint.HINTING_ON
    }

    private val borderStroke = Stroke(width = borderStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val lineStroke = Stroke(width = lineStrokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val frameLinesPath = Path()

    private enum class HouseType {
        DIAMOND,
        SIDE,
        CORNER
    }

    private enum class PlanetaryDignity {
        EXALTED,
        MOOL_TRIKONA,
        OWN_SIGN,
        NEUTRAL,
        DEBILITATED
    }

    private data class HouseDisplayItem(
        val text: String,
        val color: Color,
        val isBold: Boolean,
        val dignity: PlanetaryDignity = PlanetaryDignity.NEUTRAL,
        val isLagna: Boolean = false
    )

    private data class HouseBounds(
        val minX: Float,
        val maxX: Float,
        val minY: Float,
        val maxY: Float,
        val width: Float,
        val height: Float,
        val effectiveWidth: Float,
        val effectiveHeight: Float
    )

    private data class ChartFrame(
        val left: Float,
        val top: Float,
        val size: Float,
        val centerX: Float,
        val centerY: Float
    )

    private data class GridLayout(
        val columns: Int,
        val rows: Int,
        val textSize: Float,
        val lineHeight: Float,
        val columnSpacing: Float
    )

    companion object {
        private val TYPEFACE_NORMAL = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        private val TYPEFACE_BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        const val SYMBOL_RETROGRADE = "*"
        const val SYMBOL_COMBUST = "^"
        const val SYMBOL_VARGOTTAMA = "\u00A4"

        private const val MIN_SCALE_FACTOR = 0.65f
        private const val MAX_SCALE_FACTOR = 1.0f
    }

    // Theme-aware color accessors
    private val BACKGROUND_COLOR get() = colorConfig.backgroundColor
    private val CHART_FILL_COLOR get() = colorConfig.chartFillColor
    private val BORDER_COLOR get() = colorConfig.borderColor
    private val LINE_COLOR get() = colorConfig.lineColor
    private val HOUSE_NUMBER_COLOR get() = colorConfig.houseNumberColor
    private val LAGNA_COLOR get() = colorConfig.lagnaColor
    private val EXALTED_COLOR get() = colorConfig.exaltedColor
    private val OWN_SIGN_COLOR get() = colorConfig.ownSignColor
    private val MOOL_TRIKONA_COLOR get() = colorConfig.moolTrikonaColor
    private val DEBILITATED_COLOR get() = colorConfig.debilitatedColor

    private fun getPlanetColor(planet: Planet): Color = when (planet) {
        Planet.SUN -> colorConfig.sunColor
        Planet.MOON -> colorConfig.moonColor
        Planet.MARS -> colorConfig.marsColor
        Planet.MERCURY -> colorConfig.mercuryColor
        Planet.JUPITER -> colorConfig.jupiterColor
        Planet.VENUS -> colorConfig.venusColor
        Planet.SATURN -> colorConfig.saturnColor
        Planet.RAHU -> colorConfig.rahuColor
        Planet.KETU -> colorConfig.ketuColor
        Planet.TRUE_NODE -> colorConfig.rahuColor
        Planet.URANUS -> colorConfig.uranusColor
        Planet.NEPTUNE -> colorConfig.neptuneColor
        Planet.PLUTO -> colorConfig.plutoColor
    }

    private val SUPERSCRIPT_DIGITS = charArrayOf(
        '\u2070', '\u00B9', '\u00B2', '\u00B3', '\u2074',
        '\u2075', '\u2076', '\u2077', '\u2078', '\u2079'
    )

    /**
     * Degrees within a sign are always 0..29, so the rendered forms are precomputed.
     * This runs for every planet on every frame of the chart canvas; it used to
     * allocate a CharArray, a String and a StringBuilder per planet per frame.
     */
    private val SUPERSCRIPT_DEGREES: Array<String> = Array(30) { degree ->
        buildString {
            degree.toString().forEach { char -> append(SUPERSCRIPT_DIGITS[char - '0']) }
        }
    }

    private fun toSuperscript(degree: Int): String {
        SUPERSCRIPT_DEGREES.getOrNull(degree)?.let { return it }
        return buildString {
            degree.toString().forEach { char -> append(SUPERSCRIPT_DIGITS[char - '0']) }
        }
    }

    /**
     * Check if a planet is exalted in a sign.
     * Delegates to centralized VedicAstrologyUtils for consistency.
     */
    private fun isExalted(planet: Planet, sign: ZodiacSign): Boolean =
        VedicAstrologyUtils.isExalted(planet, sign)

    /**
     * Check if a planet is debilitated in a sign.
     * Delegates to centralized VedicAstrologyUtils for consistency.
     */
    private fun isDebilitated(planet: Planet, sign: ZodiacSign): Boolean =
        VedicAstrologyUtils.isDebilitated(planet, sign)

    /**
     * Check if a planet is in its own sign.
     * Delegates to centralized VedicAstrologyUtils for consistency.
     */
    private fun isOwnSign(planet: Planet, sign: ZodiacSign): Boolean =
        VedicAstrologyUtils.isInOwnSign(planet, sign)

    /**
     * Check if a planet is in Moolatrikona.
     * Delegates to centralized VedicAstrologyUtils for consistency.
     */
    private fun isMoolTrikona(planet: Planet, sign: ZodiacSign, longitude: Double): Boolean {
        val degreeInSign = longitude % 30.0
        return VedicAstrologyUtils.isInMoolatrikona(planet, sign, degreeInSign)
    }

    private fun getPlanetaryDignity(planet: Planet, sign: ZodiacSign, longitude: Double): PlanetaryDignity {
        return when {
            isExalted(planet, sign) -> PlanetaryDignity.EXALTED
            isDebilitated(planet, sign) -> PlanetaryDignity.DEBILITATED
            isMoolTrikona(planet, sign, longitude) -> PlanetaryDignity.MOOL_TRIKONA
            isOwnSign(planet, sign) -> PlanetaryDignity.OWN_SIGN
            else -> PlanetaryDignity.NEUTRAL
        }
    }

    private fun isVargottama(planet: PlanetPosition): Boolean {
        return DivisionalChartCalculator.isVargottama(planet.sign, planet.longitude)
    }

    private fun isCombust(planet: PlanetPosition, sunPosition: PlanetPosition?): Boolean {
        if (planet.planet == Planet.SUN) return false
        if (planet.planet in listOf(Planet.RAHU, Planet.KETU, Planet.URANUS, Planet.NEPTUNE, Planet.PLUTO)) {
            return false
        }
        if (sunPosition == null) return false

        val angularDistance = calculateAngularDistance(planet.longitude, sunPosition.longitude)

        val combustionOrb = when (planet.planet) {
            Planet.MOON -> 12.0
            Planet.MARS -> 17.0
            Planet.MERCURY -> if (planet.isRetrograde) 12.0 else 14.0
            Planet.JUPITER -> 11.0
            Planet.VENUS -> if (planet.isRetrograde) 8.0 else 10.0
            Planet.SATURN -> 15.0
            else -> 0.0
        }

        return angularDistance <= combustionOrb
    }

    private fun calculateAngularDistance(long1: Double, long2: Double): Double {
        val diff = abs(long1 - long2)
        return if (diff > 180.0) 360.0 - diff else diff
    }

    private fun getHouseType(houseNum: Int): HouseType = when (houseNum) {
        1, 4, 7, 10 -> HouseType.DIAMOND
        3, 5, 9, 11 -> HouseType.SIDE
        2, 6, 8, 12 -> HouseType.CORNER
        else -> HouseType.DIAMOND
    }

    private fun DrawScope.drawNorthIndianFrame(size: Float): ChartFrame {
        val padding = size * paddingRatio
        val chartSize = size - (padding * 2)
        val left = padding
        val top = padding
        val right = left + chartSize
        val bottom = top + chartSize
        val centerX = (left + right) / 2
        val centerY = (top + bottom) / 2

        drawRect(color = BACKGROUND_COLOR, size = Size(size, size))

        drawRect(
            color = CHART_FILL_COLOR,
            topLeft = Offset(left, top),
            size = Size(chartSize, chartSize)
        )

        drawRect(
            color = BORDER_COLOR,
            topLeft = Offset(left, top),
            size = Size(chartSize, chartSize),
            style = borderStroke
        )

        frameLinesPath.reset()
        frameLinesPath.moveTo(centerX, top)
        frameLinesPath.lineTo(right, centerY)
        frameLinesPath.lineTo(centerX, bottom)
        frameLinesPath.lineTo(left, centerY)
        frameLinesPath.close()
        frameLinesPath.moveTo(left, top)
        frameLinesPath.lineTo(right, bottom)
        frameLinesPath.moveTo(right, top)
        frameLinesPath.lineTo(left, bottom)

        drawPath(frameLinesPath, LINE_COLOR, style = lineStroke)

        return ChartFrame(left, top, chartSize, centerX, centerY)
    }

    fun drawNorthIndianChart(
        drawScope: DrawScope,
        chart: VedicChart,
        size: Float,
        chartTitle: String = "",
        language: Language = Language.ENGLISH
    ) {
        with(drawScope) {
            val frame = drawNorthIndianFrame(size)
            val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)

            drawAllHouseContents(
                left = frame.left,
                top = frame.top,
                chartSize = frame.size,
                centerX = frame.centerX,
                centerY = frame.centerY,
                ascendantSign = ascendantSign,
                planetPositions = chart.planetPositions,
                size = size,
                sunPosition = chart.planetPositions.find { it.planet == Planet.SUN },
                language = language
            )
        }
    }

    fun drawDivisionalChart(
        drawScope: DrawScope,
        planetPositions: List<PlanetPosition>,
        ascendantLongitude: Double,
        size: Float,
        chartTitle: String,
        originalChart: VedicChart? = null,
        language: Language = Language.ENGLISH
    ) {
        with(drawScope) {
            val frame = drawNorthIndianFrame(size)
            val ascendantSign = ZodiacSign.fromLongitude(ascendantLongitude)

            drawAllHouseContents(
                left = frame.left,
                top = frame.top,
                chartSize = frame.size,
                centerX = frame.centerX,
                centerY = frame.centerY,
                ascendantSign = ascendantSign,
                planetPositions = planetPositions,
                size = size,
                sunPosition = originalChart?.planetPositions?.find { it.planet == Planet.SUN },
                language = language
            )
        }
    }

    private fun signNumberForHouse(houseNum: Int, ascendantSign: ZodiacSign): Int {
        return ((ascendantSign.ordinal + houseNum - 1) % 12) + 1
    }

    private fun DrawScope.drawAllHouseContents(
        left: Float,
        top: Float,
        chartSize: Float,
        centerX: Float,
        centerY: Float,
        ascendantSign: ZodiacSign,
        planetPositions: List<PlanetPosition>,
        size: Float,
        sunPosition: PlanetPosition? = null,
        language: Language
    ) {
        val planetsByHouse = planetPositions.groupBy { it.house }
        // All twelve polygons share thirteen vertices. Building them in one pass replaces
        // 12 x (13 Offset + 1 List) allocations per frame with a single pass.
        val housePolygons = buildHousePolygons(left, top, chartSize, centerX, centerY)

        for (houseNum in 1..12) {
            val housePolygon = housePolygons[houseNum - 1]
            val houseCentroid = polygonCentroid(housePolygon)
            val houseType = getHouseType(houseNum)
            val houseBounds = calculateHouseBounds(housePolygon, houseType)

            val numberText = signNumberForHouse(houseNum, ascendantSign).toString()

            val planets = planetsByHouse[houseNum] ?: emptyList()
            val displayItems = buildDisplayItems(houseNum, planets, sunPosition, language)

            val numberPosition = calculateOptimalNumberPosition(
                houseNum = houseNum,
                houseType = houseType,
                houseCentroid = houseCentroid,
                houseBounds = houseBounds,
                displayItems = displayItems,
                chartSize = chartSize,
                size = size,
                left = left,
                top = top,
                centerX = centerX,
                centerY = centerY
            )

            val numberTextSize = size * 0.030f
            drawTextCentered(
                text = numberText,
                position = numberPosition,
                textSize = numberTextSize,
                color = HOUSE_NUMBER_COLOR,
                isBold = false
            )

            if (displayItems.isNotEmpty()) {
                val contentCenter = calculateContentCenter(
                    houseCentroid = houseCentroid,
                    houseBounds = houseBounds,
                    houseType = houseType,
                    numberPosition = numberPosition,
                    numberTextSize = numberTextSize,
                    itemCount = displayItems.size,
                    size = size
                )

                drawHouseContents(
                    displayItems = displayItems,
                    contentCenter = contentCenter,
                    houseBounds = houseBounds,
                    houseType = houseType,
                    houseNum = houseNum,
                    size = size
                )
            }
        }
    }

    private fun buildDisplayItems(
        houseNum: Int,
        planets: List<PlanetPosition>,
        sunPosition: PlanetPosition?,
        language: Language = Language.ENGLISH
    ): List<HouseDisplayItem> {
        val items = mutableListOf<HouseDisplayItem>()

        if (houseNum == 1) {
            items.add(
                HouseDisplayItem(
                    text = StringResources.get(StringKeyAnalysis.CHART_ASC_ABBR, language),
                    color = LAGNA_COLOR,
                    isBold = true,
                    isLagna = true
                )
            )
        }

        planets.forEach { planet ->
            val abbrev = planet.planet.getLocalizedAbbr(language)
            val degree = (planet.longitude % 30.0).toInt()
            val degreeSuper = toSuperscript(degree)

            val dignity = getPlanetaryDignity(planet.planet, planet.sign, planet.longitude)

            val statusIndicators = buildString {
                if (planet.isRetrograde) append(SYMBOL_RETROGRADE)
                if (isCombust(planet, sunPosition)) append(SYMBOL_COMBUST)
                if (isVargottama(planet)) append(SYMBOL_VARGOTTAMA)
            }

            items.add(
                HouseDisplayItem(
                    text = "$abbrev$degreeSuper$statusIndicators",
                    color = getPlanetColor(planet.planet),
                    isBold = true,
                    dignity = dignity
                )
            )
        }

        return items
    }

    /**
     * Builds every house polygon for one chart geometry, indexed by `houseNum - 1`.
     * The vertex set is identical for all twelve houses, so it is computed once.
     */
    private fun buildHousePolygons(
        left: Float,
        top: Float,
        chartSize: Float,
        centerX: Float,
        centerY: Float
    ): Array<List<Offset>> {
        val right = left + chartSize
        val bottom = top + chartSize

        val a = Offset(left, top)
        val b = Offset(right, top)
        val c = Offset(right, bottom)
        val d = Offset(left, bottom)

        val e = Offset(centerX, top)
        val f = Offset(right, centerY)
        val g = Offset(centerX, bottom)
        val h = Offset(left, centerY)

        val o = Offset(centerX, centerY)

        val quarter = chartSize * 0.25f
        val threeQuarter = chartSize * 0.75f

        val p = Offset(left + quarter, top + quarter)
        val q = Offset(left + threeQuarter, top + threeQuarter)
        val r = Offset(left + threeQuarter, top + quarter)
        val s = Offset(left + quarter, top + threeQuarter)

        // Index 0..11 corresponds to houses 1..12; shapes are unchanged from the
        // previous per-house `when`.
        return arrayOf(
            listOf(e, r, o, p),  // 1
            listOf(a, e, p),     // 2
            listOf(a, p, h),     // 3
            listOf(h, p, o, s),  // 4
            listOf(d, h, s),     // 5
            listOf(d, s, g),     // 6
            listOf(g, q, o, s),  // 7
            listOf(c, q, g),     // 8
            listOf(c, f, q),     // 9
            listOf(f, q, o, r),  // 10
            listOf(b, f, r),     // 11
            listOf(b, r, e)      // 12
        )
    }

    private fun calculateHouseBounds(polygon: List<Offset>, houseType: HouseType): HouseBounds {
        if (polygon.isEmpty()) return HouseBounds(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)

        val minX = polygon.minOf { it.x }
        val maxX = polygon.maxOf { it.x }
        val minY = polygon.minOf { it.y }
        val maxY = polygon.maxOf { it.y }
        val width = maxX - minX
        val height = maxY - minY

        val (effectiveWidth, effectiveHeight) = when (houseType) {
            HouseType.CORNER -> Pair(width * 0.58f, height * 0.58f)
            HouseType.SIDE -> Pair(width * 0.62f, height * 0.68f)
            HouseType.DIAMOND -> Pair(width * 0.72f, height * 0.72f)
        }

        return HouseBounds(minX, maxX, minY, maxY, width, height, effectiveWidth, effectiveHeight)
    }

    private fun calculateOptimalNumberPosition(
        houseNum: Int,
        houseType: HouseType,
        houseCentroid: Offset,
        houseBounds: HouseBounds,
        displayItems: List<HouseDisplayItem>,
        chartSize: Float,
        size: Float,
        left: Float,
        top: Float,
        centerX: Float,
        centerY: Float
    ): Offset {
        val right = left + chartSize
        val bottom = top + chartSize

        return when (houseNum) {
            1 -> {
                val baseY = top + chartSize * 0.14f
                if (displayItems.isEmpty()) {
                    Offset(centerX, houseCentroid.y)
                } else {
                    Offset(centerX, baseY)
                }
            }

            4 -> {
                val baseX = left + chartSize * 0.14f
                if (displayItems.isEmpty()) {
                    Offset(houseCentroid.x, centerY)
                } else {
                    Offset(baseX, centerY)
                }
            }

            7 -> {
                val baseY = bottom - chartSize * 0.14f
                if (displayItems.isEmpty()) {
                    Offset(centerX, houseCentroid.y)
                } else {
                    Offset(centerX, baseY)
                }
            }

            10 -> {
                val baseX = right - chartSize * 0.14f
                if (displayItems.isEmpty()) {
                    Offset(houseCentroid.x, centerY)
                } else {
                    Offset(baseX, centerY)
                }
            }

            2 -> {
                val cornerInsetX = chartSize * 0.20f
                val cornerInsetY = chartSize * 0.045f
                Offset(left + cornerInsetX, top + cornerInsetY)
            }

            6 -> {
                val cornerInsetX = chartSize * 0.20f
                val cornerInsetY = chartSize * 0.045f
                Offset(left + cornerInsetX, bottom - cornerInsetY)
            }

            8 -> {
                val cornerInsetX = chartSize * 0.20f
                val cornerInsetY = chartSize * 0.045f
                Offset(right - cornerInsetX, bottom - cornerInsetY)
            }

            12 -> {
                val cornerInsetX = chartSize * 0.20f
                val cornerInsetY = chartSize * 0.045f
                Offset(right - cornerInsetX, top + cornerInsetY)
            }

            3 -> {
                val sideInsetX = chartSize * 0.052f
                val sideOffsetY = chartSize * 0.20f
                Offset(left + sideInsetX, centerY - sideOffsetY)
            }

            5 -> {
                val sideInsetX = chartSize * 0.052f
                val sideOffsetY = chartSize * 0.20f
                Offset(left + sideInsetX, centerY + sideOffsetY)
            }

            9 -> {
                val sideInsetX = chartSize * 0.052f
                val sideOffsetY = chartSize * 0.20f
                Offset(right - sideInsetX, centerY + sideOffsetY)
            }

            11 -> {
                val sideInsetX = chartSize * 0.052f
                val sideOffsetY = chartSize * 0.20f
                Offset(right - sideInsetX, centerY - sideOffsetY)
            }

            else -> houseCentroid
        }
    }

    private fun calculateContentCenter(
        houseCentroid: Offset,
        houseBounds: HouseBounds,
        houseType: HouseType,
        numberPosition: Offset,
        numberTextSize: Float,
        itemCount: Int,
        size: Float
    ): Offset {
        val numberRadius = numberTextSize * 0.8f

        val offsetFromNumber = when (houseType) {
            HouseType.CORNER -> size * 0.022f
            HouseType.SIDE -> size * 0.028f
            HouseType.DIAMOND -> size * 0.032f
        }

        val directionFromNumber = Offset(
            houseCentroid.x - numberPosition.x,
            houseCentroid.y - numberPosition.y
        )

        val distance = sqrt(directionFromNumber.x * directionFromNumber.x + directionFromNumber.y * directionFromNumber.y)

        return if (distance > 0.01f) {
            val normalizedDir = Offset(directionFromNumber.x / distance, directionFromNumber.y / distance)
            val shift = numberRadius + offsetFromNumber

            Offset(
                numberPosition.x + normalizedDir.x * shift + (houseCentroid.x - numberPosition.x) * 0.58f,
                numberPosition.y + normalizedDir.y * shift + (houseCentroid.y - numberPosition.y) * 0.58f
            )
        } else {
            houseCentroid
        }
    }

    private fun calculateGridLayout(
        itemCount: Int,
        houseType: HouseType,
        houseBounds: HouseBounds,
        size: Float
    ): GridLayout {
        val baseTextSize = size * textSizeRatio
        val baseLineHeight = size * lineHeightRatio
        val avgItemWidth = baseTextSize * 2.8f

        val maxColsByWidth = (houseBounds.effectiveWidth / avgItemWidth).toInt().coerceIn(1, 3)

        val (columns, rows) = when (houseType) {
            HouseType.CORNER -> {
                when {
                    itemCount <= 2 -> Pair(1, itemCount)
                    itemCount <= 4 -> Pair(2, (itemCount + 1) / 2)
                    itemCount <= 6 -> {
                        if (maxColsByWidth >= 3) Pair(3, 2)
                        else Pair(2, 3)
                    }
                    else -> Pair(minOf(3, maxColsByWidth), (itemCount + 2) / 3)
                }
            }
            HouseType.SIDE -> {
                when {
                    itemCount <= 3 -> Pair(1, itemCount)
                    itemCount <= 6 -> Pair(2, (itemCount + 1) / 2)
                    else -> Pair(minOf(3, maxColsByWidth), (itemCount + 2) / 3)
                }
            }
            HouseType.DIAMOND -> {
                when {
                    itemCount <= 4 -> Pair(1, itemCount)
                    itemCount <= 8 -> Pair(2, (itemCount + 1) / 2)
                    else -> Pair(minOf(3, maxColsByWidth), (itemCount + 2) / 3)
                }
            }
        }

        val actualRows = (itemCount + columns - 1) / columns
        val requiredHeight = actualRows * baseLineHeight
        val requiredWidth = columns * avgItemWidth

        val heightScale = if (requiredHeight > houseBounds.effectiveHeight) {
            houseBounds.effectiveHeight / requiredHeight
        } else 1.0f

        val widthScale = if (requiredWidth > houseBounds.effectiveWidth) {
            houseBounds.effectiveWidth / requiredWidth
        } else 1.0f

        val scaleFactor = minOf(heightScale, widthScale).coerceIn(MIN_SCALE_FACTOR, MAX_SCALE_FACTOR)

        val adjustedTextSize = baseTextSize * scaleFactor
        val adjustedLineHeight = baseLineHeight * scaleFactor

        val columnSpacing = when (houseType) {
            HouseType.CORNER -> houseBounds.effectiveWidth / columns.coerceAtLeast(1) * 0.92f
            HouseType.SIDE -> houseBounds.effectiveWidth / columns.coerceAtLeast(1) * 0.94f
            HouseType.DIAMOND -> houseBounds.effectiveWidth / columns.coerceAtLeast(1) * 0.96f
        }

        return GridLayout(columns, actualRows, adjustedTextSize, adjustedLineHeight, columnSpacing)
    }

    private fun DrawScope.drawHouseContents(
        displayItems: List<HouseDisplayItem>,
        contentCenter: Offset,
        houseBounds: HouseBounds,
        houseType: HouseType,
        houseNum: Int,
        size: Float
    ) {
        val layout = calculateGridLayout(displayItems.size, houseType, houseBounds, size)

        val totalContentHeight = layout.rows * layout.lineHeight
        val startY = contentCenter.y - totalContentHeight / 2 + layout.lineHeight / 2

        displayItems.forEachIndexed { index, item ->
            val col = index % layout.columns
            val row = index / layout.columns

            val xOffset = if (layout.columns > 1) {
                (col - (layout.columns - 1) / 2f) * layout.columnSpacing
            } else {
                0f
            }

            val yOffset = row * layout.lineHeight
            val position = Offset(contentCenter.x + xOffset, startY + yOffset)

            val arrowWidth = when (item.dignity) {
                PlanetaryDignity.EXALTED, PlanetaryDignity.DEBILITATED -> layout.textSize * arrowSizeRatio * 1.3f
                else -> 0f
            }

            drawPlanetText(
                text = item.text,
                position = position,
                textSize = layout.textSize,
                color = item.color,
                isBold = item.isBold,
                dignity = item.dignity,
                arrowWidth = arrowWidth
            )
        }
    }

    private fun DrawScope.drawPlanetText(
        text: String,
        position: Offset,
        textSize: Float,
        color: Color,
        isBold: Boolean,
        dignity: PlanetaryDignity,
        arrowWidth: Float
    ) {
        val typeface = if (isBold) TYPEFACE_BOLD else TYPEFACE_NORMAL
        textPaint.color = color.toArgb()
        textPaint.textSize = textSize
        textPaint.typeface = typeface

        val textWidth = textPaint.measureText(text)
        val textHeight = textPaint.descent() - textPaint.ascent()

        drawContext.canvas.nativeCanvas.apply {
            val textOffset = textHeight / 2 - textPaint.descent()
            drawText(text, position.x, position.y + textOffset, textPaint)
        }

        when (dignity) {
            PlanetaryDignity.EXALTED -> drawExaltedArrow(position, textSize, textWidth)
            PlanetaryDignity.DEBILITATED -> drawDebilitatedArrow(position, textSize, textWidth)
            PlanetaryDignity.OWN_SIGN -> drawOwnSignIndicator(position, textSize, textWidth)
            PlanetaryDignity.MOOL_TRIKONA -> drawMoolTrikonaIndicator(position, textSize, textWidth)
            else -> {}
        }
    }

    private fun DrawScope.drawExaltedArrow(
        textPosition: Offset,
        textSize: Float,
        textWidth: Float
    ) {
        val arrowSize = textSize * arrowSizeRatio
        val arrowCenterX = textPosition.x + textWidth / 2 + arrowSize * 0.9f
        val arrowCenterY = textPosition.y

        val path = Path().apply {
            moveTo(arrowCenterX, arrowCenterY - arrowSize * 0.7f)
            lineTo(arrowCenterX - arrowSize * 0.5f, arrowCenterY + arrowSize * 0.15f)
            lineTo(arrowCenterX - arrowSize * 0.15f, arrowCenterY + arrowSize * 0.15f)
            lineTo(arrowCenterX - arrowSize * 0.15f, arrowCenterY + arrowSize * 0.7f)
            lineTo(arrowCenterX + arrowSize * 0.15f, arrowCenterY + arrowSize * 0.7f)
            lineTo(arrowCenterX + arrowSize * 0.15f, arrowCenterY + arrowSize * 0.15f)
            lineTo(arrowCenterX + arrowSize * 0.5f, arrowCenterY + arrowSize * 0.15f)
            close()
        }

        drawPath(path = path, color = EXALTED_COLOR)
    }

    private fun DrawScope.drawDebilitatedArrow(
        textPosition: Offset,
        textSize: Float,
        textWidth: Float
    ) {
        val arrowSize = textSize * arrowSizeRatio
        val arrowCenterX = textPosition.x + textWidth / 2 + arrowSize * 0.9f
        val arrowCenterY = textPosition.y

        val path = Path().apply {
            moveTo(arrowCenterX, arrowCenterY + arrowSize * 0.7f)
            lineTo(arrowCenterX - arrowSize * 0.5f, arrowCenterY - arrowSize * 0.15f)
            lineTo(arrowCenterX - arrowSize * 0.15f, arrowCenterY - arrowSize * 0.15f)
            lineTo(arrowCenterX - arrowSize * 0.15f, arrowCenterY - arrowSize * 0.7f)
            lineTo(arrowCenterX + arrowSize * 0.15f, arrowCenterY - arrowSize * 0.7f)
            lineTo(arrowCenterX + arrowSize * 0.15f, arrowCenterY - arrowSize * 0.15f)
            lineTo(arrowCenterX + arrowSize * 0.5f, arrowCenterY - arrowSize * 0.15f)
            close()
        }

        drawPath(path = path, color = DEBILITATED_COLOR)
    }

    private fun DrawScope.drawOwnSignIndicator(
        textPosition: Offset,
        textSize: Float,
        textWidth: Float
    ) {
        val size = textSize * 0.35f
        val centerX = textPosition.x + textWidth / 2 + size * 1.0f
        val centerY = textPosition.y

        val path = Path().apply {
            moveTo(centerX - size * 0.5f, centerY + size * 0.4f)
            lineTo(centerX - size * 0.5f, centerY - size * 0.2f)
            lineTo(centerX - size * 0.25f, centerY - size * 0.5f)
            lineTo(centerX, centerY - size * 0.6f)
            lineTo(centerX + size * 0.25f, centerY - size * 0.5f)
            lineTo(centerX + size * 0.5f, centerY - size * 0.2f)
            lineTo(centerX + size * 0.5f, centerY + size * 0.4f)
            close()
        }

        drawPath(path = path, color = OWN_SIGN_COLOR)
    }

    private fun DrawScope.drawMoolTrikonaIndicator(
        textPosition: Offset,
        textSize: Float,
        textWidth: Float
    ) {
        val size = textSize * 0.35f
        val centerX = textPosition.x + textWidth / 2 + size * 1.0f
        val centerY = textPosition.y

        val path = Path().apply {
            moveTo(centerX, centerY - size * 0.6f)
            lineTo(centerX + size * 0.55f, centerY + size * 0.45f)
            lineTo(centerX - size * 0.55f, centerY + size * 0.45f)
            close()
        }

        drawPath(path = path, color = MOOL_TRIKONA_COLOR)
    }

    fun DrawScope.drawChartLegend(
        chartBottom: Float,
        chartLeft: Float,
        chartWidth: Float,
        textSize: Float,
        language: Language = Language.ENGLISH
    ) {
        val legendY = chartBottom + textSize * 1.8f
        val legendSpacing = chartWidth / 6f
        val legendStartX = chartLeft + legendSpacing * 0.6f
        val itemTextSize = textSize * 0.72f

        drawTextCentered(
            text = "$SYMBOL_RETROGRADE${StringResources.get(StringKeyAnalysis.CHART_LEGEND_RETRO_SHORT, language)}",
            position = Offset(legendStartX, legendY),
            textSize = itemTextSize,
            color = HOUSE_NUMBER_COLOR,
            isBold = false
        )

        drawTextCentered(
            text = "$SYMBOL_COMBUST${StringResources.get(StringKeyAnalysis.CHART_LEGEND_COMBUST_SHORT, language)}",
            position = Offset(legendStartX + legendSpacing, legendY),
            textSize = itemTextSize,
            color = HOUSE_NUMBER_COLOR,
            isBold = false
        )

        drawTextCentered(
            text = "$SYMBOL_VARGOTTAMA${StringResources.get(StringKeyAnalysis.CHART_LEGEND_VARGO_SHORT, language)}",
            position = Offset(legendStartX + legendSpacing * 2, legendY),
            textSize = itemTextSize,
            color = HOUSE_NUMBER_COLOR,
            isBold = false
        )

        val exaltedX = legendStartX + legendSpacing * 3
        drawLegendExaltedArrow(Offset(exaltedX - textSize * 0.6f, legendY), textSize)
        drawTextCentered(
            text = StringResources.get(StringKeyAnalysis.CHART_LEGEND_EXALT_SHORT, language),
            position = Offset(exaltedX + textSize * 0.4f, legendY),
            textSize = itemTextSize,
            color = HOUSE_NUMBER_COLOR,
            isBold = false
        )

        val debilitatedX = legendStartX + legendSpacing * 4
        drawLegendDebilitatedArrow(Offset(debilitatedX - textSize * 0.6f, legendY), textSize)
        drawTextCentered(
            text = StringResources.get(StringKeyAnalysis.CHART_LEGEND_DEB_SHORT, language),
            position = Offset(debilitatedX + textSize * 0.3f, legendY),
            textSize = itemTextSize,
            color = HOUSE_NUMBER_COLOR,
            isBold = false
        )

        val ownX = legendStartX + legendSpacing * 5
        drawLegendOwnSignIndicator(Offset(ownX - textSize * 0.6f, legendY), textSize)
        drawTextCentered(
            text = StringResources.get(StringKeyAnalysis.CHART_LEGEND_OWN_SHORT, language),
            position = Offset(ownX + textSize * 0.3f, legendY),
            textSize = itemTextSize,
            color = HOUSE_NUMBER_COLOR,
            isBold = false
        )
    }

    private fun DrawScope.drawLegendExaltedArrow(position: Offset, textSize: Float) {
        val arrowSize = textSize * 0.4f
        val path = Path().apply {
            moveTo(position.x, position.y - arrowSize * 0.6f)
            lineTo(position.x - arrowSize * 0.45f, position.y + arrowSize * 0.15f)
            lineTo(position.x - arrowSize * 0.12f, position.y + arrowSize * 0.15f)
            lineTo(position.x - arrowSize * 0.12f, position.y + arrowSize * 0.6f)
            lineTo(position.x + arrowSize * 0.12f, position.y + arrowSize * 0.6f)
            lineTo(position.x + arrowSize * 0.12f, position.y + arrowSize * 0.15f)
            lineTo(position.x + arrowSize * 0.45f, position.y + arrowSize * 0.15f)
            close()
        }
        drawPath(path = path, color = EXALTED_COLOR)
    }

    private fun DrawScope.drawLegendDebilitatedArrow(position: Offset, textSize: Float) {
        val arrowSize = textSize * 0.4f
        val path = Path().apply {
            moveTo(position.x, position.y + arrowSize * 0.6f)
            lineTo(position.x - arrowSize * 0.45f, position.y - arrowSize * 0.15f)
            lineTo(position.x - arrowSize * 0.12f, position.y - arrowSize * 0.15f)
            lineTo(position.x - arrowSize * 0.12f, position.y - arrowSize * 0.6f)
            lineTo(position.x + arrowSize * 0.12f, position.y - arrowSize * 0.6f)
            lineTo(position.x + arrowSize * 0.12f, position.y - arrowSize * 0.15f)
            lineTo(position.x + arrowSize * 0.45f, position.y - arrowSize * 0.15f)
            close()
        }
        drawPath(path = path, color = DEBILITATED_COLOR)
    }

    private fun DrawScope.drawLegendOwnSignIndicator(position: Offset, textSize: Float) {
        val size = textSize * 0.35f
        val path = Path().apply {
            moveTo(position.x - size * 0.5f, position.y + size * 0.4f)
            lineTo(position.x - size * 0.5f, position.y - size * 0.2f)
            lineTo(position.x - size * 0.25f, position.y - size * 0.5f)
            lineTo(position.x, position.y - size * 0.6f)
            lineTo(position.x + size * 0.25f, position.y - size * 0.5f)
            lineTo(position.x + size * 0.5f, position.y - size * 0.2f)
            lineTo(position.x + size * 0.5f, position.y + size * 0.4f)
            close()
        }
        drawPath(path = path, color = OWN_SIGN_COLOR)
    }

    fun drawChartWithLegend(
        drawScope: DrawScope,
        chart: VedicChart,
        size: Float,
        chartTitle: String = "",
        showLegend: Boolean = true,
        language: Language = Language.ENGLISH
    ) {
        with(drawScope) {
            val legendHeight = if (showLegend) size * 0.085f else 0f
            val chartSize = size - legendHeight

            drawNorthIndianChart(this, chart, chartSize, chartTitle, language)

            if (showLegend) {
                val padding = chartSize * paddingRatio
                val chartWidth = chartSize - (padding * 2)
                val textSize = chartSize * 0.030f

                drawRect(
                    color = BACKGROUND_COLOR,
                    topLeft = Offset(0f, chartSize),
                    size = Size(size, legendHeight)
                )

                drawChartLegend(
                    chartBottom = chartSize,
                    chartLeft = padding,
                    chartWidth = chartWidth,
                    textSize = textSize,
                    language = language
                )
            }
        }
    }

    /**
     * Draw a South Indian chart with legend.
     */
    fun drawSouthIndianChartWithLegend(
        drawScope: DrawScope,
        chart: VedicChart,
        size: Float,
        showLegend: Boolean = true,
        language: Language = Language.ENGLISH
    ) {
        with(drawScope) {
            val legendHeight = if (showLegend) size * 0.085f else 0f
            val chartSize = size - legendHeight

            drawSouthIndianChart(this, chart, chartSize, language)

            if (showLegend) {
                val padding = chartSize * paddingRatio
                val chartWidth = chartSize - (padding * 2)
                val textSize = chartSize * 0.030f

                drawRect(
                    color = BACKGROUND_COLOR,
                    topLeft = Offset(0f, chartSize),
                    size = Size(size, legendHeight)
                )

                drawChartLegend(
                    chartBottom = chartSize,
                    chartLeft = padding,
                    chartWidth = chartWidth,
                    textSize = textSize,
                    language = language
                )
            }
        }
    }

    private fun polygonCentroid(points: List<Offset>): Offset {
        if (points.isEmpty()) return Offset.Zero
        var x = 0f
        var y = 0f
        points.forEach {
            x += it.x
            y += it.y
        }
        return Offset(x / points.size, y / points.size)
    }

    private fun DrawScope.drawTextCentered(
        text: String,
        position: Offset,
        textSize: Float,
        color: Color,
        isBold: Boolean
    ) {
        val typeface = if (isBold) TYPEFACE_BOLD else TYPEFACE_NORMAL
        textPaint.color = color.toArgb()
        textPaint.textSize = textSize
        textPaint.typeface = typeface

        val textHeight = textPaint.descent() - textPaint.ascent()
        val textOffset = textHeight / 2 - textPaint.descent()

        drawContext.canvas.nativeCanvas.drawText(
            text,
            position.x,
            position.y + textOffset,
            textPaint
        )
    }

    fun drawSouthIndianChart(
        drawScope: DrawScope,
        chart: VedicChart,
        size: Float,
        language: Language = Language.ENGLISH
    ) {
        with(drawScope) {
            val padding = size * paddingRatio
            val chartSize = size - (padding * 2)
            val left = padding
            val top = padding
            val cellSize = chartSize / 4

            drawRect(color = BACKGROUND_COLOR, size = Size(size, size))
            drawRect(color = CHART_FILL_COLOR, topLeft = Offset(left, top), size = Size(chartSize, chartSize))
            drawRect(color = BORDER_COLOR, topLeft = Offset(left, top), size = Size(chartSize, chartSize), style = borderStroke)

            for (i in 1..3) {
                drawLine(BORDER_COLOR, Offset(left + i * cellSize, top), Offset(left + i * cellSize, top + chartSize), lineStrokeWidth)
                drawLine(BORDER_COLOR, Offset(left, top + i * cellSize), Offset(left + chartSize, top + i * cellSize), lineStrokeWidth)
            }
            
            drawRect(BACKGROUND_COLOR, Offset(left + cellSize, top + cellSize), Size(cellSize * 2, cellSize * 2))
            drawRect(BORDER_COLOR, Offset(left + cellSize, top + cellSize), Size(cellSize * 2, cellSize * 2), style = borderStroke)

            val signs = listOf(
                ZodiacSign.PISCES, ZodiacSign.ARIES, ZodiacSign.TAURUS, ZodiacSign.GEMINI,
                ZodiacSign.CANCER, ZodiacSign.LEO, ZodiacSign.VIRGO, ZodiacSign.LIBRA,
                ZodiacSign.SCORPIO, ZodiacSign.SAGITTARIUS, ZodiacSign.CAPRICORN, ZodiacSign.AQUARIUS
            )
            
            val cellMapping = mapOf(
                ZodiacSign.ARIES to Offset(left + cellSize, top),
                ZodiacSign.TAURUS to Offset(left + cellSize * 2, top),
                ZodiacSign.GEMINI to Offset(left + cellSize * 3, top),
                ZodiacSign.CANCER to Offset(left + cellSize * 3, top + cellSize),
                ZodiacSign.LEO to Offset(left + cellSize * 3, top + cellSize * 2),
                ZodiacSign.VIRGO to Offset(left + cellSize * 3, top + cellSize * 3),
                ZodiacSign.LIBRA to Offset(left + cellSize * 2, top + cellSize * 3),
                ZodiacSign.SCORPIO to Offset(left + cellSize, top + cellSize * 3),
                ZodiacSign.SAGITTARIUS to Offset(left, top + cellSize * 3),
                ZodiacSign.CAPRICORN to Offset(left, top + cellSize * 2),
                ZodiacSign.AQUARIUS to Offset(left, top + cellSize),
                ZodiacSign.PISCES to Offset(left, top)
            )

            val sunPosition = chart.planetPositions.find { it.planet == Planet.SUN }
            val planetsBySign = chart.planetPositions.groupBy { it.sign }
            val lagnaSign = ZodiacSign.fromLongitude(chart.ascendant)

            signs.forEach { sign ->
                val cellTopLeft = cellMapping[sign] ?: return@forEach
                val cellCenter = Offset(cellTopLeft.x + cellSize / 2, cellTopLeft.y + cellSize / 2)
                
                if (sign == lagnaSign) {
                    drawLine(LAGNA_COLOR, cellTopLeft, Offset(cellTopLeft.x + cellSize, cellTopLeft.y + cellSize), lineStrokeWidth)
                }

                val planets = planetsBySign[sign] ?: emptyList()
                val signItems = mutableListOf<HouseDisplayItem>()
                planets.forEach { planet ->
                    val abbrev = planet.planet.getLocalizedAbbr(language)
                    val degree = (planet.longitude % 30.0).toInt()
                    val degreeSuper = toSuperscript(degree)
                    val statusIndicators = buildString {
                        if (planet.isRetrograde) append(SYMBOL_RETROGRADE)
                        if (isCombust(planet, sunPosition)) append(SYMBOL_COMBUST)
                        if (isVargottama(planet)) append(SYMBOL_VARGOTTAMA)
                    }
                    signItems.add(HouseDisplayItem(
                        text = "$abbrev$degreeSuper$statusIndicators",
                        color = getPlanetColor(planet.planet),
                        isBold = true,
                        dignity = getPlanetaryDignity(planet.planet, planet.sign, planet.longitude)
                    ))
                }

                if (signItems.isNotEmpty()) {
                    val bounds = HouseBounds(cellTopLeft.x, cellTopLeft.x + cellSize, cellTopLeft.y, cellTopLeft.y + cellSize, cellSize, cellSize, cellSize * 0.8f, cellSize * 0.8f)
                    drawHouseContents(signItems, cellCenter, bounds, HouseType.DIAMOND, 0, size)
                }
            }
        }
    }

    fun createChartBitmap(
        chart: VedicChart,
        width: Int,
        height: Int,
        density: Density,
        language: Language = Language.ENGLISH
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap())
        val drawScope = CanvasDrawScope()
        drawScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(width.toFloat(), height.toFloat())
        ) {
            drawChartWithLegend(this, chart, size.minDimension, language = language)
        }
        return bitmap
    }

    fun createDivisionalChartBitmap(
        planetPositions: List<PlanetPosition>,
        ascendantLongitude: Double,
        chartTitle: String,
        width: Int,
        height: Int,
        density: Density,
        language: Language = Language.ENGLISH
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap())
        val drawScope = CanvasDrawScope()
        drawScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(width.toFloat(), height.toFloat())
        ) {
            drawDivisionalChart(this, planetPositions, ascendantLongitude, size.minDimension, chartTitle, language = language)
        }
        return bitmap
    }
}


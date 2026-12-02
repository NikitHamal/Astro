package com.jyotish.sakha.ui.components.dasha

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.DateSystem
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyDashaViz
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalDateSystem
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.formatDate
import com.jyotish.sakha.data.localization.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.AshtottariDashaResult
import com.jyotish.sakha.ephemeris.CharaDashaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DashaSandhiAnalyzer
import com.jyotish.sakha.ephemeris.KalachakraDashaCalculator
import com.jyotish.sakha.ephemeris.NarayanaDashaCalculator
import com.jyotish.sakha.ephemeris.YoginiDashaCalculator
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaResult
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/*
 * Adapters from each calculator's result to the [DashaSeg] lists the gallery components draw.
 * Nothing is calculated here: dates, lords and lengths come straight from the results.
 */

/** Formatting captured once from the composition so adapters can run inside `remember`. */
class DashaFmt(
    val language: Language,
    private val dateSystem: DateSystem,
    private val yearShort: String,
    private val monthShort: String
) {
    fun date(d: LocalDate): String = formatDate(d, dateSystem, language, DateFormat.MONTH_YEAR)

    fun num(n: Int): String =
        if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(n) else n.toString()

    fun years(y: Float): String = num(y.roundToInt()) + yearShort

    fun length(days: Long): String {
        val months = (days / 30.4375).roundToInt().coerceAtLeast(0)
        val y = months / 12
        val m = months % 12
        return if (y > 0) "${num(y)}$yearShort ${num(m)}$monthShort" else "${num(m)}$monthShort"
    }

    fun planet(p: Planet): String = p.getLocalizedName(language)
    fun sign(s: ZodiacSign): String = s.getLocalizedName(language)
}

@Composable
fun rememberDashaFmt(): DashaFmt {
    val language = LocalLanguage.current
    val system = LocalDateSystem.current
    val y = stringResource(StringKeyDashaViz.YEAR_SHORT)
    val m = stringResource(StringKeyDashaViz.MONTH_SHORT)
    return remember(language, system, y, m) { DashaFmt(language, system, y, m) }
}

fun dashaSeg(
    f: DashaFmt,
    key: String,
    label: String,
    years: Float,
    start: LocalDate,
    end: LocalDate,
    asOf: LocalDate,
    planet: Planet? = null,
    subs: List<DashaSeg> = emptyList(),
    sign: Int = -1,
    note: String = ""
): DashaSeg = DashaSeg(
    key = key,
    label = label,
    years = years,
    startDay = start.toEpochDay(),
    endDay = end.toEpochDay(),
    startLabel = f.date(start),
    endLabel = f.date(end),
    length = f.length(end.toEpochDay() - start.toEpochDay()),
    running = !asOf.isBefore(start) && asOf.isBefore(end),
    planet = planet,
    caption = f.years(years),
    subs = subs,
    sign = sign,
    note = note
)

private fun LocalDateTime.day(): LocalDate = toLocalDate()

@Composable
fun rememberYoginiSegs(result: YoginiDashaCalculator.YoginiDashaResult, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(result, asOf, f) {
        result.mahadashas.map { m ->
            dashaSeg(
                f, "y${m.yogini.ordinal}_${m.startDate.toEpochDay()}", m.yogini.getLocalizedName(f.language),
                m.durationYears.toFloat(), m.startDate, m.endDate, asOf, m.yogini.planet,
                m.antardashas.map { a ->
                    dashaSeg(
                        f, "ya${a.yogini.ordinal}_${a.startDate.toEpochDay()}", a.yogini.getLocalizedName(f.language),
                        m.yogini.years.toFloat(), a.startDate, a.endDate, asOf, a.yogini.planet,
                        note = a.interpretation
                    )
                }
            )
        }
    }
}

@Composable
fun rememberCharaSegs(result: CharaDashaCalculator.CharaDashaResult, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(result, asOf, f) {
        result.mahadashas.map { m ->
            dashaSeg(
                f, "c${m.sign.ordinal}_${m.startDate.toEpochDay()}", f.sign(m.sign),
                m.durationYears.toFloat(), m.startDate, m.endDate, asOf, null,
                m.antardashas.map { a ->
                    dashaSeg(f, "ca${a.sign.ordinal}_${a.startDate.toEpochDay()}", f.sign(a.sign), 0f, a.startDate, a.endDate, asOf, null, sign = a.sign.ordinal, note = a.interpretation)
                },
                m.sign.ordinal
            )
        }
    }
}

@Composable
fun rememberNarayanaSegs(result: NarayanaDashaCalculator.NarayanaDashaResult, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(result, asOf, f) {
        result.mahadashas.map { m ->
            dashaSeg(
                f, "n${m.sign.ordinal}_${m.startDate.toEpochDay()}", f.sign(m.sign),
                m.durationYears.toFloat(), m.startDate, m.endDate, asOf, null,
                m.antardashas.map { a ->
                    dashaSeg(f, "na${a.sign.ordinal}_${a.startDate.toEpochDay()}", f.sign(a.sign), 0f, a.startDate, a.endDate, asOf, null, sign = a.sign.ordinal, note = a.interpretation)
                },
                m.sign.ordinal
            )
        }
    }
}

@Composable
fun rememberKalachakraSegs(result: KalachakraDashaCalculator.KalachakraDashaResult, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(result, asOf, f) {
        result.mahadashas.map { m ->
            dashaSeg(
                f, "k${m.sign.ordinal}_${m.startDate.toEpochDay()}", f.sign(m.sign),
                m.durationYears.toFloat(), m.startDate, m.endDate, asOf, null,
                m.antardashas.map { a ->
                    dashaSeg(f, "ka${a.sign.ordinal}_${a.startDate.toEpochDay()}", f.sign(a.sign), 0f, a.startDate, a.endDate, asOf, null, sign = a.sign.ordinal, note = a.interpretation)
                },
                m.sign.ordinal
            )
        }
    }
}

@Composable
fun rememberAshtottariSegs(result: AshtottariDashaResult, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(result, asOf, f) {
        result.mahadashas.map { m ->
            dashaSeg(
                f, "a${m.planet.ordinal}_${m.startDate.day().toEpochDay()}", f.planet(m.planet),
                m.periodYears.toFloat(), m.startDate.day(), m.endDate.day(), asOf, m.planet,
                m.antardashas.map { a ->
                    dashaSeg(
                        f, "aa${a.antardashaLord.ordinal}_${a.startDate.day().toEpochDay()}", f.planet(a.antardashaLord),
                        a.periodYears.toFloat(), a.startDate.day(), a.endDate.day(), asOf, a.antardashaLord
                    )
                }
            )
        }
    }
}

/** Shoola's antardashas come as one flat list; each is filed under the mahadasha that holds its start. */
@Composable
fun rememberShoolaSegs(result: ShoolaDashaResult, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(result, asOf, f) {
        result.mahadashas.map { m ->
            val subs = result.antardashas
                .filter { !it.startDate.isBefore(m.startDate) && it.startDate.isBefore(m.endDate) }
                .map { a ->
                    dashaSeg(f, "sa${a.sign.ordinal}_${a.startDate.day().toEpochDay()}", f.sign(a.sign), 0f, a.startDate.day(), a.endDate.day(), asOf, null, sign = a.sign.ordinal, note = if (f.language == Language.NEPALI) a.interpretationNe else a.interpretation)
                }
            dashaSeg(
                f, "s${m.sign.ordinal}_${m.startDate.day().toEpochDay()}", f.sign(m.sign),
                m.durationYears.toFloat(), m.startDate.day(), m.endDate.day(), asOf, null, subs, m.sign.ordinal
            )
        }
    }
}

/** Vimshottari with antars and pratyantars nested; pratyantars are derived by the calculator itself. */
@Composable
fun rememberVimshottariSegs(timeline: DashaCalculator.DashaTimeline, asOf: LocalDate): List<DashaSeg> {
    val f = rememberDashaFmt()
    return remember(timeline, asOf, f) {
        timeline.mahadashas.map { m ->
            dashaSeg(
                f, "v${m.planet.ordinal}_${m.startDate.day().toEpochDay()}", f.planet(m.planet),
                m.durationYears.toFloat(), m.startDate.day(), m.endDate.day(), asOf, m.planet,
                m.antardashas.map { a ->
                    val praty = DashaCalculator.calculatePratyantardashasForAntardasha(a).map { p ->
                        dashaSeg(
                            f, "vp${p.planet.ordinal}_${p.startDate.day().toEpochDay()}", f.planet(p.planet),
                            0f, p.startDate.day(), p.endDate.day(), asOf, p.planet
                        )
                    }
                    dashaSeg(
                        f, "va${a.planet.ordinal}_${a.startDate.day().toEpochDay()}", f.planet(a.planet),
                        0f, a.startDate.day(), a.endDate.day(), asOf, a.planet, praty
                    )
                }
            )
        }
    }
}

/** Shoola as a life of squares, nine per sign; moderate and worse signs are drawn as afflicted. */
@Composable
fun DashaShoolaGrid(result: ShoolaDashaResult, asOf: LocalDateTime) {
    val f = rememberDashaFmt()
    val today = asOf.toLocalDate()
    val segs = rememberShoolaSegs(result, today)
    val birth = result.mahadashas.firstOrNull()?.startDate?.toLocalDate() ?: today
    val age = ChronoUnit.YEARS.between(birth, today).toInt().coerceAtLeast(0)
    val afflicted = remember(result) {
        result.mahadashas.mapIndexedNotNull { i, m -> if (m.healthSeverity.level >= 3) i else null }.toSet()
    }
    val next = result.mahadashas.firstOrNull { it.healthSeverity.level >= 3 && it.startDate.isAfter(asOf) }
    val ageLabel = stringResource(StringKeyDashaViz.AGE)
    val none = stringResource(StringKeyDashaViz.NONE)
    val nextLabel = if (next != null) {
        val at = ChronoUnit.YEARS.between(birth, next.startDate.toLocalDate()).toInt()
        "${f.sign(next.sign).take(3)}, $ageLabel ${f.num(at)}"
    } else none
    DashaYearGridSection(segs = segs, age = age, afflicted = afflicted, nextLabel = nextLabel)
}

/** Sudarshana's three wheels. [baseSigns] are the lagna, moon and sun chakra start signs (0 = Aries). */
@Composable
fun DashaSudarshanaWheels(
    baseSigns: List<Int>,
    positions: List<PlanetPosition>,
    age: Int,
    onAge: (Int) -> Unit
) {
    val f = rememberDashaFmt()
    val names = remember(f) { ZodiacSign.entries.map { f.sign(it) } }
    val bySign = remember(positions, f) {
        positions.groupBy { it.sign.ordinal }.mapValues { (_, list) ->
            list.map { Triple(it.planet.symbol, f.planet(it.planet), it.planet in BENEFICS) }
        }
    }
    DashaWheelsSection(
        baseSigns = baseSigns,
        signNames = names,
        initialAge = age,
        occupants = { bySign[it] ?: emptyList() },
        onAgeChange = onAge,
        showReading = false
    )
}

private val BENEFICS = setOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)

/** Drig's sign chords: chips follow the dasha order, occupants come from each period's own planets. */
@Composable
fun DashaDrigChords(periods: List<DrigDashaCalculator.DrigDashaPeriod>, asOf: LocalDateTime) {
    val f = rememberDashaFmt()
    val today = asOf.toLocalDate()
    val names = remember(f) { ZodiacSign.entries.map { f.sign(it) } }
    val segs = remember(periods, today, f) {
        periods.map { p ->
            dashaSeg(
                f, "d${p.sign.ordinal}_${p.startDate.day().toEpochDay()}", f.sign(p.sign), p.durationYears.toFloat(),
                p.startDate.day(), p.endDate.day(), today, null, sign = p.sign.ordinal
            )
        }
    }
    val occ = remember(periods) {
        periods.associate { p -> p.sign.ordinal to p.planetsInSign.joinToString(" ") { it.symbol } }
    }
    val current = segs.firstOrNull { it.running }?.sign ?: segs.firstOrNull()?.sign ?: 0
    DashaChordSection(chips = segs, signNames = names, currentSign = current, occupants = { occ[it] ?: "" })
}

/** Sandhi radar built from the analyzer's current, recent and upcoming junctions. */
@Composable
fun DashaSandhiRadar(analysis: DashaSandhiAnalyzer.CompleteSandhiAnalysis, asOf: LocalDate) {
    val f = rememberDashaFmt()
    val maha = stringResource(StringKeyDashaViz.MAHA)
    val antar = stringResource(StringKeyDashaViz.ANTAR)
    val praty = stringResource(StringKeyDashaViz.PRATYANTAR)
    val today = asOf.toEpochDay().toFloat()
    val junctions = remember(analysis, f, maha, antar, praty) {
        (analysis.recentPastSandhis + listOfNotNull(analysis.currentSandhi) + analysis.upcomingSandhis)
            .distinctBy { it.sandhi.transitionDate }
            .map { a ->
                val s = a.sandhi
                val span = java.time.Duration.between(s.sandhiStartDate, s.sandhiEndDate).toHours() / 48f
                DashaJunction(
                    day = s.transitionDate.toLocalDate().toEpochDay().toFloat(),
                    major = s.level == DashaCalculator.DashaLevel.MAHADASHA,
                    from = s.fromPlanet,
                    to = s.toPlanet,
                    fromLabel = f.planet(s.fromPlanet),
                    toLabel = f.planet(s.toPlanet),
                    windowDays = span.coerceAtLeast(1f),
                    dateLabel = f.date(s.transitionDate.toLocalDate()),
                    levelLabel = when (s.level) {
                        DashaCalculator.DashaLevel.MAHADASHA -> maha
                        DashaCalculator.DashaLevel.ANTARDASHA -> antar
                        else -> praty
                    }
                )
            }
            .sortedBy { it.day }
    }
    DashaRadarSection(junctions = junctions, todayDay = today, loDay = today - 365f, hiDay = today + 730f)
}

package com.jyotish.sakha.ui.screen.panchanga

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.PanchangaCalculator
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator
import com.jyotish.sakha.ephemeris.muhurta.Vara as MuhurtaVara
import com.jyotish.sakha.ephemeris.panchanga.*
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Panchanga — the five limbs of the Hindu calendar, hand-redesigned.
 *
 * The screen this replaces squeezed each limb's value into a `maxLines = 1`
 * pill sitting on the same row as its name and its description, so anything
 * longer than "Bava" was cut ("Chaturda…", "Vishkum…"). It also printed the
 * weekday twice — once from `LocalDate.dayOfWeek.name` in hardcoded English,
 * once from `Vara.toString()` — and reached for `.displayName` everywhere
 * despite the calculator carrying a localized name for every limb.
 *
 * Every limb now owns a full-width card with room to breathe, and the
 * numbers the calculator was already producing and nobody ever saw —
 * progress through the limb, degrees still to run, the presiding lord,
 * the tithi group, the yoga's nature, the karana's type, the Moon's
 * illumination, both longitudes and the ayanamsa — are on screen.
 */
enum class PanchangaViewType(val titleKey: StringKey) {
    TODAY(StringKey.TAB_TODAY),
    BIRTH(StringKey.TAB_BIRTH_DAY),
    ELEMENTS(StringKey.TAB_ELEMENTS)
}

private fun panchangaLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

private fun panchangaTimeFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a", panchangaLocale(language))

private fun computePanchanga(
    context: Context,
    chart: VedicChart,
    moment: LocalDateTime
): PanchangaData = PanchangaCalculator(context).use { calculator ->
    calculator.calculatePanchanga(
        dateTime = moment,
        latitude = chart.birthData.latitude,
        longitude = chart.birthData.longitude,
        timezone = chart.birthData.timezone
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanchangaScreenRedesigned(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showInfo by remember { mutableStateOf(false) }

    val zoneId = remember(chart) {
        runCatching { ZoneId.of(chart?.birthData?.timezone ?: ZoneId.systemDefault().id) }
            .getOrElse { ZoneId.systemDefault() }
    }
    val nowInZone by rememberCurrentDateTime(zoneId)

    // The old screen re-ran the full Swiss Ephemeris sweep every sixty seconds
    // because it keyed on a clock that ticked that fast. A panchanga limb turns
    // over in hours, so a five-minute bucket is the honest granularity.
    val bucket = remember(nowInZone) { nowInZone.withMinute(nowInZone.minute / 5 * 5).withSecond(0).withNano(0) }

    val todayResult = remember(chart, bucket) {
        chart?.let { c -> runCatching { computePanchanga(context, c, bucket) } }
    }
    val birthResult = remember(chart) {
        chart?.let { c -> runCatching { computePanchanga(context, c, c.birthData.dateTime) } }
    }

    val todayPanchanga = todayResult?.getOrNull()
    val birthPanchanga = birthResult?.getOrNull()

    if (showInfo) {
        PanchangaInfoDialog(onDismiss = { showInfo = false })
    }

    val tabs = listOf(
        TabItem(title = stringResource(StringKey.TAB_TODAY)),
        TabItem(title = stringResource(StringKey.TAB_BIRTH_DAY)),
        TabItem(title = stringResource(StringKey.TAB_ELEMENTS))
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            PanchangaTopBar(
                onBack = onBack,
                onInfoClick = { showInfo = true }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(AppTheme.ScreenBackground)
        ) {
            ModernPillTabRow(
                tabs = tabs,
                selectedIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.padding(top = ScreenSpacing.TightGap)
            )

            when (selectedTab) {
                0 -> PanchangaTodayTab(
                    panchanga = todayPanchanga,
                    failure = todayResult?.exceptionOrNull(),
                    today = bucket.toLocalDate()
                )
                1 -> PanchangaBirthTab(
                    panchanga = birthPanchanga,
                    failure = birthResult?.exceptionOrNull(),
                    chart = chart
                )
                else -> PanchangaElementsTab(
                    today = todayPanchanga,
                    birth = birthPanchanga
                )
            }
        }
    }
}

@Composable
private fun PanchangaTopBar(
    onBack: () -> Unit,
    onInfoClick: () -> Unit
) {
    NeoVedicPageHeader(
        title = stringResource(StringKey.FEATURE_PANCHANGA),
        subtitle = stringResource(StringKeyDosha.PANCHANGA_LIMBS_TITLE),
        onBack = onBack,
        actions = {
            IconButton(onClick = onInfoClick) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(StringKeyAnalysis.PANCHANGA_ABOUT),
                    tint = AppTheme.TextPrimary
                )
            }
        }
    )
}

@Composable
private fun PanchangaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // The title used to be clamped to a single line, which truncated
            // the Nepali heading. A dialog has all the vertical room it needs.
            Text(
                text = stringResource(StringKeyDosha.PANCHANGA_ABOUT_TITLE),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S24,
                lineHeight = NeoVedicFontSizes.S30,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)) {
                KitBody(text = stringResource(StringKeyDosha.PANCHANGA_ABOUT_DESC_1))
                KitBody(text = stringResource(StringKeyDosha.PANCHANGA_ABOUT_DESC_2))
                KitBody(text = stringResource(StringKeyAnalysis.PANCHANGA_ABOUT_DESCRIPTION))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.BTN_BACK),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentPrimary
                )
            }
        },
        containerColor = AppTheme.CardBackground,
        titleContentColor = AppTheme.TextPrimary,
        textContentColor = AppTheme.TextSecondary
    )
}

// ---------------------------------------------------------------------------
// The five limbs, as data
// ---------------------------------------------------------------------------

/**
 * Everything one limb has to say, resolved once in a composable scope so the
 * `LazyListScope` tabs below can stay plain Kotlin.
 *
 * `counter`, `fraction`, `remaining` and `rows` are all values the calculator
 * has always returned and the old screen threw away.
 */
private data class LimbFacts(
    val order: Int,
    val name: String,
    val subtitle: String,
    val value: String,
    val counter: String,
    val fraction: Float,
    val remaining: String,
    val rows: List<Pair<String, String>>,
    val note: String?,
    val noteIcon: ImageVector?,
    val tone: Color
)

@Composable
private fun panchangaLimbs(panchanga: PanchangaData, language: Language): List<LimbFacts> {
    val progressLabel = stringResource(StringKeyAnalysis.PANCHANGA_PROGRESS)
    val remainingLabel = stringResource(StringKeyUIExtra.PAN_STILL_TO_RUN)
    val lordLabel = stringResource(StringKeyAnalysis.PANCHANGA_LORD)
    val natureLabel = stringResource(StringKeyAnalysis.PANCHANGA_NATURE)
    val typeLabel = stringResource(StringKeyAnalysis.PANCHANGA_TYPE)
    val pakshaLabel = stringResource(StringKeyUIExtra.PAN_PAKSHA)
    val groupLabel = stringResource(StringKeyUIExtra.PAN_TITHI_GROUP)
    val padaLabel = stringResource(StringKeyAnalysis.PANCHANGA_PADA)
    val sanskritLabel = stringResource(StringKeyAnalysis.PANCHANGA_SANSKRIT_LABEL)
    val rulingLabel = stringResource(StringKeyAnalysis.PANCHANGA_RULING_PLANET)
    val degreeLabel = stringResource(StringKeyUIExtra.PAN_DEGREE_IN)

    val tithi = panchanga.tithi
    val nakshatra = panchanga.nakshatra
    val yoga = panchanga.yoga
    val karana = panchanga.karana

    val tithiCounter = counterOf(panchanga.tithiInPaksha, 15, language)
    val nakCounter = counterOf(nakshatra.number, 27, language)
    val yogaCounter = counterOf(yoga.number, 27, language)
    val karanaCounter = counterOf(karana.number, 60, language)
    val varaCounter = counterOf(panchanga.vara.number + 1, 7, language)

    val vishtiNote = stringResource(StringKeyUIExtra.PAN_VISHTI_NOTE)
    val yogaGoodNote = stringResource(StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_YOGA_AUSPICIOUS)
    val yogaHardNote = stringResource(StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_YOGA_CHALLENGE)

    return listOf(
        LimbFacts(
            order = 1,
            name = stringResource(StringKeyDosha.PANCHANGA_TITHI_LABEL),
            subtitle = stringResource(StringKeyAnalysis.PANCHANGA_TITHI_SUBTITLE),
            value = tithi.tithi.getLocalizedName(language),
            counter = tithiCounter,
            fraction = (tithi.progress / 100.0).toFloat().coerceIn(0f, 1f),
            remaining = degreesOf(tithi.remainingDegrees),
            rows = listOf(
                pakshaLabel to panchanga.paksha.getLocalizedName(language),
                groupLabel to tithi.group.getLocalizedName(language),
                natureLabel to tithi.group.getLocalizedNature(language),
                lordLabel to tithi.lord.getLocalizedName(language),
                remainingLabel to degreesOf(tithi.remainingDegrees),
                progressLabel to percentOf(tithi.progress)
            ),
            note = null,
            noteIcon = null,
            tone = AppTheme.LifeAreaLove
        ),
        LimbFacts(
            order = 2,
            name = stringResource(StringKeyDosha.PANCHANGA_VARA_LABEL),
            subtitle = stringResource(StringKeyAnalysis.PANCHANGA_VARA_SUBTITLE),
            value = panchanga.vara.getLocalizedName(language),
            counter = varaCounter,
            // A weekday is not a sliding scale, so it reads as a full bar
            // rather than a half-drawn one that would imply otherwise.
            fraction = 1f,
            remaining = "",
            rows = listOf(
                rulingLabel to panchanga.vara.lord.getLocalizedName(language),
                sanskritLabel to panchanga.vara.sanskrit
            ),
            note = stringResource(StringKeyAnalysis.PANCHANGA_VARA_DESC),
            noteIcon = Icons.Outlined.Info,
            tone = AppTheme.AccentPrimary
        ),
        LimbFacts(
            order = 3,
            name = stringResource(StringKeyDosha.PANCHANGA_NAKSHATRA_LABEL),
            subtitle = stringResource(StringKeyAnalysis.PANCHANGA_NAKSHATRA_SUBTITLE),
            value = nakshatra.nakshatra.getLocalizedName(language),
            counter = nakCounter,
            fraction = (nakshatra.progress / 100.0).toFloat().coerceIn(0f, 1f),
            remaining = degreesOf(nakshatra.remainingDegrees),
            rows = listOf(
                padaLabel to counterOf(nakshatra.pada, 4, language),
                lordLabel to nakshatra.lord.getLocalizedName(language),
                degreeLabel to degreesOf(nakshatra.degreeInNakshatra),
                remainingLabel to degreesOf(nakshatra.remainingDegrees),
                progressLabel to percentOf(nakshatra.progress)
            ),
            note = null,
            noteIcon = null,
            tone = AppTheme.AccentGold
        ),
        LimbFacts(
            order = 4,
            name = stringResource(StringKeyDosha.PANCHANGA_YOGA_LABEL),
            subtitle = stringResource(StringKeyAnalysis.PANCHANGA_YOGA_SUBTITLE),
            value = yoga.yoga.getLocalizedName(language),
            counter = yogaCounter,
            fraction = (yoga.progress / 100.0).toFloat().coerceIn(0f, 1f),
            remaining = degreesOf(yoga.remainingDegrees),
            rows = listOf(
                natureLabel to yoga.yoga.nature.getLocalizedName(language),
                sanskritLabel to yoga.yoga.sanskrit,
                remainingLabel to degreesOf(yoga.remainingDegrees),
                progressLabel to percentOf(yoga.progress)
            ),
            note = when (yoga.yoga.nature) {
                YogaNature.AUSPICIOUS -> yogaGoodNote
                YogaNature.INAUSPICIOUS -> yogaHardNote
                YogaNature.MIXED -> null
            },
            noteIcon = when (yoga.yoga.nature) {
                YogaNature.AUSPICIOUS -> Icons.Outlined.CheckCircle
                YogaNature.INAUSPICIOUS -> Icons.Outlined.Warning
                YogaNature.MIXED -> null
            },
            tone = AppTheme.AccentTeal
        ),
        LimbFacts(
            order = 5,
            name = stringResource(StringKeyDosha.PANCHANGA_KARANA_LABEL),
            subtitle = stringResource(StringKeyAnalysis.PANCHANGA_KARANA_SUBTITLE),
            value = karana.karana.getLocalizedName(language),
            counter = karanaCounter,
            fraction = (karana.progress / 100.0).toFloat().coerceIn(0f, 1f),
            remaining = degreesOf(karana.remainingDegrees),
            rows = listOf(
                typeLabel to karana.karana.type.getLocalizedName(language),
                sanskritLabel to karana.karana.sanskrit,
                remainingLabel to degreesOf(karana.remainingDegrees),
                progressLabel to percentOf(karana.progress)
            ),
            note = if (karana.isVishti) vishtiNote else null,
            noteIcon = if (karana.isVishti) Icons.Outlined.Block else null,
            tone = AppTheme.LifeAreaSpiritual
        )
    )
}

/** "12 of 15" — ordered so Nepali can put the total first. */
@Composable
private fun counterOf(index: Int, total: Int, language: Language): String =
    StringResources.get(StringKeyUIExtra.PAN_OF, language, index.localized(), total.localized())

@Composable
private fun degreesOf(value: Double): String = value.localized(1) + "°"

@Composable
private fun percentOf(value: Double): String = value.localized(0) + "%"

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/**
 * One limb, full width.
 *
 * The value used to live in a `maxLines = 1` chip wedged between the limb's
 * name and the right edge; here it is the headline, with the meter and the
 * table underneath it where there is room to wrap.
 */
@Composable
private fun LimbCard(facts: LimbFacts) {
    KitCard {
        KitCardHeader(
            title = facts.value,
            meta = facts.name + "  ·  " + facts.subtitle,
            badge = { KitBadge(text = facts.order.localized(), color = facts.tone) }
        )
        KitInnerDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitFieldLabel(text = facts.counter, modifier = Modifier.weight(1f))
            if (facts.remaining.isNotEmpty()) {
                Text(
                    text = facts.remaining,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S13,
                    color = facts.tone,
                    textAlign = TextAlign.End
                )
            }
        }
        KitMeter(fraction = facts.fraction, color = facts.tone)
        facts.rows.forEach { row ->
            KitDataRow(label = row.first, value = row.second)
        }
        val note = facts.note
        if (note != null) {
            KitNote(text = note, icon = facts.noteIcon, tone = facts.tone)
        }
    }
}

private fun LazyListScope.limbItems(limbs: List<LimbFacts>, keyPrefix: String) {
    item(key = keyPrefix + "-limbs-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.PANCHANGA_FIVE_LIMBS),
            count = limbs.size
        )
    }
    items(count = limbs.size, key = { index -> keyPrefix + "-limb-" + limbs[index].order }) { index ->
        LimbCard(facts = limbs[index])
    }
}

/**
 * The screen's failure state.
 *
 * `calculatePanchanga` genuinely throws — an unusable timezone, a polar
 * latitude where the Sun never sets, a missing ephemeris file. The old screen
 * caught all three into `null` and showed the same blank "unavailable" card,
 * so nobody could tell a missing chart from a broken one.
 */
@Composable
private fun PanchangaFailure(failure: Throwable?, modifier: Modifier = Modifier) {
    val detail = failure?.message
    NeoVedicEmptyState(
        modifier = modifier,
        title = stringResource(StringKeyAnalysis.UI_PANCHANGA_UNAVAILABLE),
        subtitle = if (detail.isNullOrBlank()) {
            stringResource(StringKeyAnalysis.UI_UNABLE_CALC_PANCHANGA)
        } else {
            detail
        },
        icon = Icons.Outlined.CalendarMonth
    )
}

@Composable
private fun PanchangaNoChart(messageKey: StringKeyInterface, modifier: Modifier = Modifier) {
    NeoVedicEmptyState(
        modifier = modifier,
        title = stringResource(StringKeyAnalysis.UI_NO_BIRTH_CHART),
        subtitle = stringResource(messageKey),
        icon = Icons.Outlined.CalendarMonth
    )
}

@Composable
private fun rememberCurrentDateTime(zoneId: ZoneId) = produceState(
    initialValue = LocalDateTime.now(zoneId),
    key1 = zoneId
) {
    while (true) {
        value = LocalDateTime.now(zoneId)
        delay(300_000)
    }
}

private fun Vara.toMuhurtaVara(): MuhurtaVara = when (this) {
    Vara.SUNDAY -> MuhurtaVara.SUNDAY
    Vara.MONDAY -> MuhurtaVara.MONDAY
    Vara.TUESDAY -> MuhurtaVara.TUESDAY
    Vara.WEDNESDAY -> MuhurtaVara.WEDNESDAY
    Vara.THURSDAY -> MuhurtaVara.THURSDAY
    Vara.FRIDAY -> MuhurtaVara.FRIDAY
    Vara.SATURDAY -> MuhurtaVara.SATURDAY
}

// ---------------------------------------------------------------------------
// Tab 0 — today
// ---------------------------------------------------------------------------

@Composable
private fun PanchangaTodayTab(
    panchanga: PanchangaData?,
    failure: Throwable?,
    today: LocalDate
) {
    val language = LocalLanguage.current
    if (panchanga == null) {
        if (failure != null) {
            PanchangaFailure(failure = failure)
        } else {
            PanchangaNoChart(messageKey = StringKeyAnalysis.UI_SELECT_CHART_PANCHANGA)
        }
        return
    }

    val limbs = panchangaLimbs(panchanga, language)
    val heroDate = today.formatLocalized(DateFormat.FULL_WITH_WEEKDAY)
    val heroMeta = panchanga.vara.getLocalizedName(language) +
        "  ·  " + panchanga.paksha.getLocalizedName(language)
    val glance = listOf(
        stringResource(StringKeyDosha.PANCHANGA_TITHI_LABEL) to panchanga.tithi.tithi.getLocalizedName(language),
        stringResource(StringKeyDosha.PANCHANGA_NAKSHATRA_LABEL) to panchanga.nakshatra.nakshatra.getLocalizedName(language),
        stringResource(StringKeyDosha.PANCHANGA_YOGA_LABEL) to panchanga.yoga.yoga.getLocalizedName(language),
        stringResource(StringKeyDosha.PANCHANGA_KARANA_LABEL) to panchanga.karana.karana.getLocalizedName(language),
        stringResource(StringKeyAnalysis.PANCHANGA_RULING_PLANET) to panchanga.vara.lord.getLocalizedName(language)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "today-hero") {
            DayHeroCard(
                title = heroDate,
                meta = heroMeta,
                icon = Icons.Outlined.Today,
                tone = AppTheme.AccentPrimary,
                rows = glance,
                illumination = panchanga.moonPhase
            )
        }

        item(key = "today-timing") { TimingCard(panchanga = panchanga, language = language) }

        item(key = "today-sunmoon") { SunMoonCard(panchanga = panchanga) }

        limbItems(limbs, "today")

        item(key = "today-sky") { SkyPositionsCard(panchanga = panchanga) }
    }
}

/**
 * The card at the head of both the Today and Birth tabs.
 *
 * Its predecessor packed four `PanchangaQuickItem` tiles into two
 * `weight(1f)` rows, each tile clamping its value to one line — so on a
 * narrow phone "Chaturdashi" and "Uttara Bhadrapada" both ended in an
 * ellipsis. These are the same five facts as a plain stack of rows.
 */
@Composable
private fun DayHeroCard(
    title: String,
    meta: String,
    icon: ImageVector,
    tone: Color,
    rows: List<Pair<String, String>>,
    illumination: Double?
) {
    KitCard {
        KitCardHeader(
            title = title,
            meta = meta,
            badge = { KitIconBadge(icon = icon, color = tone) }
        )
        KitInnerDivider()
        rows.forEach { row ->
            KitDataRow(label = row.first, value = row.second)
        }
        if (illumination != null) {
            KitInnerDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KitFieldLabel(
                    text = stringResource(StringKeyUIExtra.PAN_ILLUMINATION),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = percentOf(illumination),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentGold,
                    textAlign = TextAlign.End
                )
            }
            KitMeter(
                fraction = (illumination / 100.0).toFloat().coerceIn(0f, 1f),
                color = AppTheme.AccentGold
            )
        }
    }
}

/**
 * Rahu Kaal, Yamagandam, Gulika Kaal and Abhijit.
 *
 * The old row put the label on the left with `maxLines = 1` and the time
 * range on the right inside a `softWrap = false` chip, which is precisely the
 * arrangement that cuts one or the other in half in Nepali. `KitDataRow` lets
 * both sides wrap, and the two "avoid"/"auspicious" verdicts are stated once
 * per group instead of being repeated under every single row.
 */
@Composable
private fun TimingCard(panchanga: PanchangaData, language: Language) {
    val formatter = panchangaTimeFormatter(language)
    val inauspicious = remember(panchanga.vara, panchanga.sunriseTime, panchanga.sunsetTime) {
        MuhurtaTimeSegmentCalculator.calculateInauspiciousPeriods(
            vara = panchanga.vara.toMuhurtaVara(),
            sunrise = panchanga.sunriseTime,
            sunset = panchanga.sunsetTime
        )
    }
    val abhijit = remember(panchanga.sunriseTime, panchanga.sunsetTime) {
        MuhurtaTimeSegmentCalculator.calculateAbhijitMuhurta(
            sunrise = panchanga.sunriseTime,
            sunset = panchanga.sunsetTime,
            currentTime = panchanga.sunriseTime
        )
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.PANCHANGA_TIMING_AUSPICIOUSNESS),
            meta = windowOf(panchanga.sunriseTime, panchanga.sunsetTime, formatter),
            badge = { KitIconBadge(icon = Icons.Outlined.Schedule, color = AppTheme.AccentTeal) }
        )
        KitInnerDivider()

        KitFieldLabel(
            text = stringResource(StringKeyDosha.PANCHANGA_AVOID_ACTIVITIES),
            color = AppTheme.WarningColor
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.PANCHANGA_RAHU),
            value = windowOf(inauspicious.rahukala.startTime, inauspicious.rahukala.endTime, formatter),
            valueColor = AppTheme.WarningColor
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.PANCHANGA_YAMAGANDAM),
            value = windowOf(inauspicious.yamaghanta.startTime, inauspicious.yamaghanta.endTime, formatter),
            valueColor = AppTheme.WarningColor
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.PANCHANGA_GULIKA),
            value = windowOf(inauspicious.gulikaKala.startTime, inauspicious.gulikaKala.endTime, formatter),
            valueColor = AppTheme.WarningColor
        )

        KitInnerDivider()

        KitFieldLabel(
            text = stringResource(StringKeyDosha.PANCHANGA_AUSPICIOUS_TIMING),
            color = AppTheme.SuccessColor
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.PANCHANGA_ABHIJIT),
            value = windowOf(abhijit.startTime, abhijit.endTime, formatter),
            valueColor = AppTheme.SuccessColor
        )
        KitNote(
            text = stringResource(StringKeyAnalysis.UI_AUSPICIOUS_TIMING),
            icon = Icons.Outlined.CheckCircle,
            tone = AppTheme.SuccessColor
        )
    }
}

private fun windowOf(start: LocalTime, end: LocalTime, formatter: DateTimeFormatter): String =
    start.format(formatter) + " - " + end.format(formatter)

@Composable
private fun SunMoonCard(panchanga: PanchangaData) {
    val rise = stringResource(StringKeyDosha.PANCHANGA_RISE)
    val set = stringResource(StringKeyDosha.PANCHANGA_SET)
    // The Moon skips a rise or a set roughly once a month; "--" said nothing.
    val absent = stringResource(StringKeyUIExtra.PAN_NOT_TODAY)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.PANCHANGA_SUN_MOON),
            badge = { KitIconBadge(icon = Icons.Outlined.LightMode, color = AppTheme.PlanetSun) }
        )
        KitInnerDivider()
        KitFieldLabel(
            text = stringResource(StringKeyDosha.PANCHANGA_SUN),
            color = AppTheme.PlanetSun
        )
        KitDataRow(label = rise, value = panchanga.sunrise)
        KitDataRow(label = set, value = panchanga.sunset)

        KitInnerDivider()
        KitFieldLabel(
            text = stringResource(StringKeyDosha.PANCHANGA_MOON),
            color = AppTheme.PlanetMoon
        )
        KitDataRow(label = rise, value = panchanga.moonrise ?: absent)
        KitDataRow(label = set, value = panchanga.moonset ?: absent)
        KitDataRow(
            label = stringResource(StringKeyUIExtra.PAN_ILLUMINATION),
            value = percentOf(panchanga.moonPhase)
        )
    }
}

/**
 * The raw longitudes. Every one of these was computed and discarded before.
 */
@Composable
private fun SkyPositionsCard(panchanga: PanchangaData) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyUIExtra.PAN_SKY),
            badge = { KitIconBadge(icon = Icons.Outlined.Public, color = AppTheme.AccentTeal) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyUIExtra.PAN_SUN_LONGITUDE),
            value = degreesOf(panchanga.sunLongitude)
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MOON_LONGITUDE),
            value = degreesOf(panchanga.moonLongitude)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.PAN_ELONGATION),
            value = degreesOf(panchanga.tithi.elongation)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.PAN_LUNISOLAR_SUM),
            value = degreesOf(panchanga.yoga.combinedLongitude)
        )
        KitDataRow(
            label = stringResource(StringKey.SETTINGS_AYANAMSA),
            value = degreesOf(panchanga.ayanamsa)
        )
        KitNote(text = stringResource(StringKeyUIExtra.PAN_SKY_NOTE), icon = Icons.Outlined.Info)
    }
}

// ---------------------------------------------------------------------------
// Tab 1 — the birth day
// ---------------------------------------------------------------------------

@Composable
private fun PanchangaBirthTab(
    panchanga: PanchangaData?,
    failure: Throwable?,
    chart: VedicChart?
) {
    val language = LocalLanguage.current
    if (panchanga == null || chart == null) {
        if (failure != null) {
            PanchangaFailure(failure = failure)
        } else {
            PanchangaNoChart(messageKey = StringKeyAnalysis.UI_SELECT_CHART_PANCHANGA)
        }
        return
    }

    val limbs = panchangaLimbs(panchanga, language)
    val birthMoment = chart.birthData.dateTime
    val facts = listOf(
        stringResource(StringKey.LABEL_DATE) to birthMoment.formatLocalized(DateFormat.FULL),
        stringResource(StringKey.LABEL_TIME) to birthMoment.formatLocalized(DateFormat.TIME_ONLY),
        stringResource(StringKeyAnalysis.PANCHANGA_WEEKDAY) to panchanga.vara.getLocalizedName(language),
        stringResource(StringKeyUIExtra.PAN_PAKSHA) to panchanga.paksha.getLocalizedName(language),
        stringResource(StringKeyDosha.PANCHANGA_TITHI_LABEL) to panchanga.tithi.tithi.getLocalizedName(language),
        stringResource(StringKeyDosha.PANCHANGA_NAKSHATRA_LABEL) to panchanga.nakshatra.nakshatra.getLocalizedName(language)
    )
    val reading = getBirthDayInterpretation(panchanga, language)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "birth-hero") {
            DayHeroCard(
                title = chart.birthData.name,
                meta = stringResource(StringKeyAnalysis.PANCHANGA_AT_BIRTH),
                icon = Icons.Outlined.CalendarMonth,
                tone = AppTheme.AccentGold,
                rows = facts,
                illumination = panchanga.moonPhase
            )
        }

        item(key = "birth-reading") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyAnalysis.UI_BIRTH_DAY_SIGNIFICANCE),
                    badge = { KitIconBadge(icon = Icons.Outlined.AutoAwesome, color = AppTheme.AccentGold) }
                )
                KitInnerDivider()
                KitBody(text = reading)
                KitBody(text = stringResource(StringKeyAnalysis.PANCHANGA_BIRTH_INSIGHT))
            }
        }

        limbItems(limbs, "birth")

        item(key = "birth-sky") { SkyPositionsCard(panchanga = panchanga) }
    }
}

private fun getBirthDayInterpretation(panchanga: PanchangaData, language: Language): String {
    return buildString {
        append(
            StringResources.get(
                StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_MAIN,
                language,
                panchanga.vara.getLocalizedName(language),
                panchanga.nakshatra.nakshatra.getLocalizedName(language),
                panchanga.tithi.tithi.getLocalizedName(language)
            )
        )
        append(" ")
        append(
            StringResources.get(
                StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_YOGA,
                language,
                panchanga.yoga.yoga.getLocalizedName(language)
            )
        )
        append(
            when (panchanga.yoga.yoga.nature) {
                YogaNature.AUSPICIOUS ->
                    StringResources.get(StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_YOGA_AUSPICIOUS, language)
                YogaNature.INAUSPICIOUS ->
                    StringResources.get(StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_YOGA_CHALLENGE, language)
                YogaNature.MIXED ->
                    StringResources.get(StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_YOGA_MODERATE, language)
            }
        )
        append(" ")
        append(
            StringResources.get(
                StringKeyAnalysis.PANCHANGA_BIRTH_INTERP_KARANA,
                language,
                panchanga.karana.karana.getLocalizedName(language)
            )
        )
    }
}

// ---------------------------------------------------------------------------
// Tab 2 — what the five limbs are
// ---------------------------------------------------------------------------

private data class ElementFacts(
    val name: String,
    val subtitle: String,
    val description: String,
    val significance: String,
    val today: String?,
    val birth: String?,
    val tone: Color
)

@Composable
private fun panchangaElements(
    today: PanchangaData?,
    birth: PanchangaData?,
    language: Language
): List<ElementFacts> = listOf(
    ElementFacts(
        name = stringResource(StringKeyAnalysis.PANCHANGA_INFO_TITHI_TITLE),
        subtitle = stringResource(StringKeyAnalysis.PANCHANGA_INFO_TITHI_LABEL),
        description = stringResource(StringKeyDosha.PANCHANGA_TITHI_DESC_LONG),
        significance = stringResource(StringKeyDosha.PANCHANGA_TITHI_SIG),
        today = today?.tithi?.tithi?.getLocalizedName(language),
        birth = birth?.tithi?.tithi?.getLocalizedName(language),
        tone = AppTheme.LifeAreaLove
    ),
    ElementFacts(
        name = stringResource(StringKeyAnalysis.PANCHANGA_INFO_VARA_TITLE),
        subtitle = stringResource(StringKeyAnalysis.PANCHANGA_INFO_VARA_LABEL),
        description = stringResource(StringKeyDosha.PANCHANGA_VARA_DESC_LONG),
        significance = stringResource(StringKeyDosha.PANCHANGA_VARA_SIG),
        today = today?.vara?.getLocalizedName(language),
        birth = birth?.vara?.getLocalizedName(language),
        tone = AppTheme.AccentPrimary
    ),
    ElementFacts(
        name = stringResource(StringKeyAnalysis.PANCHANGA_INFO_NAKSHATRA_TITLE),
        subtitle = stringResource(StringKeyAnalysis.PANCHANGA_INFO_NAKSHATRA_LABEL),
        description = stringResource(StringKeyDosha.PANCHANGA_NAKSHATRA_DESC_LONG),
        significance = stringResource(StringKeyDosha.PANCHANGA_NAKSHATRA_SIG),
        today = today?.nakshatra?.nakshatra?.getLocalizedName(language),
        birth = birth?.nakshatra?.nakshatra?.getLocalizedName(language),
        tone = AppTheme.AccentGold
    ),
    ElementFacts(
        name = stringResource(StringKeyAnalysis.PANCHANGA_INFO_YOGA_TITLE),
        subtitle = stringResource(StringKeyAnalysis.PANCHANGA_INFO_YOGA_LABEL),
        description = stringResource(StringKeyDosha.PANCHANGA_YOGA_DESC_LONG),
        significance = stringResource(StringKeyDosha.PANCHANGA_YOGA_SIG),
        today = today?.yoga?.yoga?.getLocalizedName(language),
        birth = birth?.yoga?.yoga?.getLocalizedName(language),
        tone = AppTheme.AccentTeal
    ),
    ElementFacts(
        name = stringResource(StringKeyAnalysis.PANCHANGA_INFO_KARANA_TITLE),
        subtitle = stringResource(StringKeyAnalysis.PANCHANGA_INFO_KARANA_LABEL),
        description = stringResource(StringKeyDosha.PANCHANGA_KARANA_DESC_LONG),
        significance = stringResource(StringKeyDosha.PANCHANGA_KARANA_SIG),
        today = today?.karana?.karana?.getLocalizedName(language),
        birth = birth?.karana?.karana?.getLocalizedName(language),
        tone = AppTheme.LifeAreaSpiritual
    )
)

@Composable
private fun PanchangaElementsTab(
    today: PanchangaData?,
    birth: PanchangaData?
) {
    val language = LocalLanguage.current
    val elements = panchangaElements(today, birth, language)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "elements-intro") {
            KitCard {
                KitBody(text = stringResource(StringKeyDosha.PANCHANGA_INTRO))
            }
        }

        items(
            count = elements.size,
            key = { index -> "element-" + index }
        ) { index ->
            ElementCard(facts = elements[index])
        }
    }
}

/**
 * Each limb explained.
 *
 * The today/birth readings used to sit in two half-width tiles with
 * `maxLines = 1`, so "Uttara Bhadrapada" and "उत्तर भाद्रपद" were both
 * truncated in the one place on the screen whose whole job was naming them.
 */
@Composable
private fun ElementCard(facts: ElementFacts) {
    KitCard {
        KitCardHeader(
            title = facts.name,
            meta = facts.subtitle,
            badge = { KitIconBadge(icon = Icons.Outlined.Brightness2, color = facts.tone) }
        )
        KitInnerDivider()
        KitBody(text = facts.description)

        KitFieldLabel(
            text = stringResource(StringKeyDosha.PANCHANGA_SIGNIFICANCE),
            color = facts.tone
        )
        KitBody(text = facts.significance, color = AppTheme.TextPrimary)

        val todayValue = facts.today
        val birthValue = facts.birth
        if (todayValue != null || birthValue != null) {
            KitInnerDivider()
            if (todayValue != null) {
                KitDataRow(
                    label = stringResource(StringKey.LABEL_TODAY),
                    value = todayValue,
                    valueColor = facts.tone
                )
            }
            if (birthValue != null) {
                KitDataRow(
                    label = stringResource(StringKey.LABEL_BIRTH),
                    value = birthValue,
                    valueColor = AppTheme.AccentGold
                )
            }
        }
    }
}

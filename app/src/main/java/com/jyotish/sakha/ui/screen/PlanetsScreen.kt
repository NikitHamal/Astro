package com.jyotish.sakha.ui.screen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.components.dasha.DashaPageHeader
import com.jyotish.sakha.ui.components.dialogs.PlanetDetailDialog
import com.jyotish.sakha.ui.screen.chartdetail.tabs.DignityStatus
import com.jyotish.sakha.ui.screen.chartdetail.tabs.localizedDisplayName
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlinx.coroutines.delay

private val Nine = listOf(
    Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER,
    Planet.VENUS, Planet.SATURN, Planet.RAHU, Planet.KETU
)
private val Exalted = mapOf(
    Planet.SUN to ZodiacSign.ARIES, Planet.MOON to ZodiacSign.TAURUS, Planet.MARS to ZodiacSign.CAPRICORN,
    Planet.MERCURY to ZodiacSign.VIRGO, Planet.JUPITER to ZodiacSign.CANCER, Planet.VENUS to ZodiacSign.PISCES,
    Planet.SATURN to ZodiacSign.LIBRA
)
private val Debilitated = mapOf(
    Planet.SUN to ZodiacSign.LIBRA, Planet.MOON to ZodiacSign.SCORPIO, Planet.MARS to ZodiacSign.CANCER,
    Planet.MERCURY to ZodiacSign.PISCES, Planet.JUPITER to ZodiacSign.CAPRICORN, Planet.VENUS to ZodiacSign.VIRGO,
    Planet.SATURN to ZodiacSign.ARIES
)

private fun dignityOf(p: PlanetPosition): DignityStatus = when {
    Exalted[p.planet] == p.sign -> DignityStatus.EXALTED
    Debilitated[p.planet] == p.sign -> DignityStatus.DEBILITATED
    p.sign.ruler == p.planet -> DignityStatus.OWN_SIGN
    else -> DignityStatus.NEUTRAL
}

/** The nine grahas as cards: tap to turn one over, tap the arrow on the back for the full reading. */
@Composable
fun PlanetsScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKey.FEATURE_PLANETS),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    var open by remember { mutableStateOf<PlanetPosition?>(null) }
    open?.let { PlanetDetailDialog(planetPosition = it, chart = chart, onDismiss = { open = null }) }

    val cards = remember(chart) { Nine.mapNotNull { p -> chart.planetPositions.firstOrNull { it.planet == p } } }

    Column(modifier = Modifier.fillMaxSize().background(AppTheme.ScreenBackground)) {
        DashaPageHeader(title = stringResource(StringKey.FEATURE_PLANETS), onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(cards.chunked(3)) { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEachIndexed { c, pos ->
                        GrahaCard(index = r * 3 + c, pos = pos, onOpen = { open = pos }, modifier = Modifier.weight(1f))
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun GrahaCard(index: Int, pos: PlanetPosition, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val language = LocalLanguage.current
    var flipped by rememberSaveable(pos.planet) { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 45L)
        shown = true
    }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, tween(460, easing = FastOutSlowInEasing), label = "graha-flip")
    val enter by animateFloatAsState(if (shown) 1f else 0f, tween(380, easing = FastOutSlowInEasing), label = "graha-enter")
    val showFront by remember { derivedStateOf { rot <= 90f } }
    val density = LocalDensity.current.density
    val dignity = dignityOf(pos)
    val tone = when (dignity) {
        DignityStatus.EXALTED, DignityStatus.OWN_SIGN -> AppTheme.SuccessColor
        DignityStatus.DEBILITATED -> AppTheme.ErrorColor
        DignityStatus.NEUTRAL -> AppTheme.WarningColor
    }
    val ink = AppTheme.TextPrimary
    val paper = AppTheme.ScreenBackground
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.75f)
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * 18f * density
                rotationY = rot
                cameraDistance = 14f * density
            }
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button
            ) { flipped = !flipped }
    ) {
        if (showFront) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppTheme.CardBackground, shape)
                    .border(1.dp, AppTheme.BorderColor, shape)
                    .padding(9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "%02d".format(index + 1),
                        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = AppTheme.TextMuted
                    )
                    if (pos.isRetrograde) {
                        Text("R", style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = AppTheme.WarningColor)
                    }
                }
                PixelPlanet(planet = pos.planet, size = 48.dp, color = ink)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pos.planet.getLocalizedName(language),
                        style = JyotishTypeScale.Meta.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(24.dp).height(3.dp).clip(CircleShape).background(tone))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
                    .background(ink, shape)
                    .padding(9.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = pos.sign.getLocalizedName(language),
                        style = JyotishTypeScale.Meta.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = paper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pos.degree.toInt()}\u00B0  H${pos.house}",
                        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp),
                        color = paper.copy(alpha = 0.65f)
                    )
                }
                Column {
                    Text(
                        text = dignity.localizedDisplayName(),
                        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp),
                        color = paper.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pos.nakshatra.getLocalizedName(language),
                        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp),
                        color = paper.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(paper)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onOpen
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = ink, modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

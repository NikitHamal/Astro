package com.jyotish.sakha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.data.api.GeocodingService
import com.jyotish.sakha.data.api.OfflineLocationCatalog
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.displayCaps
import kotlinx.coroutines.delay

/**
 * The birthplace picker.
 *
 * Written for the onboarding flow and kept private to it, which meant the one
 * other screen that asks for a birthplace — the chart form — had a plain text
 * field with a dropdown under it instead. Picking the place a person was born
 * is the same act in both places and should be the same control, so the sheet
 * moved here and the form now opens it.
 *
 * It owns its own query, debounce and results. A caller that had to thread
 * five pieces of search state through itself was how the two screens ended up
 * diverging in the first place; all this needs from a screen is somewhere to
 * send the search and somewhere to put the answer.
 */
@Composable
fun CitySearchSheet(
    onDismiss: () -> Unit,
    onSelectCity: (city: String, region: String, latitude: Double, longitude: Double) -> Unit,
    onSearch: suspend (String) -> Result<List<GeocodingService.GeocodingResult>>
) {
    var query by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GeocodingService.GeocodingResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            isSearching = true
            delay(350)
            onSearch(trimmed).onSuccess { searchResults = it }
            isSearching = false
        } else {
            // Also clears the spinner: a keystroke that takes the query back
            // under two characters cancels this effect mid-flight, and the
            // restart lands here rather than at the line that turns it off.
            searchResults = emptyList()
            isSearching = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.BottomSheetBackground,
        dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .statusBarsPadding()
                .imePadding()
                .padding(
                    horizontal = JyotishTokens.SpaceXL,
                    vertical = JyotishTokens.SpaceLG
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = stringResource(StringKeyUIExtra.ONB_BIRTHPLACE),
                    style = JyotishTypeScale.DisplayTitle,
                    color = AppTheme.TextPrimary
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(StringKey.BTN_CLOSE),
                        tint = AppTheme.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            val placeholder = stringResource(StringKeyUIExtra.ONB_SEARCH_CITY)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                    .background(AppTheme.InputBackground)
                    .border(
                        JyotishTokens.HairlineWidth,
                        AppTheme.BorderColor,
                        RoundedCornerShape(JyotishTokens.ElementCornerRadius)
                    )
                    .padding(
                        horizontal = JyotishTokens.SpaceMD,
                        vertical = JyotishTokens.SpaceSM
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        textStyle = JyotishTypeScale.BodyLarge.copy(color = AppTheme.TextPrimary),
                        singleLine = true,
                        cursorBrush = SolidColor(AppTheme.TextPrimary),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = JyotishTypeScale.BodyLarge,
                                    color = AppTheme.TextSubtle
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(StringKey.LOCATION_CLEAR),
                                tint = AppTheme.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXL))

            Text(
                text = displayCaps(
                    if (query.isBlank()) {
                        stringResource(StringKeyUIExtra.ONB_POPULAR_CITIES)
                    } else {
                        stringResource(StringKeyUIExtra.ONB_SEARCH_RESULTS)
                    }
                ),
                style = JyotishTypeScale.MonoStandfirst,
                color = AppTheme.TextMuted,
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

            // The offline catalogue answers while the network request is still
            // out, so the list is never empty for a place that ships with the
            // app — and stays useful with no connection at all.
            val offlineMatches: List<OfflineLocationCatalog.OfflineLocation> = remember(query) {
                if (query.isNotBlank()) OfflineLocationCatalog.search(query.trim(), 40) else emptyList()
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
            ) {
                if (query.isBlank()) {
                    items(CitySearchDefaults.PopularCities) { city ->
                        CitySearchItemRow(
                            cityName = city.name,
                            regionName = city.region,
                            onClick = {
                                onSelectCity(city.name, city.region, city.latitude, city.longitude)
                            }
                        )
                    }
                } else {
                    val displayList = searchResults.ifEmpty {
                        offlineMatches.map { it.toGeocodingResult() }
                    }

                    if (displayList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(JyotishTokens.SpaceXXL),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        color = AppTheme.TextPrimary,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = stringResource(StringKeyUIExtra.ONB_NO_CITIES),
                                        style = JyotishTypeScale.Body,
                                        color = AppTheme.TextMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(displayList) { result ->
                            val city = result.city
                                ?: result.displayName.split(",").firstOrNull()?.trim()
                                ?: stringResource(StringKey.INPUT_LOCATION)
                            val region = result.state?.let { "$it, ${result.country ?: ""}" }
                                ?: (result.country ?: "")
                            CitySearchItemRow(
                                cityName = city,
                                regionName = region,
                                onClick = {
                                    onSelectCity(city, region, result.latitude, result.longitude)
                                }
                            )
                        }

                        if (isSearching) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(JyotishTokens.SpaceSM),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = AppTheme.TextMuted,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 1.6.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CitySearchItemRow(
    cityName: String,
    regionName: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.NestedCornerRadius))
            .clickable { onClick() }
            .padding(
                horizontal = JyotishTokens.SpaceXS,
                vertical = JyotishTokens.SpaceSM
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cityName,
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary
            )
            Text(
                text = regionName,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            tint = AppTheme.TextSubtle,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = -45f }
        )
    }
}

/** A city the sheet offers before anything has been typed. */
data class PopularCity(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

object CitySearchDefaults {
    /**
     * What the sheet shows on open. Nepal's districts first, since that is who
     * the app is for, then the cities its readers most often ask about abroad.
     */
    val PopularCities: List<PopularCity> = listOf(
        PopularCity("Kathmandu", "Bagmati, Nepal", 27.7172, 85.3240),
        PopularCity("Pokhara", "Kaski, Gandaki, Nepal", 28.2096, 83.9856),
        PopularCity("Lalitpur", "Patan, Bagmati, Nepal", 27.6667, 85.3222),
        PopularCity("Bhaktapur", "Bagmati, Nepal", 27.6710, 85.4298),
        PopularCity("Bharatpur", "Chitwan, Bagmati, Nepal", 27.6833, 84.4333),
        PopularCity("Biratnagar", "Morang, Koshi, Nepal", 26.4525, 87.2718),
        PopularCity("Birgunj", "Parsa, Madhesh, Nepal", 27.0137, 84.8773),
        PopularCity("Butwal", "Rupandehi, Lumbini, Nepal", 27.7000, 83.4500),
        PopularCity("Dharan", "Sunsari, Koshi, Nepal", 26.8124, 87.2834),
        PopularCity("Hetauda", "Makwanpur, Bagmati, Nepal", 27.4286, 85.0333),
        PopularCity("Janakpur", "Dhanusha, Madhesh, Nepal", 26.7288, 85.9244),
        PopularCity("Nepalgunj", "Banke, Lumbini, Nepal", 28.0500, 81.6167),
        PopularCity("Dhangadhi", "Kailali, Sudurpashchim, Nepal", 28.6833, 80.6000),
        PopularCity("Birtamod", "Jhapa, Koshi, Nepal", 26.6385, 87.9892),
        PopularCity("Lumbini", "Rupandehi, Lumbini, Nepal", 27.4833, 83.2750),
        PopularCity("London", "England, United Kingdom", 51.5074, -0.1278),
        PopularCity("New Delhi", "Delhi, India", 28.6139, 77.2090),
        PopularCity("Tokyo", "Kanto, Japan", 35.6762, 139.6503),
        PopularCity("Sydney", "New South Wales, Australia", -33.8688, 151.2093),
        PopularCity("Dubai", "Dubai, United Arab Emirates", 25.2048, 55.2708)
    )
}

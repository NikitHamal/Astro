package com.jyotish.sakha.ui.screen.chartdetail.tabs

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.screen.yogas.YogasContent

/**
 * The yogas tab of the chart detail screen.
 *
 * This file used to be eight hundred lines: its own summary card, its own
 * category filter, its own yoga card, its own strength badge, its own colour
 * and icon tables, its own number formatting — all of it a fork of the Yogas
 * screen that had drifted away from it. A reader who opened yogas from the
 * home grid and a reader who opened the yogas tab of a chart saw two different
 * designs of the same data, and any fix had to be made twice.
 *
 * There is one implementation now. The tab is the difference between them:
 * no scaffold, no page header, and the chart-detail tab's own padding.
 */
@Composable
fun YogasTabContent(
    chart: VedicChart,
    onNavigateToDetailedYoga: (Yoga) -> Unit = {}
) {
    YogasContent(
        chart = chart,
        modifier = Modifier,
        contentPadding = PaddingValues(
            start = ScreenSpacing.ScreenHorizontal,
            end = ScreenSpacing.ScreenHorizontal,
            top = ScreenSpacing.ScreenTop,
            bottom = ScreenSpacing.ScreenBottom
        ),
        onNavigateToDetailedYoga = onNavigateToDetailedYoga
    )
}

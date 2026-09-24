package com.jyotish.sakha.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.abs
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized
import com.jyotish.sakha.ui.theme.JyotishTokens

/**
 * High-fidelity Cosmic Wheel Picker Column
 * Features:
 * - Smooth snapping to exact center slot
 * - Cylindrical 3D perspective with scale, alpha and rotation falloff
 * - Center selector indicator
 * - Edge fade masks
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> CosmicWheelPickerColumn(
    items: List<T>,
    initialIndex: Int,
    onItemSelected: (T, Int) -> Unit,
    modifier: Modifier = Modifier,
    visibleItemCount: Int = 5,
    itemHeight: Dp = 42.dp,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    highlightColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f),
    fadeColor: Color = MaterialTheme.colorScheme.background,
    labelProvider: (T) -> String = { it.toString() }
) {
    if (items.isEmpty()) return

    // Offset by visibleItemCount / 2 so the first item can center
    val halfCount = visibleItemCount / 2
    val totalHeight = itemHeight * visibleItemCount
    val itemHeightPx = with(LocalDensity.current) { itemHeight.toPx() }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // Track centered item index
    val selectedIndex by remember {
        derivedStateOf {
            val firstIndex = listState.firstVisibleItemIndex
            val firstOffset = listState.firstVisibleItemScrollOffset
            val floatIndex = firstIndex + (firstOffset / itemHeightPx)
            val centerIndex = (floatIndex + 0.5f).toInt()
            centerIndex.coerceIn(0, items.lastIndex)
        }
    }

    // Scroll to initial index once upon composition
    LaunchedEffect(initialIndex) {
        if (initialIndex in items.indices && initialIndex != selectedIndex) {
            listState.scrollToItem(initialIndex)
        }
    }

    // Notify caller when settled
    var lastNotifiedIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(selectedIndex, listState.isScrollInProgress) {
        if (!listState.isScrollInProgress && selectedIndex != lastNotifiedIndex && selectedIndex in items.indices) {
            lastNotifiedIndex = selectedIndex
            onItemSelected(items[selectedIndex], selectedIndex)
        }
    }

    Box(
        modifier = modifier
            .height(totalHeight)
            .clip(RoundedCornerShape(JyotishTokens.NestedCornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        // Selection slot background highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .background(
                    color = highlightColor,
                    shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius)
                )
        )

        LazyColumn(
            state = listState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight * halfCount),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                count = items.size,
                key = { it }
            ) { index ->
                val isSelected = index == selectedIndex

                // Derive visual progress relative to center slot
                val itemOffsetProgress by remember {
                    derivedStateOf {
                        val firstIndex = listState.firstVisibleItemIndex
                        val firstOffset = listState.firstVisibleItemScrollOffset
                        val currentFloatPos = firstIndex + (firstOffset / itemHeightPx)
                        val distanceFromCenter = (index - currentFloatPos).coerceIn(-3f, 3f)
                        distanceFromCenter
                    }
                }

                val distanceAbs = abs(itemOffsetProgress)
                val scale = (1f - (distanceAbs * 0.12f)).coerceIn(0.72f, 1f)
                val alpha = (1f - (distanceAbs * 0.38f)).coerceIn(0.12f, 1f)
                val rotateX = itemOffsetProgress * -22f // 3D cylinder roll effect

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            rotationX = rotateX
                            cameraDistance = 12f * density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // The selected row used to be set two points larger as
                    // well as heavier. The cylinder already scales every row by
                    // its distance from centre, so the size change was applied
                    // twice and made the type jump as the wheel settled. One
                    // step, one emphasized cut.
                    Text(
                        text = labelProvider(items[index]),
                        style = if (isSelected) {
                            JyotishTypeScale.Subheading.emphasized()
                        } else {
                            JyotishTypeScale.Subheading
                        },
                        color = if (isSelected) textColor else textColor.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Top and bottom edge gradient masks for authentic cylinder fade
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.32f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            fadeColor,
                            fadeColor.copy(alpha = 0.7f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.32f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            fadeColor.copy(alpha = 0.7f),
                            fadeColor
                        )
                    )
                )
        )
    }
}

/**
 * Cosmic Date Picker (Day, Month, Year) with integrated Year Slider & Stepper
 */
@Composable
fun CosmicDatePicker(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val fadeColor = MaterialTheme.colorScheme.background
    val highlightColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)

    val days = remember(date.year, date.monthValue) {
        val length = date.lengthOfMonth()
        (1..length).toList()
    }
    val months = remember { Month.entries.toList() }
    val years = remember { (1930..2026).toList() }

    val dayIndex = remember(date.dayOfMonth, days) {
        days.indexOf(date.dayOfMonth).coerceAtLeast(0)
    }
    val monthIndex = remember(date.monthValue) {
        months.indexOf(date.month).coerceAtLeast(0)
    }
    val yearIndex = remember(date.year, years) {
        years.indexOf(date.year).coerceAtLeast(0)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 3-Column Drum Wheel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Day Column
            CosmicWheelPickerColumn(
                items = days,
                initialIndex = dayIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedDay, _ ->
                    if (selectedDay != date.dayOfMonth) {
                        val maxDay = date.withDayOfMonth(1).lengthOfMonth()
                        val validDay = selectedDay.coerceAtMost(maxDay)
                        onDateChange(date.withDayOfMonth(validDay))
                    }
                },
                labelProvider = { String.format(Locale.US, "%02d", it) },
                modifier = Modifier.weight(1f)
            )

            // 2. Month Column
            CosmicWheelPickerColumn(
                items = months,
                initialIndex = monthIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedMonth, _ ->
                    if (selectedMonth != date.month) {
                        val targetMonthDate = date.withMonth(selectedMonth.value)
                        val maxDay = targetMonthDate.lengthOfMonth()
                        val validDay = date.dayOfMonth.coerceAtMost(maxDay)
                        onDateChange(targetMonthDate.withDayOfMonth(validDay))
                    }
                },
                labelProvider = { it.getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH) },
                modifier = Modifier.weight(1.8f)
            )

            // 3. Year Column
            CosmicWheelPickerColumn(
                items = years,
                initialIndex = yearIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedYear, _ ->
                    if (selectedYear != date.year) {
                        val targetYearDate = date.withYear(selectedYear)
                        val maxDay = targetYearDate.lengthOfMonth()
                        val validDay = date.dayOfMonth.coerceAtMost(maxDay)
                        onDateChange(targetYearDate.withDayOfMonth(validDay))
                    }
                },
                labelProvider = { it.toString() },
                modifier = Modifier.weight(1.2f)
            )
        }
    }
}

/**
 * Cosmic Bikram Sambat (BS) Date Picker (Day, Month, Year) with integrated Year Slider & Stepper
 */
@Composable
fun CosmicBSDatePicker(
    date: com.jyotish.sakha.core.common.BikramSambatConverter.BSDate,
    onDateChange: (com.jyotish.sakha.core.common.BikramSambatConverter.BSDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val fadeColor = MaterialTheme.colorScheme.background
    val highlightColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)

    val maxDays = remember(date.year, date.month) {
        com.jyotish.sakha.core.common.BikramSambatConverter.getDaysInMonth(date.year, date.month) ?: 30
    }
    val days = remember(maxDays) { (1..maxDays).toList() }
    val months = remember { com.jyotish.sakha.core.common.BikramSambatConverter.BSMonth.entries.toList() }
    val minYear = 1970
    val maxYear = 2085
    val years = remember { (minYear..maxYear).toList() }

    val dayIndex = remember(date.day, days) {
        days.indexOf(date.day).coerceAtLeast(0)
    }
    val monthIndex = remember(date.month) {
        (date.month - 1).coerceIn(0, 11)
    }
    val yearIndex = remember(date.year, years) {
        years.indexOf(date.year).coerceAtLeast(0)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 3-Column Drum Wheel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Day Column
            CosmicWheelPickerColumn(
                items = days,
                initialIndex = dayIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedDay, _ ->
                    if (selectedDay != date.day) {
                        val validDay = selectedDay.coerceIn(1, maxDays)
                        onDateChange(date.copy(day = validDay))
                    }
                },
                labelProvider = { String.format(Locale.US, "%02d", it) },
                modifier = Modifier.weight(1f)
            )

            // 2. Month Column (Baishakh..Chaitra)
            CosmicWheelPickerColumn(
                items = months,
                initialIndex = monthIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedMonth, _ ->
                    if (selectedMonth.index != date.month) {
                        val newMonthDays = com.jyotish.sakha.core.common.BikramSambatConverter.getDaysInMonth(date.year, selectedMonth.index) ?: 30
                        val validDay = date.day.coerceAtMost(newMonthDays)
                        onDateChange(date.copy(month = selectedMonth.index, day = validDay))
                    }
                },
                labelProvider = { it.englishName },
                modifier = Modifier.weight(1.8f)
            )

            // 3. Year Column
            CosmicWheelPickerColumn(
                items = years,
                initialIndex = yearIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedYear, _ ->
                    if (selectedYear != date.year) {
                        val newYearDays = com.jyotish.sakha.core.common.BikramSambatConverter.getDaysInMonth(selectedYear, date.month) ?: 30
                        val validDay = date.day.coerceAtMost(newYearDays)
                        onDateChange(date.copy(year = selectedYear, day = validDay))
                    }
                },
                labelProvider = { it.toString() },
                modifier = Modifier.weight(1.2f)
            )
        }
    }
}

/**
 * Cosmic Time Picker (Hour, Minute, AM/PM) with 1-Minute Precision Slider & Steppers
 */
@Composable
fun CosmicTimePicker(
    hour: Int,         // 1..12
    minute: Int,       // 0..59 (1-minute precision)
    isAm: Boolean,     // true = AM, false = PM
    onTimeChange: (hour: Int, minute: Int, isAm: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val fadeColor = MaterialTheme.colorScheme.background
    val highlightColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)

    val hours = remember { (1..12).toList() }
    val minutes = remember { (0..59).toList() } // 1-minute increments!
    val amPmList = remember { listOf("AM", "PM") }

    val hourIndex = remember(hour) {
        hours.indexOf(hour).coerceAtLeast(0)
    }
    val minuteIndex = remember(minute) {
        minutes.indexOf(minute).coerceAtLeast(0)
    }
    val amPmIndex = remember(isAm) {
        if (isAm) 0 else 1
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 3-Column Drum Wheel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Hour Column
            CosmicWheelPickerColumn(
                items = hours,
                initialIndex = hourIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedHour, _ ->
                    if (selectedHour != hour) {
                        onTimeChange(selectedHour, minute, isAm)
                    }
                },
                labelProvider = { String.format(Locale.US, "%02d", it) },
                modifier = Modifier.weight(1f)
            )

            // Colon separator
            Text(
                text = ":",
                style = JyotishTypeScale.DisplayTitle,
                color = textColor.copy(alpha = 0.8f)
            )

            // 2. Minute Column (1-minute increments)
            CosmicWheelPickerColumn(
                items = minutes,
                initialIndex = minuteIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedMinute, _ ->
                    if (selectedMinute != minute) {
                        onTimeChange(hour, selectedMinute, isAm)
                    }
                },
                labelProvider = { String.format(Locale.US, "%02d", it) },
                modifier = Modifier.weight(1f)
            )

            // 3. AM / PM Column
            CosmicWheelPickerColumn(
                items = amPmList,
                initialIndex = amPmIndex,
                textColor = textColor,
                fadeColor = fadeColor,
                highlightColor = highlightColor,
                onItemSelected = { selectedAmPm, _ ->
                    val newIsAm = selectedAmPm == "AM"
                    if (newIsAm != isAm) {
                        onTimeChange(hour, minute, newIsAm)
                    }
                },
                labelProvider = { it },
                modifier = Modifier.weight(1.1f)
            )
        }
    }
}

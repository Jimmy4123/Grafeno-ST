package com.example.ui.screens.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CategoryDistributionItem
import com.example.domain.model.DailyActivityBar
import com.example.domain.model.StatsTimeRange
import com.example.domain.model.TelemetryCategory
import com.example.domain.model.TimeSlotMetric
import com.example.domain.model.TopTitleMetric
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onPlayTitle: (TopTitleMetric) -> Unit,
    onOpenAnime: (String) -> Unit,
    contentBottomPadding: Dp,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val preset = LocalArcticTheme.current

    LaunchedEffect(Unit) {
        viewModel.refreshCacheSize()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentBottomPadding + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Top Period Filter Row (Hoy | 7D | 30D | Todo) + Circular Chart Toggle Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatsTimeRange.entries.forEach { range ->
                    val selected = state.selectedRange == range
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) preset.primaryAccent else preset.glassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) preset.primaryAccent else preset.glassBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.selectRange(range) }
                            .testTag("stats_range_${range.name}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) preset.onPrimaryAccent else KoriPalette.TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = if (state.showLibraryBreakdown) preset.primaryAccent else preset.activePillBg,
                    border = BorderStroke(
                        1.dp,
                        if (state.showLibraryBreakdown) preset.primaryAccent else preset.glassBorder,
                    ),
                ) {
                    IconButton(
                        onClick = { viewModel.toggleLibraryBreakdown() },
                        modifier = Modifier.testTag("stats_toggle_library_summary"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "Alternar resumen de biblioteca",
                            tint = if (state.showLibraryBreakdown) preset.onPrimaryAccent else preset.primaryAccent,
                        )
                    }
                }
            }
        }

        // Optional Real Library Summary Drawer toggled by Top-Right Chart Button
        item {
            AnimatedVisibility(visible = state.showLibraryBreakdown) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Resumen de biblioteca local",
                                style = MaterialTheme.typography.titleSmall,
                                color = KoriPalette.TextPrimary,
                            )
                            Text(
                                text = "${state.libraryStats.savedTitlesCount} guardados • ${String.format("%.1f", state.cacheSizeMb)} MB caché",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextSecondary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MiniLibraryChip("Viendo", state.libraryStats.watchingCount, preset.primaryAccent, Modifier.weight(1f))
                            MiniLibraryChip("Pendiente", state.libraryStats.planToWatchCount, KoriPalette.BadgeAmber, Modifier.weight(1f))
                            MiniLibraryChip("Completado", state.libraryStats.completedTitlesCount, KoriPalette.BadgeEmerald, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. Daily Goal & Streak Summary Card
        item {
            DailyGoalSummaryCard(
                state = state,
                onSelectDailyGoal = { minutes -> viewModel.setDailyGoalMinutes(minutes) },
            )
        }

        // 3. Automatic Category Distribution (Donut + 3 Interactive Category Cards)
        item {
            CategoryDistributionCard(
                selectedRange = state.selectedRange,
                totalWatchedMs = state.periodWatchedMs,
                items = state.categoryDistribution,
                inspectedCategory = state.inspectedCategory,
                onSelectCategory = { viewModel.toggleInspectCategory(it) },
            )
        }

        // 4. 7-Day Activity Stacked Bars
        item {
            SevenDayActivityCard(bars = state.sevenDayActivity)
        }

        // 5. Pace & Time-of-Day Distribution Card
        item {
            PaceAndTimeOfDayCard(
                averageSpeed = state.averageSpeed,
                dominantSlot = state.dominantSlot,
                timeSlots = state.timeSlots,
            )
        }

        // 6. Top Titles of Selected Period
        item {
            TopTitlesPeriodCard(
                topTitles = state.topTitles,
                onOpenAnime = onOpenAnime,
                onPlayTitle = onPlayTitle,
            )
        }
    }
}

@Composable
private fun MiniLibraryChip(
    label: String,
    count: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val preset = LocalArcticTheme.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = preset.glassSurfaceElevated,
        border = BorderStroke(1.dp, preset.glassBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
                maxLines = 1,
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                color = tint,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DailyGoalSummaryCard(
    state: StatsUiState,
    onSelectDailyGoal: (Int) -> Unit,
) {
    val preset = LocalArcticTheme.current
    val goalOptions = listOf(30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h")

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Circular Daily Goal Ring
                Box(
                    modifier = Modifier.size(102.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = preset.glassBorder.copy(alpha = 0.45f)
                    val activeColor = preset.primaryAccent
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 10.dp.toPx()
                        val diameter = size.minDimension - strokePx
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        val arcSize = Size(diameter, diameter)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        if (state.dailyGoalFraction > 0f) {
                            drawArc(
                                color = activeColor,
                                startAngle = -90f,
                                sweepAngle = (360f * state.dailyGoalFraction).coerceAtLeast(6f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.dailyGoalPercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = preset.primaryAccent,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Meta hoy",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextSecondary,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatDurationCompact(state.periodWatchedMs),
                        style = MaterialTheme.typography.displaySmall,
                        color = KoriPalette.TextPrimary,
                    )
                    Text(
                        text = "Hoy: ${formatDurationCompact(state.todayWatchedMs)} / ${state.dailyGoalMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = KoriPalette.TextSecondary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = "${state.currentStreakDays}d racha",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KoriPalette.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Mejor ${state.bestStreakDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextMuted,
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = KoriPalette.BadgeEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = "${state.periodCompletedEpisodes}/${state.periodTotalEpisodes}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KoriPalette.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Completados",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextMuted,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Daily Goal Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Meta diaria",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextMuted,
                    modifier = Modifier.padding(end = 4.dp),
                )
                goalOptions.forEach { (minutes, label) ->
                    val selected = state.dailyGoalMinutes == minutes
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) preset.primaryAccent else preset.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) preset.primaryAccent else preset.glassBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDailyGoal(minutes) }
                            .testTag("stats_goal_$minutes"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) preset.onPrimaryAccent else KoriPalette.TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDistributionCard(
    selectedRange: StatsTimeRange,
    totalWatchedMs: Long,
    items: List<CategoryDistributionItem>,
    inspectedCategory: TelemetryCategory?,
    onSelectCategory: (TelemetryCategory) -> Unit,
) {
    val preset = LocalArcticTheme.current
    val inspectedItem = items.firstOrNull { it.category == inspectedCategory }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Distribución automática",
                    style = MaterialTheme.typography.titleLarge,
                    color = KoriPalette.TextPrimary,
                )
                Text(
                    text = if (inspectedItem != null) {
                        "${inspectedItem.category.label}: ${formatDurationCompact(inspectedItem.watchedMs)} • ${inspectedItem.completedEpisodes} comp."
                    } else {
                        "Toca una categoría para inspeccionar"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (inspectedItem != null) categoryColor(inspectedItem.category) else KoriPalette.TextMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Donut Chart
                Box(
                    modifier = Modifier.size(134.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val emptyRingColor = preset.glassBorder.copy(alpha = 0.45f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 18.dp.toPx()
                        val diameter = size.minDimension - strokePx
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        val arcSize = Size(diameter, diameter)

                        if (totalWatchedMs <= 0L) {
                            drawArc(
                                color = emptyRingColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx),
                            )
                        } else {
                            var startAngle = -90f
                            items.forEach { item ->
                                if (item.watchedMs > 0L) {
                                    val sweep = ((item.watchedMs.toFloat() / totalWatchedMs.toFloat()) * 360f)
                                        .coerceAtLeast(3f)
                                    val isFocused = inspectedCategory == null || inspectedCategory == item.category
                                    val color = categoryColor(item.category).copy(
                                        alpha = if (isFocused) 1f else 0.28f,
                                    )
                                    val width = if (inspectedCategory == item.category) strokePx + 3.dp.toPx() else strokePx
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = width, cap = StrokeCap.Butt),
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = inspectedItem?.category?.shortLabel ?: selectedRange.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextMuted,
                        )
                        Text(
                            text = formatDurationCompact(inspectedItem?.watchedMs ?: totalWatchedMs),
                            style = MaterialTheme.typography.titleMedium,
                            color = KoriPalette.TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // 3 Interactive Category Cards
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { item ->
                        val catColor = categoryColor(item.category)
                        val isInspected = inspectedCategory == item.category
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isInspected) preset.activePillBg else preset.glassSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isInspected) catColor else preset.glassBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectCategory(item.category) }
                                .testTag("stats_category_${item.category.name}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(catColor),
                                    )
                                    Column {
                                        Text(
                                            text = item.category.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = KoriPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.completedEpisodes} comp.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoriPalette.TextMuted,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatDurationCompact(item.watchedMs),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KoriPalette.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${item.percentage}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = catColor,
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
private fun SevenDayActivityCard(
    bars: List<DailyActivityBar>,
) {
    val preset = LocalArcticTheme.current
    val maxDayMs = bars.maxOfOrNull { it.totalMs }?.coerceAtLeast(60_000L) ?: 60_000L

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Actividad de 7 días",
                    style = MaterialTheme.typography.titleLarge,
                    color = KoriPalette.TextPrimary,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot("Peli", KoriPalette.BadgeCyan)
                    LegendDot("Serie", KoriPalette.BadgeAmber)
                    LegendDot("OVA", KoriPalette.BadgePurple)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.forEach { bar ->
                    val totalFraction = (bar.totalMs.toFloat() / maxDayMs.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(144.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(preset.glassSurfaceElevated),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (bar.totalMs > 0L) {
                                val moviesH = if (bar.moviesMs > 0L) {
                                    (totalFraction * (bar.moviesMs.toFloat() / bar.totalMs.toFloat())).coerceAtLeast(0.06f)
                                } else 0f
                                val seriesH = if (bar.seriesMs > 0L) {
                                    (totalFraction * (bar.seriesMs.toFloat() / bar.totalMs.toFloat())).coerceAtLeast(0.06f)
                                } else 0f
                                val ovasH = if (bar.ovasMs > 0L) {
                                    (totalFraction * (bar.ovasMs.toFloat() / bar.totalMs.toFloat())).coerceAtLeast(0.06f)
                                } else 0f

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(totalFraction.coerceAtLeast(0.08f)),
                                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Bottom),
                                ) {
                                    if (ovasH > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(ovasH)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(KoriPalette.BadgePurple),
                                        )
                                    }
                                    if (seriesH > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(seriesH)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(KoriPalette.BadgeAmber),
                                        )
                                    }
                                    if (moviesH > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(moviesH)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(KoriPalette.BadgeCyan),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = bar.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bar.dayLabel == "Hoy") preset.primaryAccent else KoriPalette.TextMuted,
                            fontWeight = if (bar.dayLabel == "Hoy") FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KoriPalette.TextMuted,
        )
    }
}

@Composable
private fun PaceAndTimeOfDayCard(
    averageSpeed: Float,
    dominantSlot: com.example.domain.model.DayPeriodSlot?,
    timeSlots: List<TimeSlotMetric>,
) {
    val preset = LocalArcticTheme.current
    val maxSlotMs = timeSlots.maxOfOrNull { it.watchedMs }?.coerceAtLeast(1L) ?: 1L
    val speedLabel = if (kotlin.math.abs((averageSpeed * 100).toInt() % 10) != 0) {
        String.format("%.2fx", averageSpeed)
    } else {
        String.format("%.1fx", averageSpeed)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = preset.glassSurfaceElevated,
                    border = BorderStroke(1.dp, preset.glassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(preset.primaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = preset.primaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = speedLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = KoriPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Ritmo medio",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = preset.glassSurfaceElevated,
                    border = BorderStroke(1.dp, preset.glassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(KoriPalette.BadgeAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = dominantSlot?.label ?: "Sin datos",
                                style = MaterialTheme.typography.titleMedium,
                                color = KoriPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = dominantSlot?.rangeLabel ?: "00-24h",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                timeSlots.forEach { metric ->
                    val fraction = if (metric.watchedMs > 0L) {
                        (metric.watchedMs.toFloat() / maxSlotMs.toFloat()).coerceIn(0.04f, 1f)
                    } else {
                        0f
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = metric.slot.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = KoriPalette.TextSecondary,
                            modifier = Modifier.width(84.dp),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(preset.glassSurfaceElevated),
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(preset.primaryAccent),
                                )
                            }
                        }
                        Text(
                            text = formatDurationCompact(metric.watchedMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = KoriPalette.TextPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(56.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopTitlesPeriodCard(
    topTitles: List<TopTitleMetric>,
    onOpenAnime: (String) -> Unit,
    onPlayTitle: (TopTitleMetric) -> Unit,
) {
    val preset = LocalArcticTheme.current
    val maxTitleMs = topTitles.maxOfOrNull { it.watchedMs }?.coerceAtLeast(1L) ?: 1L

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = preset.primaryAccent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Top títulos del periodo",
                    style = MaterialTheme.typography.titleLarge,
                    color = KoriPalette.TextPrimary,
                )
            }

            if (topTitles.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = preset.glassSurfaceElevated,
                    border = BorderStroke(1.dp, preset.glassBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Sin sesiones registradas en este periodo. Reproduce un episodio para ver tus métricas reales en tiempo real.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriPalette.TextSecondary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                topTitles.forEachIndexed { index, item ->
                    val catColor = categoryColor(item.category)
                    val fraction = (item.watchedMs.toFloat() / maxTitleMs.toFloat()).coerceIn(0.05f, 1f)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = preset.glassSurfaceElevated,
                        border = BorderStroke(1.dp, preset.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenAnime(item.slug) }
                            .testTag("stats_top_title_${index + 1}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (index == 0) KoriPalette.BadgeAmber else KoriPalette.TextMuted,
                                fontWeight = FontWeight.Bold,
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = catColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, catColor.copy(alpha = 0.35f)),
                                    ) {
                                        Text(
                                            text = item.category.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = catColor,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(preset.glassBorder.copy(alpha = 0.4f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(catColor),
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatDurationCompact(item.watchedMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KoriPalette.TextPrimary,
                                )
                                IconButton(
                                    onClick = { onPlayTitle(item) },
                                    modifier = Modifier.testTag("stats_play_top_${index + 1}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Reproducir ${item.title}",
                                        tint = KoriPalette.TextSecondary,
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

private fun categoryColor(category: TelemetryCategory): Color = when (category) {
    TelemetryCategory.MOVIES -> KoriPalette.BadgeCyan
    TelemetryCategory.SERIES -> KoriPalette.BadgeAmber
    TelemetryCategory.OVAS_SPECIALS -> KoriPalette.BadgePurple
}

private fun formatDurationCompact(ms: Long): String {
    if (ms <= 0L) return "0 s"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        minutes > 0L -> "${minutes} min"
        else -> "${seconds} s"
    }
}

@Composable
fun StatPillCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val preset = LocalArcticTheme.current
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = preset.primaryAccent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

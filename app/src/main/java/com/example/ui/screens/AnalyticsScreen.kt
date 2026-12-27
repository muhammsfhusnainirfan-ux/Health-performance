package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.MainUiState
import com.example.ui.components.CardContainer
import com.example.ui.components.PerformanceScoreRing
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.PulseTheme
import com.example.util.DailyScorePoint
import com.example.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    uiState: MainUiState,
    onSelectPeriod: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.analytics
    val goal = uiState.preferences.dailyGoalPercent
    var inspectedPointIdx by remember(uiState.analyticsPeriodDays, snapshot.trendPoints.size) {
        mutableIntStateOf((snapshot.trendPoints.size - 1).coerceAtLeast(0))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Period Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Performance",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${snapshot.totalLoggedCount} logged check-ins · ${DateUtils.formatDuration(snapshot.periodFocusedMinutes)} focused",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(3.dp)
                ) {
                    listOf(7 to "7D", 30 to "30D").forEach { (days, label) ->
                        val selected = uiState.analyticsPeriodDays == days
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { onSelectPeriod(days) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("period_${days}d"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Hero Row: Score Ring + Streak & Avg Stats
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    PerformanceScoreRing(
                        scorePercent = snapshot.todayScore,
                        goalPercent = goal,
                        size = 136.dp,
                        strokeWidth = 13.dp,
                        subtitle = "TODAY"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(PulseTheme.colors.delayedContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = PulseTheme.colors.delayed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "${snapshot.currentStreakDays} day streak",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Best: ${snapshot.bestStreakDays}d (≥$goal%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStat("Avg", "${snapshot.periodAverageScore}%")
                            MiniStat("On-Time", "${snapshot.todayOnTime}")
                            MiniStat("Delay", "${snapshot.todayDelayed}")
                            MiniStat("Skip", "${snapshot.todaySkipped}")
                        }
                    }
                }
            }
        }

        // Scoring Formula Legend
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ScoreLegendDot("On-Time 100%", PulseTheme.colors.onTime)
                ScoreLegendDot("Delay 70%", PulseTheme.colors.delayed)
                ScoreLegendDot("Partial ≤60%", PulseTheme.colors.partial)
                ScoreLegendDot("Skip 0%", PulseTheme.colors.skipped)
            }
        }

        // Completion Trend Chart
        item {
            val inspected = snapshot.trendPoints.getOrNull(inspectedPointIdx)
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Completion Trend",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (inspected != null) {
                                    "${DateUtils.monthDayLabel(inspected.dateIso)} · ${inspected.scorePercent}% · ${inspected.loggedCount} blocks"
                                } else "Tap a bar to inspect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Goal $goal%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TrendBarChart(
                        points = snapshot.trendPoints,
                        goalPercent = goal,
                        selectedIndex = inspectedPointIdx,
                        onSelectIndex = { inspectedPointIdx = it }
                    )
                }
            }
        }

        // Best & Worst Time-of-Day Slots
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SlotHighlightCard(
                    title = "BEST SLOT",
                    label = snapshot.bestSlot?.label ?: "—",
                    detail = snapshot.bestSlot?.let { "${it.averageScore}% · ${it.rangeLabel}" } ?: "Log more blocks",
                    accent = PulseTheme.colors.onTime,
                    container = PulseTheme.colors.onTimeContainer,
                    isBest = true,
                    modifier = Modifier.weight(1f)
                )
                SlotHighlightCard(
                    title = "WORST SLOT",
                    label = snapshot.worstSlot?.label ?: "—",
                    detail = snapshot.worstSlot?.let { "${it.averageScore}% · ${it.rangeLabel}" } ?: "Need 2+ slots",
                    accent = PulseTheme.colors.skipped,
                    container = PulseTheme.colors.skippedContainer,
                    isBest = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Time-of-Day Breakdown
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Time-of-Day Performance",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    snapshot.timeSlots.forEach { slot ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${slot.label} (${slot.rangeLabel})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (slot.loggedCount > 0) "${slot.averageScore}% · ${slot.loggedCount}" else "No data",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (slot.averageScore / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = when {
                                    slot.averageScore >= goal -> PulseTheme.colors.onTime
                                    slot.averageScore >= 55 -> MaterialTheme.colorScheme.primary
                                    slot.averageScore > 0 -> PulseTheme.colors.delayed
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Category Breakdown
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    snapshot.categoryBreakdown.forEach { item ->
                        val catColor = categoryColor(item.category)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = categoryIcon(item.category),
                                        contentDescription = item.category.label,
                                        tint = catColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = item.category.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = DateUtils.formatDuration(item.totalMinutes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${item.averageScore}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = catColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (item.averageScore / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = catColor,
                                trackColor = catColor.copy(alpha = 0.14f)
                            )
                        }
                    }
                }
            }
        }

        // Skip Reasons
        if (snapshot.skipReasons.isNotEmpty()) {
            item {
                CardContainer(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Top Skip Reasons",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            snapshot.skipReasons.forEach { rc ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PulseTheme.colors.skippedContainer.copy(alpha = 0.7f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = rc.reason.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PulseTheme.colors.skipped
                                    )
                                    Text(
                                        text = "×${rc.count}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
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
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScoreLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SlotHighlightCard(
    title: String,
    label: String,
    detail: String,
    accent: Color,
    container: Color,
    isBest: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(container.copy(alpha = 0.55f))
            .border(1.dp, accent.copy(alpha = 0.25f), MaterialTheme.shapes.large)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = if (isBest) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrendBarChart(
    points: List<DailyScorePoint>,
    goalPercent: Int,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    if (points.isEmpty()) return
    val onTimeColor = PulseTheme.colors.onTime
    val primaryColor = MaterialTheme.colorScheme.primary
    val delayedColor = PulseTheme.colors.delayed
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset ->
                        val slotWidth = size.width.toFloat() / points.size.coerceAtLeast(1)
                        val tapped = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                        onSelectIndex(tapped)
                    }
                }
        ) {
            val count = points.size
            val slotW = size.width / count
            val barW = (slotW * if (count <= 7) 0.52f else 0.68f).coerceAtLeast(4f)
            val corner = CornerRadius(barW / 2f, barW / 2f)

            // Dashed goal reference line
            val goalY = size.height * (1f - goalPercent / 100f)
            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            points.forEachIndexed { idx, pt ->
                val x = idx * slotW + (slotW - barW) / 2f
                // Track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = corner
                )
                if (pt.scorePercent > 0) {
                    val h = (pt.scorePercent / 100f) * size.height
                    val baseColor = when {
                        pt.scorePercent >= goalPercent -> onTimeColor
                        pt.scorePercent >= 55 -> primaryColor
                        else -> delayedColor
                    }
                    val color = if (idx == selectedIndex) baseColor else baseColor.copy(alpha = 0.6f)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = corner
                    )
                }
            }
        }

        // X-axis labels (all for 7D, sparse for 30D)
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                val showLabel = points.size <= 7 || idx == 0 || idx == points.lastIndex || idx % 5 == 0
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (showLabel) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == selectedIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

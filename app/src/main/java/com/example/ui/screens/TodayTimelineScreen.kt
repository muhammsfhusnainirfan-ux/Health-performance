package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.CheckInStatus
import com.example.model.TimelineEntry
import com.example.ui.FocusTimerState
import com.example.ui.MainUiState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.PriorityDot
import com.example.ui.components.StatusPill
import com.example.ui.components.categoryColor
import com.example.ui.theme.FocusCardBg
import com.example.ui.theme.FocusCardBgEnd
import com.example.ui.theme.FocusCardBorder
import com.example.ui.theme.FocusCardMuted
import com.example.ui.theme.FocusCardOnBg
import com.example.ui.theme.PulseTheme
import com.example.ui.theme.StatusDelayedBright
import com.example.ui.theme.StatusOnTimeBright
import com.example.ui.theme.StatusPartialBright
import com.example.ui.theme.StatusSkippedBright
import com.example.util.DateUtils
import kotlin.math.roundToInt

private const val TIMELINE_START_HOUR = 6
private const val TIMELINE_END_HOUR = 23
private val HOUR_HEIGHT_DP = 76.dp

@Composable
fun TodayTimelineScreen(
    uiState: MainUiState,
    timerState: FocusTimerState,
    onSelectDate: (String) -> Unit,
    onQuickCheckIn: (TimelineEntry, CheckInStatus) -> Unit,
    onOpenCheckInSheet: (TimelineEntry, CheckInStatus) -> Unit,
    onToggleTimer: (TimelineEntry) -> Unit,
    onResetTimer: () -> Unit,
    onShiftBlock: (TimelineEntry, Int) -> Unit,
    onMoveBlockTo: (TimelineEntry, Int) -> Unit,
    onAddRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { DateUtils.todayIso() }
    val dateWindow = remember(todayIso) { (-3..3).map { DateUtils.offsetDaysIso(it, todayIso) } }
    val isViewingToday = uiState.selectedDateIso == todayIso

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Score Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = DateUtils.fullDateLabel(uiState.selectedDateIso),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.todayCompletedCount}/${uiState.todayTotalCount} blocks done · Goal ${uiState.preferences.dailyGoalPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (uiState.todayScore >= uiState.preferences.dailyGoalPercent) PulseTheme.colors.onTimeContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${uiState.todayScore}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (uiState.todayScore >= uiState.preferences.dailyGoalPercent) PulseTheme.colors.onTime
                            else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Compact 7-day strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(dateWindow) { dateIso ->
                    val selected = dateIso == uiState.selectedDateIso
                    val isToday = dateIso == todayIso
                    Column(
                        modifier = Modifier
                            .width(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectDate(dateIso) }
                            .padding(vertical = 10.dp)
                            .testTag("date_pill_$dateIso"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = DateUtils.shortDayName(dateIso).uppercase().take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${DateUtils.dayNumber(dateIso)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }

        // Next Up Hero Card with built-in Focus Timer
        val nextUp = uiState.nextUpEntry
        if (nextUp != null) {
            item {
                NextUpFocusCard(
                    entry = nextUp,
                    timerState = timerState,
                    onToggleTimer = { onToggleTimer(nextUp) },
                    onResetTimer = onResetTimer,
                    onQuickCheckIn = { status ->
                        if (status == CheckInStatus.PARTIAL || status == CheckInStatus.SKIPPED) {
                            onOpenCheckInSheet(nextUp, status)
                        } else {
                            onQuickCheckIn(nextUp, status)
                        }
                    },
                    onCardClick = { onOpenCheckInSheet(nextUp, if (nextUp.status.isLogged) nextUp.status else CheckInStatus.ON_TIME) }
                )
            }
        }

        // Timeline section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "HOURLY TIMELINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Long-press block to drag · ±15m snap",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        // Empty state or Interactive Hourly Timeline
        if (uiState.timelineEntries.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No blocks scheduled",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add a time-blocked routine for this day or switch to a preset in Routines.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onAddRoutine) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Block")
                        }
                    }
                }
            }
        } else {
            item {
                InteractiveHourlyTimeline(
                    entries = uiState.timelineEntries,
                    showCurrentTimeLine = isViewingToday,
                    onCardTap = { entry ->
                        onOpenCheckInSheet(entry, if (entry.status.isLogged) entry.status else CheckInStatus.ON_TIME)
                    },
                    onQuickCheckIn = onQuickCheckIn,
                    onOpenCheckInSheet = onOpenCheckInSheet,
                    onShiftBlock = onShiftBlock,
                    onMoveBlockTo = onMoveBlockTo
                )
            }
        }
    }
}

@Composable
private fun NextUpFocusCard(
    entry: TimelineEntry,
    timerState: FocusTimerState,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onQuickCheckIn: (CheckInStatus) -> Unit,
    onCardClick: () -> Unit
) {
    val isThisTimer = timerState.routineId == entry.routineId
    val elapsedSecs = if (isThisTimer) timerState.elapsedSeconds else 0L
    val isRunning = isThisTimer && timerState.isRunning
    val plannedSecs = (entry.plannedMinutes * 60L).coerceAtLeast(60L)
    val progress = (elapsedSecs.toFloat() / plannedSecs.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(FocusCardBg, FocusCardBgEnd)))
            .border(1.dp, FocusCardBorder, RoundedCornerShape(22.dp))
            .clickable { onCardClick() }
            .padding(18.dp)
            .testTag("next_up_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = StatusOnTimeBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isRunning) "FOCUS ACTIVE" else if (entry.status.isLogged) "CURRENT BLOCK" else "NEXT UP",
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusCardOnBg,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${DateUtils.formatMinuteOfDay(entry.scheduledStartMinute)} – ${DateUtils.formatMinuteOfDay(entry.scheduledEndMinute)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusCardMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = FocusCardOnBg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.category.label} · ${DateUtils.formatDuration(entry.plannedMinutes)} planned" +
                        if (entry.notes.isNotBlank()) " · ${entry.notes}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = FocusCardMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Built-in Focus Timer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = "Focus timer",
                        tint = if (isRunning) StatusOnTimeBright else FocusCardMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = DateUtils.formatTimerSeconds(elapsedSecs),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                letterSpacing = 1.sp
                            ),
                            color = FocusCardOnBg
                        )
                        Text(
                            text = "of ${entry.plannedMinutes}m focused",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusCardMuted
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isThisTimer && elapsedSecs > 0L) {
                        IconButton(
                            onClick = onResetTimer,
                            modifier = Modifier.testTag("focus_timer_reset")
                        ) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "Reset focus timer",
                                tint = FocusCardMuted
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = onToggleTimer,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isRunning) StatusDelayedBright else StatusOnTimeBright,
                            contentColor = Color(0xFF062118)
                        ),
                        modifier = Modifier.testTag("focus_timer_toggle")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isRunning) "Pause timer" else "Start focus timer"
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isThisTimer && elapsedSecs > 0L) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = StatusOnTimeBright,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }

            // One-tap check-in row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickDarkActionButton(
                    label = "On-Time",
                    accent = StatusOnTimeBright,
                    onClick = { onQuickCheckIn(CheckInStatus.ON_TIME) },
                    modifier = Modifier.weight(1f).testTag("hero_checkin_ontime")
                )
                QuickDarkActionButton(
                    label = "Delayed",
                    accent = StatusDelayedBright,
                    onClick = { onQuickCheckIn(CheckInStatus.DELAYED) },
                    modifier = Modifier.weight(1f).testTag("hero_checkin_delayed")
                )
                QuickDarkActionButton(
                    label = "Partial",
                    accent = StatusPartialBright,
                    onClick = { onQuickCheckIn(CheckInStatus.PARTIAL) },
                    modifier = Modifier.weight(1f).testTag("hero_checkin_partial")
                )
                QuickDarkActionButton(
                    label = "Skip",
                    accent = StatusSkippedBright,
                    onClick = { onQuickCheckIn(CheckInStatus.SKIPPED) },
                    modifier = Modifier.weight(1f).testTag("hero_checkin_skip")
                )
            }
        }
    }
}

@Composable
private fun QuickDarkActionButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.15f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun InteractiveHourlyTimeline(
    entries: List<TimelineEntry>,
    showCurrentTimeLine: Boolean,
    onCardTap: (TimelineEntry) -> Unit,
    onQuickCheckIn: (TimelineEntry, CheckInStatus) -> Unit,
    onOpenCheckInSheet: (TimelineEntry, CheckInStatus) -> Unit,
    onShiftBlock: (TimelineEntry, Int) -> Unit,
    onMoveBlockTo: (TimelineEntry, Int) -> Unit
) {
    val density = LocalDensity.current
    val hourHeightPx = with(density) { HOUR_HEIGHT_DP.toPx() }
    val minMinute = remember(entries) {
        minOf(TIMELINE_START_HOUR * 60, (entries.minOfOrNull { it.scheduledStartMinute } ?: 360) / 60 * 60)
    }
    val maxMinute = remember(entries) {
        maxOf(TIMELINE_END_HOUR * 60, (((entries.maxOfOrNull { it.scheduledEndMinute } ?: 1320) + 59) / 60) * 60)
    }
    val startHour = minMinute / 60
    val endHour = maxMinute / 60
    val totalHeightDp = HOUR_HEIGHT_DP * (endHour - startHour).coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeightDp)
    ) {
        // Hour gridlines and labels
        for (hour in startHour..endHour) {
            val yOffset = HOUR_HEIGHT_DP * (hour - startHour)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = yOffset),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateUtils.formatHourShort(hour),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.width(48.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                )
            }
        }

        // Current time live indicator line
        val currentMinute = DateUtils.currentMinuteOfDay()
        if (showCurrentTimeLine && currentMinute in minMinute..maxMinute) {
            val fractionHours = (currentMinute - minMinute) / 60f
            val yPx = (fractionHours * hourHeightPx).roundToInt()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, yPx) }
                    .zIndex(5f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(44.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.85f))
                )
            }
        }

        // Draggable time-block cards
        entries.forEach { entry ->
            DraggableTimelineCard(
                entry = entry,
                minMinute = minMinute,
                maxMinute = maxMinute,
                hourHeightPx = hourHeightPx,
                onTap = { onCardTap(entry) },
                onQuickDone = { onQuickCheckIn(entry, CheckInStatus.ON_TIME) },
                onQuickSkip = { onOpenCheckInSheet(entry, CheckInStatus.SKIPPED) },
                onSnooze15 = { onShiftBlock(entry, 15) },
                onMoveTo = { newStart -> onMoveBlockTo(entry, newStart) }
            )
        }
    }
}

@Composable
private fun DraggableTimelineCard(
    entry: TimelineEntry,
    minMinute: Int,
    maxMinute: Int,
    hourHeightPx: Float,
    onTap: () -> Unit,
    onQuickDone: () -> Unit,
    onQuickSkip: () -> Unit,
    onSnooze15: () -> Unit,
    onMoveTo: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val catColor = categoryColor(entry.category)
    var dragOffsetPx by remember(entry.logId, entry.scheduledStartMinute) { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val baseTopPx = ((entry.scheduledStartMinute - minMinute) / 60f) * hourHeightPx
    val blockHeightDp = ((entry.plannedMinutes / 60f) * HOUR_HEIGHT_DP.value)
        .coerceAtLeast(62f)
        .dp
    val previewStartMin = remember(entry.scheduledStartMinute, dragOffsetPx, hourHeightPx) {
        val deltaMinutes = (dragOffsetPx / hourHeightPx) * 60f
        (((entry.scheduledStartMinute + deltaMinutes + 7.5f) / 15f).toInt() * 15)
            .coerceIn(minMinute, (maxMinute - entry.plannedMinutes).coerceAtLeast(minMinute))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, end = 2.dp)
            .offset { IntOffset(0, (baseTopPx + dragOffsetPx).roundToInt()) }
            .height(blockHeightDp)
            .zIndex(if (isDragging) 10f else 1f)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (isDragging) 2.dp else 1.dp,
                color = if (isDragging) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .pointerInput(entry.logId, entry.isFromDeletedRoutine) {
                if (entry.isFromDeletedRoutine) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        isDragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetPx += dragAmount.y
                    },
                    onDragEnd = {
                        isDragging = false
                        val target = previewStartMin
                        dragOffsetPx = 0f
                        if (target != entry.scheduledStartMinute) {
                            onMoveTo(target)
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragOffsetPx = 0f
                    }
                )
            }
            .clickable { onTap() }
            .testTag("timeline_block_${entry.routineId}")
    ) {
        // Left category accent stripe
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(catColor)
                .align(Alignment.CenterStart)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!entry.isFromDeletedRoutine) {
                        Icon(
                            Icons.Outlined.DragIndicator,
                            contentDescription = "Long-press to drag and reschedule",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                StatusPill(
                    status = entry.status,
                    partialPercent = entry.partialPercent,
                    scorePercent = if (entry.status.isLogged) entry.scorePercent else null
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isDragging) "→ ${DateUtils.formatMinuteOfDay(previewStartMin)}"
                        else "${DateUtils.formatMinuteOfDay(entry.scheduledStartMinute)}–${DateUtils.formatMinuteOfDay(entry.scheduledEndMinute)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDragging) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Medium
                    )
                    if (blockHeightDp >= 72.dp) {
                        PriorityDot(priority = entry.priority)
                    }
                    if (entry.actualMinutes > 0 && entry.status.isLogged) {
                        Text(
                            text = "${entry.actualMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Quick actions (minimum 48dp touch targets via unsized IconButton)
                if (!entry.isFromDeletedRoutine) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSnooze15,
                            modifier = Modifier.testTag("snooze_${entry.routineId}")
                        ) {
                            Icon(
                                Icons.Outlined.Snooze,
                                contentDescription = "Snooze 15 minutes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onQuickDone,
                            modifier = Modifier.testTag("done_${entry.routineId}")
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Mark completed on time",
                                tint = if (entry.status == CheckInStatus.ON_TIME) PulseTheme.colors.onTime
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

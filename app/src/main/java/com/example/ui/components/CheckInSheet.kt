package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CheckInStatus
import com.example.model.SkipReason
import com.example.model.TimelineEntry
import com.example.model.scoreForStatus
import com.example.ui.theme.PulseTheme
import com.example.util.DateUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CheckInSheet(
    entry: TimelineEntry,
    initialStatus: CheckInStatus = if (entry.status.isLogged) entry.status else CheckInStatus.ON_TIME,
    initialActualMinutes: Int = entry.actualMinutes.takeIf { it > 0 } ?: entry.plannedMinutes,
    onDismiss: () -> Unit,
    onSaveCheckIn: (status: CheckInStatus, partialPercent: Int, actualMinutes: Int, skipReason: SkipReason?, note: String) -> Unit,
    onReschedule: (newStartMinute: Int) -> Unit,
    onClearCheckIn: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStatus by remember(entry.logId, initialStatus) { mutableStateOf(initialStatus) }
    var partialPercent by remember(entry.logId) {
        mutableIntStateOf(if (entry.partialPercent in 5..95) entry.partialPercent else 60)
    }
    var actualMinutes by remember(entry.logId) {
        mutableIntStateOf(initialActualMinutes.coerceIn(0, 360))
    }
    var skipReason by remember(entry.logId) { mutableStateOf(entry.skipReason) }
    var note by remember(entry.logId) { mutableStateOf(entry.logNote) }
    var scheduledStart by remember(entry.logId) { mutableIntStateOf(entry.scheduledStartMinute) }

    val previewScore = remember(selectedStatus, partialPercent, actualMinutes, entry.plannedMinutes) {
        scoreForStatus(selectedStatus, partialPercent, actualMinutes, entry.plannedMinutes)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CategoryBadge(category = entry.category)
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${DateUtils.formatMinuteOfDay(entry.scheduledStartMinute)} – ${DateUtils.formatMinuteOfDay(entry.scheduledEndMinute)} · ${DateUtils.formatDuration(entry.plannedMinutes)} planned",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_checkin_sheet")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            // Status Selector Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CHECK-IN STATUS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val statuses = listOf(
                    CheckInStatus.ON_TIME to "100%",
                    CheckInStatus.DELAYED to "70%",
                    CheckInStatus.PARTIAL to "≤60%",
                    CheckInStatus.SKIPPED to "0%"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    statuses.forEach { (status, pts) ->
                        val selected = selectedStatus == status
                        val accent = statusColor(status)
                        val container = statusContainerColor(status)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedStatus = status }
                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                .testTag("checkin_status_${status.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = status.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = pts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Partial Slider
            AnimatedVisibility(visible = selectedStatus == CheckInStatus.PARTIAL) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PulseTheme.colors.partialContainer.copy(alpha = 0.55f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Completion progress",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$partialPercent%  →  ${(partialPercent * 0.6f).toInt()} pts",
                            style = MaterialTheme.typography.labelMedium,
                            color = PulseTheme.colors.partial,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = partialPercent.toFloat(),
                        onValueChange = {
                            val snapped = ((it / 5f).roundToInt() * 5).coerceIn(5, 95)
                            partialPercent = snapped
                            actualMinutes = (entry.plannedMinutes * snapped / 100).coerceAtLeast(5)
                        },
                        valueRange = 5f..95f,
                        colors = SliderDefaults.colors(
                            thumbColor = PulseTheme.colors.partial,
                            activeTrackColor = PulseTheme.colors.partial
                        ),
                        modifier = Modifier.testTag("partial_percent_slider")
                    )
                }
            }

            // Skip Reason Tags
            AnimatedVisibility(visible = selectedStatus == CheckInStatus.SKIPPED) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "REASON TAG (OPTIONAL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SkipReason.entries.forEach { reason ->
                            FilterChip(
                                selected = skipReason == reason,
                                onClick = { skipReason = if (skipReason == reason) null else reason },
                                label = { Text(reason.label) },
                                modifier = Modifier.testTag("skip_reason_${reason.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Actual Minutes Stepper (when not skipped)
            AnimatedVisibility(visible = selectedStatus != CheckInStatus.SKIPPED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Actual minutes spent",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Planned: ${entry.plannedMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { actualMinutes = (actualMinutes - 5).coerceAtLeast(0) }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease 5 minutes")
                        }
                        Text(
                            text = "${actualMinutes}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { actualMinutes = (actualMinutes + 5).coerceAtMost(360) }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Increase 5 minutes")
                        }
                    }
                }
            }

            // Quick Reschedule Section (only for active routine blocks)
            if (!entry.isFromDeletedRoutine) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RESCHEDULE TODAY ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = "Scheduled start time",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${DateUtils.formatMinuteOfDay(scheduledStart)} – ${DateUtils.formatMinuteOfDay((scheduledStart + entry.plannedMinutes).coerceAtMost(1440))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row {
                            TextButton(onClick = {
                                scheduledStart = (scheduledStart - 15).coerceAtLeast(0)
                            }) { Text("-15m") }
                            TextButton(onClick = {
                                scheduledStart = (scheduledStart + 15).coerceAtMost(1440 - entry.plannedMinutes)
                            }) { Text("+15m") }
                        }
                    }
                    if (scheduledStart != entry.scheduledStartMinute) {
                        OutlinedButton(
                            onClick = {
                                onReschedule(scheduledStart)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("apply_reschedule_button")
                        ) {
                            Text("Move Block to ${DateUtils.formatMinuteOfDay(scheduledStart)}")
                        }
                    }
                }
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Reflection note (optional)") },
                placeholder = { Text("What helped or got in the way?") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("checkin_note_input")
            )

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.status.isLogged) {
                    OutlinedButton(
                        onClick = {
                            onClearCheckIn()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("clear_checkin_button")
                    ) {
                        Text("Reset")
                    }
                }
                Button(
                    onClick = {
                        onSaveCheckIn(
                            selectedStatus,
                            partialPercent,
                            if (selectedStatus == CheckInStatus.SKIPPED) 0 else actualMinutes,
                            if (selectedStatus == CheckInStatus.SKIPPED) skipReason else null,
                            note
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_checkin_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Check-In ($previewScore%)")
                }
            }
        }
    }
}

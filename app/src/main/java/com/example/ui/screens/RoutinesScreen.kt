package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.RoutinePreset
import com.example.ui.MainUiState
import com.example.ui.components.CardContainer
import com.example.ui.components.CategoryBadge
import com.example.ui.components.PriorityDot
import com.example.ui.components.categoryColor
import com.example.ui.theme.PulseTheme
import com.example.util.DateUtils

@Composable
fun RoutinesScreen(
    uiState: MainUiState,
    onAddRoutine: () -> Unit,
    onEditRoutine: (RoutineBlock) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onApplyPreset: (RoutinePreset) -> Unit,
    onSaveCustomPreset: (name: String, description: String, iconKey: String) -> Unit,
    onDeletePreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Blocks, 1 = Presets
    var categoryFilter by remember { mutableStateOf<RoutineCategory?>(null) }
    var presetToApply by remember { mutableStateOf<RoutinePreset?>(null) }
    var showCreatePresetDialog by remember { mutableStateOf(false) }

    val filteredRoutines = remember(uiState.activeRoutines, categoryFilter) {
        if (categoryFilter == null) uiState.activeRoutines
        else uiState.activeRoutines.filter { it.category == categoryFilter }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Routines & Presets",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.activeRoutines.size} active blocks · ${uiState.presets.size} templates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Segmented Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Active Blocks", "Preset Templates").forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { selectedTab = idx }
                            .testTag("routines_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            // Category filter row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text("All") }
                        )
                    }
                    items(RoutineCategory.entries) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            if (filteredRoutines.isEmpty()) {
                item {
                    CardContainer(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No routines match",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap + to create a new recurring time block.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onAddRoutine) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Routine")
                            }
                        }
                    }
                }
            } else {
                items(filteredRoutines, key = { it.id }) { routine ->
                    RoutineTemplateCard(
                        routine = routine,
                        onEdit = { onEditRoutine(routine) },
                        onToggleReminder = { onToggleReminder(routine.id, !routine.reminderEnabled) },
                        onDelete = { onDeleteRoutine(routine.id) }
                    )
                }
            }
        } else {
            // Save current schedule as custom preset
            item {
                OutlinedButton(
                    onClick = { showCreatePresetDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_preset_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Current Routine as Preset")
                }
            }

            items(uiState.presets, key = { it.id }) { preset ->
                PresetCard(
                    preset = preset,
                    onApply = { presetToApply = preset },
                    onDelete = if (!preset.id.startsWith("preset_weekday") && !preset.id.startsWith("preset_sprint") && !preset.id.startsWith("preset_recovery")) {
                        { onDeletePreset(preset.id) }
                    } else null
                )
            }
        }
    }

    // Apply Preset Confirmation
    presetToApply?.let { preset ->
        AlertDialog(
            onDismissRequest = { presetToApply = null },
            title = { Text("Apply \"${preset.name}\"?") },
            text = {
                Text("This updates your active schedule with ${preset.blocks.size} time blocks going forward. All past check-in logs and analytics stay safely preserved.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyPreset(preset)
                        presetToApply = null
                    },
                    modifier = Modifier.testTag("confirm_apply_preset")
                ) {
                    Text("Apply Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { presetToApply = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Create Custom Preset Dialog
    if (showCreatePresetDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePresetDialog = false },
            title = { Text("Save Routine Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Snapshots your ${uiState.activeRoutines.size} active blocks into a reusable template.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(50) },
                        label = { Text("Preset name") },
                        placeholder = { Text("e.g., Deep Launch Week") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it.take(180) },
                        label = { Text("Description (optional)") },
                        maxLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveCustomPreset(name, desc, "WORK")
                            showCreatePresetDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Save Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePresetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RoutineTemplateCard(
    routine: RoutineBlock,
    onEdit: () -> Unit,
    onToggleReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = categoryColor(routine.category)
    CardContainer(modifier = Modifier.fillMaxWidth().clickable { onEdit() }) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryBadge(category = routine.category)
                    PriorityDot(priority = routine.priority)
                }
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${DateUtils.formatMinuteOfDay(routine.startMinute)}–${DateUtils.formatMinuteOfDay(routine.endMinute)} (${DateUtils.formatDuration(routine.durationMinutes)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DateUtils.formatDaysSummary(routine.daysOfWeek),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleReminder) {
                    Icon(
                        imageVector = if (routine.reminderEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                        contentDescription = if (routine.reminderEnabled) "Disable reminder" else "Enable reminder",
                        tint = if (routine.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit routine",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: RoutinePreset,
    onApply: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val icon: ImageVector = when (preset.iconKey) {
        "BOLT" -> Icons.Outlined.Bolt
        "SPA" -> Icons.Outlined.Spa
        else -> Icons.Outlined.WorkOutline
    }
    CardContainer(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (preset.isActive) PulseTheme.colors.onTimeContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = preset.name,
                            tint = if (preset.isActive) PulseTheme.colors.onTime else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (preset.isActive) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PulseTheme.colors.onTime,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PulseTheme.colors.onTimeContainer)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${preset.blocks.size} blocks · ${DateUtils.formatDuration(preset.blocks.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(15) })} total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete custom preset",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Text(
                text = preset.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Preview pills of first 3 blocks
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                preset.blocks.take(3).forEach { block ->
                    Text(
                        text = "${DateUtils.formatMinuteOfDay(block.startMinute)} ${block.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Button(
                onClick = onApply,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_preset_${preset.id}")
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (preset.isActive) "Re-apply Preset" else "Apply to Future Schedule")
            }
        }
    }
}

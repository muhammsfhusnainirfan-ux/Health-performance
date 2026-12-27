package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.CheckInStatus
import com.example.model.RoutineBlock
import com.example.model.TimelineEntry
import com.example.ui.MainViewModel
import com.example.ui.components.CheckInSheet
import com.example.ui.components.RoutineEditorSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayTimelineScreen
import com.example.ui.theme.RoutinePulseTheme

private enum class PulseDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", "Today", Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
    ROUTINES("routines", "Routines", Icons.Filled.EventRepeat, Icons.Outlined.EventRepeat),
    ANALYTICS("analytics", "Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            RoutinePulseTheme(themeMode = uiState.preferences.themeMode) {
                RoutinePulseRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun RoutinePulseRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(PulseDestination.TODAY) }

    // Sheets state
    var checkInTarget by remember { mutableStateOf<Pair<TimelineEntry, CheckInStatus>?>(null) }
    var showRoutineEditor by remember { mutableStateOf(false) }
    var routineToEdit by remember { mutableStateOf<RoutineBlock?>(null) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    // Back gesture returns secondary tabs to Today
    BackHandler(enabled = currentTab != PulseDestination.TODAY) {
        currentTab = PulseDestination.TODAY
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab == PulseDestination.TODAY || currentTab == PulseDestination.ROUTINES) {
                    FloatingActionButton(
                        onClick = {
                            routineToEdit = null
                            showRoutineEditor = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_routine_fab")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add routine block")
                    }
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        PulseDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        PulseDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                        when (currentTab) {
                            PulseDestination.TODAY -> TodayTimelineScreen(
                                uiState = uiState,
                                timerState = timerState,
                                onSelectDate = viewModel::selectDate,
                                onQuickCheckIn = { entry, status -> viewModel.logCheckIn(entry, status) },
                                onOpenCheckInSheet = { entry, status -> checkInTarget = entry to status },
                                onToggleTimer = viewModel::toggleTimerFor,
                                onResetTimer = viewModel::resetTimer,
                                onShiftBlock = viewModel::shiftBlockMinutes,
                                onMoveBlockTo = viewModel::rescheduleBlockTo,
                                onAddRoutine = {
                                    routineToEdit = null
                                    showRoutineEditor = true
                                }
                            )

                            PulseDestination.ROUTINES -> RoutinesScreen(
                                uiState = uiState,
                                onAddRoutine = {
                                    routineToEdit = null
                                    showRoutineEditor = true
                                },
                                onEditRoutine = { routine ->
                                    routineToEdit = routine
                                    showRoutineEditor = true
                                },
                                onDeleteRoutine = viewModel::deleteRoutine,
                                onToggleReminder = viewModel::toggleRoutineReminder,
                                onApplyPreset = viewModel::applyPreset,
                                onSaveCustomPreset = viewModel::saveCurrentAsPreset,
                                onDeletePreset = viewModel::deletePreset
                            )

                            PulseDestination.ANALYTICS -> AnalyticsScreen(
                                uiState = uiState,
                                onSelectPeriod = viewModel::selectAnalyticsPeriod
                            )

                            PulseDestination.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                cloudSyncStatus = cloudSyncStatus,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetRemindersEnabled = viewModel::setRemindersEnabled,
                                onSetReminderLeadMinutes = viewModel::setReminderLeadMinutes,
                                onSetDailyGoal = viewModel::setDailyGoalPercent,
                                onSetAutoCloudSync = viewModel::setAutoCloudSync,
                                onSendTestReminder = viewModel::sendTestNotification,
                                onBackupToCloud = viewModel::backupToCloud,
                                onRestoreFromCloud = viewModel::restoreFromCloud,
                                onClearCloudStatus = viewModel::clearCloudStatus,
                                onBuildCsv = viewModel::buildCsvExport,
                                onBuildJson = viewModel::buildJsonExport,
                                onResetDemoData = viewModel::resetDemoData,
                                onClearAllLogs = viewModel::clearAllLogs,
                                onMessage = viewModel::postMessage
                            )
                        }
                    }
                }
            }
        }
    }

    // Detailed Check-In Sheet
    checkInTarget?.let { (entry, status) ->
        val timerMins = if (timerState.routineId == entry.routineId && timerState.elapsedSeconds >= 60L) {
            (timerState.elapsedSeconds / 60L).toInt()
        } else {
            entry.actualMinutes.takeIf { it > 0 } ?: entry.plannedMinutes
        }
        CheckInSheet(
            entry = entry,
            initialStatus = status,
            initialActualMinutes = timerMins,
            onDismiss = { checkInTarget = null },
            onSaveCheckIn = { newStatus, partialPct, actualMins, skipReason, note ->
                viewModel.logCheckIn(
                    entry = entry,
                    status = newStatus,
                    partialPercent = partialPct,
                    actualMinutes = actualMins,
                    skipReason = skipReason,
                    note = note
                )
            },
            onReschedule = { newStart -> viewModel.rescheduleBlockTo(entry, newStart) },
            onClearCheckIn = { viewModel.undoCheckIn(entry) }
        )
    }

    // Add / Edit Routine Sheet
    if (showRoutineEditor) {
        RoutineEditorSheet(
            existing = routineToEdit,
            onDismiss = {
                showRoutineEditor = false
                routineToEdit = null
            },
            onSave = { id, title, cat, startMin, endMin, days, priority, notes, reminder ->
                viewModel.saveRoutine(id, title, cat, startMin, endMin, days, priority, notes, reminder)
            },
            onDelete = { id -> viewModel.deleteRoutine(id) }
        )
    }
}

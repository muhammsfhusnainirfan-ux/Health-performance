package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutGoogle
import com.example.model.ThemeMode
import com.example.ui.CloudSyncStatus
import com.example.ui.MainUiState
import com.example.ui.components.CardContainer
import com.example.ui.theme.PulseTheme
import com.example.util.DateUtils
import com.example.util.ExportUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    cloudSyncStatus: CloudSyncStatus,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetReminderLeadMinutes: (Int) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onSetAutoCloudSync: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onBackupToCloud: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onClearCloudStatus: () -> Unit,
    onBuildCsv: suspend () -> String,
    onBuildJson: suspend () -> String,
    onResetDemoData: () -> Unit,
    onClearAllLogs: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var isSigningIn by remember { mutableStateOf(false) }
    var showClearLogsDialog by remember { mutableStateOf(false) }
    var showResetDemoDialog by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf<String?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            onSetRemindersEnabled(true)
            onMessage("Notification permission enabled")
        } else {
            onMessage("Notifications denied — enable in system settings anytime")
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val fmt = pendingExportFormat
        pendingExportFormat = null
        if (uri == null || fmt == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val content = if (fmt == "csv") onBuildCsv() else onBuildJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open file for writing")
                }
            }.onSuccess {
                onMessage("Saved ${fmt.uppercase()} export successfully")
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Export failed")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Settings & Data",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Offline-first SQLite · Optional cloud backup · Export",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Appearance
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Appearance", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = uiState.preferences.themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSetThemeMode(mode) }
                                    .testTag("theme_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Daily Score Goal Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Daily score goal", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${uiState.preferences.dailyGoalPercent}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = uiState.preferences.dailyGoalPercent.toFloat(),
                            onValueChange = { onSetDailyGoal(((it / 5f).roundToInt() * 5).coerceIn(50, 100)) },
                            valueRange = 50f..100f
                        )
                    }
                }
            }
        }

        // Local Reminders & Actionable Notifications
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Local Reminders", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("Actions: Done · +15m Snooze · Skip", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = uiState.preferences.remindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetRemindersEnabled(enabled)
                                }
                            },
                            modifier = Modifier.testTag("reminders_toggle")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "At start", 5 to "5m before", 10 to "10m", 15 to "15m").forEach { (mins, label) ->
                            FilterChip(
                                selected = uiState.preferences.reminderLeadMinutes == mins,
                                onClick = { onSetReminderLeadMinutes(mins) },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enable Notification Permission")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSendTestReminder,
                            modifier = Modifier.fillMaxWidth().testTag("test_reminder_button")
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send Test Actionable Reminder")
                        }
                    }
                }
            }
        }

        // Optional Cloud Backup & Sync
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (currentUser != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = if (currentUser != null) PulseTheme.colors.onTime else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text("Cloud Backup & Sync", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (currentUser != null) "Connected · ${currentUser?.email ?: "Google Account"}"
                                    else "Optional · All data saved locally offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (currentUser == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Storage, contentDescription = null, tint = PulseTheme.colors.onTime)
                            Text(
                                text = "Local SQLite Active (${uiState.activeRoutines.size} blocks, ${uiState.allLogs.size} logs). Sign in with Google to back up and sync across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                isSigningIn = true
                                onClearCloudStatus()
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        currentUser = Firebase.auth.currentUser
                                        onMessage("Signed in for cloud backup")
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        onMessage(msg)
                                    },
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_signin_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Sign in with Google")
                            }
                        }
                    } else {
                        Text(
                            text = "Last synced: ${DateUtils.formatRelativeTimestamp(uiState.preferences.lastCloudSyncMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onBackupToCloud,
                                enabled = cloudSyncStatus !is CloudSyncStatus.Syncing,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("backup_cloud_button")
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Backup")
                            }
                            OutlinedButton(
                                onClick = onRestoreFromCloud,
                                enabled = cloudSyncStatus !is CloudSyncStatus.Syncing,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("restore_cloud_button")
                            ) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }

                        when (cloudSyncStatus) {
                            is CloudSyncStatus.Syncing -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(cloudSyncStatus.label, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is CloudSyncStatus.Success -> {
                                Text(
                                    text = cloudSyncStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PulseTheme.colors.onTime
                                )
                            }
                            is CloudSyncStatus.Error -> {
                                Text(
                                    text = cloudSyncStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            CloudSyncStatus.Idle -> Unit
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-reminder on backup", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Switch(checked = uiState.preferences.autoCloudSync, onCheckedChange = onSetAutoCloudSync)
                        }

                        TextButton(
                            onClick = {
                                signOutGoogle(credentialManager, scope) {
                                    currentUser = null
                                    onClearCloudStatus()
                                    onMessage("Signed out — offline local data remains intact")
                                }
                            },
                            modifier = Modifier.testTag("signout_button")
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign out")
                        }
                    }
                }
            }
        }

        // Export CSV & JSON
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Export Data", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "Export check-in logs as CSV for spreadsheets or full JSON backup of routines, presets, and history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pendingExportFormat = "csv"
                                saveFileLauncher.launch("routinepulse_logs_${DateUtils.todayIso()}.csv")
                            },
                            modifier = Modifier.weight(1f).testTag("export_csv_save")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val csv = onBuildCsv()
                                    ExportUtils.shareTextFile(
                                        context,
                                        "routinepulse_logs_${DateUtils.todayIso()}.csv",
                                        "text/csv",
                                        csv,
                                        "Share RoutinePulse CSV"
                                    ).onFailure { onMessage(it.localizedMessage ?: "Share failed") }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("export_csv_share")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share CSV")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pendingExportFormat = "json"
                                saveFileLauncher.launch("routinepulse_backup_${DateUtils.todayIso()}.json")
                            },
                            modifier = Modifier.weight(1f).testTag("export_json_save")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onBuildJson()
                                    ExportUtils.shareTextFile(
                                        context,
                                        "routinepulse_backup_${DateUtils.todayIso()}.json",
                                        "application/json",
                                        json,
                                        "Share RoutinePulse JSON"
                                    ).onFailure { onMessage(it.localizedMessage ?: "Share failed") }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("export_json_share")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share JSON")
                        }
                    }
                }
            }
        }

        // Data Management
        item {
            CardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Local Data Controls", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showResetDemoDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Demo")
                        }
                        OutlinedButton(
                            onClick = { showClearLogsDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Logs", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showResetDemoDialog) {
        AlertDialog(
            onDismissRequest = { showResetDemoDialog = false },
            title = { Text("Restore sample routines?") },
            text = { Text("Replaces local routines and logs with the 3 default presets and 14 days of sample history.") },
            confirmButton = {
                Button(onClick = { onResetDemoData(); showResetDemoDialog = false }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDemoDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearLogsDialog) {
        AlertDialog(
            onDismissRequest = { showClearLogsDialog = false },
            title = { Text("Clear all check-in logs?") },
            text = { Text("Your routine templates and presets stay intact, but all historical completion logs will be deleted.") },
            confirmButton = {
                Button(onClick = { onClearAllLogs(); showClearLogsDialog = false }) { Text("Clear Logs") }
            },
            dismissButton = {
                TextButton(onClick = { showClearLogsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

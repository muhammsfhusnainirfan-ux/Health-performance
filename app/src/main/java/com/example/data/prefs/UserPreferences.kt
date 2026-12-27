package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "routine_pulse_prefs")

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val remindersEnabled: Boolean = true,
    val reminderLeadMinutes: Int = 5,
    val dailyGoalPercent: Int = 80,
    val autoCloudSync: Boolean = false,
    val lastCloudSyncMillis: Long = 0L,
    val hasSeededInitialData: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_LEAD_MINUTES = intPreferencesKey("reminder_lead_minutes")
        val DAILY_GOAL_PERCENT = intPreferencesKey("daily_goal_percent")
        val AUTO_CLOUD_SYNC = booleanPreferencesKey("auto_cloud_sync")
        val LAST_CLOUD_SYNC_MILLIS = longPreferencesKey("last_cloud_sync_millis")
        val HAS_SEEDED = booleanPreferencesKey("has_seeded_initial_data")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            reminderLeadMinutes = prefs[Keys.REMINDER_LEAD_MINUTES] ?: 5,
            dailyGoalPercent = (prefs[Keys.DAILY_GOAL_PERCENT] ?: 80).coerceIn(50, 100),
            autoCloudSync = prefs[Keys.AUTO_CLOUD_SYNC] ?: false,
            lastCloudSyncMillis = prefs[Keys.LAST_CLOUD_SYNC_MILLIS] ?: 0L,
            hasSeededInitialData = prefs[Keys.HAS_SEEDED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setReminderLeadMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.REMINDER_LEAD_MINUTES] = minutes.coerceIn(0, 30) }
    }

    suspend fun setDailyGoalPercent(percent: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_PERCENT] = percent.coerceIn(50, 100) }
    }

    suspend fun setAutoCloudSync(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CLOUD_SYNC] = enabled }
    }

    suspend fun setLastCloudSyncMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_CLOUD_SYNC_MILLIS] = millis }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.HAS_SEEDED] = true }
    }
}

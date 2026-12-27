package com.example.data

import com.example.data.local.RoutineDao
import com.example.data.local.SeedData
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.prefs.UserPreferencesRepository
import com.example.model.CheckInStatus
import com.example.model.PresetBlockTemplate
import com.example.model.RoutineBlock
import com.example.model.RoutineLog
import com.example.model.RoutinePreset
import com.example.model.SkipReason
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoutineRepository(
    private val dao: RoutineDao,
    private val prefs: UserPreferencesRepository
) {
    val activeRoutines: Flow<List<RoutineBlock>> =
        dao.observeActiveRoutines().map { list -> list.map { it.toDomain() } }

    val allRoutines: Flow<List<RoutineBlock>> =
        dao.observeAllRoutines().map { list -> list.map { it.toDomain() } }

    val allLogs: Flow<List<RoutineLog>> =
        dao.observeAllLogs().map { list -> list.map { it.toDomain() } }

    val presets: Flow<List<RoutinePreset>> =
        dao.observePresets().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        val currentPrefs = prefs.preferences.first()
        val existingRoutines = dao.getAllRoutinesOnce()
        val existingPresets = dao.getAllPresetsOnce()
        if (!currentPrefs.hasSeededInitialData && existingRoutines.isEmpty() && existingPresets.isEmpty()) {
            seedDemoData()
            prefs.markSeeded()
        }
    }

    suspend fun seedDemoData() {
        val now = System.currentTimeMillis()
        val presets = SeedData.defaultPresets(now)
        val routines = SeedData.initialRoutines(now)
        val logs = SeedData.initialHistoricalLogs(routines, DateUtils.todayIso(), now)
        dao.deleteAllLogs()
        dao.deleteAllRoutines()
        dao.deleteAllPresets()
        dao.upsertPresets(presets.map { it.toEntity() })
        dao.upsertRoutines(routines.map { it.toEntity() })
        dao.upsertLogs(logs.map { it.toEntity() })
    }

    suspend fun clearAllLogs() {
        dao.deleteAllLogs()
    }

    suspend fun getAllRoutinesOnce(): List<RoutineBlock> =
        dao.getAllRoutinesOnce().map { it.toDomain() }

    suspend fun getActiveRoutinesOnce(): List<RoutineBlock> =
        dao.getActiveRoutinesOnce().map { it.toDomain() }

    suspend fun getAllLogsOnce(): List<RoutineLog> =
        dao.getAllLogsOnce().map { it.toDomain() }

    suspend fun getAllPresetsOnce(): List<RoutinePreset> =
        dao.getAllPresetsOnce().map { it.toDomain() }

    suspend fun saveRoutine(routine: RoutineBlock) {
        val cleanId = sanitizeId(routine.id.ifBlank { "rtn_${UUID.randomUUID().toString().take(10)}" })
        val now = System.currentTimeMillis()
        val entity = routine.copy(
            id = cleanId,
            updatedAtMillis = now,
            createdAtMillis = if (routine.createdAtMillis > 0L) routine.createdAtMillis else now
        ).toEntity()
        dao.upsertRoutine(entity)
    }

    suspend fun deleteRoutine(routineId: String) {
        // Past logs remain intact because they store a title & category snapshot
        dao.deleteRoutineById(routineId)
    }

    suspend fun toggleRoutineReminder(routineId: String, enabled: Boolean) {
        dao.setRoutineReminder(routineId, enabled, System.currentTimeMillis())
    }

    suspend fun logCheckIn(
        dateIso: String,
        routine: RoutineBlock?,
        routineId: String,
        fallbackTitle: String,
        fallbackCategory: com.example.model.RoutineCategory,
        scheduledStartMinute: Int,
        scheduledEndMinute: Int,
        status: CheckInStatus,
        partialPercent: Int = if (status == CheckInStatus.ON_TIME) 100 else 0,
        actualMinutes: Int? = null,
        skipReason: SkipReason? = null,
        note: String = ""
    ) {
        val logId = "${dateIso}_${sanitizeId(routineId)}"
        val existing = dao.getLogById(logId)
        val start = existing?.scheduledStartMinute ?: scheduledStartMinute
        val end = existing?.scheduledEndMinute ?: scheduledEndMinute
        val planned = (end - start).coerceAtLeast(15)
        val resolvedActual = actualMinutes ?: existing?.actualMinutes?.takeIf { it > 0 } ?: when (status) {
            CheckInStatus.ON_TIME -> planned
            CheckInStatus.DELAYED -> planned
            CheckInStatus.PARTIAL -> (planned * partialPercent.coerceIn(5, 95) / 100).coerceAtLeast(5)
            else -> 0
        }
        val now = System.currentTimeMillis()
        val log = RoutineLog(
            id = logId,
            routineId = routineId,
            routineTitle = routine?.title ?: existing?.routineTitle ?: fallbackTitle,
            category = routine?.category ?: fallbackCategory,
            dateIso = dateIso,
            scheduledStartMinute = start,
            scheduledEndMinute = end,
            status = status,
            partialPercent = when (status) {
                CheckInStatus.ON_TIME -> 100
                CheckInStatus.PARTIAL -> partialPercent.coerceIn(5, 95)
                else -> 0
            },
            actualMinutes = resolvedActual,
            skipReason = if (status == CheckInStatus.SKIPPED) skipReason else null,
            note = note.trim(),
            completedAtMillis = if (status.isLogged && status != CheckInStatus.SKIPPED) now else null,
            updatedAtMillis = now
        )
        dao.upsertLog(log.toEntity())
    }

    suspend fun clearCheckIn(dateIso: String, routineId: String) {
        dao.deleteLogById("${dateIso}_${sanitizeId(routineId)}")
    }

    /** Reschedules a single day's occurrence without wiping or altering past logs or the recurring template. */
    suspend fun rescheduleDayBlock(
        dateIso: String,
        routineId: String,
        title: String,
        category: com.example.model.RoutineCategory,
        newStartMinute: Int,
        durationMinutes: Int
    ) {
        val logId = "${dateIso}_${sanitizeId(routineId)}"
        val existing = dao.getLogById(logId)
        val safeDuration = durationMinutes.coerceIn(15, 360)
        val safeStart = newStartMinute.coerceIn(0, 1440 - safeDuration)
        val safeEnd = (safeStart + safeDuration).coerceAtMost(1440)
        val now = System.currentTimeMillis()
        val updated = if (existing != null) {
            existing.copy(
                scheduledStartMinute = safeStart,
                scheduledEndMinute = safeEnd,
                updatedAtMillis = now
            )
        } else {
            RoutineLog(
                id = logId,
                routineId = routineId,
                routineTitle = title,
                category = category,
                dateIso = dateIso,
                scheduledStartMinute = safeStart,
                scheduledEndMinute = safeEnd,
                status = CheckInStatus.PENDING,
                partialPercent = 0,
                actualMinutes = 0,
                skipReason = null,
                note = "",
                completedAtMillis = null,
                updatedAtMillis = now
            ).toEntity()
        }
        dao.upsertLog(updated)
    }

    suspend fun applyPreset(preset: RoutinePreset) {
        val now = System.currentTimeMillis()
        // Soft-deactivate current active blocks so historical logs stay completely intact
        dao.deactivateAllRoutines(now)
        val newRoutines = preset.blocks.mapIndexed { idx, tpl ->
            RoutineBlock(
                id = "rtn_${sanitizeId(preset.id)}_${idx + 1}",
                title = tpl.title,
                category = tpl.category,
                startMinute = tpl.startMinute,
                endMinute = tpl.endMinute,
                daysOfWeek = tpl.daysOfWeek,
                priority = tpl.priority,
                notes = tpl.notes,
                reminderEnabled = tpl.reminderEnabled,
                active = true,
                presetId = preset.id,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        }
        dao.upsertRoutines(newRoutines.map { it.toEntity() })
        dao.markActivePreset(preset.id)
    }

    suspend fun saveCustomPreset(name: String, description: String, iconKey: String, routines: List<RoutineBlock>) {
        val now = System.currentTimeMillis()
        val id = "preset_${UUID.randomUUID().toString().take(8)}"
        val blocks = routines.map {
            PresetBlockTemplate(
                title = it.title,
                category = it.category,
                startMinute = it.startMinute,
                endMinute = it.endMinute,
                daysOfWeek = it.daysOfWeek,
                priority = it.priority,
                reminderEnabled = it.reminderEnabled,
                notes = it.notes
            )
        }
        val preset = RoutinePreset(
            id = id,
            name = name.trim(),
            description = description.trim().ifBlank { "Custom routine preset with ${blocks.size} blocks." },
            iconKey = iconKey,
            blocks = blocks,
            isActive = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.upsertPreset(preset.toEntity())
    }

    suspend fun deletePreset(presetId: String) {
        dao.deletePresetById(presetId)
    }

    suspend fun mergeCloudSnapshot(
        routines: List<RoutineBlock>,
        presets: List<RoutinePreset>,
        logs: List<RoutineLog>
    ) {
        if (presets.isNotEmpty()) {
            val localPresets = dao.getAllPresetsOnce().associateBy { it.id }
            val merged = presets.filter { cloud ->
                val local = localPresets[cloud.id]
                local == null || cloud.updatedAtMillis >= local.updatedAtMillis
            }
            if (merged.isNotEmpty()) dao.upsertPresets(merged.map { it.toEntity() })
        }
        if (routines.isNotEmpty()) {
            val localRoutines = dao.getAllRoutinesOnce().associateBy { it.id }
            val merged = routines.filter { cloud ->
                val local = localRoutines[cloud.id]
                local == null || cloud.updatedAtMillis >= local.updatedAtMillis
            }
            if (merged.isNotEmpty()) dao.upsertRoutines(merged.map { it.toEntity() })
        }
        if (logs.isNotEmpty()) {
            val localLogs = dao.getAllLogsOnce().associateBy { it.id }
            val merged = logs.filter { cloud ->
                val local = localLogs[cloud.id]
                local == null || cloud.updatedAtMillis >= local.updatedAtMillis
            }
            if (merged.isNotEmpty()) dao.upsertLogs(merged.map { it.toEntity() })
        }
    }

    companion object {
        fun sanitizeId(raw: String): String {
            val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
        }
    }
}

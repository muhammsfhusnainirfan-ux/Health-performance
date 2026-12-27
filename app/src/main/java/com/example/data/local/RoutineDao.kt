package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    // Routines
    @Query("SELECT * FROM routines ORDER BY startMinute ASC")
    fun observeAllRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE active = 1 ORDER BY startMinute ASC")
    fun observeActiveRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines ORDER BY startMinute ASC")
    suspend fun getAllRoutinesOnce(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE active = 1 ORDER BY startMinute ASC")
    suspend fun getActiveRoutinesOnce(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: String): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutines(routines: List<RoutineEntity>)

    @Query("UPDATE routines SET active = 0, updatedAtMillis = :updatedAt WHERE active = 1")
    suspend fun deactivateAllRoutines(updatedAt: Long)

    @Query("UPDATE routines SET reminderEnabled = :enabled, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun setRoutineReminder(id: String, enabled: Boolean, updatedAt: Long)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutineById(id: String)

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    // Logs
    @Query("SELECT * FROM routine_logs ORDER BY dateIso DESC, scheduledStartMinute ASC")
    fun observeAllLogs(): Flow<List<RoutineLogEntity>>

    @Query("SELECT * FROM routine_logs WHERE dateIso = :dateIso ORDER BY scheduledStartMinute ASC")
    fun observeLogsForDate(dateIso: String): Flow<List<RoutineLogEntity>>

    @Query("SELECT * FROM routine_logs WHERE id = :id LIMIT 1")
    suspend fun getLogById(id: String): RoutineLogEntity?

    @Query("SELECT * FROM routine_logs ORDER BY dateIso DESC, scheduledStartMinute ASC")
    suspend fun getAllLogsOnce(): List<RoutineLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: RoutineLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<RoutineLogEntity>)

    @Query("DELETE FROM routine_logs WHERE id = :id")
    suspend fun deleteLogById(id: String)

    @Query("DELETE FROM routine_logs")
    suspend fun deleteAllLogs()

    // Presets
    @Query("SELECT * FROM routine_presets ORDER BY createdAtMillis ASC")
    fun observePresets(): Flow<List<RoutinePresetEntity>>

    @Query("SELECT * FROM routine_presets ORDER BY createdAtMillis ASC")
    suspend fun getAllPresetsOnce(): List<RoutinePresetEntity>

    @Query("UPDATE routine_presets SET isActive = CASE WHEN id = :presetId THEN 1 ELSE 0 END")
    suspend fun markActivePreset(presetId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: RoutinePresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresets(presets: List<RoutinePresetEntity>)

    @Query("DELETE FROM routine_presets WHERE id = :id")
    suspend fun deletePresetById(id: String)

    @Query("DELETE FROM routine_presets")
    suspend fun deleteAllPresets()
}

package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.CheckInStatus
import com.example.model.PresetBlockTemplate
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.RoutineLog
import com.example.model.RoutinePreset
import com.example.model.RoutinePriority
import com.example.model.SkipReason
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val startMinute: Int,
    val endMinute: Int,
    val daysOfWeekCsv: String,
    val priority: String,
    val notes: String,
    val reminderEnabled: Boolean,
    val active: Boolean,
    val presetId: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "routine_logs")
data class RoutineLogEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val routineTitle: String,
    val category: String,
    val dateIso: String,
    val scheduledStartMinute: Int,
    val scheduledEndMinute: Int,
    val status: String,
    val partialPercent: Int,
    val actualMinutes: Int,
    val skipReason: String?,
    val note: String,
    val completedAtMillis: Long?,
    val updatedAtMillis: Long
)

@Entity(tableName = "routine_presets")
data class RoutinePresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val blocksJson: String,
    val isActive: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

fun RoutineEntity.toDomain(): RoutineBlock = RoutineBlock(
    id = id,
    title = title,
    category = RoutineCategory.fromName(category),
    startMinute = startMinute,
    endMinute = endMinute,
    daysOfWeek = daysOfWeekCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .distinct()
        .sorted(),
    priority = RoutinePriority.fromName(priority),
    notes = notes,
    reminderEnabled = reminderEnabled,
    active = active,
    presetId = presetId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun RoutineBlock.toEntity(): RoutineEntity = RoutineEntity(
    id = id,
    title = title.trim(),
    category = category.name,
    startMinute = startMinute.coerceIn(0, 1425),
    endMinute = endMinute.coerceIn(startMinute.coerceIn(0, 1425) + 15, 1440),
    daysOfWeekCsv = daysOfWeek.filter { it in 1..7 }.distinct().sorted().joinToString(","),
    priority = priority.name,
    notes = notes.trim(),
    reminderEnabled = reminderEnabled,
    active = active,
    presetId = presetId,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun RoutineLogEntity.toDomain(): RoutineLog = RoutineLog(
    id = id,
    routineId = routineId,
    routineTitle = routineTitle,
    category = RoutineCategory.fromName(category),
    dateIso = dateIso,
    scheduledStartMinute = scheduledStartMinute,
    scheduledEndMinute = scheduledEndMinute,
    status = CheckInStatus.fromName(status),
    partialPercent = partialPercent.coerceIn(0, 100),
    actualMinutes = actualMinutes.coerceAtLeast(0),
    skipReason = SkipReason.fromName(skipReason),
    note = note,
    completedAtMillis = completedAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun RoutineLog.toEntity(): RoutineLogEntity = RoutineLogEntity(
    id = id,
    routineId = routineId,
    routineTitle = routineTitle.trim(),
    category = category.name,
    dateIso = dateIso,
    scheduledStartMinute = scheduledStartMinute.coerceIn(0, 1425),
    scheduledEndMinute = scheduledEndMinute.coerceIn(scheduledStartMinute.coerceIn(0, 1425) + 15, 1440),
    status = status.name,
    partialPercent = partialPercent.coerceIn(0, 100),
    actualMinutes = actualMinutes.coerceAtLeast(0),
    skipReason = skipReason?.name,
    note = note.trim(),
    completedAtMillis = completedAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun RoutinePresetEntity.toDomain(): RoutinePreset = RoutinePreset(
    id = id,
    name = name,
    description = description,
    iconKey = iconKey,
    blocks = decodePresetBlocks(blocksJson),
    isActive = isActive,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun RoutinePreset.toEntity(): RoutinePresetEntity = RoutinePresetEntity(
    id = id,
    name = name.trim(),
    description = description.trim(),
    iconKey = iconKey,
    blocksJson = encodePresetBlocks(blocks),
    isActive = isActive,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun encodePresetBlocks(blocks: List<PresetBlockTemplate>): String {
    val array = JSONArray()
    blocks.forEach { block ->
        val obj = JSONObject().apply {
            put("title", block.title)
            put("category", block.category.name)
            put("startMinute", block.startMinute)
            put("endMinute", block.endMinute)
            put("daysOfWeek", JSONArray(block.daysOfWeek))
            put("priority", block.priority.name)
            put("reminderEnabled", block.reminderEnabled)
            put("notes", block.notes)
        }
        array.put(obj)
    }
    return array.toString()
}

fun decodePresetBlocks(json: String): List<PresetBlockTemplate> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val daysArr = obj.optJSONArray("daysOfWeek")
                val days = buildList {
                    if (daysArr != null) {
                        for (j in 0 until daysArr.length()) {
                            val d = daysArr.optInt(j, -1)
                            if (d in 1..7) add(d)
                        }
                    }
                }.ifEmpty { listOf(1, 2, 3, 4, 5) }
                add(
                    PresetBlockTemplate(
                        title = obj.optString("title", "Focus Block"),
                        category = RoutineCategory.fromName(obj.optString("category")),
                        startMinute = obj.optInt("startMinute", 540),
                        endMinute = obj.optInt("endMinute", 600),
                        daysOfWeek = days,
                        priority = RoutinePriority.fromName(obj.optString("priority")),
                        reminderEnabled = obj.optBoolean("reminderEnabled", true),
                        notes = obj.optString("notes", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

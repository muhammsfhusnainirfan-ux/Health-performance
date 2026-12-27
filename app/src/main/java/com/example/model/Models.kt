package com.example.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class RoutineCategory(val label: String) {
    WORK("Work"),
    HEALTH("Health"),
    LEARNING("Learning"),
    PERSONAL("Personal");

    companion object {
        fun fromName(raw: String?): RoutineCategory =
            entries.firstOrNull { it.name == raw } ?: WORK
    }
}

enum class RoutinePriority(val label: String, val rank: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1);

    companion object {
        fun fromName(raw: String?): RoutinePriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class CheckInStatus(val label: String, val shortLabel: String) {
    PENDING("Scheduled", "Pending"),
    ON_TIME("On-Time", "On-Time"),
    DELAYED("Delayed", "Delayed"),
    PARTIAL("Partial", "Partial"),
    SKIPPED("Skipped", "Skipped");

    val isLogged: Boolean get() = this != PENDING

    companion object {
        fun fromName(raw: String?): CheckInStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SkipReason(val label: String) {
    LOW_ENERGY("Low Energy"),
    DISTRACTION("Distraction"),
    OVERFLOW("Overflow"),
    MEETING("Meeting"),
    UNWELL("Unwell"),
    OTHER("Other");

    companion object {
        fun fromName(raw: String?): SkipReason? =
            if (raw.isNullOrBlank()) null else entries.firstOrNull { it.name == raw }
    }
}

data class PresetBlockTemplate(
    val title: String,
    val category: RoutineCategory,
    val startMinute: Int,
    val endMinute: Int,
    val daysOfWeek: List<Int>,
    val priority: RoutinePriority,
    val reminderEnabled: Boolean = true,
    val notes: String = ""
)

data class RoutineBlock(
    val id: String,
    val title: String,
    val category: RoutineCategory,
    val startMinute: Int,
    val endMinute: Int,
    val daysOfWeek: List<Int>,
    val priority: RoutinePriority,
    val notes: String = "",
    val reminderEnabled: Boolean = true,
    val active: Boolean = true,
    val presetId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val durationMinutes: Int get() = (endMinute - startMinute).coerceAtLeast(15)
}

data class RoutineLog(
    val id: String,
    val routineId: String,
    val routineTitle: String,
    val category: RoutineCategory,
    val dateIso: String,
    val scheduledStartMinute: Int,
    val scheduledEndMinute: Int,
    val status: CheckInStatus,
    val partialPercent: Int = 0,
    val actualMinutes: Int = 0,
    val skipReason: SkipReason? = null,
    val note: String = "",
    val completedAtMillis: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val plannedMinutes: Int get() = (scheduledEndMinute - scheduledStartMinute).coerceAtLeast(15)
    val scorePercent: Int get() = scoreForStatus(status, partialPercent, actualMinutes, plannedMinutes)
}

data class RoutinePreset(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val blocks: List<PresetBlockTemplate>,
    val isActive: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class TimelineEntry(
    val routineId: String,
    val title: String,
    val category: RoutineCategory,
    val priority: RoutinePriority,
    val scheduledStartMinute: Int,
    val scheduledEndMinute: Int,
    val reminderEnabled: Boolean,
    val notes: String,
    val status: CheckInStatus,
    val partialPercent: Int,
    val actualMinutes: Int,
    val skipReason: SkipReason?,
    val logNote: String,
    val logId: String,
    val isFromDeletedRoutine: Boolean = false
) {
    val plannedMinutes: Int get() = (scheduledEndMinute - scheduledStartMinute).coerceAtLeast(15)
    val scorePercent: Int get() = scoreForStatus(status, partialPercent, actualMinutes, plannedMinutes)
}

fun scoreForStatus(
    status: CheckInStatus,
    partialPercent: Int,
    actualMinutes: Int = 0,
    plannedMinutes: Int = 0
): Int {
    return when (status) {
        CheckInStatus.ON_TIME -> 100
        CheckInStatus.DELAYED -> 70
        CheckInStatus.PARTIAL -> {
            val effectivePercent = when {
                partialPercent > 0 -> partialPercent.coerceIn(0, 100)
                plannedMinutes > 0 && actualMinutes > 0 -> ((actualMinutes * 100f) / plannedMinutes).toInt().coerceIn(0, 100)
                else -> 50
            }
            (effectivePercent * 0.6f).toInt().coerceIn(0, 60)
        }
        CheckInStatus.SKIPPED -> 0
        CheckInStatus.PENDING -> 0
    }
}

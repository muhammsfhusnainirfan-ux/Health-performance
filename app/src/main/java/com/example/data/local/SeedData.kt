package com.example.data.local

import com.example.model.CheckInStatus
import com.example.model.PresetBlockTemplate
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.RoutineLog
import com.example.model.RoutinePreset
import com.example.model.RoutinePriority
import com.example.model.SkipReason
import com.example.util.DateUtils

object SeedData {

    fun defaultPresets(now: Long = System.currentTimeMillis()): List<RoutinePreset> = listOf(
        RoutinePreset(
            id = "preset_weekday",
            name = "Weekday Flow",
            description = "Balanced deep work, training, learning, and evening wind-down for high-output weekdays.",
            iconKey = "WORK",
            isActive = true,
            createdAtMillis = now - 30_000L,
            updatedAtMillis = now,
            blocks = listOf(
                PresetBlockTemplate(
                    title = "Morning Hydration & Mobility",
                    category = RoutineCategory.HEALTH,
                    startMinute = 7 * 60,
                    endMinute = 7 * 60 + 30,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.HIGH,
                    notes = "500ml water, sunlight exposure, 15m shoulder/hip mobility."
                ),
                PresetBlockTemplate(
                    title = "Deep Work Sprint I",
                    category = RoutineCategory.WORK,
                    startMinute = 8 * 60 + 30,
                    endMinute = 10 * 60 + 30,
                    daysOfWeek = listOf(1, 2, 3, 4, 5),
                    priority = RoutinePriority.HIGH,
                    notes = "Single priority deliverable. Phone on DND."
                ),
                PresetBlockTemplate(
                    title = "Skill Reading & Notes",
                    category = RoutineCategory.LEARNING,
                    startMinute = 11 * 60,
                    endMinute = 11 * 60 + 45,
                    daysOfWeek = listOf(1, 2, 3, 4, 5),
                    priority = RoutinePriority.MEDIUM,
                    notes = "25 pages or 1 technical module with summary notes."
                ),
                PresetBlockTemplate(
                    title = "Strength / Zone 2 Run",
                    category = RoutineCategory.HEALTH,
                    startMinute = 13 * 60,
                    endMinute = 14 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6),
                    priority = RoutinePriority.HIGH,
                    notes = "Progressive overload or 45m steady aerobic pace."
                ),
                PresetBlockTemplate(
                    title = "Execution & Messages",
                    category = RoutineCategory.WORK,
                    startMinute = 15 * 60,
                    endMinute = 16 * 60 + 30,
                    daysOfWeek = listOf(1, 2, 3, 4, 5),
                    priority = RoutinePriority.MEDIUM,
                    notes = "Batch email, code reviews, and coordination."
                ),
                PresetBlockTemplate(
                    title = "Evening Walk & Reset",
                    category = RoutineCategory.PERSONAL,
                    startMinute = 18 * 60 + 30,
                    endMinute = 19 * 60 + 15,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.LOW,
                    notes = "Decompress outdoors without screens."
                ),
                PresetBlockTemplate(
                    title = "Plan Tomorrow & Read",
                    category = RoutineCategory.PERSONAL,
                    startMinute = 21 * 60,
                    endMinute = 21 * 60 + 45,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.MEDIUM,
                    notes = "Lock top 3 priorities and wind down before sleep."
                )
            )
        ),
        RoutinePreset(
            id = "preset_sprint",
            name = "Exam / Sprint",
            description = "High-focus academic or launch sprint schedule with extended morning blocks and short recharge breaks.",
            iconKey = "BOLT",
            isActive = false,
            createdAtMillis = now - 20_000L,
            updatedAtMillis = now,
            blocks = listOf(
                PresetBlockTemplate(
                    title = "Wake, Hydrate & Quick Stretch",
                    category = RoutineCategory.HEALTH,
                    startMinute = 6 * 60 + 30,
                    endMinute = 7 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.HIGH
                ),
                PresetBlockTemplate(
                    title = "Peak Focus Study Block I",
                    category = RoutineCategory.LEARNING,
                    startMinute = 7 * 60 + 30,
                    endMinute = 10 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.HIGH,
                    notes = "Hardest concept or core problem set first."
                ),
                PresetBlockTemplate(
                    title = "Active Recall & Mock Drill",
                    category = RoutineCategory.LEARNING,
                    startMinute = 10 * 60 + 30,
                    endMinute = 12 * 60 + 30,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.HIGH
                ),
                PresetBlockTemplate(
                    title = "Midday Walk & Lunch Reset",
                    category = RoutineCategory.HEALTH,
                    startMinute = 12 * 60 + 45,
                    endMinute = 13 * 60 + 45,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.MEDIUM
                ),
                PresetBlockTemplate(
                    title = "Project / Sprint Execution",
                    category = RoutineCategory.WORK,
                    startMinute = 14 * 60 + 15,
                    endMinute = 17 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6),
                    priority = RoutinePriority.HIGH
                ),
                PresetBlockTemplate(
                    title = "Spaced Repetition Review",
                    category = RoutineCategory.LEARNING,
                    startMinute = 19 * 60,
                    endMinute = 20 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.MEDIUM
                ),
                PresetBlockTemplate(
                    title = "Lights-Out Wind Down",
                    category = RoutineCategory.PERSONAL,
                    startMinute = 22 * 60,
                    endMinute = 22 * 60 + 30,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.LOW
                )
            )
        ),
        RoutinePreset(
            id = "preset_recovery",
            name = "Recovery Day",
            description = "Light, restorative rhythm for weekends, travel, or bouncing back after a demanding week.",
            iconKey = "SPA",
            isActive = false,
            createdAtMillis = now - 10_000L,
            updatedAtMillis = now,
            blocks = listOf(
                PresetBlockTemplate(
                    title = "Slow Morning & Coffee",
                    category = RoutineCategory.PERSONAL,
                    startMinute = 8 * 60 + 30,
                    endMinute = 9 * 60 + 30,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.LOW
                ),
                PresetBlockTemplate(
                    title = "Outdoor Walk & Mobility",
                    category = RoutineCategory.HEALTH,
                    startMinute = 10 * 60,
                    endMinute = 11 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.HIGH
                ),
                PresetBlockTemplate(
                    title = "Curiosity Reading",
                    category = RoutineCategory.LEARNING,
                    startMinute = 13 * 60,
                    endMinute = 14 * 60,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.MEDIUM
                ),
                PresetBlockTemplate(
                    title = "Home Reset & Meal Prep",
                    category = RoutineCategory.PERSONAL,
                    startMinute = 16 * 60,
                    endMinute = 17 * 60 + 15,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.MEDIUM
                ),
                PresetBlockTemplate(
                    title = "Weekly Reflection & Journal",
                    category = RoutineCategory.PERSONAL,
                    startMinute = 19 * 60 + 30,
                    endMinute = 20 * 60 + 15,
                    daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
                    priority = RoutinePriority.LOW
                )
            )
        )
    )

    fun initialRoutines(now: Long = System.currentTimeMillis()): List<RoutineBlock> {
        val weekday = defaultPresets(now).first()
        return weekday.blocks.mapIndexed { idx, template ->
            RoutineBlock(
                id = "rtn_weekday_${idx + 1}",
                title = template.title,
                category = template.category,
                startMinute = template.startMinute,
                endMinute = template.endMinute,
                daysOfWeek = template.daysOfWeek,
                priority = template.priority,
                notes = template.notes,
                reminderEnabled = template.reminderEnabled,
                active = true,
                presetId = weekday.id,
                createdAtMillis = now - (14L * 86_400_000L),
                updatedAtMillis = now - (14L * 86_400_000L)
            )
        }
    }

    /** Seeds realistic historical logs over the past 13 days + partial progress for today so analytics shine immediately. */
    fun initialHistoricalLogs(
        routines: List<RoutineBlock>,
        todayIso: String = DateUtils.todayIso(),
        now: Long = System.currentTimeMillis()
    ): List<RoutineLog> {
        val logs = mutableListOf<RoutineLog>()
        val statusPatterns = listOf(
            CheckInStatus.ON_TIME,
            CheckInStatus.ON_TIME,
            CheckInStatus.DELAYED,
            CheckInStatus.ON_TIME,
            CheckInStatus.PARTIAL,
            CheckInStatus.ON_TIME,
            CheckInStatus.SKIPPED
        )
        val skipReasons = listOf(
            SkipReason.LOW_ENERGY,
            SkipReason.OVERFLOW,
            SkipReason.DISTRACTION,
            SkipReason.MEETING
        )

        for (daysBack in 13 downTo 1) {
            val dateIso = DateUtils.offsetDaysIso(-daysBack, todayIso)
            val isoDay = DateUtils.isoDayOfWeek(dateIso)
            val dayRoutines = routines.filter { isoDay in it.daysOfWeek }
            dayRoutines.forEachIndexed { idx, r ->
                val seedIndex = (daysBack * 3 + idx + r.startMinute / 60) % statusPatterns.size
                // Make mornings stronger & evenings slightly weaker so best/worst slot insights are clear
                val status = when {
                    r.startMinute < 12 * 60 && seedIndex == 6 -> CheckInStatus.ON_TIME
                    r.startMinute >= 18 * 60 && seedIndex == 1 -> CheckInStatus.DELAYED
                    r.startMinute >= 20 * 60 && seedIndex == 4 -> CheckInStatus.SKIPPED
                    daysBack <= 4 && statusPatterns[seedIndex] == CheckInStatus.SKIPPED -> CheckInStatus.DELAYED
                    else -> statusPatterns[seedIndex]
                }
                val planned = r.durationMinutes
                val partialPct = if (status == CheckInStatus.PARTIAL) 60 + ((daysBack + idx) % 3) * 10 else 0
                val actualMins = when (status) {
                    CheckInStatus.ON_TIME -> planned
                    CheckInStatus.DELAYED -> planned + 10
                    CheckInStatus.PARTIAL -> (planned * partialPct / 100).coerceAtLeast(10)
                    else -> 0
                }
                val skipReason = if (status == CheckInStatus.SKIPPED) {
                    skipReasons[(daysBack + idx) % skipReasons.size]
                } else null

                logs.add(
                    RoutineLog(
                        id = "${dateIso}_${r.id}",
                        routineId = r.id,
                        routineTitle = r.title,
                        category = r.category,
                        dateIso = dateIso,
                        scheduledStartMinute = r.startMinute,
                        scheduledEndMinute = r.endMinute,
                        status = status,
                        partialPercent = partialPct,
                        actualMinutes = actualMins,
                        skipReason = skipReason,
                        note = "",
                        completedAtMillis = if (status != CheckInStatus.SKIPPED) now - daysBack * 86_400_000L else null,
                        updatedAtMillis = now - daysBack * 86_400_000L
                    )
                )
            }
        }

        // Seed earlier today's blocks as completed/delayed so Today feels alive on first open
        val currentMinute = DateUtils.currentMinuteOfDay()
        val todayIsoDay = DateUtils.isoDayOfWeek(todayIso)
        routines.filter { todayIsoDay in it.daysOfWeek }.forEachIndexed { idx, r ->
            if (r.endMinute <= currentMinute) {
                val status = if (idx == 1) CheckInStatus.DELAYED else CheckInStatus.ON_TIME
                logs.add(
                    RoutineLog(
                        id = "${todayIso}_${r.id}",
                        routineId = r.id,
                        routineTitle = r.title,
                        category = r.category,
                        dateIso = todayIso,
                        scheduledStartMinute = r.startMinute,
                        scheduledEndMinute = r.endMinute,
                        status = status,
                        partialPercent = if (status == CheckInStatus.ON_TIME) 100 else 0,
                        actualMinutes = r.durationMinutes,
                        skipReason = null,
                        note = "",
                        completedAtMillis = now - 3_600_000L,
                        updatedAtMillis = now
                    )
                )
            }
        }

        return logs
    }
}

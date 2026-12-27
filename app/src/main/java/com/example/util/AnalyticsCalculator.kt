package com.example.util

import com.example.model.CheckInStatus
import com.example.model.RoutineCategory
import com.example.model.RoutineLog
import com.example.model.SkipReason

data class DailyScorePoint(
    val dateIso: String,
    val label: String,
    val scorePercent: Int,
    val loggedCount: Int,
    val focusedMinutes: Int
)

data class CategoryBreakdown(
    val category: RoutineCategory,
    val averageScore: Int,
    val loggedCount: Int,
    val onTimeCount: Int,
    val totalMinutes: Int
)

data class TimeSlotPerformance(
    val id: String,
    val label: String,
    val rangeLabel: String,
    val averageScore: Int,
    val loggedCount: Int
)

data class SkipReasonCount(
    val reason: SkipReason,
    val count: Int
)

data class AnalyticsSnapshot(
    val todayScore: Int,
    val todayOnTime: Int,
    val todayDelayed: Int,
    val todayPartial: Int,
    val todaySkipped: Int,
    val periodAverageScore: Int,
    val periodFocusedMinutes: Int,
    val totalLoggedCount: Int,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val trendPoints: List<DailyScorePoint>,
    val categoryBreakdown: List<CategoryBreakdown>,
    val timeSlots: List<TimeSlotPerformance>,
    val bestSlot: TimeSlotPerformance?,
    val worstSlot: TimeSlotPerformance?,
    val skipReasons: List<SkipReasonCount>
)

object AnalyticsCalculator {

    fun compute(
        allLogs: List<RoutineLog>,
        periodDays: Int,
        goalPercent: Int = 80,
        todayIso: String = DateUtils.todayIso()
    ): AnalyticsSnapshot {
        val loggedLogs = allLogs.filter { it.status.isLogged }
        val todayLogs = loggedLogs.filter { it.dateIso == todayIso }

        val todayScore = if (todayLogs.isEmpty()) 0 else {
            todayLogs.sumOf { it.scorePercent } / todayLogs.size
        }

        val dates = DateUtils.lastNDatesIso(periodDays, todayIso)
        val dateSet = dates.toSet()
        val periodLogs = loggedLogs.filter { it.dateIso in dateSet }

        val trendPoints = dates.map { dateIso ->
            val dayLogs = periodLogs.filter { it.dateIso == dateIso }
            val avg = if (dayLogs.isEmpty()) 0 else dayLogs.sumOf { it.scorePercent } / dayLogs.size
            val label = if (periodDays <= 7) {
                DateUtils.shortDayName(dateIso).take(3)
            } else {
                DateUtils.dayNumber(dateIso).toString()
            }
            DailyScorePoint(
                dateIso = dateIso,
                label = label,
                scorePercent = avg,
                loggedCount = dayLogs.size,
                focusedMinutes = dayLogs.sumOf { it.actualMinutes }
            )
        }

        val periodAverageScore = if (periodLogs.isEmpty()) 0 else {
            periodLogs.sumOf { it.scorePercent } / periodLogs.size
        }

        val categoryBreakdown = RoutineCategory.entries.map { cat ->
            val catLogs = periodLogs.filter { it.category == cat }
            CategoryBreakdown(
                category = cat,
                averageScore = if (catLogs.isEmpty()) 0 else catLogs.sumOf { it.scorePercent } / catLogs.size,
                loggedCount = catLogs.size,
                onTimeCount = catLogs.count { it.status == CheckInStatus.ON_TIME },
                totalMinutes = catLogs.sumOf { it.actualMinutes }
            )
        }

        val slotDefs = listOf(
            Triple("morning", "Morning", 300 until 720),
            Triple("afternoon", "Afternoon", 720 until 1020),
            Triple("evening", "Evening", 1020 until 1260),
            Triple("night", "Night", 1260 until 1440)
        )
        val timeSlots = slotDefs.map { (id, label, range) ->
            val slotLogs = periodLogs.filter { log ->
                if (id == "night") log.scheduledStartMinute >= 1260 || log.scheduledStartMinute < 300
                else log.scheduledStartMinute in range
            }
            val rangeLabel = when (id) {
                "morning" -> "05:00 – 12:00"
                "afternoon" -> "12:00 – 17:00"
                "evening" -> "17:00 – 21:00"
                else -> "21:00 – 05:00"
            }
            TimeSlotPerformance(
                id = id,
                label = label,
                rangeLabel = rangeLabel,
                averageScore = if (slotLogs.isEmpty()) 0 else slotLogs.sumOf { it.scorePercent } / slotLogs.size,
                loggedCount = slotLogs.size
            )
        }

        val activeSlots = timeSlots.filter { it.loggedCount > 0 }
        val bestSlot = activeSlots.maxByOrNull { it.averageScore }
        val worstSlot = if (activeSlots.size >= 2) activeSlots.minByOrNull { it.averageScore } else null

        val skipReasons = periodLogs
            .filter { it.status == CheckInStatus.SKIPPED && it.skipReason != null }
            .groupingBy { it.skipReason!! }
            .eachCount()
            .map { (reason, count) -> SkipReasonCount(reason, count) }
            .sortedByDescending { it.count }

        val (currentStreak, bestStreak) = computeStreaks(loggedLogs, goalPercent, todayIso)

        return AnalyticsSnapshot(
            todayScore = todayScore,
            todayOnTime = todayLogs.count { it.status == CheckInStatus.ON_TIME },
            todayDelayed = todayLogs.count { it.status == CheckInStatus.DELAYED },
            todayPartial = todayLogs.count { it.status == CheckInStatus.PARTIAL },
            todaySkipped = todayLogs.count { it.status == CheckInStatus.SKIPPED },
            periodAverageScore = periodAverageScore,
            periodFocusedMinutes = periodLogs.sumOf { it.actualMinutes },
            totalLoggedCount = periodLogs.size,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            trendPoints = trendPoints,
            categoryBreakdown = categoryBreakdown,
            timeSlots = timeSlots,
            bestSlot = bestSlot,
            worstSlot = worstSlot,
            skipReasons = skipReasons
        )
    }

    private fun computeStreaks(
        loggedLogs: List<RoutineLog>,
        goalPercent: Int,
        todayIso: String
    ): Pair<Int, Int> {
        val scoreByDate = loggedLogs
            .groupBy { it.dateIso }
            .mapValues { (_, logs) -> logs.sumOf { it.scorePercent } / logs.size }

        // Current streak: allow today to be in-progress if not yet below goal
        var current = 0
        var offset = if ((scoreByDate[todayIso] ?: -1) >= goalPercent) 0 else -1
        while (offset >= -365) {
            val dateIso = DateUtils.offsetDaysIso(offset, todayIso)
            val score = scoreByDate[dateIso]
            if (score != null && score >= goalPercent) {
                current++
                offset--
            } else {
                break
            }
        }

        // Best streak across all recorded dates
        var best = current
        var running = 0
        val sortedDates = scoreByDate.keys.sorted()
        var previousDate: String? = null
        sortedDates.forEach { dateIso ->
            val score = scoreByDate[dateIso] ?: 0
            val isConsecutive = previousDate != null && DateUtils.offsetDaysIso(1, previousDate!!) == dateIso
            if (score >= goalPercent) {
                running = if (isConsecutive) running + 1 else 1
                if (running > best) best = running
            } else {
                running = 0
            }
            previousDate = dateIso
        }

        return current to best
    }
}

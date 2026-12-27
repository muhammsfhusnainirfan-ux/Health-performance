package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val shortDayFormat get() = SimpleDateFormat("EEE", Locale.getDefault())
    private val monthDayFormat get() = SimpleDateFormat("MMM d", Locale.getDefault())
    private val fullDateFormat get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    fun todayIso(): String = isoFormat.format(Calendar.getInstance().time)

    fun offsetDaysIso(offsetDays: Int, baseIso: String = todayIso()): String {
        val cal = parseIsoToCalendar(baseIso)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return isoFormat.format(cal.time)
    }

    fun parseIsoToCalendar(dateIso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormat.parse(dateIso) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    /** Returns ISO day of week: 1 = Mon .. 7 = Sun */
    fun isoDayOfWeek(dateIso: String): Int {
        val cal = parseIsoToCalendar(dateIso)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun dayNumber(dateIso: String): Int = parseIsoToCalendar(dateIso).get(Calendar.DAY_OF_MONTH)

    fun shortDayName(dateIso: String): String = shortDayFormat.format(parseIsoToCalendar(dateIso).time)

    fun monthDayLabel(dateIso: String): String = monthDayFormat.format(parseIsoToCalendar(dateIso).time)

    fun fullDateLabel(dateIso: String): String {
        val today = todayIso()
        val yesterday = offsetDaysIso(-1, today)
        val tomorrow = offsetDaysIso(1, today)
        return when (dateIso) {
            today -> "Today · ${monthDayLabel(dateIso)}"
            yesterday -> "Yesterday · ${monthDayLabel(dateIso)}"
            tomorrow -> "Tomorrow · ${monthDayLabel(dateIso)}"
            else -> fullDateFormat.format(parseIsoToCalendar(dateIso).time)
        }
    }

    fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = minuteOfDay.coerceIn(0, 1440)
        val h = (clamped / 60) % 24
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatHourShort(hour: Int): String {
        val h = hour.coerceIn(0, 23)
        return String.format(Locale.US, "%02d:00", h)
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatTimerSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun dayLetter(isoDay: Int): String = when (isoDay) {
        1 -> "M"
        2 -> "T"
        3 -> "W"
        4 -> "T"
        5 -> "F"
        6 -> "S"
        7 -> "S"
        else -> ""
    }

    fun formatDaysSummary(days: List<Int>): String {
        val sorted = days.distinct().sorted()
        return when {
            sorted == listOf(1, 2, 3, 4, 5, 6, 7) -> "Every day"
            sorted == listOf(1, 2, 3, 4, 5) -> "Weekdays"
            sorted == listOf(6, 7) -> "Weekends"
            sorted.isEmpty() -> "No days"
            else -> sorted.joinToString(" ") { dayLetter(it) }
        }
    }

    fun formatRelativeTimestamp(millis: Long): String {
        if (millis <= 0L) return "Never"
        val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
        val mins = diff / 60_000L
        return when {
            mins < 1 -> "Just now"
            mins < 60 -> "${mins}m ago"
            mins < 1440 -> "${mins / 60}h ago"
            else -> "${mins / 1440}d ago"
        }
    }

    fun lastNDatesIso(days: Int, endIso: String = todayIso()): List<String> {
        return (-(days - 1)..0).map { offset -> offsetDaysIso(offset, endIso) }
    }
}

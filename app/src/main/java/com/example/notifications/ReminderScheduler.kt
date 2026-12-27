package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.model.RoutineBlock
import com.example.util.DateUtils
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "routine_pulse_reminders"

    const val EXTRA_ROUTINE_ID = "extra_routine_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_CATEGORY = "extra_category"
    const val EXTRA_DATE_ISO = "extra_date_iso"
    const val EXTRA_START_MINUTE = "extra_start_minute"
    const val EXTRA_END_MINUTE = "extra_end_minute"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    const val ACTION_DONE = "com.example.routinepulse.ACTION_DONE"
    const val ACTION_SNOOZE_15 = "com.example.routinepulse.ACTION_SNOOZE_15"
    const val ACTION_SKIP = "com.example.routinepulse.ACTION_SKIP"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun syncUpcomingReminders(
        context: Context,
        routines: List<RoutineBlock>,
        remindersEnabled: Boolean,
        leadMinutes: Int
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        routines.forEach { routine ->
            cancelReminder(context, routine.id)
            if (!remindersEnabled || !routine.active || !routine.reminderEnabled) return@forEach

            val nextTrigger = findNextTrigger(routine, leadMinutes) ?: return@forEach
            val (triggerMillis, dateIso) = nextTrigger
            val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
                putExtra(EXTRA_ROUTINE_ID, routine.id)
                putExtra(EXTRA_TITLE, routine.title)
                putExtra(EXTRA_CATEGORY, routine.category.name)
                putExtra(EXTRA_DATE_ISO, dateIso)
                putExtra(EXTRA_START_MINUTE, routine.startMinute)
                putExtra(EXTRA_END_MINUTE, routine.endMinute)
                putExtra(EXTRA_NOTIFICATION_ID, routine.id.hashCode())
            }
            val pi = PendingIntent.getBroadcast(
                context,
                routine.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // Uses setAndAllowWhileIdle for Play-Policy-safe reminders without restricted exact-alarm permission
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    fun scheduleSnoozeAlarm(
        context: Context,
        routineId: String,
        title: String,
        categoryName: String,
        dateIso: String,
        newStartMinute: Int,
        newEndMinute: Int,
        delayMinutes: Int = 15
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
            putExtra(EXTRA_ROUTINE_ID, routineId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_CATEGORY, categoryName)
            putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_START_MINUTE, newStartMinute)
            putExtra(EXTRA_END_MINUTE, newEndMinute)
            putExtra(EXTRA_NOTIFICATION_ID, routineId.hashCode())
        }
        val pi = PendingIntent.getBroadcast(
            context,
            routineId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
    }

    fun cancelReminder(context: Context, routineId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, RoutineReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            routineId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun sendTestNotification(context: Context, routine: RoutineBlock?) {
        ensureChannel(context)
        val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
            putExtra(EXTRA_ROUTINE_ID, routine?.id ?: "test_routine")
            putExtra(EXTRA_TITLE, routine?.title ?: "Deep Work Sprint I")
            putExtra(EXTRA_CATEGORY, routine?.category?.name ?: "WORK")
            putExtra(EXTRA_DATE_ISO, DateUtils.todayIso())
            putExtra(EXTRA_START_MINUTE, routine?.startMinute ?: DateUtils.currentMinuteOfDay())
            putExtra(EXTRA_END_MINUTE, routine?.endMinute ?: (DateUtils.currentMinuteOfDay() + 45).coerceAtMost(1440))
            putExtra(EXTRA_NOTIFICATION_ID, 90210)
        }
        context.sendBroadcast(intent)
    }

    private fun findNextTrigger(routine: RoutineBlock, leadMinutes: Int): Pair<Long, String>? {
        val nowMillis = System.currentTimeMillis()
        for (dayOffset in 0..7) {
            val dateIso = DateUtils.offsetDaysIso(dayOffset)
            val isoDay = DateUtils.isoDayOfWeek(dateIso)
            if (isoDay !in routine.daysOfWeek) continue
            val cal = DateUtils.parseIsoToCalendar(dateIso)
            val targetMinute = (routine.startMinute - leadMinutes).coerceAtLeast(0)
            cal.set(Calendar.HOUR_OF_DAY, targetMinute / 60)
            cal.set(Calendar.MINUTE, targetMinute % 60)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis > nowMillis + 5_000L) {
                return cal.timeInMillis to dateIso
            }
        }
        return null
    }
}

package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.RoutinePulseApp
import com.example.model.CheckInStatus
import com.example.model.RoutineCategory
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val routineId = intent.getStringExtra(ReminderScheduler.EXTRA_ROUTINE_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Routine"
        val categoryName = intent.getStringExtra(ReminderScheduler.EXTRA_CATEGORY) ?: "WORK"
        val category = RoutineCategory.fromName(categoryName)
        val dateIso = intent.getStringExtra(ReminderScheduler.EXTRA_DATE_ISO) ?: DateUtils.todayIso()
        val startMinute = intent.getIntExtra(ReminderScheduler.EXTRA_START_MINUTE, 540)
        val endMinute = intent.getIntExtra(ReminderScheduler.EXTRA_END_MINUTE, 600)
        val notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, routineId.hashCode())

        NotificationManagerCompat.from(context).cancel(notificationId)

        if (routineId == "test_routine") return

        val pendingResult = goAsync()
        val app = context.applicationContext as? RoutinePulseApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = app.repository
                when (action) {
                    ReminderScheduler.ACTION_DONE -> {
                        repo.logCheckIn(
                            dateIso = dateIso,
                            routine = null,
                            routineId = routineId,
                            fallbackTitle = title,
                            fallbackCategory = category,
                            scheduledStartMinute = startMinute,
                            scheduledEndMinute = endMinute,
                            status = CheckInStatus.ON_TIME
                        )
                    }
                    ReminderScheduler.ACTION_SKIP -> {
                        repo.logCheckIn(
                            dateIso = dateIso,
                            routine = null,
                            routineId = routineId,
                            fallbackTitle = title,
                            fallbackCategory = category,
                            scheduledStartMinute = startMinute,
                            scheduledEndMinute = endMinute,
                            status = CheckInStatus.SKIPPED
                        )
                    }
                    ReminderScheduler.ACTION_SNOOZE_15 -> {
                        val duration = (endMinute - startMinute).coerceAtLeast(15)
                        val newStart = (startMinute + 15).coerceAtMost(1440 - duration)
                        val newEnd = (newStart + duration).coerceAtMost(1440)
                        repo.rescheduleDayBlock(
                            dateIso = dateIso,
                            routineId = routineId,
                            title = title,
                            category = category,
                            newStartMinute = newStart,
                            durationMinutes = duration
                        )
                        ReminderScheduler.scheduleSnoozeAlarm(
                            context = context,
                            routineId = routineId,
                            title = title,
                            categoryName = categoryName,
                            dateIso = dateIso,
                            newStartMinute = newStart,
                            newEndMinute = newEnd,
                            delayMinutes = 15
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.RoutineCategory
import com.example.util.DateUtils

class RoutineReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val routineId = intent.getStringExtra(ReminderScheduler.EXTRA_ROUTINE_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Scheduled Block"
        val categoryName = intent.getStringExtra(ReminderScheduler.EXTRA_CATEGORY) ?: "WORK"
        val category = RoutineCategory.fromName(categoryName)
        val dateIso = intent.getStringExtra(ReminderScheduler.EXTRA_DATE_ISO) ?: DateUtils.todayIso()
        val startMinute = intent.getIntExtra(ReminderScheduler.EXTRA_START_MINUTE, 540)
        val endMinute = intent.getIntExtra(ReminderScheduler.EXTRA_END_MINUTE, 600)
        val notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, routineId.hashCode())

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun buildActionPi(action: String, requestOffset: Int): PendingIntent {
            val actionIntent = Intent(context, ReminderActionReceiver::class.java).apply {
                this.action = action
                putExtra(ReminderScheduler.EXTRA_ROUTINE_ID, routineId)
                putExtra(ReminderScheduler.EXTRA_TITLE, title)
                putExtra(ReminderScheduler.EXTRA_CATEGORY, categoryName)
                putExtra(ReminderScheduler.EXTRA_DATE_ISO, dateIso)
                putExtra(ReminderScheduler.EXTRA_START_MINUTE, startMinute)
                putExtra(ReminderScheduler.EXTRA_END_MINUTE, endMinute)
                putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notificationId)
            }
            return PendingIntent.getBroadcast(
                context,
                notificationId + requestOffset,
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val timeText = "${DateUtils.formatMinuteOfDay(startMinute)} – ${DateUtils.formatMinuteOfDay(endMinute)}"

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("${category.label} · $timeText")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .addAction(0, context.getString(R.string.action_done), buildActionPi(ReminderScheduler.ACTION_DONE, 1))
            .addAction(0, context.getString(R.string.action_snooze_15), buildActionPi(ReminderScheduler.ACTION_SNOOZE_15, 2))
            .addAction(0, context.getString(R.string.action_skip), buildActionPi(ReminderScheduler.ACTION_SKIP, 3))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}

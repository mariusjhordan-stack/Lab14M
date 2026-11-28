package dev.mindfuldays.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.AppPreferences
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object ReminderScheduler {
    const val ATTITUDE = "attitude"
    const val MEDITATION = "meditation"

    fun update(context: Context, type: String, enabled: Boolean, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = reminderPendingIntent(context, type)
        alarmManager.cancel(pendingIntent)
        if (!enabled) return
        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun scheduleAll(context: Context, preferences: AppPreferences) {
        update(context, ATTITUDE, preferences.attitudeReminderEnabled, preferences.attitudeReminderHour, preferences.attitudeReminderMinute)
        update(context, MEDITATION, preferences.meditationReminderEnabled, preferences.meditationReminderHour, preferences.meditationReminderMinute)
    }

    private fun reminderPendingIntent(context: Context, type: String) = PendingIntent.getBroadcast(
        context,
        if (type == ATTITUDE) 31 else 32,
        Intent(context, ReminderReceiver::class.java).putExtra("reminder_type", type),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val preferences = MindfulDataRepository.preferencesFlow(context).first()
                    ReminderScheduler.scheduleAll(context, preferences)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        val type = intent?.getStringExtra("reminder_type") ?: return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("daily_mindfulness", context.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val attitudeReminder = type == ReminderScheduler.ATTITUDE
        val notification = NotificationCompat.Builder(context, "daily_mindfulness")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(if (attitudeReminder) R.string.reminder_attitude_title else R.string.reminder_meditation_title))
            .setContentText(context.getString(if (attitudeReminder) R.string.reminder_attitude_body else R.string.reminder_meditation_body))
            .setAutoCancel(true)
            .build()
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            manager.notify(if (attitudeReminder) 41 else 42, notification)
        }
    }
}

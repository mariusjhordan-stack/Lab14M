package dev.mindfuldays.app.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.glance.appwidget.updateAll
import dev.mindfuldays.app.MainActivity
import dev.mindfuldays.app.R
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.data.repository.TimerStatus
import dev.mindfuldays.app.data.repository.MindfulDataRepository.preferencesFlow
import dev.mindfuldays.app.widget.MindfulWidget
import dev.mindfuldays.app.widget.MindfulWidgetDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import dev.mindfuldays.app.DESTINATION_EXTRA

class MeditationTimerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var completionJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                serviceScope.launch {
                    MindfulDataRepository.pauseTimer(this@MeditationTimerService)
                    MindfulWidget().updateAll(this@MeditationTimerService)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                serviceScope.launch {
                    MindfulDataRepository.resetTimer(this@MeditationTimerService)
                    MindfulWidget().updateAll(this@MeditationTimerService)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
        }

        ServiceCompat.startForeground(
            this,
            TIMER_NOTIFICATION_ID,
            buildRunningNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else 0
        )
        completionJob?.cancel()
        completionJob = serviceScope.launch {
            val state = MindfulDataRepository.timer(this@MeditationTimerService)
            if (state.status != TimerStatus.RUNNING) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
                return@launch
            }
            updateRunningNotification(state.endTimeMillis)
            delay((state.endTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L))
            val completed = MindfulDataRepository.finishTimer(this@MeditationTimerService)
            if (completed != null) {
                MindfulWidgetDataStore.recordMeditation(this@MeditationTimerService, completed.durationMinutes)
                showCompletionNotification(completed.durationMinutes)
            }
            MindfulWidget().updateAll(this@MeditationTimerService)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_STICKY
    }

    private suspend fun updateRunningNotification(endTimeMillis: Long) {
        val notification = buildRunningNotification(endTimeMillis)
        getSystemService(NotificationManager::class.java).notify(TIMER_NOTIFICATION_ID, notification)
    }

    private fun buildRunningNotification(endTimeMillis: Long = 0L): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            11,
            Intent(this, MainActivity::class.java).putExtra(DESTINATION_EXTRA, "timer"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pauseIntent = servicePendingIntent(ACTION_PAUSE, 12)
        val stopIntent = servicePendingIntent(ACTION_STOP, 13)
        val builder = NotificationCompat.Builder(this, TIMER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.timer_notification_title))
            .setContentText(getString(R.string.timer_notification_running))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, getString(R.string.timer_pause), pauseIntent)
            .addAction(0, getString(R.string.timer_stop), stopIntent)
        if (endTimeMillis > 0L) {
            builder.setWhen(endTimeMillis).setUsesChronometer(true).setChronometerCountDown(true)
        }
        return builder.build()
    }

    private suspend fun showCompletionNotification(durationMinutes: Int) {
        val preferences = preferencesFlow(this@MeditationTimerService).first()
        val notification = NotificationCompat.Builder(this, COMPLETION_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.timer_notification_completed))
            .setContentText(getString(R.string.timer_notification_completed_detail, durationMinutes))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            getSystemService(NotificationManager::class.java).notify(COMPLETION_NOTIFICATION_ID, notification)
        }
        if (preferences.soundEnabled) {
            runCatching {
                RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play()
            }
        }
        if (preferences.vibrationEnabled) vibrateGently()
    }

    private fun vibrateGently() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else @Suppress("DEPRECATION") getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else @Suppress("DEPRECATION") vibrator.vibrate(220L)
    }

    private fun servicePendingIntent(action: String, requestCode: Int) = PendingIntent.getService(
        this,
        requestCode,
        Intent(this, MeditationTimerService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(TIMER_CHANNEL_ID, getString(R.string.timer_channel_name), NotificationManager.IMPORTANCE_LOW)
        )
        val completionChannel = NotificationChannel(COMPLETION_CHANNEL_ID, getString(R.string.completion_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
        completionChannel.setSound(null, null)
        completionChannel.enableVibration(false)
        manager.createNotificationChannel(completionChannel)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_PAUSE = "dev.mindfuldays.app.timer.PAUSE"
        const val ACTION_STOP = "dev.mindfuldays.app.timer.STOP"
        const val TIMER_CHANNEL_ID = "meditation_timer"
        const val COMPLETION_CHANNEL_ID = "meditation_complete"
        const val TIMER_NOTIFICATION_ID = 1401
        const val COMPLETION_NOTIFICATION_ID = 1402
    }
}

object TimerController {
    suspend fun start(context: Context, durationMinutes: Int? = null) {
        MindfulDataRepository.startTimer(context, durationMinutes)
        androidx.core.content.ContextCompat.startForegroundService(
            context,
            Intent(context, MeditationTimerService::class.java)
        )
        MindfulWidget().updateAll(context)
    }

    suspend fun startDefault(context: Context) {
        val defaultMinutes = MindfulDataRepository.preferencesFlow(context).first().defaultDurationMinutes
        start(context, defaultMinutes)
    }

    suspend fun pause(context: Context) {
        MindfulDataRepository.pauseTimer(context)
        context.stopService(Intent(context, MeditationTimerService::class.java))
        MindfulWidget().updateAll(context)
    }

    suspend fun resume(context: Context) {
        MindfulDataRepository.resumeTimer(context)
        androidx.core.content.ContextCompat.startForegroundService(
            context,
            Intent(context, MeditationTimerService::class.java)
        )
        MindfulWidget().updateAll(context)
    }

    suspend fun reset(context: Context) {
        MindfulDataRepository.resetTimer(context)
        context.stopService(Intent(context, MeditationTimerService::class.java))
        getNotificationManager(context).cancel(MeditationTimerService.TIMER_NOTIFICATION_ID)
        MindfulWidget().updateAll(context)
    }

    private fun getNotificationManager(context: Context) =
        context.getSystemService(NotificationManager::class.java)
}

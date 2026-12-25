package com.prince.bas5minute.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.prince.bas5minute.MainActivity
import com.prince.bas5minute.R
import com.prince.bas5minute.data.AppPreferences
import com.prince.bas5minute.helpers.DndHelper
import com.prince.bas5minute.widget.QuickStartWidgetProvider
import java.util.Locale

class TimerForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var preferences: AppPreferences

    private var endTimestampMillis: Long = 0L
    private var totalSeconds: Int = 5 * 60
    private var activeTaskName: String = "Focus session"
    private var isTicking: Boolean = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isTicking) return

            val remainingMs = endTimestampMillis - System.currentTimeMillis()
            if (remainingMs <= 0L) {
                onTimerComplete()
                return
            }

            val remainingSeconds = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
            updateOngoingNotification(remainingSeconds)
            QuickStartWidgetProvider.updateAllWidgets(
                context = this@TimerForegroundService,
                remainingSeconds = remainingSeconds,
                isRunning = true
            )
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(applicationContext)
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels()
        when (intent?.action) {
            ACTION_STOP -> {
                stopAndReset()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val requestedDuration = intent.getIntExtra(EXTRA_DURATION_SECONDS, 5 * 60)
                    .coerceAtLeast(1)
                val requestedTask = intent.getStringExtra(EXTRA_TASK_NAME)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Focus session"
                val explicitEnd = intent.getLongExtra(EXTRA_END_TIMESTAMP, 0L)

                totalSeconds = requestedDuration
                activeTaskName = requestedTask
                endTimestampMillis = if (explicitEnd > System.currentTimeMillis()) {
                    explicitEnd
                } else {
                    System.currentTimeMillis() + (requestedDuration * 1000L)
                }

                preferences.saveActiveTimer(
                    endTimestampMillis = endTimestampMillis,
                    totalSeconds = totalSeconds,
                    taskName = activeTaskName
                )
                DndHelper.enableFocusDnd(applicationContext, preferences)

                val initialRemaining = ((endTimestampMillis - System.currentTimeMillis() + 999L) / 1000L)
                    .toInt()
                    .coerceAtLeast(1)

                startForegroundCompat(buildOngoingNotification(initialRemaining))
                QuickStartWidgetProvider.updateAllWidgets(
                    context = this,
                    remainingSeconds = initialRemaining,
                    isRunning = true
                )

                handler.removeCallbacks(tickRunnable)
                isTicking = true
                handler.postDelayed(tickRunnable, 1000L)
                return START_STICKY
            }

            else -> {
                // Restore running timer if restarted by system
                val snapshot = preferences.load()
                if (snapshot.timerEndTimestamp > System.currentTimeMillis()) {
                    endTimestampMillis = snapshot.timerEndTimestamp
                    totalSeconds = snapshot.timerTotalSeconds
                    activeTaskName = snapshot.timerTaskName.ifBlank { "Focus session" }
                    val remaining = ((endTimestampMillis - System.currentTimeMillis() + 999L) / 1000L)
                        .toInt()
                        .coerceAtLeast(1)
                    startForegroundCompat(buildOngoingNotification(remaining))
                    handler.removeCallbacks(tickRunnable)
                    isTicking = true
                    handler.postDelayed(tickRunnable, 1000L)
                    return START_STICKY
                } else {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
    }

    override fun onDestroy() {
        isTicking = false
        handler.removeCallbacks(tickRunnable)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat(notification: Notification) {
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, ONGOING_NOTIFICATION_ID, notification, serviceType)
    }

    private fun stopAndReset() {
        isTicking = false
        handler.removeCallbacks(tickRunnable)
        DndHelper.restoreDnd(applicationContext, preferences)
        preferences.clearActiveTimer()
        QuickStartWidgetProvider.updateAllWidgets(
            context = this,
            remainingSeconds = 0,
            isRunning = false
        )
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun onTimerComplete() {
        isTicking = false
        handler.removeCallbacks(tickRunnable)
        DndHelper.restoreDnd(applicationContext, preferences)
        preferences.clearActiveTimer()
        QuickStartWidgetProvider.updateAllWidgets(
            context = this,
            remainingSeconds = 0,
            isRunning = false
        )
        vibrateCompletion()
        postCompletionNotification()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateOngoingNotification(remainingSeconds: Int) {
        try {
            NotificationManagerCompat.from(this)
                .notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(remainingSeconds))
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS denied by user
        }
    }

    private fun buildOngoingNotification(remainingSeconds: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TimerForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatted = formatSeconds(remainingSeconds)
        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_widget_play)
            .setContentTitle("$formatted remaining — $activeTaskName")
            .setContentText(getString(R.string.app_name))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppPendingIntent)
            .addAction(R.drawable.ic_widget_stop, "Stop", stopPendingIntent)
            .build()
    }

    private fun postCompletionNotification() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            1003,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val durationLabel = if (totalSeconds >= 60) {
            "${totalSeconds / 60} mins"
        } else {
            "${totalSeconds}s"
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_widget_play)
            .setContentTitle("$durationLabel done — $activeTaskName")
            .setContentText("Tap to wrap up or keep going.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(COMPLETE_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS denied by user
        }
    }

    private fun vibrateCompletion() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 220, 120, 260), -1)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 220, 120, 260), -1)
        }
    }

    private fun ensureChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ONGOING) == null) {
            val ongoing = NotificationChannel(
                CHANNEL_ONGOING,
                "Active timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent live countdown while a focus session is running"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(ongoing)
        }
        if (manager.getNotificationChannel(CHANNEL_COMPLETE) == null) {
            val complete = NotificationChannel(
                CHANNEL_COMPLETE,
                "Session complete",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alert when your focus timer finishes"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
            }
            manager.createNotificationChannel(complete)
        }
    }

    private fun formatSeconds(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    companion object {
        const val ACTION_START = "com.prince.bas5minute.ACTION_TIMER_START"
        const val ACTION_STOP = "com.prince.bas5minute.ACTION_TIMER_STOP"
        const val EXTRA_DURATION_SECONDS = "com.prince.bas5minute.EXTRA_DURATION_SECONDS"
        const val EXTRA_TASK_NAME = "com.prince.bas5minute.EXTRA_TASK_NAME"
        const val EXTRA_END_TIMESTAMP = "com.prince.bas5minute.EXTRA_END_TIMESTAMP"

        private const val CHANNEL_ONGOING = "bas_5_minute_timer_ongoing"
        private const val CHANNEL_COMPLETE = "bas_5_minute_timer_complete"
        private const val ONGOING_NOTIFICATION_ID = 101
        private const val COMPLETE_NOTIFICATION_ID = 102
    }
}

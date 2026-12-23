package com.prince.bas5minute.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.prince.bas5minute.MainActivity
import com.prince.bas5minute.R
import com.prince.bas5minute.data.AppPreferences
import com.prince.bas5minute.service.TimerForegroundService
import java.util.Locale

const val EXTRA_AUTO_START_5M = "com.prince.bas5minute.EXTRA_AUTO_START_5M"
const val ACTION_WIDGET_START = "com.prince.bas5minute.ACTION_WIDGET_START"
const val ACTION_WIDGET_STOP = "com.prince.bas5minute.ACTION_WIDGET_STOP"

class QuickStartWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = AppPreferences(context).load()
        val now = System.currentTimeMillis()
        val isRunning = snapshot.timerEndTimestamp > now
        val remainingSeconds = if (isRunning) {
            ((snapshot.timerEndTimestamp - now + 999L) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }

        appWidgetIds.forEach { widgetId ->
            updateAppWidget(context, appWidgetManager, widgetId, remainingSeconds, isRunning)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_START -> {
                val lastTask = AppPreferences(context).load().lastTaskName.ifBlank { "Focus session" }
                val serviceIntent = Intent(context, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_START
                    putExtra(TimerForegroundService.EXTRA_DURATION_SECONDS, 5 * 60)
                    putExtra(TimerForegroundService.EXTRA_TASK_NAME, lastTask)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            ACTION_WIDGET_STOP -> {
                val serviceIntent = Intent(context, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_STOP
                }
                context.startService(serviceIntent)
            }
        }
    }

    companion object {
        fun updateAllWidgets(
            context: Context,
            remainingSeconds: Int,
            isRunning: Boolean
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, QuickStartWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            widgetIds.forEach { widgetId ->
                updateAppWidget(context, manager, widgetId, remainingSeconds, isRunning)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            remainingSeconds: Int,
            isRunning: Boolean
        ) {
            // Tapping title/text opens the main app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Tapping Play/Stop button starts/stops the countdown directly inside the widget
            val actionIntent = Intent(context, QuickStartWidgetProvider::class.java).apply {
                action = if (isRunning) ACTION_WIDGET_STOP else ACTION_WIDGET_START
            }
            val actionPendingIntent = PendingIntent.getBroadcast(
                context,
                if (isRunning) 9002 else 9001,
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val label = if (isRunning) {
                val m = remainingSeconds / 60
                val s = remainingSeconds % 60
                String.format(Locale.US, "%02d:%02d", m, s)
            } else {
                context.getString(R.string.widget_quick_start_duration)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_quick_start).apply {
                setImageViewResource(
                    R.id.widget_action_btn,
                    if (isRunning) R.drawable.ic_widget_stop else R.drawable.ic_widget_play
                )
                setTextViewText(R.id.widget_duration_label, label)
                setTextViewText(R.id.widget_subtitle, context.getString(R.string.app_name))
                setOnClickPendingIntent(R.id.widget_action_btn, actionPendingIntent)
                setOnClickPendingIntent(R.id.widget_text_area, openAppPendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

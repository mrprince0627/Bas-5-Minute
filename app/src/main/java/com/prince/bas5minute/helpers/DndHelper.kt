package com.prince.bas5minute.helpers

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.prince.bas5minute.data.AppPreferences

object DndHelper {

    fun hasDndAccess(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.isNotificationPolicyAccessGranted
    }

    fun buildDndAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    }

    /**
     * Enables priority Do Not Disturb allowing calls from anyone (and alarms so the
     * timer still rings) while silencing all other app notifications.
     * Saves the user's previous interruption filter so it can be restored cleanly.
     */
    fun enableFocusDnd(context: Context, preferences: AppPreferences): Boolean {
        if (!preferences.isAutoDndEnabled()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.isNotificationPolicyAccessGranted) return false

        return runCatching {
            if (!preferences.isDndActivatedByApp()) {
                val previousFilter = manager.currentInterruptionFilter
                val prevPolicy = manager.notificationPolicy
                preferences.saveDndRestoreState(
                    activatedByApp = true,
                    previousFilter = previousFilter,
                    previousCategories = prevPolicy?.priorityCategories ?: -1,
                    previousCallSenders = prevPolicy?.priorityCallSenders ?: -1,
                    previousMessageSenders = prevPolicy?.priorityMessageSenders ?: -1
                )
            }

            // Allow calls from anyone + alarms; all other notification categories remain silenced
            val focusPolicy = NotificationManager.Policy(
                NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
                    NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY
            )
            manager.notificationPolicy = focusPolicy
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            true
        }.getOrDefault(false)
    }

    /**
     * Restores the interruption filter (and notification policy) that was active
     * before Bas 5 Minute enabled Auto-DND for a focus session.
     */
    fun restoreDnd(context: Context, preferences: AppPreferences) {
        if (!preferences.isDndActivatedByApp()) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val previousFilter = preferences.getPreviousInterruptionFilter()
        val prevCategories = preferences.getPreviousPolicyCategories()
        val prevCallSenders = preferences.getPreviousPolicyCallSenders()
        val prevMessageSenders = preferences.getPreviousPolicyMessageSenders()

        // Always clear state so we never get stuck trying to restore repeatedly
        preferences.clearDndRestoreState()

        if (manager == null || !manager.isNotificationPolicyAccessGranted) return

        runCatching {
            if (prevCategories >= 0 && prevCallSenders >= 0 && prevMessageSenders >= 0) {
                manager.notificationPolicy = NotificationManager.Policy(
                    prevCategories,
                    prevCallSenders,
                    prevMessageSenders
                )
            }
            val safeFilter = when (previousFilter) {
                NotificationManager.INTERRUPTION_FILTER_ALL,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                NotificationManager.INTERRUPTION_FILTER_NONE,
                NotificationManager.INTERRUPTION_FILTER_ALARMS -> previousFilter
                else -> NotificationManager.INTERRUPTION_FILTER_ALL
            }
            manager.setInterruptionFilter(safeFilter)
        }
    }
}

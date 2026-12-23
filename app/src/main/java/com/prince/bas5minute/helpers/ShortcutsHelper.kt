package com.prince.bas5minute.helpers

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.prince.bas5minute.MainActivity
import com.prince.bas5minute.R
import com.prince.bas5minute.widget.EXTRA_AUTO_START_5M

object ShortcutsHelper {

    const val EXTRA_SHORTCUT_TASK = "com.prince.bas5minute.EXTRA_SHORTCUT_TASK"

    private const val ID_PADHAI = "shortcut_start_padhai"
    private const val ID_CODING = "shortcut_start_coding"
    private const val ID_FOCUS = "shortcut_start_focus"

    fun publishDynamicShortcuts(context: Context) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val shortcuts = listOf(
            buildShortcut(
                context = context,
                id = ID_PADHAI,
                shortLabel = "5m Padhai",
                longLabel = "Start 5m Padhai",
                taskName = "Padhai",
                iconRes = R.drawable.ic_shortcut_study
            ),
            buildShortcut(
                context = context,
                id = ID_CODING,
                shortLabel = "5m Coding",
                longLabel = "Start 5m Coding",
                taskName = "Coding",
                iconRes = R.drawable.ic_shortcut_code
            ),
            buildShortcut(
                context = context,
                id = ID_FOCUS,
                shortLabel = "Quick 5m",
                longLabel = "Quick 5m Focus",
                taskName = "Focus session",
                iconRes = R.drawable.ic_shortcut_focus
            )
        )
        runCatching {
            manager.dynamicShortcuts = shortcuts
        }
    }

    private fun buildShortcut(
        context: Context,
        id: String,
        shortLabel: String,
        longLabel: String,
        taskName: String,
        iconRes: Int
    ): ShortcutInfo {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_AUTO_START_5M, true)
            putExtra(EXTRA_SHORTCUT_TASK, taskName)
        }

        return ShortcutInfo.Builder(context, id)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(Icon.createWithResource(context, iconRes))
            .setIntent(intent)
            .build()
    }
}

package com.prince.bas5minute.helpers

import android.content.Intent

object ShareIntentHelper {

    private const val MAX_TITLE_LENGTH = 60

    /**
     * Extracts a clean, concise task label from an incoming ACTION_SEND text/plain Intent.
     * Removes the intent extras after reading so configuration changes don't re-import it.
     */
    fun extractSharedTask(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type != "text/plain") return null

        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()

        val raw = when {
            subject.isNotEmpty() -> subject
            text.isNotEmpty() -> text
            else -> return null
        }

        intent.removeExtra(Intent.EXTRA_SUBJECT)
        intent.removeExtra(Intent.EXTRA_TEXT)

        val cleaned = raw.replace(Regex("\\s+"), " ").trim()
        return if (cleaned.length > MAX_TITLE_LENGTH) {
            cleaned.take(MAX_TITLE_LENGTH - 3).trimEnd() + "..."
        } else {
            cleaned
        }
    }
}

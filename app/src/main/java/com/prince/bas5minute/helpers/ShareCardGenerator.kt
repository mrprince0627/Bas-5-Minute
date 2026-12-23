package com.prince.bas5minute.helpers

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class ShareCardData(
    val streakDays: Int,
    val todayFocusLabel: String,
    val peakFocusLabel: String,
    val rankTitle: String,
    val isDarkMode: Boolean,
    val isPureBlack: Boolean,
    val accentColorInt: Int
)

object ShareCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val CACHE_DIR_NAME = "shared_cards"
    private const val FILE_NAME = "bas5minute_progress.png"

    fun shareProgressCard(context: Context, data: ShareCardData): Boolean {
        val outputFile = generatePng(context, data) ?: return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Bas 5 Minute — ${data.streakDays} day streak")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Share progress card")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return true
    }

    private fun generatePng(context: Context, data: ShareCardData): File? {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            drawCard(canvas, data)

            val dir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
            val outFile = File(dir, FILE_NAME)
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
            }
            outFile
        } catch (_: Exception) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawCard(canvas: Canvas, data: ShareCardData) {
        val bgColor = when {
            data.isDarkMode && data.isPureBlack -> Color.BLACK
            data.isDarkMode -> Color.parseColor("#0D0D0D")
            else -> Color.parseColor("#F8F9FA")
        }
        val surfaceColor = when {
            data.isDarkMode && data.isPureBlack -> Color.parseColor("#0C0C0C")
            data.isDarkMode -> Color.parseColor("#161616")
            else -> Color.WHITE
        }
        val textPrimary = if (data.isDarkMode) Color.WHITE else Color.parseColor("#111111")
        val textSecondary = if (data.isDarkMode) Color.parseColor("#9A9A9A") else Color.parseColor("#5F6368")
        val dividerColor = if (data.isDarkMode) Color.parseColor("#262626") else Color.parseColor("#E0E3E7")
        val accent = data.accentColorInt

        // Background
        canvas.drawColor(bgColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Top accent bar
        paint.color = accent
        canvas.drawRoundRect(RectF(84f, 88f, 168f, 98f), 6f, 6f, paint)

        // Header text
        paint.color = textSecondary
        paint.textSize = 30f
        paint.letterSpacing = 0.14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("BAS 5 MINUTE", 84f, 152f, paint)

        // Rank badge pill on top right
        val rankText = data.rankTitle.uppercase()
        paint.letterSpacing = 0.08f
        paint.textSize = 24f
        val rankTextWidth = paint.measureText(rankText)
        val pillLeft = CARD_WIDTH - 84f - (rankTextWidth + 56f)
        val pillRect = RectF(pillLeft, 114f, CARD_WIDTH - 84f, 168f)
        paint.color = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawRoundRect(pillRect, 28f, 28f, paint)
        paint.color = accent
        canvas.drawText(rankText, pillLeft + 28f, 150f, paint)

        // Main Streak Hero
        paint.letterSpacing = 0f
        paint.color = textSecondary
        paint.textSize = 32f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("CURRENT STREAK", 84f, 360f, paint)

        paint.color = textPrimary
        paint.textSize = 220f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(data.streakDays.toString(), 76f, 570f, paint)

        paint.color = accent
        paint.textSize = 54f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(if (data.streakDays == 1) "day" else "days", 86f, 646f, paint)

        // Soft stats panel
        val panelRect = RectF(84f, 760f, CARD_WIDTH - 84f, 1080f)
        paint.color = surfaceColor
        canvas.drawRoundRect(panelRect, 40f, 40f, paint)

        // Divider inside panel
        paint.color = dividerColor
        paint.strokeWidth = 2f
        canvas.drawLine(144f, 920f, CARD_WIDTH - 144f, 920f, paint)

        // Stat 1: Today's Focus
        paint.color = textSecondary
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Today's Focus", 144f, 828f, paint)

        paint.color = textPrimary
        paint.textSize = 52f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(data.todayFocusLabel, 144f, 886f, paint)

        // Stat 2: Peak Focus Time
        paint.color = textSecondary
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Peak Focus Time", 144f, 986f, paint)

        paint.color = accent
        paint.textSize = 48f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(data.peakFocusLabel, 144f, 1044f, paint)

        // Minimal watermark
        paint.color = textSecondary
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Start with just 5 minutes.", 84f, 1246f, paint)

        paint.color = textPrimary
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val watermark = "Bas 5 Minute"
        val wmWidth = paint.measureText(watermark)
        canvas.drawText(watermark, CARD_WIDTH - 84f - wmWidth, 1246f, paint)
    }
}

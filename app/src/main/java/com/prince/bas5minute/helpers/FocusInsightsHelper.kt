package com.prince.bas5minute.helpers

import com.prince.bas5minute.data.CompletedTask
import com.prince.bas5minute.data.DailyRecord
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class DayBucket(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    LATE_NIGHT("Late Night")
}

data class PeakFocusInsight(
    val peakBucket: DayBucket,
    val peakWindowLabel: String,
    val totalSessions: Int,
    val bucketCounts: Map<DayBucket, Int>
)

data class WeeklyWrapUpStats(
    val totalMinutes: Int,
    val totalSessions: Int,
    val isSunday: Boolean,
    val formattedDuration: String
)

data class FlowRatioStats(
    val baseMinutes: Int,
    val bonusMinutes: Int,
    val basePercent: Int,
    val bonusPercent: Int
) {
    val totalMinutes: Int get() = baseMinutes + bonusMinutes
}

data class RankInfo(
    val title: String,
    val minHours: Int,
    val nextTitle: String?,
    val nextTargetHours: Int?,
    val lifetimeHours: Float,
    val progressToNext: Float
)

object FocusInsightsHelper {

    private val RankTiers = listOf(
        0 to "Starter",
        5 to "Consistent",
        25 to "Deep Worker",
        100 to "Unstoppable"
    )

    fun computeRank(totalLifetimeSeconds: Long): RankInfo {
        val safeSeconds = totalLifetimeSeconds.coerceAtLeast(0L)
        val lifetimeHours = safeSeconds / 3600f

        var currentIndex = 0
        for (i in RankTiers.indices) {
            if (lifetimeHours >= RankTiers[i].first) {
                currentIndex = i
            }
        }

        val (minH, title) = RankTiers[currentIndex]
        val nextTier = RankTiers.getOrNull(currentIndex + 1)
        val progress = if (nextTier == null) {
            1f
        } else {
            ((lifetimeHours - minH) / (nextTier.first - minH).toFloat()).coerceIn(0f, 1f)
        }

        return RankInfo(
            title = title,
            minHours = minH,
            nextTitle = nextTier?.second,
            nextTargetHours = nextTier?.first,
            lifetimeHours = lifetimeHours,
            progressToNext = progress
        )
    }

    private val LegacyTimeParser: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    fun computePeakFocusInsight(
        taskLogsByDate: Map<String, List<CompletedTask>>
    ): PeakFocusInsight? {
        val allTasks = taskLogsByDate.values.flatten()
        if (allTasks.isEmpty()) return null

        val bucketCounts = mutableMapOf(
            DayBucket.MORNING to 0,
            DayBucket.AFTERNOON to 0,
            DayBucket.EVENING to 0,
            DayBucket.LATE_NIGHT to 0
        )
        val hourCounts = IntArray(24)
        var counted = 0

        allTasks.forEach { task ->
            val hour = resolveHour(task) ?: return@forEach
            counted += 1
            hourCounts[hour] += 1
            val bucket = bucketForHour(hour)
            bucketCounts[bucket] = (bucketCounts[bucket] ?: 0) + 1
        }

        if (counted == 0) return null

        val peakBucket = bucketCounts.maxByOrNull { it.value }?.key ?: DayBucket.MORNING
        // Find strongest 2-hour sliding window
        var bestStartHour = defaultStartHour(peakBucket)
        var bestPairCount = -1
        for (start in 0 until 24) {
            val pairSum = hourCounts[start] + hourCounts[(start + 1) % 24]
            if (pairSum > bestPairCount) {
                bestPairCount = pairSum
                bestStartHour = start
            }
        }

        val endHour = (bestStartHour + 2) % 24
        val windowLabel = "${formatHourShort(bestStartHour)} – ${formatHourShort(endHour)}"

        return PeakFocusInsight(
            peakBucket = peakBucket,
            peakWindowLabel = windowLabel,
            totalSessions = counted,
            bucketCounts = bucketCounts
        )
    }

    fun computeWeeklyWrapUp(
        weeklyHistory: Map<String, DailyRecord>,
        taskLogsByDate: Map<String, List<CompletedTask>>,
        today: LocalDate = LocalDate.now()
    ): WeeklyWrapUpStats {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var totalSeconds = 0
        var totalSessions = 0

        for (offset in 0..6) {
            val dateKey = monday.plusDays(offset.toLong()).toString()
            val logs = taskLogsByDate[dateKey]
            if (!logs.isNullOrEmpty()) {
                totalSeconds += logs.sumOf { it.baseSeconds + it.bonusSeconds }
                totalSessions += logs.size
            } else {
                val record = weeklyHistory[dateKey]
                if (record != null) {
                    totalSeconds += record.baseSeconds + record.bonusSeconds
                    totalSessions += record.tasksCompleted
                }
            }
        }

        val totalMinutes = if (totalSeconds <= 0) 0 else (totalSeconds + 59) / 60
        return WeeklyWrapUpStats(
            totalMinutes = totalMinutes,
            totalSessions = totalSessions,
            isSunday = today.dayOfWeek == DayOfWeek.SUNDAY,
            formattedDuration = formatHrsMins(totalMinutes)
        )
    }

    fun computeFlowRatio(
        weeklyHistory: Map<String, DailyRecord>,
        taskLogsByDate: Map<String, List<CompletedTask>>
    ): FlowRatioStats {
        val allDates = (weeklyHistory.keys + taskLogsByDate.keys).distinct()
        var baseSeconds = 0
        var bonusSeconds = 0

        allDates.forEach { dateKey ->
            val logs = taskLogsByDate[dateKey]
            if (!logs.isNullOrEmpty()) {
                baseSeconds += logs.sumOf { it.baseSeconds }
                bonusSeconds += logs.sumOf { it.bonusSeconds }
            } else {
                val record = weeklyHistory[dateKey]
                if (record != null) {
                    baseSeconds += record.baseSeconds
                    bonusSeconds += record.bonusSeconds
                }
            }
        }

        val baseMinutes = if (baseSeconds <= 0) 0 else (baseSeconds + 59) / 60
        val bonusMinutes = if (bonusSeconds <= 0) 0 else (bonusSeconds + 59) / 60
        val total = baseMinutes + bonusMinutes

        if (total == 0) {
            return FlowRatioStats(0, 0, 100, 0)
        }

        val bonusPercent = ((bonusMinutes.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val basePercent = (100 - bonusPercent).coerceIn(0, 100)
        return FlowRatioStats(
            baseMinutes = baseMinutes,
            bonusMinutes = bonusMinutes,
            basePercent = basePercent,
            bonusPercent = bonusPercent
        )
    }

    private fun resolveHour(task: CompletedTask): Int? {
        if (task.completedHour in 0..23) return task.completedHour
        if (task.completedTime.isBlank()) return null
        return runCatching {
            LocalTime.parse(task.completedTime.trim(), LegacyTimeParser).hour
        }.getOrNull()
    }

    private fun bucketForHour(hour: Int): DayBucket = when (hour) {
        in 5..11 -> DayBucket.MORNING
        in 12..16 -> DayBucket.AFTERNOON
        in 17..20 -> DayBucket.EVENING
        else -> DayBucket.LATE_NIGHT
    }

    private fun defaultStartHour(bucket: DayBucket): Int = when (bucket) {
        DayBucket.MORNING -> 8
        DayBucket.AFTERNOON -> 14
        DayBucket.EVENING -> 18
        DayBucket.LATE_NIGHT -> 21
    }

    private fun formatHourShort(hour24: Int): String {
        val h = hour24 % 24
        return when {
            h == 0 -> "12 AM"
            h < 12 -> "$h AM"
            h == 12 -> "12 PM"
            else -> "${h - 12} PM"
        }
    }

    private fun formatHrsMins(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours == 0 -> "$mins mins"
            mins == 0 -> if (hours == 1) "1 hr" else "$hours hrs"
            else -> {
                val hLabel = if (hours == 1) "1 hr" else "$hours hrs"
                "$hLabel $mins mins"
            }
        }
    }
}

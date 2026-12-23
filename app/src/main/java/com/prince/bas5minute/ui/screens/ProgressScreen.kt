package com.prince.bas5minute.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.bas5minute.data.CompletedTask
import com.prince.bas5minute.data.DailyRecord
import com.prince.bas5minute.data.MAX_STREAK_FREEZES
import com.prince.bas5minute.ui.theme.ElectricLime
import com.prince.bas5minute.ui.theme.ElectricLimeOnLight
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class DailyProgress(
    val date: LocalDate,
    val dayLabel: String,
    val baseMinutes: Int,
    val bonusMinutes: Int,
    val tasksCompleted: Int,
    val isToday: Boolean = false
) {
    val totalMinutes: Int get() = baseMinutes + bonusMinutes
}

private enum class ChartMetric {
    MINUTES,
    TASKS
}

private val DayHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

@Composable
fun ProgressScreen(
    weeklyHistory: Map<String, DailyRecord>,
    taskLogsByDate: Map<String, List<CompletedTask>>,
    bestStreak: Int,
    streakFreezes: Int,
    isDarkMode: Boolean,
    isHinglish: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val softSurface = colors.surfaceVariant.copy(alpha = 0.35f)
    val hairline = colors.outline.copy(alpha = 0.45f)
    val bonusAccentText = if (isDarkMode) ElectricLime else ElectricLimeOnLight

    val today = remember { LocalDate.now() }
    var selectedMetric by remember { mutableStateOf(ChartMetric.MINUTES) }
    var selectedDate by remember { mutableStateOf(today) }

    BackHandler(onBack = onBack)

    val weeklyData = remember(weeklyHistory, taskLogsByDate) {
        buildWeeklyData(today, weeklyHistory, taskLogsByDate)
    }
    val totalBaseMinutes = weeklyData.sumOf { it.baseMinutes }
    val totalBonusMinutes = weeklyData.sumOf { it.bonusMinutes }
    val totalFocusMinutes = totalBaseMinutes + totalBonusMinutes
    val totalTasks = weeklyData.sumOf { it.tasksCompleted }

    val selectedTasks = taskLogsByDate[selectedDate.toString()].orEmpty()
    val selectedDayHeader = if (selectedDate == today) {
        if (isHinglish) "Aaj ke tasks" else "Tasks on Today"
    } else {
        "Tasks on ${selectedDate.format(DayHeaderFormatter)}"
    }

    val maxBarValue = when (selectedMetric) {
        ChartMetric.MINUTES -> weeklyData.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1) ?: 1
        ChartMetric.TASKS -> weeklyData.maxOfOrNull { it.tasksCompleted }?.coerceAtLeast(1) ?: 1
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Minimal Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSurfaceVariant
                )
            }

            Text(
                text = "Progress",
                color = colors.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.size(48.dp))
        }

        // Clean Flat 7-Day Chart Surface
        Surface(
            color = softSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isHinglish) "Pichle 7 din" else "Last 7 days",
                        color = colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.background.copy(alpha = 0.55f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        MetricChip(
                            label = "Minutes",
                            selected = selectedMetric == ChartMetric.MINUTES,
                            onClick = { selectedMetric = ChartMetric.MINUTES }
                        )
                        MetricChip(
                            label = "Tasks",
                            selected = selectedMetric == ChartMetric.TASKS,
                            onClick = { selectedMetric = ChartMetric.TASKS }
                        )
                    }
                }

                val maxBarHeight = 148.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxBarHeight + 56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyData.forEach { day ->
                        val isSelected = day.date == selectedDate
                        val valueLabel = when (selectedMetric) {
                            ChartMetric.MINUTES -> "${day.totalMinutes}m"
                            ChartMetric.TASKS -> "${day.tasksCompleted}"
                        }

                        val baseHeightDp = when (selectedMetric) {
                            ChartMetric.MINUTES -> if (day.baseMinutes > 0) {
                                maxBarHeight * (day.baseMinutes.toFloat() / maxBarValue.toFloat())
                            } else 0.dp
                            ChartMetric.TASKS -> if (day.tasksCompleted > 0) {
                                maxBarHeight * (day.tasksCompleted.toFloat() / maxBarValue.toFloat())
                            } else 0.dp
                        }

                        val bonusHeightDp = when (selectedMetric) {
                            ChartMetric.MINUTES -> if (day.bonusMinutes > 0) {
                                maxBarHeight * (day.bonusMinutes.toFloat() / maxBarValue.toFloat())
                            } else 0.dp
                            ChartMetric.TASKS -> 0.dp
                        }

                        val animatedBase by animateDpAsState(
                            targetValue = baseHeightDp,
                            animationSpec = tween(durationMillis = 320),
                            label = "baseBar_${day.dayLabel}"
                        )
                        val animatedBonus by animateDpAsState(
                            targetValue = bonusHeightDp,
                            animationSpec = tween(durationMillis = 320),
                            label = "bonusBar_${day.dayLabel}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) colors.primary.copy(alpha = 0.10f) else Color.Transparent
                                )
                                .clickable { selectedDate = day.date }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = valueLabel,
                                color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            val hasBar = animatedBase > 0.dp || animatedBonus > 0.dp
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(maxBarHeight),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (!hasBar) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(hairline)
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(7.dp)),
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        if (animatedBonus > 0.dp) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(animatedBonus)
                                                    .background(ElectricLime)
                                            )
                                        }
                                        if (animatedBase > 0.dp) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(animatedBase)
                                                    .background(
                                                        if (isSelected) colors.primary else colors.primary.copy(alpha = 0.65f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = day.dayLabel,
                                color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.primary else Color.Transparent)
                            )
                        }
                    }
                }

                if (selectedMetric == ChartMetric.MINUTES) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendItem(color = colors.primary, label = "Base focus")
                        LegendItem(color = ElectricLime, label = "Bonus flow")
                    }
                } else {
                    Text(
                        text = if (isHinglish) {
                            "Is hafte $totalTasks tasks poore"
                        } else {
                            "$totalTasks tasks completed this week"
                        },
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Flat Summary Row separated by subtle hairline dividers
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlatStatItem(
                    label = "Total focus",
                    value = formatHoursMinutes(totalFocusMinutes),
                    valueColor = colors.primary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 32.dp)
                        .background(hairline)
                )
                FlatStatItem(
                    label = "Bonus flow",
                    value = formatHoursMinutes(totalBonusMinutes),
                    valueColor = bonusAccentText,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 32.dp)
                        .background(hairline)
                )
                FlatStatItem(
                    label = "Best streak",
                    value = "${bestStreak}d",
                    valueColor = colors.onSurface,
                    showFireIcon = true,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = hairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (streakFreezes > 0) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Freeze Shields",
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "$streakFreezes / $MAX_STREAK_FREEZES",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Interactive Selected-Day Task Log
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = selectedDayHeader,
                color = colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (selectedTasks.isEmpty()) {
                    Text(
                        text = if (isHinglish) {
                            "Is din koi task complete nahi hua."
                        } else {
                            "No tasks completed on this day."
                        },
                        color = colors.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp)
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        selectedTasks.asReversed().forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = item.taskName,
                                            color = colors.onSurface,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.completedTime.isNotBlank()) {
                                            Text(
                                                text = item.completedTime,
                                                color = colors.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = formatLogDuration(item.baseSeconds, item.bonusSeconds),
                                    color = if (item.bonusSeconds > 0) bonusAccentText else colors.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(start = 10.dp)
                                )
                            }
                            if (index < selectedTasks.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = hairline,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.primary else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String
) {
    val colors = MaterialTheme.colorScheme

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            color = colors.onSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun FlatStatItem(
    label: String,
    value: String,
    valueColor: Color,
    showFireIcon: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (showFireIcon) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                color = valueColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Text(
            text = label,
            color = colors.onSurfaceVariant,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

private fun buildWeeklyData(
    today: LocalDate,
    weeklyHistory: Map<String, DailyRecord>,
    taskLogsByDate: Map<String, List<CompletedTask>>
): List<DailyProgress> {
    return (6 downTo 0).map { daysAgo ->
        val date = today.minusDays(daysAgo.toLong())
        val key = date.toString()
        val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val logs = taskLogsByDate[key]

        if (!logs.isNullOrEmpty()) {
            DailyProgress(
                date = date,
                dayLabel = label,
                baseMinutes = logs.sumOf { ceilMinutes(it.baseSeconds) },
                bonusMinutes = logs.sumOf { ceilMinutes(it.bonusSeconds) },
                tasksCompleted = logs.size,
                isToday = daysAgo == 0
            )
        } else {
            val record = weeklyHistory[key] ?: DailyRecord()
            DailyProgress(
                date = date,
                dayLabel = label,
                baseMinutes = ceilMinutes(record.baseSeconds),
                bonusMinutes = ceilMinutes(record.bonusSeconds),
                tasksCompleted = record.tasksCompleted,
                isToday = daysAgo == 0
            )
        }
    }
}

private fun ceilMinutes(seconds: Int): Int {
    return if (seconds <= 0) 0 else (seconds + 59) / 60
}

private fun formatHoursMinutes(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours == 0 -> "${mins}m"
        mins == 0 -> "${hours}h"
        else -> "${hours}h ${mins}m"
    }
}

private fun formatLogDuration(baseSeconds: Int, bonusSeconds: Int): String {
    val baseText = if (baseSeconds >= 60) "${baseSeconds / 60}m" else "${baseSeconds}s"
    return if (bonusSeconds > 0) {
        val bonusText = if (bonusSeconds >= 60) "${bonusSeconds / 60}m" else "${bonusSeconds}s"
        "$baseText + $bonusText"
    } else {
        baseText
    }
}

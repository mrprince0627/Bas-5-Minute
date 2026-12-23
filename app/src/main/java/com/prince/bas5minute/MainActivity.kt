package com.prince.bas5minute

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.prince.bas5minute.data.AppPreferences
import com.prince.bas5minute.data.CompletedTask
import com.prince.bas5minute.data.DailyRecord
import com.prince.bas5minute.data.MAX_STREAK_FREEZES
import com.prince.bas5minute.data.PlannedTask
import com.prince.bas5minute.reminder.TomorrowReminderScheduler
import com.prince.bas5minute.ui.screens.HomeScreen
import com.prince.bas5minute.ui.screens.ProgressScreen
import com.prince.bas5minute.ui.screens.SettingsScreen
import com.prince.bas5minute.ui.screens.StreakScreen
import com.prince.bas5minute.ui.screens.TimerScreen
import com.prince.bas5minute.ui.screens.VictoryScreen
import com.prince.bas5minute.ui.theme.Bas5MinuteTheme
import com.prince.bas5minute.widget.EXTRA_AUTO_START_5M
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DEFAULT_DURATION_MINUTES = 5
private const val FAST_TEST_SECONDS = 10
private val TimeStampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

class MainActivity : ComponentActivity() {

    private var autoStartSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appPrefs = AppPreferences(applicationContext)
        val initialSnapshot = appPrefs.load()
        val initialThemeDark = initialSnapshot.isDarkTheme
        if (consumeAutoStartExtra(intent)) {
            autoStartSignal += 1
        }

        enableEdgeToEdge(
            statusBarStyle = if (initialThemeDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle = if (initialThemeDark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val context = LocalContext.current
            val preferences = remember(context) { AppPreferences(context.applicationContext) }
            val snapshot = remember { initialSnapshot }

            var isDarkMode by remember { mutableStateOf(snapshot.isDarkTheme) }
            var selectedAccentIndex by remember { mutableIntStateOf(snapshot.selectedAccentIndex) }
            var useMaterialYou by remember { mutableStateOf(snapshot.useMaterialYou) }

            LaunchedEffect(isDarkMode) {
                val barStyle = if (isDarkMode) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            Bas5MinuteTheme(
                darkTheme = isDarkMode,
                accentIndex = selectedAccentIndex,
                useMaterialYou = useMaterialYou
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Bas5MinuteApp(
                        preferences = preferences,
                        initialIsHinglish = snapshot.isHinglish,
                        initialIsFastTestMode = snapshot.isFastTestMode,
                        initialStreakCount = snapshot.streakCount,
                        initialBestStreak = snapshot.bestStreak,
                        initialStreakFreezes = snapshot.streakFreezes,
                        initialStreakSavedByFreeze = snapshot.streakSavedByFreeze,
                        initialLastStreakDate = snapshot.lastStreakDate,
                        initialQuickChips = snapshot.quickChips,
                        initialLastTaskName = snapshot.lastTaskName,
                        initialTaskBookmarks = snapshot.taskBookmarks,
                        initialPlannedTask = snapshot.plannedTask,
                        initialWeeklyHistory = snapshot.weeklyHistory,
                        initialTaskLogsByDate = snapshot.taskLogsByDate,
                        initialTimerEndTimestamp = snapshot.timerEndTimestamp,
                        initialTimerTotalSeconds = snapshot.timerTotalSeconds,
                        initialTimerTaskName = snapshot.timerTaskName,
                        autoStartSignal = autoStartSignal,
                        isDarkMode = isDarkMode,
                        selectedAccentIndex = selectedAccentIndex,
                        useMaterialYou = useMaterialYou,
                        onToggleDarkMode = { enabled ->
                            isDarkMode = enabled
                            preferences.saveDarkTheme(enabled)
                        },
                        onSelectAccentIndex = { index ->
                            selectedAccentIndex = index
                            preferences.saveAccentIndex(index)
                        },
                        onToggleMaterialYou = { enabled ->
                            useMaterialYou = enabled
                            preferences.saveUseMaterialYou(enabled)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (consumeAutoStartExtra(intent)) {
            autoStartSignal += 1
        }
    }

    private fun consumeAutoStartExtra(intent: Intent?): Boolean {
        val shouldStart = intent?.getBooleanExtra(EXTRA_AUTO_START_5M, false) == true
        if (shouldStart) {
            intent?.removeExtra(EXTRA_AUTO_START_5M)
        }
        return shouldStart
    }
}

@Composable
private fun Bas5MinuteApp(
    preferences: AppPreferences,
    initialIsHinglish: Boolean,
    initialIsFastTestMode: Boolean,
    initialStreakCount: Int,
    initialBestStreak: Int,
    initialStreakFreezes: Int,
    initialStreakSavedByFreeze: Boolean,
    initialLastStreakDate: String?,
    initialQuickChips: List<String>,
    initialLastTaskName: String,
    initialTaskBookmarks: Map<String, String>,
    initialPlannedTask: PlannedTask?,
    initialWeeklyHistory: Map<String, DailyRecord>,
    initialTaskLogsByDate: Map<String, List<CompletedTask>>,
    initialTimerEndTimestamp: Long,
    initialTimerTotalSeconds: Int,
    initialTimerTaskName: String,
    autoStartSignal: Int,
    isDarkMode: Boolean,
    selectedAccentIndex: Int,
    useMaterialYou: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectAccentIndex: (Int) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit
) {
    val context = LocalContext.current

    val hasActivePersistedTimer = initialTimerEndTimestamp > System.currentTimeMillis()
    var activeTimerEndTimestamp by remember {
        mutableStateOf(if (hasActivePersistedTimer) initialTimerEndTimestamp else 0L)
    }

    var currentScreen by remember {
        mutableStateOf(
            if (autoStartSignal > 0 || hasActivePersistedTimer) "TIMER" else "HOME"
        )
    }
    var isHinglish by remember { mutableStateOf(initialIsHinglish) }
    var isFastTestMode by remember { mutableStateOf(initialIsFastTestMode) }
    var selectedDurationMinutes by remember { mutableIntStateOf(DEFAULT_DURATION_MINUTES) }
    var taskName by remember {
        mutableStateOf(
            if (hasActivePersistedTimer && initialTimerTaskName.isNotBlank()) {
                initialTimerTaskName
            } else {
                initialLastTaskName
            }
        )
    }
    var timerSessionId by remember { mutableIntStateOf(0) }
    var lastHandledAutoStart by remember { mutableIntStateOf(autoStartSignal) }

    var quickChips by remember { mutableStateOf(initialQuickChips) }
    var taskBookmarks by remember { mutableStateOf(initialTaskBookmarks) }
    var plannedTask by remember { mutableStateOf(initialPlannedTask) }
    var streakCount by remember { mutableIntStateOf(initialStreakCount) }
    var bestStreak by remember { mutableIntStateOf(initialBestStreak) }
    var streakFreezes by remember { mutableIntStateOf(initialStreakFreezes) }
    var streakSavedByFreeze by remember { mutableStateOf(initialStreakSavedByFreeze) }
    var awardedFreezeNow by remember { mutableStateOf(false) }
    var lastStreakDate by remember { mutableStateOf(initialLastStreakDate) }
    var weeklyHistory by remember { mutableStateOf(initialWeeklyHistory) }
    var taskLogsByDate by remember { mutableStateOf(initialTaskLogsByDate) }

    val todayKey = LocalDate.now().toString()
    val todayHistory = taskLogsByDate[todayKey].orEmpty()

    var lastSessionDurationSeconds by remember {
        mutableIntStateOf(
            if (hasActivePersistedTimer) initialTimerTotalSeconds else DEFAULT_DURATION_MINUTES * 60
        )
    }
    var lastBonusSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(autoStartSignal) {
        if (autoStartSignal > lastHandledAutoStart) {
            lastHandledAutoStart = autoStartSignal
            selectedDurationMinutes = DEFAULT_DURATION_MINUTES
            lastSessionDurationSeconds = DEFAULT_DURATION_MINUTES * 60
            activeTimerEndTimestamp = 0L
            taskName = taskName.ifBlank { initialLastTaskName }
            timerSessionId += 1
            currentScreen = "TIMER"
        }
    }

    val activeSessionSeconds = if (isFastTestMode) {
        FAST_TEST_SECONDS
    } else {
        selectedDurationMinutes * 60
    }

    when (currentScreen) {
        "HOME" -> HomeScreen(
            taskName = taskName,
            streakDays = streakCount,
            streakFreezes = streakFreezes,
            streakSavedByFreeze = streakSavedByFreeze,
            selectedDurationMinutes = selectedDurationMinutes,
            isFastTestMode = isFastTestMode,
            quickChips = quickChips,
            taskBookmarks = taskBookmarks,
            plannedTask = plannedTask,
            todayHistory = todayHistory,
            isHinglish = isHinglish,
            onTaskNameChange = { taskName = it },
            onDismissFreezeBanner = { streakSavedByFreeze = false },
            onSelectDurationMinutes = { mins ->
                selectedDurationMinutes = mins
                if (isFastTestMode) {
                    isFastTestMode = false
                    preferences.saveFastTestMode(false)
                }
            },
            onAddQuickChip = { label ->
                val alreadyExists = quickChips.any { it.equals(label, ignoreCase = true) }
                if (!alreadyExists) {
                    val updated = quickChips + label
                    quickChips = updated
                    preferences.saveQuickChips(updated)
                }
            },
            onRenameQuickChip = { oldLabel, newLabel ->
                val duplicate = quickChips.any {
                    it != oldLabel && it.equals(newLabel, ignoreCase = true)
                }
                if (!duplicate) {
                    val updated = quickChips.map { if (it == oldLabel) newLabel else it }
                    quickChips = updated
                    preferences.saveQuickChips(updated)
                    if (taskName == oldLabel) {
                        taskName = newLabel
                        preferences.saveLastTaskName(newLabel)
                    }
                    // Migrate saved bookmark note if present
                    val oldKey = oldLabel.trim().lowercase()
                    val newKey = newLabel.trim().lowercase()
                    val existingNote = taskBookmarks[oldKey]
                    if (existingNote != null && oldKey != newKey) {
                        val updatedBookmarks = (taskBookmarks - oldKey) + (newKey to existingNote)
                        taskBookmarks = updatedBookmarks
                        preferences.saveTaskBookmarks(updatedBookmarks)
                    }
                }
            },
            onRemoveQuickChip = { label ->
                val updated = quickChips.filterNot { it == label }
                quickChips = updated
                if (taskName == label) taskName = ""
                preferences.saveQuickChips(updated)
            },
            onScheduleTomorrow = { plannedName, hour, minute ->
                val tomorrow = LocalDate.now().plusDays(1)
                val newPlanned = PlannedTask(
                    taskName = plannedName,
                    targetDate = tomorrow.toString(),
                    hour = hour,
                    minute = minute
                )
                plannedTask = newPlanned
                preferences.savePlannedTask(newPlanned)
                TomorrowReminderScheduler.schedule(
                    context = context,
                    taskName = plannedName,
                    targetDate = tomorrow,
                    hour = hour,
                    minute = minute
                )
            },
            onClearPlannedTask = {
                plannedTask = null
                preferences.savePlannedTask(null)
                TomorrowReminderScheduler.cancel(context)
            },
            onStartPlannedTask = { plannedName ->
                taskName = plannedName
                preferences.saveLastTaskName(plannedName)
                plannedTask = null
                preferences.savePlannedTask(null)
                TomorrowReminderScheduler.cancel(context)
                lastSessionDurationSeconds = activeSessionSeconds
                activeTimerEndTimestamp = 0L
                timerSessionId += 1
                currentScreen = "TIMER"
            },
            onOpenProgress = { currentScreen = "PROGRESS" },
            onOpenStreak = { currentScreen = "STREAK" },
            onOpenSettings = { currentScreen = "SETTINGS" },
            onStartClick = {
                lastSessionDurationSeconds = activeSessionSeconds
                activeTimerEndTimestamp = 0L
                preferences.saveLastTaskName(taskName)
                timerSessionId += 1
                currentScreen = "TIMER"
            }
        )

        "STREAK" -> StreakScreen(
            streakCount = streakCount,
            bestStreak = bestStreak,
            streakFreezes = streakFreezes,
            todayCount = todayHistory.size,
            isHinglish = isHinglish,
            onBack = { currentScreen = "HOME" }
        )

        "PROGRESS" -> ProgressScreen(
            weeklyHistory = weeklyHistory,
            taskLogsByDate = taskLogsByDate,
            bestStreak = bestStreak,
            streakFreezes = streakFreezes,
            isDarkMode = isDarkMode,
            isHinglish = isHinglish,
            onBack = { currentScreen = "HOME" }
        )

        "SETTINGS" -> SettingsScreen(
            isDarkMode = isDarkMode,
            selectedAccentIndex = selectedAccentIndex,
            useMaterialYou = useMaterialYou,
            isHinglish = isHinglish,
            isFastTestMode = isFastTestMode,
            onToggleDarkMode = onToggleDarkMode,
            onSelectAccentIndex = onSelectAccentIndex,
            onToggleMaterialYou = onToggleMaterialYou,
            onToggleLanguage = { enabled ->
                isHinglish = enabled
                preferences.saveHinglish(enabled)
            },
            onToggleFastTestMode = { enabled ->
                isFastTestMode = enabled
                preferences.saveFastTestMode(enabled)
            },
            onBack = { currentScreen = "HOME" }
        )

        "TIMER" -> key(timerSessionId) {
            TimerScreen(
                taskName = taskName,
                sessionDurationSeconds = lastSessionDurationSeconds,
                initialEndTimestampMillis = activeTimerEndTimestamp,
                isDarkMode = isDarkMode,
                isHinglish = isHinglish,
                onBackHome = {
                    activeTimerEndTimestamp = 0L
                    currentScreen = "HOME"
                },
                onFinishToVictory = { bonusSeconds ->
                    lastBonusSeconds = bonusSeconds
                    awardedFreezeNow = false
                    val today = LocalDate.now().toString()
                    val timeLabel = LocalTime.now().format(TimeStampFormatter)
                    val savedTaskName = taskName.ifBlank { "Focus session" }
                    preferences.saveLastTaskName(taskName)
                    val completedItem = CompletedTask(
                        taskName = savedTaskName,
                        baseSeconds = lastSessionDurationSeconds,
                        bonusSeconds = bonusSeconds,
                        completedTime = timeLabel
                    )

                    val isFirstToday = lastStreakDate != today
                    val existingTodayLogs = taskLogsByDate[today].orEmpty()
                    val updatedTodayLogs = existingTodayLogs + completedItem
                    val updatedLogsByDate = taskLogsByDate + (today to updatedTodayLogs)
                    taskLogsByDate = updatedLogsByDate

                    if (isFirstToday) {
                        streakCount += 1
                        bestStreak = maxOf(bestStreak, streakCount)
                        lastStreakDate = today

                        if (streakCount % 7 == 0 && streakFreezes < MAX_STREAK_FREEZES) {
                            streakFreezes += 1
                            awardedFreezeNow = true
                        }
                    }

                    val existingDay = weeklyHistory[today] ?: DailyRecord()
                    val updatedDay = DailyRecord(
                        baseSeconds = existingDay.baseSeconds + lastSessionDurationSeconds,
                        bonusSeconds = existingDay.bonusSeconds + bonusSeconds,
                        tasksCompleted = existingDay.tasksCompleted + 1
                    )
                    val updatedHistory = weeklyHistory + (today to updatedDay)
                    weeklyHistory = updatedHistory

                    preferences.saveProgress(
                        streakCount = streakCount,
                        bestStreak = bestStreak,
                        streakFreezes = streakFreezes,
                        lastStreakDate = lastStreakDate,
                        weeklyHistory = updatedHistory,
                        taskLogsByDate = updatedLogsByDate
                    )

                    currentScreen = "VICTORY"
                }
            )
        }

        "VICTORY" -> {
            val normalizedKey = taskName.trim().lowercase()
            VictoryScreen(
                taskName = taskName,
                initialBookmarkNote = if (normalizedKey.isNotEmpty()) {
                    taskBookmarks[normalizedKey].orEmpty()
                } else {
                    ""
                },
                sessionDurationSeconds = lastSessionDurationSeconds,
                bonusSeconds = lastBonusSeconds,
                streakDays = streakCount,
                streakFreezes = streakFreezes,
                awardedFreezeNow = awardedFreezeNow,
                todaySessionsCount = todayHistory.size,
                isDarkMode = isDarkMode,
                isHinglish = isHinglish,
                onBackToHome = { note ->
                    if (normalizedKey.isNotEmpty()) {
                        val updatedBookmarks = if (note.isNotBlank()) {
                            taskBookmarks + (normalizedKey to note)
                        } else {
                            taskBookmarks - normalizedKey
                        }
                        taskBookmarks = updatedBookmarks
                        preferences.saveTaskBookmarks(updatedBookmarks)
                    }
                    lastBonusSeconds = 0
                    awardedFreezeNow = false
                    currentScreen = "HOME"
                }
            )
        }
    }
}

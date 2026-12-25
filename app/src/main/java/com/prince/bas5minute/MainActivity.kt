package com.prince.bas5minute

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.prince.bas5minute.data.AppPreferences
import com.prince.bas5minute.data.CompletedTask
import com.prince.bas5minute.data.DailyRecord
import com.prince.bas5minute.data.MAX_STREAK_FREEZES
import com.prince.bas5minute.data.PlannedTask
import com.prince.bas5minute.helpers.DndHelper
import com.prince.bas5minute.helpers.ShareIntentHelper
import com.prince.bas5minute.helpers.ShortcutsHelper
import com.prince.bas5minute.reminder.TomorrowReminderScheduler
import com.prince.bas5minute.ui.components.UpdateDialog
import com.prince.bas5minute.ui.components.UpdateDialogState
import com.prince.bas5minute.ui.screens.BreathIntroScreen
import com.prince.bas5minute.ui.screens.ChainTransitionScreen
import com.prince.bas5minute.ui.screens.HomeScreen
import com.prince.bas5minute.ui.screens.OnboardingScreen
import com.prince.bas5minute.ui.screens.ProgressScreen
import com.prince.bas5minute.ui.screens.SettingsScreen
import com.prince.bas5minute.ui.screens.StreakScreen
import com.prince.bas5minute.ui.screens.TimerScreen
import com.prince.bas5minute.ui.screens.VictoryScreen
import com.prince.bas5minute.ui.theme.Bas5MinuteTheme
import com.prince.bas5minute.updater.AppUpdateManager
import com.prince.bas5minute.updater.ReleaseInfo
import com.prince.bas5minute.updater.UpdateCheckResult
import com.prince.bas5minute.widget.EXTRA_AUTO_START_5M
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DEFAULT_DURATION_MINUTES = 5
private const val FAST_TEST_SECONDS = 10
private const val TASK_DECAY_MILLIS = 3L * 24L * 60L * 60L * 1000L
private val TimeStampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

class MainActivity : ComponentActivity() {

    private var autoStartSignal by mutableIntStateOf(0)
    private var autoStartTaskOverride by mutableStateOf<String?>(null)
    private var sharedTaskSignal by mutableIntStateOf(0)
    private var incomingSharedTask by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appPrefs = AppPreferences(applicationContext)
        val initialSnapshot = appPrefs.load()
        val initialThemeDark = initialSnapshot.isDarkTheme

        handleIncomingIntent(intent)

        // Defer non-critical shortcut publishing until after first frame renders
        window.decorView.post {
            ShortcutsHelper.publishDynamicShortcuts(applicationContext)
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
                        initialIsOnboardingCompleted = snapshot.isOnboardingCompleted,
                        initialUserName = snapshot.userName,
                        initialIsHinglish = snapshot.isHinglish,
                        initialIsFastTestMode = snapshot.isFastTestMode,
                        initialEnableBreathingIntro = snapshot.enableBreathingIntro,
                        initialAutoDndEnabled = snapshot.autoDndEnabled,
                        initialStreakCount = snapshot.streakCount,
                        initialBestStreak = snapshot.bestStreak,
                        initialStreakFreezes = snapshot.streakFreezes,
                        initialStreakSavedByFreeze = snapshot.streakSavedByFreeze,
                        initialTotalLifetimeSeconds = snapshot.totalLifetimeSeconds,
                        initialTotalUrgesResisted = snapshot.totalUrgesResisted,
                        initialLastStreakDate = snapshot.lastStreakDate,
                        initialQuickChips = snapshot.quickChips,
                        initialTaskUsageCounts = snapshot.taskUsageCounts,
                        initialPendingSharedTasks = snapshot.pendingSharedTasks,
                        initialHabitChain = snapshot.habitChain,
                        initialTaskCreatedAt = snapshot.taskCreatedAt,
                        initialLastTaskName = snapshot.lastTaskName,
                        initialTaskBookmarks = snapshot.taskBookmarks,
                        initialPlannedTask = snapshot.plannedTask,
                        initialWeeklyHistory = snapshot.weeklyHistory,
                        initialTaskLogsByDate = snapshot.taskLogsByDate,
                        initialTimerEndTimestamp = snapshot.timerEndTimestamp,
                        initialTimerTotalSeconds = snapshot.timerTotalSeconds,
                        initialTimerTaskName = snapshot.timerTaskName,
                        autoStartSignal = autoStartSignal,
                        autoStartTaskOverride = autoStartTaskOverride,
                        sharedTaskSignal = sharedTaskSignal,
                        incomingSharedTask = incomingSharedTask,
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
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val shared = ShareIntentHelper.extractSharedTask(intent)
        if (!shared.isNullOrBlank()) {
            incomingSharedTask = shared
            sharedTaskSignal += 1
            Toast.makeText(this, "Saved to Bas 5 Minute: $shared", Toast.LENGTH_SHORT).show()
            return
        }

        val shouldStart = intent.getBooleanExtra(EXTRA_AUTO_START_5M, false)
        if (shouldStart) {
            val shortcutTask = intent.getStringExtra(ShortcutsHelper.EXTRA_SHORTCUT_TASK)
            intent.removeExtra(EXTRA_AUTO_START_5M)
            intent.removeExtra(ShortcutsHelper.EXTRA_SHORTCUT_TASK)
            autoStartTaskOverride = shortcutTask
            autoStartSignal += 1
        }
    }
}

@Composable
private fun Bas5MinuteApp(
    preferences: AppPreferences,
    initialIsOnboardingCompleted: Boolean,
    initialUserName: String,
    initialIsHinglish: Boolean,
    initialIsFastTestMode: Boolean,
    initialEnableBreathingIntro: Boolean,
    initialAutoDndEnabled: Boolean,
    initialStreakCount: Int,
    initialBestStreak: Int,
    initialStreakFreezes: Int,
    initialStreakSavedByFreeze: Boolean,
    initialTotalLifetimeSeconds: Long,
    initialTotalUrgesResisted: Int,
    initialLastStreakDate: String?,
    initialQuickChips: List<String>,
    initialTaskUsageCounts: Map<String, Int>,
    initialPendingSharedTasks: List<String>,
    initialHabitChain: List<String>,
    initialTaskCreatedAt: Map<String, Long>,
    initialLastTaskName: String,
    initialTaskBookmarks: Map<String, String>,
    initialPlannedTask: PlannedTask?,
    initialWeeklyHistory: Map<String, DailyRecord>,
    initialTaskLogsByDate: Map<String, List<CompletedTask>>,
    initialTimerEndTimestamp: Long,
    initialTimerTotalSeconds: Int,
    initialTimerTaskName: String,
    autoStartSignal: Int,
    autoStartTaskOverride: String?,
    sharedTaskSignal: Int,
    incomingSharedTask: String?,
    isDarkMode: Boolean,
    selectedAccentIndex: Int,
    useMaterialYou: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectAccentIndex: (Int) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateDialogState by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Available) }
    var isCheckingForUpdate by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }

    val launchApkInstaller: (File) -> Unit = { apkFile ->
        runCatching {
            val installIntent = AppUpdateManager.buildInstallApkIntent(context, apkFile)
            context.startActivity(installIntent)
        }.onFailure {
            Toast.makeText(context, "Could not launch installer", Toast.LENGTH_SHORT).show()
            updateDialogState = UpdateDialogState.Error("Could not launch package installer.")
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val apkFile = pendingInstallApk
        if (apkFile != null && apkFile.exists() && AppUpdateManager.canInstallPackages(context)) {
            pendingInstallApk = null
            updateDialogState = UpdateDialogState.ReadyToInstall(apkFile)
            launchApkInstaller(apkFile)
        }
    }

    val triggerInstallOrRequestPermission: (File) -> Unit = { apkFile ->
        if (AppUpdateManager.canInstallPackages(context)) {
            updateDialogState = UpdateDialogState.ReadyToInstall(apkFile)
            launchApkInstaller(apkFile)
        } else {
            pendingInstallApk = apkFile
            updateDialogState = UpdateDialogState.NeedsInstallPermission(apkFile)
        }
    }

    val startApkDownload: (ReleaseInfo) -> Unit = { release ->
        downloadJob?.cancel()
        updateDialogState = UpdateDialogState.Downloading(0L, release.apkSizeBytes, 0)
        downloadJob = coroutineScope.launch {
            val result = AppUpdateManager.downloadApk(
                context = context,
                release = release,
                onProgress = { downloaded, total, percent ->
                    updateDialogState = UpdateDialogState.Downloading(
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        percent = percent
                    )
                }
            )
            result.onSuccess { apkFile ->
                triggerInstallOrRequestPermission(apkFile)
            }.onFailure { err ->
                updateDialogState = UpdateDialogState.Error(
                    err.message?.takeIf { it.isNotBlank() } ?: "Download failed. Please try again."
                )
            }
        }
    }

    val performUpdateCheck: (Boolean) -> Unit = { isManual ->
        if (!isCheckingForUpdate) {
            isCheckingForUpdate = true
            coroutineScope.launch {
                val result = AppUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
                isCheckingForUpdate = false
                when (result) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        availableRelease = result.release
                        updateDialogState = UpdateDialogState.Available
                        showUpdateDialog = true
                    }
                    UpdateCheckResult.UpToDate -> {
                        if (isManual) {
                            Toast.makeText(
                                context,
                                "You're on the latest version (v${AppUpdateManager.normalizeVersion(BuildConfig.VERSION_NAME)})",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        if (isManual) {
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    // Silent background update check on app launch (never blocks or crashes offline)
    LaunchedEffect(Unit) {
        performUpdateCheck(false)
    }

    val hasActivePersistedTimer = initialTimerEndTimestamp > System.currentTimeMillis()
    var activeTimerEndTimestamp by remember {
        mutableStateOf(if (hasActivePersistedTimer) initialTimerEndTimestamp else 0L)
    }

    var currentScreen by remember {
        mutableStateOf(
            when {
                autoStartSignal > 0 || hasActivePersistedTimer -> "TIMER"
                !initialIsOnboardingCompleted -> "ONBOARDING"
                else -> "HOME"
            }
        )
    }
    var userName by remember { mutableStateOf(initialUserName) }
    var showAppTour by remember { mutableStateOf(false) }
    var isHinglish by remember { mutableStateOf(initialIsHinglish) }
    var isFastTestMode by remember { mutableStateOf(initialIsFastTestMode) }
    var enableBreathingIntro by remember { mutableStateOf(initialEnableBreathingIntro) }
    var autoDndEnabled by remember { mutableStateOf(initialAutoDndEnabled) }
    var selectedDurationMinutes by remember { mutableIntStateOf(DEFAULT_DURATION_MINUTES) }
    var taskName by remember {
        mutableStateOf(
            when {
                !autoStartTaskOverride.isNullOrBlank() -> autoStartTaskOverride
                hasActivePersistedTimer && initialTimerTaskName.isNotBlank() -> initialTimerTaskName
                else -> initialLastTaskName
            }
        )
    }
    var timerSessionId by remember { mutableIntStateOf(0) }
    var lastHandledAutoStart by remember { mutableIntStateOf(autoStartSignal) }
    var lastHandledSharedSignal by remember { mutableIntStateOf(0) }

    var quickChips by remember { mutableStateOf(initialQuickChips) }
    var taskUsageCounts by remember { mutableStateOf(initialTaskUsageCounts) }
    var pendingSharedTasks by remember { mutableStateOf(initialPendingSharedTasks) }
    var habitChain by remember { mutableStateOf(initialHabitChain) }
    var taskCreatedAt by remember { mutableStateOf(initialTaskCreatedAt) }
    var activeChain by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeChainIndex by remember { mutableIntStateOf(0) }
    var completedChainTaskName by remember { mutableStateOf("") }
    var taskBookmarks by remember { mutableStateOf(initialTaskBookmarks) }
    var plannedTask by remember { mutableStateOf(initialPlannedTask) }
    var streakCount by remember { mutableIntStateOf(initialStreakCount) }
    var bestStreak by remember { mutableIntStateOf(initialBestStreak) }
    var streakFreezes by remember { mutableIntStateOf(initialStreakFreezes) }
    var totalLifetimeSeconds by remember { mutableStateOf(initialTotalLifetimeSeconds) }
    var totalUrgesResisted by remember { mutableIntStateOf(initialTotalUrgesResisted) }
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
    var lastUrgesResisted by remember { mutableIntStateOf(0) }

    val hasCompletedAnyTask = totalLifetimeSeconds > 0L ||
        taskLogsByDate.values.any { it.isNotEmpty() }

    val recordTaskUsage: (String) -> Unit = { rawTask ->
        val key = rawTask.trim().lowercase()
        if (key.isNotEmpty()) {
            val updated = taskUsageCounts + (key to ((taskUsageCounts[key] ?: 0) + 1))
            taskUsageCounts = updated
            preferences.saveTaskUsageCounts(updated)
        }
    }

    // Handle Dynamic App Shortcut / Widget auto-start signals
    LaunchedEffect(autoStartSignal) {
        if (autoStartSignal > lastHandledAutoStart) {
            lastHandledAutoStart = autoStartSignal
            selectedDurationMinutes = DEFAULT_DURATION_MINUTES
            lastSessionDurationSeconds = DEFAULT_DURATION_MINUTES * 60
            activeTimerEndTimestamp = 0L
            taskName = autoStartTaskOverride?.takeIf { it.isNotBlank() }
                ?: taskName.ifBlank { initialLastTaskName }
            preferences.saveLastTaskName(taskName)
            recordTaskUsage(taskName)
            timerSessionId += 1
            currentScreen = "TIMER"
        }
    }

    // Handle incoming Android Share-Sheet text/links
    LaunchedEffect(sharedTaskSignal) {
        if (sharedTaskSignal > lastHandledSharedSignal && !incomingSharedTask.isNullOrBlank()) {
            lastHandledSharedSignal = sharedTaskSignal
            val cleaned = incomingSharedTask.trim()
            val updated = (pendingSharedTasks.filterNot { it == cleaned } + cleaned)
            pendingSharedTasks = updated
            preferences.savePendingSharedTasks(updated)
            val updatedTs = taskCreatedAt + (cleaned.lowercase() to System.currentTimeMillis())
            taskCreatedAt = updatedTs
            preferences.saveTaskCreatedAt(updatedTs)
            taskName = cleaned
            currentScreen = "HOME"
        }
    }

    val activeSessionSeconds = if (isFastTestMode) {
        FAST_TEST_SECONDS
    } else {
        selectedDurationMinutes * 60
    }

    // Seed missing createdAt timestamps once so decay tracking starts cleanly
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        var changed = false
        val updated = taskCreatedAt.toMutableMap()
        (quickChips + pendingSharedTasks).forEach { label ->
            val key = label.trim().lowercase()
            if (key.isNotEmpty() && !updated.containsKey(key)) {
                updated[key] = now
                changed = true
            }
        }
        if (changed) {
            taskCreatedAt = updated
            preferences.saveTaskCreatedAt(updated)
        }
    }

    val staleTaskName = remember(quickChips, pendingSharedTasks, taskCreatedAt) {
        val now = System.currentTimeMillis()
        val uncompleted = pendingSharedTasks + quickChips
        uncompleted.firstOrNull { label ->
            val created = taskCreatedAt[label.trim().lowercase()] ?: return@firstOrNull false
            (now - created) >= TASK_DECAY_MILLIS
        }
    }

    val beginSessionFlow: (String) -> Unit = { targetTask ->
        activeChain = emptyList()
        activeChainIndex = 0
        taskName = targetTask
        preferences.saveLastTaskName(targetTask)
        recordTaskUsage(targetTask)
        lastSessionDurationSeconds = activeSessionSeconds
        activeTimerEndTimestamp = 0L
        if (enableBreathingIntro) {
            currentScreen = "BREATH"
        } else {
            timerSessionId += 1
            currentScreen = "TIMER"
        }
    }

    when (currentScreen) {
        "ONBOARDING" -> OnboardingScreen(
            isHinglish = isHinglish,
            onSelectLanguage = { enabled ->
                isHinglish = enabled
                preferences.saveHinglish(enabled)
            },
            onFinish = { enteredName ->
                userName = enteredName
                preferences.saveOnboardingCompleted(enteredName)
                showAppTour = true
                currentScreen = "HOME"
            }
        )

        "HOME" -> HomeScreen(
            taskName = taskName,
            streakDays = streakCount,
            streakFreezes = streakFreezes,
            streakSavedByFreeze = streakSavedByFreeze,
            selectedDurationMinutes = selectedDurationMinutes,
            isFastTestMode = isFastTestMode,
            quickChips = quickChips,
            taskUsageCounts = taskUsageCounts,
            pendingSharedTasks = pendingSharedTasks,
            habitChain = habitChain,
            staleTaskName = staleTaskName,
            taskBookmarks = taskBookmarks,
            plannedTask = plannedTask,
            todayHistory = todayHistory,
            isHinglish = isHinglish,
            userName = userName,
            hasCompletedAnyTask = hasCompletedAnyTask,
            showAppTour = showAppTour,
            onFinishAppTour = { showAppTour = false },
            onTaskNameChange = { taskName = it },
            onDismissFreezeBanner = { streakSavedByFreeze = false },
            onKeepStaleTask = { staleLabel ->
                val updated = taskCreatedAt + (staleLabel.trim().lowercase() to System.currentTimeMillis())
                taskCreatedAt = updated
                preferences.saveTaskCreatedAt(updated)
            },
            onRemoveStaleTask = { staleLabel ->
                val updatedChips = quickChips.filterNot { it == staleLabel }
                val updatedShared = pendingSharedTasks.filterNot { it == staleLabel }
                quickChips = updatedChips
                pendingSharedTasks = updatedShared
                val updatedTimestamps = taskCreatedAt - staleLabel.trim().lowercase()
                taskCreatedAt = updatedTimestamps
                preferences.saveQuickChips(updatedChips)
                preferences.savePendingSharedTasks(updatedShared)
                preferences.saveTaskCreatedAt(updatedTimestamps)
                if (taskName == staleLabel) taskName = ""
            },
            onSaveHabitChain = { steps ->
                habitChain = steps
                preferences.saveHabitChain(steps)
            },
            onStartHabitChain = { steps ->
                if (steps.size >= 2) {
                    activeChain = steps
                    activeChainIndex = 0
                    taskName = steps.first()
                    preferences.saveLastTaskName(taskName)
                    recordTaskUsage(taskName)
                    lastSessionDurationSeconds = activeSessionSeconds
                    activeTimerEndTimestamp = 0L
                    if (enableBreathingIntro) {
                        currentScreen = "BREATH"
                    } else {
                        timerSessionId += 1
                        currentScreen = "TIMER"
                    }
                }
            },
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
                    val updatedTs = taskCreatedAt + (label.trim().lowercase() to System.currentTimeMillis())
                    taskCreatedAt = updatedTs
                    preferences.saveTaskCreatedAt(updatedTs)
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
                    val oldKey = oldLabel.trim().lowercase()
                    val newKey = newLabel.trim().lowercase()
                    val existingUsage = taskUsageCounts[oldKey]
                    if (existingUsage != null && oldKey != newKey) {
                        val updatedUsage = (taskUsageCounts - oldKey) + (newKey to existingUsage)
                        taskUsageCounts = updatedUsage
                        preferences.saveTaskUsageCounts(updatedUsage)
                    }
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
            onStartSharedTask = { sharedLabel ->
                val updated = pendingSharedTasks.filterNot { it == sharedLabel }
                pendingSharedTasks = updated
                preferences.savePendingSharedTasks(updated)
                beginSessionFlow(sharedLabel)
            },
            onDismissSharedTask = { sharedLabel ->
                val updated = pendingSharedTasks.filterNot { it == sharedLabel }
                pendingSharedTasks = updated
                preferences.savePendingSharedTasks(updated)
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
                plannedTask = null
                preferences.savePlannedTask(null)
                TomorrowReminderScheduler.cancel(context)
                beginSessionFlow(plannedName)
            },
            onOpenProgress = { currentScreen = "PROGRESS" },
            onOpenStreak = { currentScreen = "STREAK" },
            onOpenSettings = { currentScreen = "SETTINGS" },
            onStartClick = { beginSessionFlow(taskName) }
        )

        "BREATH" -> BreathIntroScreen(
            isHinglish = isHinglish,
            onComplete = {
                timerSessionId += 1
                currentScreen = "TIMER"
            },
            onCancel = { currentScreen = "HOME" }
        )

        "CHAIN_TRANSITION" -> {
            val nextTask = activeChain.getOrNull(activeChainIndex + 1).orEmpty()
            ChainTransitionScreen(
                completedTaskName = completedChainTaskName,
                nextTaskName = nextTask,
                stepNumber = activeChainIndex + 2,
                totalSteps = activeChain.size,
                isHinglish = isHinglish,
                onStartNextNow = {
                    activeChainIndex += 1
                    taskName = nextTask
                    preferences.saveLastTaskName(nextTask)
                    recordTaskUsage(nextTask)
                    lastSessionDurationSeconds = activeSessionSeconds
                    activeTimerEndTimestamp = 0L
                    timerSessionId += 1
                    currentScreen = "TIMER"
                },
                onStopChain = {
                    activeChain = emptyList()
                    activeChainIndex = 0
                    currentScreen = "VICTORY"
                }
            )
        }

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
            streakCount = streakCount,
            bestStreak = bestStreak,
            streakFreezes = streakFreezes,
            totalLifetimeSeconds = totalLifetimeSeconds,
            isDarkMode = isDarkMode,
            isPureBlack = isDarkMode,
            isHinglish = isHinglish,
            onBack = { currentScreen = "HOME" }
        )

        "SETTINGS" -> SettingsScreen(
            isDarkMode = isDarkMode,
            selectedAccentIndex = selectedAccentIndex,
            useMaterialYou = useMaterialYou,
            isHinglish = isHinglish,
            enableBreathingIntro = enableBreathingIntro,
            autoDndEnabled = autoDndEnabled,
            isFastTestMode = isFastTestMode,
            onToggleDarkMode = onToggleDarkMode,
            onSelectAccentIndex = onSelectAccentIndex,
            onToggleMaterialYou = onToggleMaterialYou,
            onToggleLanguage = { enabled ->
                isHinglish = enabled
                preferences.saveHinglish(enabled)
            },
            onToggleBreathingIntro = { enabled ->
                enableBreathingIntro = enabled
                preferences.saveEnableBreathingIntro(enabled)
            },
            onToggleAutoDnd = { enabled ->
                autoDndEnabled = enabled
                preferences.saveAutoDndEnabled(enabled)
                if (!enabled) {
                    DndHelper.restoreDnd(context, preferences)
                }
            },
            onToggleFastTestMode = { enabled ->
                isFastTestMode = enabled
                preferences.saveFastTestMode(enabled)
            },
            onExportBackupJson = { preferences.exportAllDataJson() },
            onRestoreBackupJson = { rawDataJson ->
                val restored = preferences.importAllDataJson(rawDataJson)
                streakCount = restored.streakCount
                bestStreak = restored.bestStreak
                streakFreezes = restored.streakFreezes
                totalLifetimeSeconds = restored.totalLifetimeSeconds
                totalUrgesResisted = restored.totalUrgesResisted
                lastStreakDate = restored.lastStreakDate
                quickChips = restored.quickChips
                taskUsageCounts = restored.taskUsageCounts
                pendingSharedTasks = restored.pendingSharedTasks
                habitChain = restored.habitChain
                taskBookmarks = restored.taskBookmarks
                taskCreatedAt = restored.taskCreatedAt
                plannedTask = restored.plannedTask
                weeklyHistory = restored.weeklyHistory
                taskLogsByDate = restored.taskLogsByDate
                userName = restored.userName
                isHinglish = restored.isHinglish
                enableBreathingIntro = restored.enableBreathingIntro
                autoDndEnabled = restored.autoDndEnabled
                if (!restored.autoDndEnabled) {
                    DndHelper.restoreDnd(context, preferences)
                }
                onToggleDarkMode(restored.isDarkTheme)
                onSelectAccentIndex(restored.selectedAccentIndex)
                onToggleMaterialYou(restored.useMaterialYou)
            },
            onReplayAppTour = {
                showAppTour = true
                currentScreen = "HOME"
            },
            isCheckingForUpdate = isCheckingForUpdate,
            onCheckForUpdates = { performUpdateCheck(true) },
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
                onFinishToVictory = { bonusSeconds, urgesResisted ->
                    lastBonusSeconds = bonusSeconds
                    lastUrgesResisted = urgesResisted
                    awardedFreezeNow = false
                    val today = LocalDate.now().toString()
                    val nowTime = LocalTime.now()
                    val timeLabel = nowTime.format(TimeStampFormatter)
                    val savedTaskName = taskName.ifBlank { "Focus session" }
                    preferences.saveLastTaskName(taskName)
                    recordTaskUsage(savedTaskName)
                    val completedItem = CompletedTask(
                        taskName = savedTaskName,
                        baseSeconds = lastSessionDurationSeconds,
                        bonusSeconds = bonusSeconds,
                        completedTime = timeLabel,
                        completedHour = nowTime.hour
                    )
                    // Refresh decay timestamp on completion
                    val updatedTs = taskCreatedAt + (savedTaskName.trim().lowercase() to System.currentTimeMillis())
                    taskCreatedAt = updatedTs
                    preferences.saveTaskCreatedAt(updatedTs)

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

                    totalLifetimeSeconds += (lastSessionDurationSeconds + bonusSeconds).toLong()
                    totalUrgesResisted += urgesResisted

                    preferences.saveProgress(
                        streakCount = streakCount,
                        bestStreak = bestStreak,
                        streakFreezes = streakFreezes,
                        totalLifetimeSeconds = totalLifetimeSeconds,
                        totalUrgesResisted = totalUrgesResisted,
                        lastStreakDate = lastStreakDate,
                        weeklyHistory = updatedHistory,
                        taskLogsByDate = updatedLogsByDate
                    )

                    if (activeChainIndex + 1 < activeChain.size) {
                        completedChainTaskName = savedTaskName
                        currentScreen = "CHAIN_TRANSITION"
                    } else {
                        activeChain = emptyList()
                        activeChainIndex = 0
                        currentScreen = "VICTORY"
                    }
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
                urgesResisted = lastUrgesResisted,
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
                    lastUrgesResisted = 0
                    awardedFreezeNow = false
                    currentScreen = "HOME"
                }
            )
        }
    }

    val releaseToDisplay = availableRelease
    val canShowDialogHere = currentScreen !in setOf("ONBOARDING", "TIMER", "BREATH", "CHAIN_TRANSITION")
    if (showUpdateDialog && releaseToDisplay != null && canShowDialogHere) {
        UpdateDialog(
            release = releaseToDisplay,
            currentVersion = BuildConfig.VERSION_NAME,
            state = updateDialogState,
            onUpdateNow = { startApkDownload(releaseToDisplay) },
            onInstallClick = { apkFile -> triggerInstallOrRequestPermission(apkFile) },
            onGrantPermissionClick = { apkFile ->
                pendingInstallApk = apkFile
                runCatching {
                    unknownSourcesLauncher.launch(AppUpdateManager.buildInstallPermissionIntent(context))
                }.onFailure {
                    Toast.makeText(context, "Could not open install permission settings", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = {
                downloadJob?.cancel()
                downloadJob = null
                showUpdateDialog = false
            }
        )
    }
}

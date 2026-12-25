package com.prince.bas5minute.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val MAX_STREAK_FREEZES = 2
val DEFAULT_QUICK_CHIPS = listOf("Padhai", "Coding", "Workout", "Safai")

data class CompletedTask(
    val taskName: String,
    val baseSeconds: Int,
    val bonusSeconds: Int = 0,
    val completedTime: String = "",
    val completedHour: Int = -1
) {
    val durationSeconds: Int get() = baseSeconds + bonusSeconds
}

data class DailyRecord(
    val baseSeconds: Int = 0,
    val bonusSeconds: Int = 0,
    val tasksCompleted: Int = 0
)

data class PlannedTask(
    val taskName: String,
    val targetDate: String,
    val hour: Int = 10,
    val minute: Int = 0
)

data class AppStateSnapshot(
    val streakCount: Int,
    val bestStreak: Int,
    val streakFreezes: Int,
    val streakSavedByFreeze: Boolean,
    val totalLifetimeSeconds: Long,
    val totalUrgesResisted: Int,
    val lastStreakDate: String?,
    val isDarkTheme: Boolean,
    val isPureBlack: Boolean,
    val selectedAccentIndex: Int,
    val useMaterialYou: Boolean,
    val isHinglish: Boolean,
    val isOnboardingCompleted: Boolean,
    val userName: String,
    val hasSeenFirstGreeting: Boolean,
    val isFastTestMode: Boolean,
    val enableBreathingIntro: Boolean,
    val autoDndEnabled: Boolean,
    val quickChips: List<String>,
    val taskUsageCounts: Map<String, Int>,
    val pendingSharedTasks: List<String>,
    val habitChain: List<String>,
    val taskCreatedAt: Map<String, Long>,
    val lastTaskName: String,
    val taskBookmarks: Map<String, String>,
    val plannedTask: PlannedTask?,
    val weeklyHistory: Map<String, DailyRecord>,
    val taskLogsByDate: Map<String, List<CompletedTask>>,
    val timerEndTimestamp: Long,
    val timerTotalSeconds: Int,
    val timerTaskName: String
) {
    val todayCompletedTasks: List<CompletedTask>
        get() = taskLogsByDate[LocalDate.now().toString()].orEmpty()
}

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppStateSnapshot {
        val today = LocalDate.now()
        val todayString = today.toString()

        var streakCount = prefs.getInt(KEY_STREAK_COUNT, 0)
        val bestStreak = prefs.getInt(KEY_BEST_STREAK, 0)
        var streakFreezes = prefs.getInt(KEY_STREAK_FREEZES, 0).coerceIn(0, MAX_STREAK_FREEZES)
        var lastStreakDate = prefs.getString(KEY_LAST_STREAK_DATE, null)
        var streakSavedByFreeze = false

        if (lastStreakDate != null && streakCount > 0) {
            val lastDate = runCatching { LocalDate.parse(lastStreakDate) }.getOrNull()
            if (lastDate != null) {
                val daysBetween = ChronoUnit.DAYS.between(lastDate, today)
                when {
                    daysBetween == 2L && streakFreezes > 0 -> {
                        streakFreezes -= 1
                        lastStreakDate = today.minusDays(1).toString()
                        streakSavedByFreeze = true
                        prefs.edit()
                            .putInt(KEY_STREAK_FREEZES, streakFreezes)
                            .putString(KEY_LAST_STREAK_DATE, lastStreakDate)
                            .apply()
                    }
                    daysBetween >= 2L -> {
                        streakCount = 0
                        prefs.edit().putInt(KEY_STREAK_COUNT, 0).apply()
                    }
                }
            }
        }

        val taskLogsByDate = loadTaskLogsByDate()
        val weeklyHistory = decodeWeeklyHistory(prefs.getString(KEY_WEEKLY_HISTORY, null))
        val quickChips = loadUnifiedQuickChips()
        val plannedTask = loadPlannedTask(today)

        var totalLifetimeSeconds = prefs.getLong(KEY_TOTAL_LIFETIME_SECONDS, -1L)
        if (totalLifetimeSeconds < 0L) {
            totalLifetimeSeconds = weeklyHistory.values.sumOf { (it.baseSeconds + it.bonusSeconds).toLong() }
            prefs.edit().putLong(KEY_TOTAL_LIFETIME_SECONDS, totalLifetimeSeconds).apply()
        }

        return AppStateSnapshot(
            streakCount = streakCount,
            bestStreak = bestStreak,
            streakFreezes = streakFreezes,
            streakSavedByFreeze = streakSavedByFreeze,
            totalLifetimeSeconds = totalLifetimeSeconds,
            totalUrgesResisted = prefs.getInt(KEY_TOTAL_URGES_RESISTED, 0),
            lastStreakDate = lastStreakDate,
            isDarkTheme = prefs.getBoolean(KEY_IS_DARK_THEME, true),
            isPureBlack = prefs.getBoolean(KEY_IS_PURE_BLACK, false),
            selectedAccentIndex = prefs.getInt(KEY_SELECTED_ACCENT_INDEX, 0).coerceIn(0, 4),
            useMaterialYou = prefs.getBoolean(KEY_USE_MATERIAL_YOU, false),
            isHinglish = prefs.getBoolean(KEY_IS_HINGLISH, true),
            isOnboardingCompleted = prefs.getBoolean(KEY_IS_ONBOARDING_COMPLETED, false),
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            hasSeenFirstGreeting = prefs.getBoolean(KEY_HAS_SEEN_FIRST_GREETING, false),
            isFastTestMode = prefs.getBoolean(KEY_IS_FAST_TEST_MODE, false),
            enableBreathingIntro = prefs.getBoolean(KEY_ENABLE_BREATHING_INTRO, true),
            autoDndEnabled = prefs.getBoolean(KEY_AUTO_DND_ENABLED, false),
            quickChips = quickChips,
            taskUsageCounts = decodeIntMap(prefs.getString(KEY_TASK_USAGE_COUNTS, null)),
            pendingSharedTasks = loadPendingSharedTasks(todayString),
            habitChain = decodeChips(prefs.getString(KEY_HABIT_CHAIN, null)),
            taskCreatedAt = decodeLongMap(prefs.getString(KEY_TASK_CREATED_AT, null)),
            lastTaskName = prefs.getString(KEY_LAST_TASK_NAME, "") ?: "",
            taskBookmarks = decodeBookmarks(prefs.getString(KEY_TASK_BOOKMARKS, null)),
            plannedTask = plannedTask,
            weeklyHistory = weeklyHistory,
            taskLogsByDate = taskLogsByDate,
            timerEndTimestamp = prefs.getLong(KEY_TIMER_END_TIMESTAMP, 0L),
            timerTotalSeconds = prefs.getInt(KEY_TIMER_TOTAL_SECONDS, 5 * 60),
            timerTaskName = prefs.getString(KEY_TIMER_TASK_NAME, "") ?: ""
        )
    }

    private fun loadTaskLogsByDate(): Map<String, List<CompletedTask>> {
        val rawMap = prefs.getString(KEY_TASK_LOGS_BY_DATE, null)
        if (rawMap != null) {
            return decodeTaskLogsMap(rawMap)
        }
        // Migrate legacy single-day todayCompletedTasks if present
        val legacyDate = prefs.getString(KEY_TODAY_TASKS_DATE, null)
        val legacyTasks = decodeTasks(prefs.getString(KEY_TODAY_TASKS, null))
        return if (!legacyDate.isNullOrBlank() && legacyTasks.isNotEmpty()) {
            val migrated = mapOf(legacyDate to legacyTasks)
            prefs.edit().putString(KEY_TASK_LOGS_BY_DATE, encodeTaskLogsMap(migrated)).apply()
            migrated
        } else {
            emptyMap()
        }
    }

    private fun loadUnifiedQuickChips(): List<String> {
        val rawUnified = prefs.getString(KEY_QUICK_CHIPS, null)
        if (rawUnified != null) {
            return decodeChips(rawUnified)
        }
        val legacyCustom = decodeChips(prefs.getString(KEY_CUSTOM_CHIPS, null))
        val merged = (DEFAULT_QUICK_CHIPS + legacyCustom).distinctBy { it.lowercase() }
        saveQuickChips(merged)
        return merged
    }

    private fun loadPlannedTask(today: LocalDate): PlannedTask? {
        val name = prefs.getString(KEY_PLANNED_TASK_NAME, null)?.trim().orEmpty()
        val dateStr = prefs.getString(KEY_PLANNED_TASK_DATE, null)?.trim().orEmpty()
        if (name.isEmpty() || dateStr.isEmpty()) return null
        val targetDate = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return null
        if (targetDate.isBefore(today)) {
            savePlannedTask(null)
            return null
        }
        val hour = prefs.getInt(KEY_PLANNED_TASK_HOUR, 10).coerceIn(0, 23)
        val minute = prefs.getInt(KEY_PLANNED_TASK_MINUTE, 0).coerceIn(0, 59)
        return PlannedTask(
            taskName = name,
            targetDate = dateStr,
            hour = hour,
            minute = minute
        )
    }

    fun saveDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_IS_DARK_THEME, isDark).apply()
    }

    fun savePureBlack(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_PURE_BLACK, enabled).apply()
    }

    fun saveAccentIndex(index: Int) {
        prefs.edit().putInt(KEY_SELECTED_ACCENT_INDEX, index.coerceIn(0, 4)).apply()
    }

    fun saveUseMaterialYou(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_MATERIAL_YOU, enabled).apply()
    }

    fun saveHinglish(isHinglish: Boolean) {
        prefs.edit().putBoolean(KEY_IS_HINGLISH, isHinglish).apply()
    }

    fun saveOnboardingCompleted(name: String) {
        prefs.edit()
            .putBoolean(KEY_IS_ONBOARDING_COMPLETED, true)
            .putString(KEY_USER_NAME, name.trim())
            .putBoolean(KEY_HAS_SEEN_FIRST_GREETING, true)
            .apply()
    }

    fun saveUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name.trim()).apply()
    }

    fun saveFastTestMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_FAST_TEST_MODE, enabled).apply()
    }

    fun saveEnableBreathingIntro(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_BREATHING_INTRO, enabled).apply()
    }

    fun isAutoDndEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_DND_ENABLED, false)

    fun saveAutoDndEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DND_ENABLED, enabled).apply()
    }

    fun isDndActivatedByApp(): Boolean = prefs.getBoolean(KEY_DND_ACTIVATED_BY_APP, false)

    fun getPreviousInterruptionFilter(): Int =
        prefs.getInt(KEY_DND_PREV_FILTER, android.app.NotificationManager.INTERRUPTION_FILTER_ALL)

    fun getPreviousPolicyCategories(): Int = prefs.getInt(KEY_DND_PREV_CATEGORIES, -1)

    fun getPreviousPolicyCallSenders(): Int = prefs.getInt(KEY_DND_PREV_CALL_SENDERS, -1)

    fun getPreviousPolicyMessageSenders(): Int = prefs.getInt(KEY_DND_PREV_MESSAGE_SENDERS, -1)

    fun saveDndRestoreState(
        activatedByApp: Boolean,
        previousFilter: Int,
        previousCategories: Int,
        previousCallSenders: Int,
        previousMessageSenders: Int
    ) {
        prefs.edit()
            .putBoolean(KEY_DND_ACTIVATED_BY_APP, activatedByApp)
            .putInt(KEY_DND_PREV_FILTER, previousFilter)
            .putInt(KEY_DND_PREV_CATEGORIES, previousCategories)
            .putInt(KEY_DND_PREV_CALL_SENDERS, previousCallSenders)
            .putInt(KEY_DND_PREV_MESSAGE_SENDERS, previousMessageSenders)
            .apply()
    }

    fun clearDndRestoreState() {
        prefs.edit()
            .putBoolean(KEY_DND_ACTIVATED_BY_APP, false)
            .remove(KEY_DND_PREV_FILTER)
            .remove(KEY_DND_PREV_CATEGORIES)
            .remove(KEY_DND_PREV_CALL_SENDERS)
            .remove(KEY_DND_PREV_MESSAGE_SENDERS)
            .apply()
    }

    fun savePendingSharedTasks(tasks: List<String>) {
        val array = JSONArray()
        tasks.forEach { array.put(it) }
        prefs.edit()
            .putString(KEY_PENDING_SHARED_DATE, LocalDate.now().toString())
            .putString(KEY_PENDING_SHARED_TASKS, array.toString())
            .apply()
    }

    private fun loadPendingSharedTasks(todayString: String): List<String> {
        val savedDate = prefs.getString(KEY_PENDING_SHARED_DATE, null)
        return if (savedDate == todayString) {
            decodeChips(prefs.getString(KEY_PENDING_SHARED_TASKS, null))
        } else {
            emptyList()
        }
    }

    fun saveQuickChips(chips: List<String>) {
        val array = JSONArray()
        chips.forEach { array.put(it) }
        prefs.edit().putString(KEY_QUICK_CHIPS, array.toString()).apply()
    }

    fun saveTaskUsageCounts(counts: Map<String, Int>) {
        val root = JSONObject()
        counts.forEach { (key, count) ->
            if (count > 0) root.put(key, count)
        }
        prefs.edit().putString(KEY_TASK_USAGE_COUNTS, root.toString()).apply()
    }

    fun saveHabitChain(chain: List<String>) {
        val array = JSONArray()
        chain.take(3).forEach { array.put(it) }
        prefs.edit().putString(KEY_HABIT_CHAIN, array.toString()).apply()
    }

    fun saveTaskCreatedAt(map: Map<String, Long>) {
        val root = JSONObject()
        map.forEach { (key, ts) -> root.put(key, ts) }
        prefs.edit().putString(KEY_TASK_CREATED_AT, root.toString()).apply()
    }

    fun saveLastTaskName(taskName: String) {
        prefs.edit().putString(KEY_LAST_TASK_NAME, taskName.trim()).apply()
    }

    fun saveActiveTimer(
        endTimestampMillis: Long,
        totalSeconds: Int,
        taskName: String
    ) {
        prefs.edit()
            .putLong(KEY_TIMER_END_TIMESTAMP, endTimestampMillis)
            .putInt(KEY_TIMER_TOTAL_SECONDS, totalSeconds)
            .putString(KEY_TIMER_TASK_NAME, taskName)
            .apply()
    }

    fun clearActiveTimer() {
        prefs.edit()
            .remove(KEY_TIMER_END_TIMESTAMP)
            .remove(KEY_TIMER_TOTAL_SECONDS)
            .remove(KEY_TIMER_TASK_NAME)
            .apply()
    }

    fun saveTaskBookmarks(bookmarks: Map<String, String>) {
        val root = JSONObject()
        bookmarks.forEach { (key, note) ->
            root.put(key, note)
        }
        prefs.edit().putString(KEY_TASK_BOOKMARKS, root.toString()).apply()
    }

    fun savePlannedTask(planned: PlannedTask?) {
        if (planned == null) {
            prefs.edit()
                .remove(KEY_PLANNED_TASK_NAME)
                .remove(KEY_PLANNED_TASK_DATE)
                .remove(KEY_PLANNED_TASK_HOUR)
                .remove(KEY_PLANNED_TASK_MINUTE)
                .apply()
        } else {
            prefs.edit()
                .putString(KEY_PLANNED_TASK_NAME, planned.taskName)
                .putString(KEY_PLANNED_TASK_DATE, planned.targetDate)
                .putInt(KEY_PLANNED_TASK_HOUR, planned.hour)
                .putInt(KEY_PLANNED_TASK_MINUTE, planned.minute)
                .apply()
        }
    }

    fun saveProgress(
        streakCount: Int,
        bestStreak: Int,
        streakFreezes: Int,
        totalLifetimeSeconds: Long,
        totalUrgesResisted: Int,
        lastStreakDate: String?,
        weeklyHistory: Map<String, DailyRecord>,
        taskLogsByDate: Map<String, List<CompletedTask>>
    ) {
        val prunedHistory = pruneMapToRecentDays(weeklyHistory, 30)
        val prunedLogs = pruneMapToRecentDays(taskLogsByDate, 30)
        prefs.edit()
            .putInt(KEY_STREAK_COUNT, streakCount)
            .putInt(KEY_BEST_STREAK, bestStreak)
            .putInt(KEY_STREAK_FREEZES, streakFreezes.coerceIn(0, MAX_STREAK_FREEZES))
            .putLong(KEY_TOTAL_LIFETIME_SECONDS, totalLifetimeSeconds)
            .putInt(KEY_TOTAL_URGES_RESISTED, totalUrgesResisted)
            .putString(KEY_LAST_STREAK_DATE, lastStreakDate)
            .putString(KEY_WEEKLY_HISTORY, encodeWeeklyHistory(prunedHistory))
            .putString(KEY_TASK_LOGS_BY_DATE, encodeTaskLogsMap(prunedLogs))
            .apply()
    }

    fun exportAllDataJson(): String {
        val snapshot = load()
        val root = JSONObject()
            .put("streakCount", snapshot.streakCount)
            .put("bestStreak", snapshot.bestStreak)
            .put("streakFreezes", snapshot.streakFreezes)
            .put("totalLifetimeSeconds", snapshot.totalLifetimeSeconds)
            .put("totalUrgesResisted", snapshot.totalUrgesResisted)
            .put("lastStreakDate", snapshot.lastStreakDate ?: JSONObject.NULL)
            .put("isDarkTheme", snapshot.isDarkTheme)
            .put("isPureBlack", snapshot.isPureBlack)
            .put("selectedAccentIndex", snapshot.selectedAccentIndex)
            .put("useMaterialYou", snapshot.useMaterialYou)
            .put("isHinglish", snapshot.isHinglish)
            .put("isOnboardingCompleted", snapshot.isOnboardingCompleted)
            .put("userName", snapshot.userName)
            .put("enableBreathingIntro", snapshot.enableBreathingIntro)
            .put("autoDndEnabled", snapshot.autoDndEnabled)
            .put("lastTaskName", snapshot.lastTaskName)
            .put("quickChips", JSONArray(snapshot.quickChips))
            .put("taskUsageCounts", JSONObject().apply {
                snapshot.taskUsageCounts.forEach { (k, v) -> put(k, v) }
            })
            .put("habitChain", JSONArray(snapshot.habitChain))
            .put("pendingSharedTasks", JSONArray(snapshot.pendingSharedTasks))
            .put("taskBookmarks", JSONObject(snapshot.taskBookmarks))
            .put("taskCreatedAt", JSONObject().apply {
                snapshot.taskCreatedAt.forEach { (k, v) -> put(k, v) }
            })
            .put("weeklyHistory", JSONObject(encodeWeeklyHistory(snapshot.weeklyHistory)))
            .put("taskLogsByDate", JSONObject(encodeTaskLogsMap(snapshot.taskLogsByDate)))

        snapshot.plannedTask?.let { planned ->
            root.put(
                "plannedTask",
                JSONObject()
                    .put("taskName", planned.taskName)
                    .put("targetDate", planned.targetDate)
                    .put("hour", planned.hour)
                    .put("minute", planned.minute)
            )
        }

        return root.toString()
    }

    fun importAllDataJson(dataJson: String): AppStateSnapshot {
        val root = JSONObject(dataJson)
        val editor = prefs.edit()
            .putInt(KEY_STREAK_COUNT, root.optInt("streakCount", 0))
            .putInt(KEY_BEST_STREAK, root.optInt("bestStreak", 0))
            .putInt(KEY_STREAK_FREEZES, root.optInt("streakFreezes", 0).coerceIn(0, MAX_STREAK_FREEZES))
            .putLong(KEY_TOTAL_LIFETIME_SECONDS, root.optLong("totalLifetimeSeconds", 0L))
            .putInt(KEY_TOTAL_URGES_RESISTED, root.optInt("totalUrgesResisted", 0))
            .putBoolean(KEY_IS_DARK_THEME, root.optBoolean("isDarkTheme", true))
            .putBoolean(KEY_IS_PURE_BLACK, root.optBoolean("isPureBlack", false))
            .putInt(KEY_SELECTED_ACCENT_INDEX, root.optInt("selectedAccentIndex", 0).coerceIn(0, 4))
            .putBoolean(KEY_USE_MATERIAL_YOU, root.optBoolean("useMaterialYou", false))
            .putBoolean(KEY_IS_HINGLISH, root.optBoolean("isHinglish", true))
            .putBoolean(KEY_IS_ONBOARDING_COMPLETED, root.optBoolean("isOnboardingCompleted", true))
            .putString(KEY_USER_NAME, root.optString("userName", ""))
            .putBoolean(KEY_ENABLE_BREATHING_INTRO, root.optBoolean("enableBreathingIntro", true))
            .putBoolean(KEY_AUTO_DND_ENABLED, root.optBoolean("autoDndEnabled", false))
            .putString(KEY_LAST_TASK_NAME, root.optString("lastTaskName", ""))

        val lastDate = if (root.isNull("lastStreakDate")) null else root.optString("lastStreakDate", "")
        if (!lastDate.isNullOrBlank()) {
            editor.putString(KEY_LAST_STREAK_DATE, lastDate)
        } else {
            editor.remove(KEY_LAST_STREAK_DATE)
        }

        root.optJSONArray("quickChips")?.let { editor.putString(KEY_QUICK_CHIPS, it.toString()) }
        root.optJSONObject("taskUsageCounts")?.let { editor.putString(KEY_TASK_USAGE_COUNTS, it.toString()) }
        root.optJSONArray("habitChain")?.let { editor.putString(KEY_HABIT_CHAIN, it.toString()) }
        root.optJSONArray("pendingSharedTasks")?.let {
            editor.putString(KEY_PENDING_SHARED_DATE, LocalDate.now().toString())
            editor.putString(KEY_PENDING_SHARED_TASKS, it.toString())
        }
        root.optJSONObject("taskBookmarks")?.let { editor.putString(KEY_TASK_BOOKMARKS, it.toString()) }
        root.optJSONObject("taskCreatedAt")?.let { editor.putString(KEY_TASK_CREATED_AT, it.toString()) }
        root.optJSONObject("weeklyHistory")?.let { editor.putString(KEY_WEEKLY_HISTORY, it.toString()) }
        root.optJSONObject("taskLogsByDate")?.let { editor.putString(KEY_TASK_LOGS_BY_DATE, it.toString()) }

        val plannedObj = root.optJSONObject("plannedTask")
        if (plannedObj != null) {
            editor.putString(KEY_PLANNED_TASK_NAME, plannedObj.optString("taskName", ""))
            editor.putString(KEY_PLANNED_TASK_DATE, plannedObj.optString("targetDate", ""))
            editor.putInt(KEY_PLANNED_TASK_HOUR, plannedObj.optInt("hour", 10))
            editor.putInt(KEY_PLANNED_TASK_MINUTE, plannedObj.optInt("minute", 0))
        } else {
            editor.remove(KEY_PLANNED_TASK_NAME)
            editor.remove(KEY_PLANNED_TASK_DATE)
            editor.remove(KEY_PLANNED_TASK_HOUR)
            editor.remove(KEY_PLANNED_TASK_MINUTE)
        }

        editor.commit()
        return load()
    }

    private fun <T> pruneMapToRecentDays(map: Map<String, T>, days: Long): Map<String, T> {
        val cutoff = LocalDate.now().minusDays(days)
        return map.filterKeys { key ->
            val date = runCatching { LocalDate.parse(key) }.getOrNull()
            date != null && !date.isBefore(cutoff)
        }
    }

    private fun decodeChips(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val value = array.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeBookmarks(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val note = root.optString(key).trim()
                    if (note.isNotEmpty()) put(key, note)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeTasksArray(tasks: List<CompletedTask>): JSONArray {
        val array = JSONArray()
        tasks.forEach { task ->
            val obj = JSONObject()
                .put("taskName", task.taskName)
                .put("baseSeconds", task.baseSeconds)
                .put("bonusSeconds", task.bonusSeconds)
                .put("completedTime", task.completedTime)
                .put("completedHour", task.completedHour)
            array.put(obj)
        }
        return array
    }

    private fun encodeTaskLogsMap(logs: Map<String, List<CompletedTask>>): String {
        val root = JSONObject()
        logs.forEach { (dateKey, tasks) ->
            root.put(dateKey, encodeTasksArray(tasks))
        }
        return root.toString()
    }

    private fun decodeTaskLogsMap(raw: String?): Map<String, List<CompletedTask>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val array = root.optJSONArray(key) ?: continue
                    put(key, decodeTasksFromArray(array))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun decodeTasks(raw: String?): List<CompletedTask> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            decodeTasksFromArray(JSONArray(raw))
        }.getOrDefault(emptyList())
    }

    private fun decodeTasksFromArray(array: JSONArray): List<CompletedTask> {
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    CompletedTask(
                        taskName = obj.optString("taskName", "Focus session"),
                        baseSeconds = obj.optInt("baseSeconds", 0),
                        bonusSeconds = obj.optInt("bonusSeconds", 0),
                        completedTime = obj.optString("completedTime", ""),
                        completedHour = obj.optInt("completedHour", -1)
                    )
                )
            }
        }
    }

    private fun encodeWeeklyHistory(history: Map<String, DailyRecord>): String {
        val root = JSONObject()
        history.forEach { (dateKey, record) ->
            val entry = JSONObject()
                .put("baseSeconds", record.baseSeconds)
                .put("bonusSeconds", record.bonusSeconds)
                .put("tasksCompleted", record.tasksCompleted)
            root.put(dateKey, entry)
        }
        return root.toString()
    }

    private fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = root.optInt(key, 0)
                    if (value > 0) put(key, value)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun decodeLongMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = root.optLong(key, 0L)
                    if (value > 0L) put(key, value)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun decodeWeeklyHistory(raw: String?): Map<String, DailyRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val entry = root.optJSONObject(key) ?: continue
                    put(
                        key,
                        DailyRecord(
                            baseSeconds = entry.optInt("baseSeconds", 0),
                            bonusSeconds = entry.optInt("bonusSeconds", 0),
                            tasksCompleted = entry.optInt("tasksCompleted", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private companion object {
        const val PREFS_NAME = "bas_5_minute_prefs"
        const val KEY_STREAK_COUNT = "streak_count"
        const val KEY_BEST_STREAK = "best_streak"
        const val KEY_STREAK_FREEZES = "streak_freezes"
        const val KEY_TOTAL_LIFETIME_SECONDS = "total_lifetime_seconds"
        const val KEY_TOTAL_URGES_RESISTED = "total_urges_resisted"
        const val KEY_LAST_STREAK_DATE = "last_streak_date"
        const val KEY_IS_DARK_THEME = "is_dark_theme"
        const val KEY_IS_PURE_BLACK = "is_pure_black"
        const val KEY_SELECTED_ACCENT_INDEX = "selected_accent_index"
        const val KEY_USE_MATERIAL_YOU = "use_material_you"
        const val KEY_IS_HINGLISH = "is_hinglish"
        const val KEY_IS_ONBOARDING_COMPLETED = "is_onboarding_completed"
        const val KEY_USER_NAME = "user_name"
        const val KEY_HAS_SEEN_FIRST_GREETING = "has_seen_first_greeting"
        const val KEY_IS_FAST_TEST_MODE = "is_fast_test_mode"
        const val KEY_ENABLE_BREATHING_INTRO = "enable_breathing_intro"
        const val KEY_AUTO_DND_ENABLED = "auto_dnd_enabled"
        const val KEY_DND_ACTIVATED_BY_APP = "dnd_activated_by_app"
        const val KEY_DND_PREV_FILTER = "dnd_prev_filter"
        const val KEY_DND_PREV_CATEGORIES = "dnd_prev_categories"
        const val KEY_DND_PREV_CALL_SENDERS = "dnd_prev_call_senders"
        const val KEY_DND_PREV_MESSAGE_SENDERS = "dnd_prev_message_senders"
        const val KEY_PENDING_SHARED_DATE = "pending_shared_date"
        const val KEY_PENDING_SHARED_TASKS = "pending_shared_tasks"
        const val KEY_QUICK_CHIPS = "quick_chips"
        const val KEY_TASK_USAGE_COUNTS = "task_usage_counts"
        const val KEY_HABIT_CHAIN = "habit_chain"
        const val KEY_TASK_CREATED_AT = "task_created_at"
        const val KEY_CUSTOM_CHIPS = "custom_chips"
        const val KEY_LAST_TASK_NAME = "last_task_name"
        const val KEY_TASK_BOOKMARKS = "task_bookmarks"
        const val KEY_PLANNED_TASK_NAME = "planned_task_name"
        const val KEY_PLANNED_TASK_DATE = "planned_task_date"
        const val KEY_PLANNED_TASK_HOUR = "planned_task_hour"
        const val KEY_PLANNED_TASK_MINUTE = "planned_task_minute"
        const val KEY_WEEKLY_HISTORY = "weekly_history"
        const val KEY_TASK_LOGS_BY_DATE = "task_logs_by_date"
        const val KEY_TODAY_TASKS_DATE = "today_tasks_date"
        const val KEY_TODAY_TASKS = "today_completed_tasks"
        const val KEY_TIMER_END_TIMESTAMP = "timer_end_timestamp"
        const val KEY_TIMER_TOTAL_SECONDS = "timer_total_seconds"
        const val KEY_TIMER_TASK_NAME = "timer_task_name"
    }
}

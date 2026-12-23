package com.prince.bas5minute.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.prince.bas5minute.data.CompletedTask
import com.prince.bas5minute.data.PlannedTask
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class ExcuseTip(
    val id: String,
    val labelHinglish: String,
    val labelEnglish: String,
    val tipHinglish: String,
    val tipEnglish: String
)

private val DurationPresets = listOf(2, 5, 10)
private val ReminderTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

private val ExcuseTips = listOf(
    ExcuseTip(
        id = "boring",
        labelHinglish = "Boring lag raha hai",
        labelEnglish = "Feels boring",
        tipHinglish = "Music lagao aur sirf 5 minute do. Boring kaam start hone ke baad halka lagta hai.",
        tipEnglish = "Put on music and give it 5 minutes. Boredom fades once you are moving."
    ),
    ExcuseTip(
        id = "tired",
        labelHinglish = "Neend aa rahi hai",
        labelEnglish = "Feeling tired",
        tipHinglish = "Paani piyo, seedhe baitho, bas 5 minute try karo. Uske baad rest le lena.",
        tipEnglish = "Drink some water and sit up for 5 minutes. You can rest after."
    ),
    ExcuseTip(
        id = "huge",
        labelHinglish = "Kaam bada lag raha hai",
        labelEnglish = "Feels too big",
        tipHinglish = "Sirf ek page ya ek line likho. Baaki baad mein dekhenge.",
        tipEnglish = "Just one page or one line. Leave the rest for later."
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    taskName: String,
    streakDays: Int,
    streakFreezes: Int,
    streakSavedByFreeze: Boolean,
    selectedDurationMinutes: Int,
    isFastTestMode: Boolean,
    quickChips: List<String>,
    pendingSharedTasks: List<String>,
    habitChain: List<String>,
    staleTaskName: String?,
    taskBookmarks: Map<String, String>,
    plannedTask: PlannedTask?,
    todayHistory: List<CompletedTask>,
    isHinglish: Boolean,
    onTaskNameChange: (String) -> Unit,
    onDismissFreezeBanner: () -> Unit,
    onKeepStaleTask: (String) -> Unit,
    onRemoveStaleTask: (String) -> Unit,
    onSaveHabitChain: (List<String>) -> Unit,
    onStartHabitChain: (List<String>) -> Unit,
    onSelectDurationMinutes: (Int) -> Unit,
    onAddQuickChip: (String) -> Unit,
    onRenameQuickChip: (oldLabel: String, newLabel: String) -> Unit,
    onRemoveQuickChip: (String) -> Unit,
    onStartSharedTask: (String) -> Unit,
    onDismissSharedTask: (String) -> Unit,
    onScheduleTomorrow: (task: String, hour: Int, minute: Int) -> Unit,
    onClearPlannedTask: () -> Unit,
    onStartPlannedTask: (task: String) -> Unit,
    onOpenStreak: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    var showTipSheet by remember { mutableStateOf(false) }
    var showWinsSheet by remember { mutableStateOf(false) }
    var showAddChipDialog by remember { mutableStateOf(false) }
    var newChipText by remember { mutableStateOf("") }

    var actionChipLabel by remember { mutableStateOf<String?>(null) }
    var editingChipLabel by remember { mutableStateOf<String?>(null) }
    var editChipText by remember { mutableStateOf("") }

    var showScheduleDialog by remember { mutableStateOf(false) }
    var scheduleTaskText by remember { mutableStateOf("") }
    var scheduleHour by remember { mutableIntStateOf(10) }
    var scheduleMinute by remember { mutableIntStateOf(0) }

    var showChainDialog by remember { mutableStateOf(false) }
    var chainStep1 by remember { mutableStateOf("") }
    var chainStep2 by remember { mutableStateOf("") }
    var chainStep3 by remember { mutableStateOf("") }

    var pendingScheduleAfterPermission by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var pendingStartAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        pendingScheduleAfterPermission?.let { (task, h, m) ->
            onScheduleTomorrow(task, h, m)
            pendingScheduleAfterPermission = null
        }
        pendingStartAction?.let { action ->
            pendingStartAction = null
            action()
        }
    }

    val startWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingStartAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    var selectedTipId by remember { mutableStateOf(ExcuseTips.first().id) }
    val normalizedTaskKey = taskName.trim().lowercase()
    val savedBookmark = if (normalizedTaskKey.isNotEmpty()) taskBookmarks[normalizedTaskKey] else null

    val todayStr = LocalDate.now().toString()
    val plannedForToday = plannedTask?.takeIf { it.targetDate == todayStr }
    val plannedForTomorrow = plannedTask?.takeIf { it.targetDate > todayStr }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Top Bar + Optional Banners
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Bas 5 Minute",
                    color = colors.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenStreak() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = streakDays.toString(),
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (streakFreezes > 0) {
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Freeze Shields",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = streakFreezes.toString(),
                                    color = colors.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    IconButton(onClick = onOpenProgress) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "Progress",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (streakSavedByFreeze) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Streak saved with a Freeze Shield",
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onDismissFreezeBanner() }
                        )
                    }
                }
            }

            if (pendingSharedTasks.isNotEmpty()) {
                val nextShared = pendingSharedTasks.last()
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Saved: $nextShared",
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    startWithNotificationPermission {
                                        onStartSharedTask(nextShared)
                                    }
                                }
                            ) {
                                Text(
                                    text = "Start",
                                    color = colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDismissSharedTask(nextShared) }
                            )
                        }
                    }
                }
            }

            if (staleTaskName != null) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Still want to do '$staleTaskName', or remove it?",
                            color = colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onKeepStaleTask(staleTaskName) }) {
                                Text(
                                    text = "Keep",
                                    color = colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(onClick = { onRemoveStaleTask(staleTaskName) }) {
                                Text(
                                    text = "Remove",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            if (plannedForToday != null) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Planned for today: ${plannedForToday.taskName}",
                                color = colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    startWithNotificationPermission {
                                        onStartPlannedTask(plannedForToday.taskName)
                                    }
                                }
                            ) {
                                Text(
                                    text = "Start",
                                    color = colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onClearPlannedTask() }
                            )
                        }
                    }
                }
            }
        }

        // Calm Center Focus Area
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = if (isHinglish) {
                    "Kya shuru karna hai?"
                } else {
                    "What do you want\nto start?"
                },
                color = colors.onBackground,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = taskName,
                    onValueChange = onTaskNameChange,
                    placeholder = {
                        Text(
                            text = if (isHinglish) {
                                "Jaise: 2 page padhna"
                            } else {
                                "e.g. Read 2 pages"
                            },
                            color = colors.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        cursorColor = colors.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!savedBookmark.isNullOrBlank()) {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Last left off: $savedBookmark",
                                color = colors.onSurfaceVariant,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Unified identical pill chips (long-press to edit/delete, NO X close icon)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickChips.forEach { label ->
                    val isSelected = taskName == label
                    Surface(
                        color = if (isSelected) {
                            colors.primary.copy(alpha = 0.14f)
                        } else {
                            colors.surface
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) colors.primary else colors.outline
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onTaskNameChange(label) },
                                onLongClick = { actionChipLabel = label }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = iconForChip(label),
                                contentDescription = null,
                                tint = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                color = if (isSelected) colors.primary else colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // + Add chip button
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            newChipText = ""
                            showAddChipDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add chip",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Add",
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Bottom Action + Duration Selector + Tomorrow Schedule Link
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showTipSheet = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isHinglish) {
                            "Stuck? 5-min tip dekho"
                        } else {
                            "Stuck? Get a 5-min tip"
                        },
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (todayHistory.isNotEmpty()) {
                    TextButton(onClick = { showWinsSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Today (${todayHistory.size})",
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Duration Selector Pill
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DurationPresets.forEach { mins ->
                        val isSelected = selectedDurationMinutes == mins && !isFastTestMode
                        Surface(
                            color = if (isSelected) colors.surfaceVariant else Color.Transparent,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectDurationMinutes(mins) }
                        ) {
                            Text(
                                text = "$mins min",
                                color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { startWithNotificationPermission(onStartClick) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isFastTestMode) {
                        "Start 10s Test"
                    } else {
                        "Start $selectedDurationMinutes Mins"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        scheduleTaskText = plannedForTomorrow?.taskName ?: taskName
                        scheduleHour = plannedForTomorrow?.hour ?: 10
                        scheduleMinute = plannedForTomorrow?.minute ?: 0
                        showScheduleDialog = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = null,
                        tint = if (plannedForTomorrow != null) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (plannedForTomorrow != null) {
                            val timeText = formatReminderTime(plannedForTomorrow.hour, plannedForTomorrow.minute)
                            "Tomorrow ($timeText)"
                        } else {
                            "Schedule"
                        },
                        color = if (plannedForTomorrow != null) colors.primary else colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                TextButton(
                    onClick = {
                        chainStep1 = habitChain.getOrNull(0) ?: taskName
                        chainStep2 = habitChain.getOrNull(1).orEmpty()
                        chainStep3 = habitChain.getOrNull(2).orEmpty()
                        showChainDialog = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = if (habitChain.size >= 2) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (habitChain.size >= 2) {
                            "Chain (${habitChain.size})"
                        } else {
                            if (isHinglish) "Iske Baad Yeh" else "Chain tasks"
                        },
                        color = if (habitChain.size >= 2) colors.primary else colors.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Long-Press Chip Options Sheet (Edit Name / Remove Chip)
    if (actionChipLabel != null) {
        val targetLabel = actionChipLabel!!
        ModalBottomSheet(
            onDismissRequest = { actionChipLabel = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = targetLabel,
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            editChipText = targetLabel
                            editingChipLabel = targetLabel
                            actionChipLabel = null
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Edit Name",
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onRemoveQuickChip(targetLabel)
                            actionChipLabel = null
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Remove Chip",
                            color = colors.error,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Rename Chip Dialog
    if (editingChipLabel != null) {
        val originalLabel = editingChipLabel!!
        AlertDialog(
            onDismissRequest = { editingChipLabel = null },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = "Edit Name",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                TextField(
                    value = editChipText,
                    onValueChange = { if (it.length <= 24) editChipText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.background,
                        unfocusedContainerColor = colors.background,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        cursorColor = colors.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = editChipText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameQuickChip(originalLabel, trimmed)
                        }
                        editingChipLabel = null
                    }
                ) {
                    Text(
                        text = "Save",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChipLabel = null }) {
                    Text(
                        text = "Cancel",
                        color = colors.onSurfaceVariant
                    )
                }
            }
        )
    }

    // Add Chip Dialog
    if (showAddChipDialog) {
        AlertDialog(
            onDismissRequest = { showAddChipDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = if (isHinglish) "Naya chip add karo" else "Add quick chip",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                TextField(
                    value = newChipText,
                    onValueChange = { if (it.length <= 24) newChipText = it },
                    placeholder = {
                        Text(
                            text = if (isHinglish) "Jaise: Writing" else "e.g. Writing",
                            color = colors.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.background,
                        unfocusedContainerColor = colors.background,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        cursorColor = colors.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newChipText.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddQuickChip(trimmed)
                            onTaskNameChange(trimmed)
                        }
                        showAddChipDialog = false
                    }
                ) {
                    Text(
                        text = "Add",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddChipDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = colors.onSurfaceVariant
                    )
                }
            }
        )
    }

    // Schedule for Tomorrow Dialog
    if (showScheduleDialog) {
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = if (isHinglish) "Kal karna hai" else "Schedule for Tomorrow",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextField(
                        value = scheduleTaskText,
                        onValueChange = { if (it.length <= 50) scheduleTaskText = it },
                        placeholder = {
                            Text(
                                text = if (isHinglish) "Kal ka task likho" else "Task for tomorrow",
                                color = colors.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        color = colors.background,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, pickedHour, pickedMinute ->
                                        scheduleHour = pickedHour
                                        scheduleMinute = pickedMinute
                                    },
                                    scheduleHour,
                                    scheduleMinute,
                                    false
                                ).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Reminder",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = formatReminderTime(scheduleHour, scheduleMinute),
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = scheduleTaskText.trim()
                        if (trimmed.isNotEmpty()) {
                            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED

                            if (needsPermission) {
                                pendingScheduleAfterPermission = Triple(trimmed, scheduleHour, scheduleMinute)
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onScheduleTomorrow(trimmed, scheduleHour, scheduleMinute)
                            }
                        }
                        showScheduleDialog = false
                    }
                ) {
                    Text(
                        text = "Save",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                Row {
                    if (plannedForTomorrow != null) {
                        TextButton(
                            onClick = {
                                onClearPlannedTask()
                                showScheduleDialog = false
                            }
                        ) {
                            Text(
                                text = "Clear",
                                color = colors.error
                            )
                        }
                    }
                    TextButton(onClick = { showScheduleDialog = false }) {
                        Text(
                            text = "Cancel",
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        )
    }

    // Habit-Stacking Chain Dialog ("Iske Baad Yeh")
    if (showChainDialog) {
        val currentSteps = listOf(chainStep1, chainStep2, chainStep3)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        AlertDialog(
            onDismissRequest = { showChainDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = if (isHinglish) "Iske Baad Yeh" else "Habit-Stacking Chain",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Link 2 to 3 tasks. A 10s break runs between each step.",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant
                    )
                    TextField(
                        value = chainStep1,
                        onValueChange = { if (it.length <= 28) chainStep1 = it },
                        placeholder = { Text("Step 1 (e.g. Desk Cleanup)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextField(
                        value = chainStep2,
                        onValueChange = { if (it.length <= 28) chainStep2 = it },
                        placeholder = { Text("Step 2 (e.g. Revision)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextField(
                        value = chainStep3,
                        onValueChange = { if (it.length <= 28) chainStep3 = it },
                        placeholder = { Text("Step 3 (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = currentSteps.size >= 2,
                    onClick = {
                        onSaveHabitChain(currentSteps)
                        showChainDialog = false
                        startWithNotificationPermission {
                            onStartHabitChain(currentSteps)
                        }
                    }
                ) {
                    Text(
                        text = "Start Chain",
                        color = if (currentSteps.size >= 2) colors.primary else colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                Row {
                    if (habitChain.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                onSaveHabitChain(emptyList())
                                showChainDialog = false
                            }
                        ) {
                            Text(text = "Clear", color = colors.error)
                        }
                    }
                    TextButton(onClick = { showChainDialog = false }) {
                        Text(text = "Cancel", color = colors.onSurfaceVariant)
                    }
                }
            }
        )
    }

    // Excuse Breaker Bottom Sheet
    if (showTipSheet) {
        val selectedTip = ExcuseTips.firstOrNull { it.id == selectedTipId } ?: ExcuseTips.first()

        ModalBottomSheet(
            onDismissRequest = { showTipSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isHinglish) "Kya rok raha hai?" else "What is getting in the way?",
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExcuseTips.forEach { option ->
                        val isSelected = selectedTipId == option.id
                        Surface(
                            color = if (isSelected) {
                                colors.primary.copy(alpha = 0.14f)
                            } else {
                                colors.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colors.primary else colors.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTipId = option.id }
                        ) {
                            Text(
                                text = if (isHinglish) option.labelHinglish else option.labelEnglish,
                                color = if (isSelected) colors.primary else colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isHinglish) selectedTip.tipHinglish else selectedTip.tipEnglish,
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Button(
                    onClick = {
                        showTipSheet = false
                        startWithNotificationPermission(onStartClick)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFastTestMode) "Start 10s Test" else "Start $selectedDurationMinutes Mins",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Today's Wins Bottom Sheet
    if (showWinsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWinsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isHinglish) "Aaj ke tasks" else "Today's wins",
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        todayHistory.asReversed().forEachIndexed { index, item ->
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
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.padding(start = 12.dp)) {
                                    Text(
                                        text = formatCompactDuration(item.durationSeconds),
                                        color = colors.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            if (index < todayHistory.lastIndex) {
                                HorizontalDivider(
                                    color = colors.outline,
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

private fun iconForChip(label: String): ImageVector {
    val lower = label.trim().lowercase()
    return when {
        lower.contains("padhai") || lower.contains("study") || lower.contains("read") || lower.contains("book") ->
            Icons.AutoMirrored.Rounded.MenuBook
        lower.contains("cod") || lower.contains("dev") || lower.contains("program") ->
            Icons.Rounded.Code
        lower.contains("work") || lower.contains("gym") || lower.contains("run") || lower.contains("exerc") ->
            Icons.Rounded.FitnessCenter
        lower.contains("safai") || lower.contains("clean") || lower.contains("room") ->
            Icons.Rounded.CleaningServices
        else -> Icons.Rounded.TaskAlt
    }
}

private fun formatReminderTime(hour: Int, minute: Int): String {
    return LocalTime.of(hour, minute).format(ReminderTimeFormatter)
}

private fun formatCompactDuration(seconds: Int): String {
    val mins = seconds / 60
    return if (mins >= 1) "${mins}m" else "${seconds}s"
}

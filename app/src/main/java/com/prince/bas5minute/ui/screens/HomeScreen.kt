package com.prince.bas5minute.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.prince.bas5minute.data.CompletedTask
import com.prince.bas5minute.data.PlannedTask
import com.prince.bas5minute.helpers.HeadlineProvider
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    taskName: String,
    streakDays: Int,
    streakFreezes: Int,
    streakSavedByFreeze: Boolean,
    selectedDurationMinutes: Int,
    isFastTestMode: Boolean,
    quickChips: List<String>,
    taskUsageCounts: Map<String, Int> = emptyMap(),
    pendingSharedTasks: List<String>,
    habitChain: List<String>,
    staleTaskName: String?,
    taskBookmarks: Map<String, String>,
    plannedTask: PlannedTask?,
    todayHistory: List<CompletedTask>,
    isHinglish: Boolean,
    userName: String = "",
    hasCompletedAnyTask: Boolean = false,
    showAppTour: Boolean = false,
    onFinishAppTour: () -> Unit = {},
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

    // Respects Light, Dark, AMOLED Pure Black (#000000), and Material You seamlessly
    val isDarkSurface = colors.background.luminance() < 0.5f
    val circleIdleBg = if (isDarkSurface) Color(0xFF1E1E1E) else colors.surfaceVariant
    val pillIdleBg = if (isDarkSurface) Color(0xFF121212) else Color(0xFFF2F3F5)
    val pillSelectedBg = if (isDarkSurface) Color(0xFF1E1E1E) else Color.White
    val pillIdleBorder = if (isDarkSurface) Color(0xFF262626) else Color(0xFFE0E3E7)
    val pillSelectedBorder = if (isDarkSurface) Color.White else Color(0xFF111111)
    val pillIdleText = if (isDarkSurface) Color(0xFF888888) else Color(0xFF6B7280)
    val pillSelectedText = if (isDarkSurface) Color.White else Color(0xFF111111)
    val subtleOutline = if (isDarkSurface) Color(0xFF333333) else colors.outline.copy(alpha = 0.6f)
    val trackColor = if (isDarkSurface) Color(0xFF262626) else colors.surfaceVariant
    val hairlineColor = if (isDarkSurface) Color(0xFF1F1F1F) else colors.outline.copy(alpha = 0.45f)
    val sheetContainer = if (isDarkSurface) Color(0xFF161616) else colors.surface
    val inputContainer = if (isDarkSurface) Color(0xFF1E1E1E) else colors.surfaceVariant.copy(alpha = 0.65f)
    val accent = colors.primary

    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var categoryBounds by remember { mutableStateOf<Rect?>(null) }
    var dialAndPresetsBounds by remember { mutableStateOf<Rect?>(null) }
    var startButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var bottomBarBounds by remember { mutableStateOf<Rect?>(null) }

    var showMoreTasksSheet by remember { mutableStateOf(false) }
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
    val activeHeadline = HeadlineProvider.getSessionHeadline(isHinglish)
    val normalizedTaskKey = taskName.trim().lowercase()
    val savedBookmark = if (normalizedTaskKey.isNotEmpty()) taskBookmarks[normalizedTaskKey] else null

    val todayStr = LocalDate.now().toString()
    val plannedForToday = plannedTask?.takeIf { it.targetDate == todayStr }
    val plannedForTomorrow = plannedTask?.takeIf { it.targetDate > todayStr }

    // Auto-sort chips by frequency ("Most Used First"), stable on ties
    val sortedQuickChips = remember(quickChips, taskUsageCounts) {
        quickChips.sortedByDescending { taskUsageCounts[it.trim().lowercase()] ?: 0 }
    }
    // Primary 3 circular category slots + "More" (opens custom task input & all chips)
    val primaryCategories = remember(sortedQuickChips) {
        sortedQuickChips.take(3)
    }
    val isCustomSelected = taskName.isNotBlank() &&
        primaryCategories.none { it.equals(taskName, ignoreCase = true) }

    // Smooth dial progress matching the sweeping arc aesthetic (2m -> ~48deg, 5m -> ~120deg, 10m -> ~240deg)
    val targetFraction = if (isFastTestMode) {
        0.16f
    } else {
        (selectedDurationMinutes.toFloat() / 15f).coerceIn(0.08f, 1f)
    }
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dialSweepFraction"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .onGloballyPositioned { rootTopLeft = it.positionInRoot() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
        // 1. Minimal Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.onBackground)) { append("Bas ") }
                    withStyle(SpanStyle(color = accent)) { append("5") }
                    withStyle(SpanStyle(color = colors.onBackground)) { append(" Minute") }
                },
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = pillIdleBg,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, subtleOutline),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenStreak() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = streakDays.toString(),
                            color = colors.onBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        if (streakFreezes > 0) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Freeze Shields",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenProgress,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = "Progress",
                        tint = colors.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Unobtrusive Contextual Banner (only shown when active; prioritized cleanly)
        when {
            streakSavedByFreeze -> {
                CompactBanner(
                    icon = Icons.Rounded.Shield,
                    text = "Streak saved with a Freeze Shield",
                    accentColor = accent,
                    containerColor = circleIdleBg,
                    onDismiss = onDismissFreezeBanner
                )
            }
            plannedForToday != null -> {
                CompactBanner(
                    icon = Icons.Rounded.Event,
                    text = "Planned today: ${plannedForToday.taskName}",
                    accentColor = accent,
                    containerColor = accent.copy(alpha = 0.14f),
                    actionLabel = "Start",
                    onAction = {
                        startWithNotificationPermission {
                            onStartPlannedTask(plannedForToday.taskName)
                        }
                    },
                    onDismiss = onClearPlannedTask
                )
            }
            pendingSharedTasks.isNotEmpty() -> {
                val nextShared = pendingSharedTasks.last()
                CompactBanner(
                    icon = Icons.Rounded.BookmarkBorder,
                    text = "Saved: $nextShared",
                    accentColor = accent,
                    containerColor = circleIdleBg,
                    actionLabel = "Start",
                    onAction = {
                        startWithNotificationPermission {
                            onStartSharedTask(nextShared)
                        }
                    },
                    onDismiss = { onDismissSharedTask(nextShared) }
                )
            }
            staleTaskName != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(circleIdleBg)
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Keep '$staleTaskName'?",
                        color = colors.onBackground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row {
                        TextButton(onClick = { onKeepStaleTask(staleTaskName) }) {
                            Text("Keep", color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { onRemoveStaleTask(staleTaskName) }) {
                            Text("Remove", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Main Balanced Full-Screen Body (airy Nothing OS / Minimalist Phone spacing)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.9f))

            // 2. Ultra-Minimal Hero Header:
            // State A (no completed task yet + has name): ONLY "Hello [Name]" (stylish serif italic)
            // State B & C (after 1+ completed task): stylish [Name] + process-session quote
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 78.dp)
            ) {
                when {
                    !hasCompletedAnyTask && userName.isNotBlank() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hello $userName",
                                color = colors.onBackground,
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 31.sp,
                                lineHeight = 38.sp,
                                letterSpacing = 0.5.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }

                    hasCompletedAnyTask && userName.isNotBlank() -> {
                        Text(
                            text = userName,
                            color = colors.onBackground,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 25.sp,
                            letterSpacing = 0.7.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeHeadline,
                                color = colors.onBackground.copy(alpha = 0.86f),
                                fontSize = 19.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.2).sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeHeadline,
                                color = colors.onBackground,
                                fontSize = 25.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                        }
                    }
                }

                if (!savedBookmark.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(circleIdleBg)
                            .clickable { showMoreTasksSheet = true }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Last left off: $savedBookmark",
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1.0f))

            // 3. Category Selector Row (Compact 50dp Monochrome Minimalist Circles)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { categoryBounds = it.boundsInRoot() },
                verticalAlignment = Alignment.Top
            ) {
                primaryCategories.forEach { label ->
                    val isSelected = taskName.equals(label, ignoreCase = true)
                    CategoryCircleButton(
                        icon = iconForChip(label),
                        label = label,
                        selected = isSelected,
                        isDarkSurface = isDarkSurface,
                        modifier = Modifier.weight(1f),
                        onClick = { onTaskNameChange(label) },
                        onLongClick = { actionChipLabel = label }
                    )
                }

                CategoryCircleButton(
                    icon = Icons.Rounded.GridView,
                    label = "More",
                    selected = isCustomSelected,
                    isDarkSurface = isDarkSurface,
                    modifier = Modifier.weight(1f),
                    onClick = { showMoreTasksSheet = true },
                    onLongClick = { showMoreTasksSheet = true }
                )
            }

            Spacer(modifier = Modifier.weight(1.2f))

            // 4. Interactive Circular Timer Dial + Preset Pills (grouped for clean rhythm & App Tour)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { dialAndPresetsBounds = it.boundsInRoot() },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                StepperCircleButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Decrease minutes",
                    outlineColor = subtleOutline,
                    iconTint = colors.onBackground,
                    enabled = !isFastTestMode && selectedDurationMinutes > 1,
                    onClick = {
                        if (selectedDurationMinutes > 1) {
                            onSelectDurationMinutes(selectedDurationMinutes - 1)
                        }
                    }
                )

                Box(
                    modifier = Modifier.size(216.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 8.dp.toPx()
                        val glowPadding = 12.dp.toPx()
                        val diameter = size.minDimension - (glowPadding * 2f)
                        val radius = diameter / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val topLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(diameter, diameter)
                        val sweepAngle = 360f * animatedFraction

                        // Dark track ring
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Soft outer orange glow behind active arc
                        drawArc(
                            color = accent.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth + 9.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Active progress arc with warm gradient fade
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to accent.copy(alpha = 0.35f),
                                0.55f to accent,
                                1.0f to accent
                            ),
                            startAngle = -90f,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Glowing circular thumb knob at active progress endpoint
                        val endAngleRad = Math.toRadians((-90f + sweepAngle).toDouble())
                        val thumbCenter = Offset(
                            x = center.x + (radius * cos(endAngleRad)).toFloat(),
                            y = center.y + (radius * sin(endAngleRad)).toFloat()
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.30f),
                            radius = 16.dp.toPx(),
                            center = thumbCenter
                        )
                        drawCircle(
                            color = accent,
                            radius = 10.dp.toPx(),
                            center = thumbCenter
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 6.dp.toPx(),
                            center = thumbCenter
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isFastTestMode) "TEST MODE" else "FOCUS TIME",
                            color = colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = if (isFastTestMode) "10" else selectedDurationMinutes.toString(),
                            color = colors.onBackground,
                            fontSize = 62.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 64.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = if (isFastTestMode) {
                                "Seconds"
                            } else if (selectedDurationMinutes == 1) {
                                "Minute"
                            } else {
                                "Minutes"
                            },
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                StepperCircleButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Increase minutes",
                    outlineColor = subtleOutline,
                    iconTint = colors.onBackground,
                    enabled = !isFastTestMode && selectedDurationMinutes < 60,
                    onClick = {
                        if (selectedDurationMinutes < 60) {
                            onSelectDurationMinutes(selectedDurationMinutes + 1)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 5. Quick Duration Preset Pills (Monochrome minimal: 2 min / 5 min / 10 min)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DurationPresets.forEach { mins ->
                    val isSelected = selectedDurationMinutes == mins && !isFastTestMode
                    Surface(
                        color = if (isSelected) pillSelectedBg else pillIdleBg,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) pillSelectedBorder else pillIdleBorder
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectDurationMinutes(mins) }
                    ) {
                        Text(
                            text = "$mins min",
                            color = if (isSelected) pillSelectedText else pillIdleText,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                        )
                    }
                }
            }
            }

            Spacer(modifier = Modifier.weight(1.0f))

            // 6. Primary Pill CTA Button
            Button(
                onClick = { startWithNotificationPermission(onStartClick) },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .onGloballyPositioned { startButtonBounds = it.boundsInRoot() }
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isFastTestMode) "Start 10s Test" else "Start Focus",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.weight(0.9f))
        }

        // 7. Minimal Anchored Bottom Action Bar
        HorizontalDivider(thickness = 1.dp, color = hairlineColor)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { bottomBarBounds = it.boundsInRoot() }
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomBarAction(
                icon = Icons.Rounded.Event,
                label = if (plannedForTomorrow != null) {
                    formatReminderTime(plannedForTomorrow.hour, plannedForTomorrow.minute)
                } else {
                    "Schedule"
                },
                tint = if (plannedForTomorrow != null) accent else colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                onClick = {
                    scheduleTaskText = plannedForTomorrow?.taskName ?: taskName
                    scheduleHour = plannedForTomorrow?.hour ?: 10
                    scheduleMinute = plannedForTomorrow?.minute ?: 0
                    showScheduleDialog = true
                }
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(hairlineColor)
            )

            BottomBarAction(
                icon = Icons.Rounded.Link,
                label = if (habitChain.size >= 2) "Chain (${habitChain.size})" else "Chain Tasks",
                tint = if (habitChain.size >= 2) accent else colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                onClick = {
                    chainStep1 = habitChain.getOrNull(0) ?: taskName
                    chainStep2 = habitChain.getOrNull(1).orEmpty()
                    chainStep3 = habitChain.getOrNull(2).orEmpty()
                    showChainDialog = true
                }
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(hairlineColor)
            )

            BottomBarAction(
                icon = Icons.Rounded.History,
                label = "Today (${todayHistory.size})",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                onClick = { showWinsSheet = true }
            )
        }
        }

        if (showAppTour) {
            AppTourOverlay(
                categoryBounds = categoryBounds?.translate(-rootTopLeft.x, -rootTopLeft.y),
                dialAndPresetsBounds = dialAndPresetsBounds?.translate(-rootTopLeft.x, -rootTopLeft.y),
                startButtonBounds = startButtonBounds?.translate(-rootTopLeft.x, -rootTopLeft.y),
                bottomBarBounds = bottomBarBounds?.translate(-rootTopLeft.x, -rootTopLeft.y),
                onFinish = onFinishAppTour
            )
        }
    }

    // "More" Tasks Bottom Sheet (Custom Input, All Chips, + Add, Excuse Breaker Tip)
    if (showMoreTasksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreTasksSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = sheetContainer,
            contentColor = colors.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHinglish) "Kya shuru karna hai?" else "Choose a task",
                        color = colors.onBackground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        showMoreTasksSheet = false
                        showTipSheet = true
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "5-min tip",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextField(
                    value = taskName,
                    onValueChange = onTaskNameChange,
                    placeholder = {
                        Text(
                            text = if (isHinglish) "Jaise: 2 page padhna" else "e.g. Read 2 pages",
                            color = colors.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = inputContainer,
                        unfocusedContainerColor = inputContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onBackground,
                        unfocusedTextColor = colors.onBackground,
                        cursorColor = accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!savedBookmark.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(inputContainer)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = accent,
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

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortedQuickChips.forEach { label ->
                        val isSelected = taskName.equals(label, ignoreCase = true)
                        Surface(
                            color = if (isSelected) accent else circleIdleBg,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .combinedClickable(
                                    onClick = {
                                        onTaskNameChange(label)
                                        showMoreTasksSheet = false
                                    },
                                    onLongClick = { actionChipLabel = label }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = iconForChip(label),
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.White else colors.onBackground,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, subtleOutline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                newChipText = ""
                                showAddChipDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add chip",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add",
                                color = colors.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        showMoreTasksSheet = false
                        startWithNotificationPermission(onStartClick)
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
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
                        text = "Start Focus",
                        fontWeight = FontWeight.Bold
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
            containerColor = sheetContainer,
            contentColor = colors.onBackground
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
                    color = colors.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                Surface(
                    color = inputContainer,
                    shape = RoundedCornerShape(14.dp),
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
                            tint = colors.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Edit Name",
                            color = colors.onBackground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    color = inputContainer,
                    shape = RoundedCornerShape(14.dp),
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
            containerColor = sheetContainer,
            titleContentColor = colors.onBackground,
            textContentColor = colors.onSurfaceVariant,
            title = { Text("Edit Name", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                TextField(
                    value = editChipText,
                    onValueChange = { if (it.length <= 24) editChipText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = inputContainer,
                        unfocusedContainerColor = inputContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onBackground,
                        unfocusedTextColor = colors.onBackground,
                        cursorColor = accent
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
                    Text("Save", color = accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChipLabel = null }) {
                    Text("Cancel", color = colors.onSurfaceVariant)
                }
            }
        )
    }

    // Add Chip Dialog
    if (showAddChipDialog) {
        AlertDialog(
            onDismissRequest = { showAddChipDialog = false },
            containerColor = sheetContainer,
            titleContentColor = colors.onBackground,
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
                        focusedContainerColor = inputContainer,
                        unfocusedContainerColor = inputContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = colors.onBackground,
                        unfocusedTextColor = colors.onBackground,
                        cursorColor = accent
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
                    Text("Add", color = accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddChipDialog = false }) {
                    Text("Cancel", color = colors.onSurfaceVariant)
                }
            }
        )
    }

    // Schedule for Tomorrow Dialog
    if (showScheduleDialog) {
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            containerColor = sheetContainer,
            titleContentColor = colors.onBackground,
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
                            focusedContainerColor = inputContainer,
                            unfocusedContainerColor = inputContainer,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onBackground,
                            unfocusedTextColor = colors.onBackground,
                            cursorColor = accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        color = inputContainer,
                        shape = RoundedCornerShape(12.dp),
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
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Reminder", color = colors.onSurfaceVariant, fontSize = 14.sp)
                            }
                            Text(
                                text = formatReminderTime(scheduleHour, scheduleMinute),
                                color = colors.onBackground,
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
                    Text("Save", color = accent, fontWeight = FontWeight.SemiBold)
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
                            Text("Clear", color = colors.error)
                        }
                    }
                    TextButton(onClick = { showScheduleDialog = false }) {
                        Text("Cancel", color = colors.onSurfaceVariant)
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
            containerColor = sheetContainer,
            titleContentColor = colors.onBackground,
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
                    listOf(
                        Triple(chainStep1, "Step 1 (e.g. Desk Cleanup)") { v: String -> chainStep1 = v },
                        Triple(chainStep2, "Step 2 (e.g. Revision)") { v: String -> chainStep2 = v },
                        Triple(chainStep3, "Step 3 (optional)") { v: String -> chainStep3 = v }
                    ).forEach { (value, placeholder, onValue) ->
                        TextField(
                            value = value,
                            onValueChange = { if (it.length <= 28) onValue(it) },
                            placeholder = { Text(placeholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = inputContainer,
                                unfocusedContainerColor = inputContainer,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = colors.onBackground,
                                unfocusedTextColor = colors.onBackground,
                                cursorColor = accent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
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
                        color = if (currentSteps.size >= 2) accent else colors.onSurfaceVariant,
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
                            Text("Clear", color = colors.error)
                        }
                    }
                    TextButton(onClick = { showChainDialog = false }) {
                        Text("Cancel", color = colors.onSurfaceVariant)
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
            containerColor = sheetContainer,
            contentColor = colors.onBackground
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
                    color = colors.onBackground,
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
                            color = if (isSelected) accent.copy(alpha = 0.16f) else inputContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTipId = option.id }
                        ) {
                            Text(
                                text = if (isHinglish) option.labelHinglish else option.labelEnglish,
                                color = if (isSelected) accent else colors.onBackground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = inputContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isHinglish) selectedTip.tipHinglish else selectedTip.tipEnglish,
                        color = colors.onBackground,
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
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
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
                        text = if (isFastTestMode) "Start 10s Test" else "Start Focus",
                        fontWeight = FontWeight.Bold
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
            containerColor = sheetContainer,
            contentColor = colors.onBackground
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
                    color = colors.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    color = inputContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (todayHistory.isEmpty()) {
                        Text(
                            text = if (isHinglish) "Aaj abhi koi session nahi." else "No sessions yet today.",
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    } else {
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
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = item.taskName,
                                                color = colors.onBackground,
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

                                    Text(
                                        text = formatCompactDuration(item.durationSeconds),
                                        color = colors.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                }
                                if (index < todayHistory.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = hairlineColor,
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryCircleButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isDarkSurface: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bgColor = when {
        isDarkSurface && selected -> Color(0xFF1C1C1C)
        isDarkSurface -> Color(0xFF121212)
        selected -> Color.White
        else -> Color(0xFFF2F3F5)
    }
    val borderColor = when {
        isDarkSurface && selected -> Color.White
        isDarkSurface -> Color(0xFF242424)
        selected -> Color(0xFF111111)
        else -> Color(0xFFE0E3E7)
    }
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val iconAndTextColor = when {
        isDarkSurface && selected -> Color.White
        isDarkSurface -> Color(0xFF888888)
        selected -> Color(0xFF111111)
        else -> Color(0xFF6B7280)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(borderWidth, borderColor, CircleShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(13.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconAndTextColor,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            color = iconAndTextColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StepperCircleButton(
    icon: ImageVector,
    contentDescription: String,
    outlineColor: Color,
    iconTint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(1.2.dp, outlineColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) iconTint else iconTint.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BottomBarAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactBanner(
    icon: ImageVector,
    text: String,
    accentColor: Color,
    containerColor: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                color = colors.onBackground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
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

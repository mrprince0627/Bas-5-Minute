package com.prince.bas5minute.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.prince.bas5minute.data.AppPreferences
import com.prince.bas5minute.helpers.DndHelper
import com.prince.bas5minute.service.TimerForegroundService
import com.prince.bas5minute.ui.theme.ElectricLime
import com.prince.bas5minute.ui.theme.ElectricLimeOnLight
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun TimerScreen(
    taskName: String,
    sessionDurationSeconds: Int,
    initialEndTimestampMillis: Long = 0L,
    isDarkMode: Boolean,
    isHinglish: Boolean,
    onBackHome: () -> Unit,
    onFinishToVictory: (bonusSeconds: Int, urgesResisted: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context.applicationContext) }
    val haptic = LocalHapticFeedback.current
    val flowTextColor = if (isDarkMode) ElectricLime else ElectricLimeOnLight

    val displayTask = taskName.ifBlank { "Focus session" }

    var endTimestampMillis by remember(sessionDurationSeconds, initialEndTimestampMillis) {
        mutableStateOf(
            if (initialEndTimestampMillis > System.currentTimeMillis()) {
                initialEndTimestampMillis
            } else {
                System.currentTimeMillis() + sessionDurationSeconds * 1000L
            }
        )
    }
    var remainingSeconds by remember(sessionDurationSeconds, initialEndTimestampMillis) {
        val now = System.currentTimeMillis()
        val initial = if (initialEndTimestampMillis > now) {
            ((initialEndTimestampMillis - now + 999L) / 1000L).toInt().coerceAtLeast(1)
        } else {
            sessionDurationSeconds
        }
        mutableIntStateOf(initial)
    }
    var isRunning by remember { mutableStateOf(true) }
    var isSessionDone by remember { mutableStateOf(false) }
    var isFlowMode by remember { mutableStateOf(false) }
    var bonusSeconds by remember { mutableIntStateOf(0) }

    var isHapticEnabled by remember { mutableStateOf(true) }
    var isPulseEnabled by remember { mutableStateOf(true) }
    var urgesResisted by remember { mutableIntStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }

    val startServiceWithEnd: (Long) -> Unit = { targetEnd ->
        preferences.saveActiveTimer(
            endTimestampMillis = targetEnd,
            totalSeconds = sessionDurationSeconds,
            taskName = displayTask
        )
        val serviceIntent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_START
            putExtra(TimerForegroundService.EXTRA_DURATION_SECONDS, sessionDurationSeconds)
            putExtra(TimerForegroundService.EXTRA_TASK_NAME, displayTask)
            putExtra(TimerForegroundService.EXTRA_END_TIMESTAMP, targetEnd)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    val stopServiceCleanly: () -> Unit = {
        DndHelper.restoreDnd(context, preferences)
        preferences.clearActiveTimer()
        val stopIntent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_STOP
        }
        runCatching { context.startService(stopIntent) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (isRunning && !isSessionDone && !isFlowMode) {
            startServiceWithEnd(endTimestampMillis)
        }
    }

    val handleBackAttempt = {
        if (isRunning && !isSessionDone) {
            showExitDialog = true
        } else {
            stopServiceCleanly()
            onBackHome()
        }
    }

    BackHandler(onBack = handleBackAttempt)

    // Sync initial foreground notification + widget on start (and request permission if opened via widget)
    LaunchedEffect(Unit) {
        if (isHapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        startServiceWithEnd(endTimestampMillis)
    }

    // Wall-clock accurate countdown (never drifts when locked or minimized)
    LaunchedEffect(isRunning, isSessionDone, isFlowMode, endTimestampMillis) {
        while (isRunning && !isSessionDone && !isFlowMode) {
            val remainingMs = endTimestampMillis - System.currentTimeMillis()
            if (remainingMs <= 0L) {
                remainingSeconds = 0
                isRunning = false
                isSessionDone = true
                if (isHapticEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                break
            } else {
                remainingSeconds = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                delay(250L)
            }
        }
    }

    LaunchedEffect(isRunning, isFlowMode) {
        while (isRunning && isFlowMode) {
            delay(1000L)
            bonusSeconds += 1
        }
    }

    val ringColor = if (isFlowMode) ElectricLime else colors.primary
    val targetProgress = when {
        isFlowMode -> 1f
        sessionDurationSeconds > 0 -> remainingSeconds.toFloat() / sessionDurationSeconds.toFloat()
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 300),
        label = "timerRingProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "breathingPulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseFraction"
    )

    val ringScale = if (isPulseEnabled && isRunning) {
        1f + 0.04f * pulseFraction
    } else {
        1f
    }

    val displayedTime = if (isFlowMode) {
        val m = bonusSeconds / 60
        val s = bonusSeconds % 60
        String.format(Locale.US, "+%02d:%02d", m, s)
    } else {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        String.format(Locale.US, "%02d:%02d", m, s)
    }

    val doneLabel = if (sessionDurationSeconds >= 60) {
        val mins = sessionDurationSeconds / 60
        if (isHinglish) "$mins min ho gaye" else "$mins mins done"
    } else {
        if (isHinglish) "Test ho gaya" else "Test done"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Top Bar + Task Name
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = handleBackAttempt) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.onSurfaceVariant
                    )
                }

                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (isFlowMode) ElectricLime.copy(alpha = 0.65f) else colors.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isFlowMode) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = flowTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = when {
                                isFlowMode -> "Flow mode"
                                isSessionDone -> "Done"
                                else -> "Focus"
                            },
                            color = if (isFlowMode) flowTextColor else colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = displayTask,
                color = colors.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimerToggleChip(
                    icon = if (isHapticEnabled) Icons.Rounded.Vibration else Icons.Rounded.NotificationsOff,
                    label = "Haptic",
                    active = isHapticEnabled,
                    activeColor = ringColor,
                    onClick = {
                        isHapticEnabled = !isHapticEnabled
                        if (isHapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )

                TimerToggleChip(
                    icon = if (isPulseEnabled) Icons.Rounded.Waves else Icons.Rounded.RadioButtonUnchecked,
                    label = "Pulse",
                    active = isPulseEnabled,
                    activeColor = ringColor,
                    onClick = { isPulseEnabled = !isPulseEnabled }
                )
            }
        }

        // Circular Ring with Subtle Breathing Scale + Halo Pulse
        Box(
            modifier = Modifier
                .size(292.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                val ringDiameter = 252.dp.toPx() - strokeWidth
                val centerOffset = Offset(size.width / 2f, size.height / 2f)

                if (isPulseEnabled && isRunning) {
                    val pulseRadius = (ringDiameter / 2f) + (8.dp.toPx() + 18.dp.toPx() * pulseFraction)
                    drawCircle(
                        color = ringColor.copy(alpha = 0.04f + 0.10f * pulseFraction),
                        radius = pulseRadius,
                        center = centerOffset
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = 0.14f * (1f - pulseFraction * 0.4f)),
                        radius = pulseRadius,
                        center = centerOffset,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                val topLeft = Offset(
                    centerOffset.x - ringDiameter / 2f,
                    centerOffset.y - ringDiameter / 2f
                )
                val arcSize = Size(ringDiameter, ringDiameter)

                drawArc(
                    color = colors.surfaceVariant,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayedTime,
                    color = if (isFlowMode) flowTextColor else colors.onBackground,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when {
                        isFlowMode -> "bonus time"
                        isSessionDone -> if (isHinglish) "ho gaya" else "done"
                        isRunning -> if (isHinglish) "baki hai" else "remaining"
                        else -> "paused"
                    },
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }

        // Bottom Controls / Completion Card
        if (isSessionDone && !isFlowMode) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isHinglish) {
                            "$doneLabel. Aage badhna hai ya wrap up?"
                        } else {
                            "$doneLabel. Keep going or wrap up?"
                        },
                        color = colors.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = {
                            stopServiceCleanly()
                            onFinishToVictory(0, urgesResisted)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Wrap up",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (isHapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            DndHelper.enableFocusDnd(context, preferences)
                            isFlowMode = true
                            isRunning = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricLime,
                            contentColor = Color(0xFF0D0D0D)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Keep going",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (urgesResisted > 0) ringColor.copy(alpha = 0.55f) else colors.outline
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            urgesResisted += 1
                            if (isHapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = if (urgesResisted > 0) ringColor else colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (urgesResisted > 0) {
                                "+1 Urge Resisted · $urgesResisted"
                            } else {
                                "+1 Urge Resisted"
                            },
                            color = if (urgesResisted > 0) colors.onSurface else colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                OutlinedButton(
                    onClick = {
                        val nextRunning = !isRunning
                        isRunning = nextRunning
                        if (!isFlowMode) {
                            if (nextRunning) {
                                val nextEnd = System.currentTimeMillis() + remainingSeconds * 1000L
                                endTimestampMillis = nextEnd
                                startServiceWithEnd(nextEnd)
                            } else {
                                stopServiceCleanly()
                            }
                        } else {
                            if (nextRunning) {
                                DndHelper.enableFocusDnd(context, preferences)
                            } else {
                                DndHelper.restoreDnd(context, preferences)
                            }
                        }
                        if (isHapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRunning) "Pause" else "Resume",
                        color = colors.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (isFlowMode) {
                    Button(
                        onClick = {
                            isRunning = false
                            stopServiceCleanly()
                            if (isHapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onFinishToVictory(bonusSeconds, urgesResisted)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricLime,
                            contentColor = Color(0xFF0D0D0D)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Finish",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = if (isHinglish) "Session rokna hai?" else "Stop current session?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = if (isHinglish) {
                        "Abhi ka time save nahi hoga."
                    } else {
                        "Your current progress won't be saved."
                    },
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        isRunning = false
                        stopServiceCleanly()
                        onBackHome()
                    }
                ) {
                    Text(
                        text = "Leave",
                        color = colors.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(
                        text = "Keep Going",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun TimerToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        color = if (active) activeColor.copy(alpha = 0.12f) else colors.surface,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (active) activeColor.copy(alpha = 0.55f) else colors.outline),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) colors.onSurface else colors.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (active) colors.onSurface else colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

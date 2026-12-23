package com.prince.bas5minute.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TourStepInfo(
    val title: String,
    val message: String,
    val targetBounds: Rect?
)

@Composable
fun AppTourOverlay(
    categoryBounds: Rect?,
    dialAndPresetsBounds: Rect?,
    startButtonBounds: Rect?,
    bottomBarBounds: Rect?,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var tooltipHeightPx by remember { mutableIntStateOf(0) }

    val steps = listOf(
        TourStepInfo(
            title = "Quick tasks",
            message = "Pick a quick task like Padhai, Coding, or Workout.",
            targetBounds = categoryBounds
        ),
        TourStepInfo(
            title = "Timer & presets",
            message = "Adjust your focus time (2, 5, or 10 mins).",
            targetBounds = dialAndPresetsBounds
        ),
        TourStepInfo(
            title = "Start Focus",
            message = "Tap here to begin your 5-minute session.",
            targetBounds = startButtonBounds
        ),
        TourStepInfo(
            title = "More tools",
            message = "Access your Schedule, Habit Chains, and Today's tasks here.",
            targetBounds = bottomBarBounds
        )
    )

    val step = steps[currentStepIndex]
    val padPx = with(density) { 8.dp.toPx() }
    val cornerPx = with(density) { 18.dp.toPx() }
    val strokePx = with(density) { 1.5.dp.toPx() }
    val gapPx = with(density) { 16.dp.toPx() }

    val targetRect = step.targetBounds?.let {
        Rect(
            left = (it.left - padPx).coerceAtLeast(0f),
            top = (it.top - padPx).coerceAtLeast(0f),
            right = (it.right + padPx).coerceAtMost(containerSize.width.toFloat().coerceAtLeast(it.right)),
            bottom = (it.bottom + padPx).coerceAtMost(containerSize.height.toFloat().coerceAtLeast(it.bottom))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {}
            )
    ) {
        // Dimmed backdrop with rounded cutout spotlight
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.76f))
            if (targetRect != null && targetRect.width > 0f && targetRect.height > 0f) {
                val topLeft = Offset(targetRect.left, targetRect.top)
                val rectSize = Size(targetRect.width, targetRect.height)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx)
                )
            }
        }

        // Compute tooltip placement (above target if target is in lower half, below otherwise)
        val isLowerHalf = targetRect != null && containerSize.height > 0 &&
            targetRect.center.y > containerSize.height * 0.55f

        val tooltipTopPx = when {
            targetRect == null || containerSize.height == 0 -> (containerSize.height / 2f)
            isLowerHalf -> (targetRect.top - gapPx - tooltipHeightPx).coerceAtLeast(with(density) { 48.dp.toPx() })
            else -> (targetRect.bottom + gapPx).coerceAtMost(
                (containerSize.height - tooltipHeightPx - with(density) { 32.dp.toPx() }).coerceAtLeast(0f)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer { translationY = tooltipTopPx }
                .onSizeChanged { tooltipHeightPx = it.height }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1A1A1A))
                    .border(1.dp, Color(0xFF303030), RoundedCornerShape(20.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = step.title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${currentStepIndex + 1} / ${steps.size}",
                        color = Color(0xFF888888),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = step.message,
                    color = Color(0xFFCCCCCC),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onFinish) {
                        Text(
                            text = "Skip",
                            color = Color(0xFF888888),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    TextButton(
                        onClick = {
                            if (currentStepIndex < steps.lastIndex) {
                                currentStepIndex += 1
                            } else {
                                onFinish()
                            }
                        }
                    ) {
                        Text(
                            text = if (currentStepIndex < steps.lastIndex) "Next" else "Done",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

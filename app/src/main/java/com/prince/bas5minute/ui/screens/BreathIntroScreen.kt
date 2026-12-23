package com.prince.bas5minute.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun BreathIntroScreen(
    isHinglish: Boolean,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    var secondsLeft by remember { mutableIntStateOf(5) }
    var expand by remember { mutableStateOf(false) }

    BackHandler(onBack = onCancel)

    LaunchedEffect(Unit) {
        expand = true
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft == 2) {
                expand = false
            }
        }
        onComplete()
    }

    val circleScale by animateFloatAsState(
        targetValue = if (expand) 1.25f else 0.78f,
        animationSpec = tween(durationMillis = 2500, easing = EaseInOutSine),
        label = "breathIntroScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.fillMaxWidth())

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(circleScale)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(circleScale * 0.92f)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.24f))
                )
                Text(
                    text = secondsLeft.coerceAtLeast(1).toString(),
                    color = colors.onBackground,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (isHinglish) {
                    "Ek gehri saans lo, phir shuru karo"
                } else {
                    "Take a deep breath, then begin"
                },
                color = colors.onBackground,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        TextButton(onClick = onComplete) {
            Text(
                text = "Skip",
                color = colors.onSurfaceVariant,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

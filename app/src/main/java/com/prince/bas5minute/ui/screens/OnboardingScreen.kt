package com.prince.bas5minute.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.bas5minute.ui.theme.EnergeticOrange
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    isHinglish: Boolean,
    onSelectLanguage: (Boolean) -> Unit,
    onFinish: (userName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = EnergeticOrange
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var nameInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Step Dots with Energetic Orange active indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { page ->
                val active = pagerState.currentPage == page
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(5.dp)
                        .width(if (active) 26.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) accent else Color(0xFF2E2E2E))
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> OnboardingPageWelcome(
                    name = nameInput,
                    onNameChange = { if (it.length <= 24) nameInput = it },
                    isHinglish = isHinglish,
                    accent = accent,
                    onSelectLanguage = onSelectLanguage
                )
                1 -> OnboardingPageFeatures(
                    isHinglish = isHinglish,
                    accent = accent
                )
                else -> OnboardingPageReady(
                    userName = nameInput.trim(),
                    isHinglish = isHinglish,
                    accent = accent
                )
            }
        }

        Button(
            onClick = {
                if (pagerState.currentPage < 2) {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                } else {
                    onFinish(nameInput.trim())
                }
            },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = if (pagerState.currentPage < 2) "Next" else "Get Started",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun OnboardingPageWelcome(
    name: String,
    onNameChange: (String) -> Unit,
    isHinglish: Boolean,
    accent: Color,
    onSelectLanguage: (Boolean) -> Unit
) {
    var isNameFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White)) { append("Welcome to\nBas ") }
                withStyle(SpanStyle(color = accent)) { append("5") }
                withStyle(SpanStyle(color = Color.White)) { append(" Minute") }
            },
            fontSize = 32.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.6).sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (isHinglish) {
                "Shuruat ko aasan banao."
            } else {
                "Make starting effortless."
            },
            color = Color(0xFF888888),
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

        TextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = {
                Text(
                    text = if (isHinglish) "Apna naam likho" else "Enter your name",
                    color = Color(0xFF666666)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF141414),
                unfocusedContainerColor = Color(0xFF141414),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isNameFocused = it.isFocused }
                .border(
                    width = if (isNameFocused) 1.5.dp else 1.dp,
                    color = if (isNameFocused) accent else Color(0xFF262626),
                    shape = RoundedCornerShape(16.dp)
                )
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Clean two-option Language Pill Toggle
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0xFF121212))
                .border(1.dp, Color(0xFF262626), CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OnboardingLanguageOption(
                label = "English",
                selected = !isHinglish,
                accent = accent,
                onClick = { onSelectLanguage(false) }
            )
            OnboardingLanguageOption(
                label = "Hinglish",
                selected = isHinglish,
                accent = accent,
                onClick = { onSelectLanguage(true) }
            )
        }
    }
}

@Composable
private fun OnboardingLanguageOption(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.5.dp, accent, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else Color(0xFF888888),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun OnboardingPageFeatures(
    isHinglish: Boolean,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = if (isHinglish) "Sab kuch ek jagah." else "Everything you need.",
            color = Color.White,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isHinglish) {
                "Simple, fast, aur bina kisi distraction ke."
            } else {
                "Built to be fast, calm, and distraction-free."
            },
            color = Color(0xFF888888),
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        FeatureBenefitRow(
            icon = Icons.Rounded.Timer,
            accent = accent,
            title = "5-Minute Focus Rule",
            description = if (isHinglish) {
                "Sirf 300 second se shuru karke procrastination todo."
            } else {
                "Beat procrastination by starting with just 300 seconds."
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        FeatureBenefitRow(
            icon = Icons.Rounded.LocalFireDepartment,
            accent = accent,
            title = "Daily Streaks & Flow Insights",
            description = if (isHinglish) {
                "Strong streaks banao, Golden Hour peaks aur developer ranks unlock karo."
            } else {
                "Build unstoppable streaks, track Golden Hour peaks, and unlock developer ranks."
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        FeatureBenefitRow(
            icon = Icons.Rounded.Link,
            accent = accent,
            title = "Smart Habit Chains & DND",
            description = if (isHinglish) {
                "Distractions mute karo aur tasks back-to-back chain karo."
            } else {
                "Auto-silence distractions and chain tasks back-to-back."
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        FeatureBenefitRow(
            icon = Icons.Rounded.Widgets,
            accent = accent,
            title = "Home Widget & 100% Offline",
            description = if (isHinglish) {
                "Instant home screen widget, zero ads, aur encrypted local JSON backup."
            } else {
                "Instant home screen widget, zero ads, and encrypted local JSON backup."
            }
        )
    }
}

@Composable
private fun FeatureBenefitRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = Color(0xFF999999),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun OnboardingPageReady(
    userName: String,
    isHinglish: Boolean,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = if (userName.isNotEmpty()) {
                if (isHinglish) "Ready, $userName?" else "You're all set, $userName."
            } else {
                "You're all set."
            },
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isHinglish) {
                "Apne pehle 5 minute ke liye tayyar?"
            } else {
                "Ready for your first 5 minutes?"
            },
            color = Color(0xFF888888),
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}

package com.prince.bas5minute.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prince.bas5minute.ui.theme.AccentPresets

const val DEVELOPER_NAME = "Your Name"
const val APP_VERSION = "1.0.0"

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    selectedAccentIndex: Int,
    useMaterialYou: Boolean,
    isHinglish: Boolean,
    isFastTestMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectAccentIndex: (Int) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onToggleFastTestMode: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val softSurface = colors.surfaceVariant.copy(alpha = 0.35f)
    val hairline = colors.outline.copy(alpha = 0.45f)
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = useMaterialYou && supportsDynamicColor

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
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
                text = "Settings",
                color = colors.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.size(48.dp))
        }

        // Preferences Section (Flat layout with hairline dividers)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Preferences",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        title = "Dark mode",
                        subtitle = if (isDarkMode) "AMOLED black " else "Light off-white ",
                        checked = isDarkMode,
                        onCheckedChange = onToggleDarkMode
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    SettingsToggleRow(
                        title = "Hinglish",
                        subtitle = if (isHinglish) "Hinglish text enabled" else "English text enabled",
                        checked = isHinglish,
                        onCheckedChange = onToggleLanguage
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    SettingsToggleRow(
                        title = "10-second test",
                        subtitle = "Use a 10s timer instead of 5 mins",
                        checked = isFastTestMode,
                        onCheckedChange = onToggleFastTestMode
                    )
                }
            }
        }

        // App Color Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Theme",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        title = "Material You",
                        subtitle = if (supportsDynamicColor) {
                            "Match phone wallpaper"
                        } else {
                            "Requires Android 12+"
                        },
                        checked = dynamicActive,
                        enabled = supportsDynamicColor,
                        onCheckedChange = onToggleMaterialYou
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                            .alpha(if (dynamicActive) 0.35f else 1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val activePreset = AccentPresets[selectedAccentIndex.coerceIn(0, AccentPresets.lastIndex)]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Accent color",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (dynamicActive) "Wallpaper" else activePreset.name,
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentPresets.forEachIndexed { index, preset ->
                                val isSelected = !dynamicActive && index == selectedAccentIndex
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.dp,
                                                    color = colors.onSurface,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(if (isSelected) 4.dp else 2.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .clickable(enabled = !dynamicActive) {
                                            onSelectAccentIndex(index)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = preset.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // About Section (Clean flat layout)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "About",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bas 5 Minute",
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v$APP_VERSION",
                        color = colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = if (isHinglish) {
                        "Kisi bhi mushkil kaam ko sirf 5 minute do. Shuruat hi sabse bada hurdle hota hai uske baad aage badhna aasan ho jaata hai."
                    } else {
                        "Commit to just 5 minutes on a task you keep postponing. Starting is the main hurdle continuing usually feels much easier."
                    },
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                HorizontalDivider(thickness = 1.dp, color = hairline)

                AboutInfoRow(label = "App", value = "Bas 5 Minute")
                AboutInfoRow(label = "Version", value = APP_VERSION)
                AboutInfoRow(label = "Developer", value = DEVELOPER_NAME)
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.onSurfaceVariant,
                fontSize = 12.sp
            )
        }

        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceVariant,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colors.onSurfaceVariant,
            fontSize = 14.sp
        )
        Text(
            text = value,
            color = colors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

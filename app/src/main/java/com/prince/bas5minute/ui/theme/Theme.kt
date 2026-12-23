package com.prince.bas5minute.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun Bas5MinuteTheme(
    darkTheme: Boolean = true,
    accentIndex: Int = 0,
    useMaterialYou: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val safeIndex = accentIndex.coerceIn(0, AccentPresets.lastIndex)
    val selectedPrimary = AccentPresets[safeIndex].color
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = if (useMaterialYou && dynamicSupported) {
        val dynamicScheme = if (darkTheme) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
        if (darkTheme) {
            dynamicScheme.copy(
                background = DarkBackground,
                onBackground = DarkTextPrimary,
                surface = DarkCardSurface,
                onSurface = DarkTextPrimary,
                surfaceVariant = DarkChipSurface,
                onSurfaceVariant = DarkTextSecondary,
                outline = DarkBorder
            )
        } else {
            dynamicScheme.copy(
                background = LightBackground,
                onBackground = LightTextPrimary,
                surface = LightCardSurface,
                onSurface = LightTextPrimary,
                surfaceVariant = LightChipSurface,
                onSurfaceVariant = LightTextSecondary,
                outline = LightBorder
            )
        }
    } else if (darkTheme) {
        darkColorScheme(
            primary = selectedPrimary,
            onPrimary = Color.White,
            secondary = ElectricLime,
            onSecondary = Color(0xFF000000),
            background = DarkBackground,
            onBackground = DarkTextPrimary,
            surface = DarkCardSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkChipSurface,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkBorder
        )
    } else {
        lightColorScheme(
            primary = selectedPrimary,
            onPrimary = Color.White,
            secondary = ElectricLime,
            onSecondary = Color(0xFF0D0D0D),
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightCardSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightChipSurface,
            onSurfaceVariant = LightTextSecondary,
            outline = LightBorder
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

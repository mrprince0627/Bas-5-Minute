package com.prince.bas5minute.ui.theme

import androidx.compose.ui.graphics.Color

data class AccentPreset(
    val name: String,
    val color: Color
)

val AccentPresets = listOf(
    AccentPreset("Energetic Orange", Color(0xFFFF6B00)),
    AccentPreset("Electric Blue", Color(0xFF2979FF)),
    AccentPreset("Emerald Mint", Color(0xFF00C853)),
    AccentPreset("Royal Violet", Color(0xFF7C4DFF)),
    AccentPreset("Crimson Rose", Color(0xFFFF1744))
)

// Shared accents
val EnergeticOrange = AccentPresets[0].color
val ElectricLime = Color(0xFFC6FF00)
val ElectricLimeOnLight = Color(0xFF5A7A00)

// Dark Mode (Pure AMOLED Pitch Black + Elevated Dark Charcoal Cards)
val DarkBackground = Color(0xFF000000)
val DarkCardSurface = Color(0xFF141414)
val DarkChipSurface = Color(0xFF1E1E1E)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFA3A3A3)
val DarkBorder = Color(0xFF282828)

// Light Mode (Clean Off-White)
val LightBackground = Color(0xFFF8F9FA)
val LightCardSurface = Color(0xFFFFFFFF)
val LightChipSurface = Color(0xFFEEF0F3)
val LightTextPrimary = Color(0xFF111111)
val LightTextSecondary = Color(0xFF5F6368)
val LightBorder = Color(0xFFE0E3E7)

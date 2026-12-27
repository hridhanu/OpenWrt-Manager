package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core BoseTech Deep Navy Dark Tokens
val DeepNavy = Color(0xFF0A192F)
val MidnightNavy = Color(0xFF071222)
val SlateNavy = Color(0xFF0F233F)
val SteelBlue = Color(0xFF17345C)
val MutedSlate = Color(0xFF1E3A5F)
val ElectricCyan = Color(0xFF32D6EC)
val IceWhite = Color(0xFFE6F4F8)
val MutedSteel = Color(0xFF7F9BB2)
val SoftSteelText = Color(0xFF9FB6CA)

// Semantic Status Tokens
val SoftEmerald = Color(0xFF2ECC71)
val WarmAmber = Color(0xFFF5A623)
val SoftCoral = Color(0xFFFF5C5C)
val SoftViolet = Color(0xFFA78BFA)
val SkyBlueLink = Color(0xFF38BDF8)

// Ice Light Tokens (for Theme toggle)
val LightCanvas = Color(0xFFF0F5FA)
val LightBar = Color(0xFFE3EDF6)
val LightCard = Color(0xFFFFFFFF)
val LightPill = Color(0xFFEAF2F8)
val LightBorder = Color(0xFFC5D7E8)
val LightAccent = Color(0xFF008AA1)
val LightTextPrimary = Color(0xFF091B30)
val LightTextSecondary = Color(0xFF4B657E)
val LightEmerald = Color(0xFF189A52)
val LightAmber = Color(0xFFC97A00)
val LightCoral = Color(0xFFD93838)

@Immutable
data class BoseTechPalette(
    val isDark: Boolean,
    val canvas: Color,
    val bar: Color,
    val card: Color,
    val pill: Color,
    val inputBg: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentTint: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val online: Color,
    val warning: Color,
    val danger: Color,
    val band6G: Color,
    val linkNodes: Color
)

val DarkBoseTechPalette = BoseTechPalette(
    isDark = true,
    canvas = DeepNavy,
    bar = MidnightNavy,
    card = SlateNavy,
    pill = SteelBlue,
    inputBg = MidnightNavy,
    border = MutedSlate,
    accent = ElectricCyan,
    onAccent = Color(0xFF061322),
    accentTint = ElectricCyan.copy(alpha = 0.14f),
    textPrimary = IceWhite,
    textSecondary = SoftSteelText,
    textMuted = MutedSteel,
    online = SoftEmerald,
    warning = WarmAmber,
    danger = SoftCoral,
    band6G = SoftViolet,
    linkNodes = SkyBlueLink
)

val LightBoseTechPalette = BoseTechPalette(
    isDark = false,
    canvas = LightCanvas,
    bar = LightBar,
    card = LightCard,
    pill = LightPill,
    inputBg = Color(0xFFF6F9FC),
    border = LightBorder,
    accent = LightAccent,
    onAccent = Color.White,
    accentTint = LightAccent.copy(alpha = 0.12f),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = Color(0xFF617B94),
    online = LightEmerald,
    warning = LightAmber,
    danger = LightCoral,
    band6G = Color(0xFF6D4CC2),
    linkNodes = Color(0xFF0284C7)
)

val LocalBoseTechPalette = staticCompositionLocalOf { DarkBoseTechPalette }

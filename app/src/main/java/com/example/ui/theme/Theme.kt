package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BoseTechDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DarkBoseTechPalette.onAccent,
    primaryContainer = SteelBlue,
    onPrimaryContainer = IceWhite,
    secondary = SoftEmerald,
    onSecondary = DarkBoseTechPalette.onAccent,
    tertiary = WarmAmber,
    onTertiary = DarkBoseTechPalette.onAccent,
    background = DeepNavy,
    onBackground = IceWhite,
    surface = SlateNavy,
    onSurface = IceWhite,
    surfaceVariant = SteelBlue,
    onSurfaceVariant = SoftSteelText,
    outline = MutedSlate,
    outlineVariant = MutedSlate,
    error = SoftCoral,
    onError = DarkBoseTechPalette.onAccent
)

private val BoseTechLightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightBoseTechPalette.onAccent,
    primaryContainer = LightPill,
    onPrimaryContainer = LightTextPrimary,
    secondary = LightEmerald,
    onSecondary = LightBoseTechPalette.onAccent,
    tertiary = LightAmber,
    onTertiary = LightBoseTechPalette.onAccent,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightPill,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = LightCoral,
    onError = LightBoseTechPalette.onAccent
)

val BoseTechShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

object BoseTechThemeTokens {
    val palette: BoseTechPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalBoseTechPalette.current
}

@Composable
fun BoseTechTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkBoseTechPalette else LightBoseTechPalette
    val colorScheme = if (darkTheme) BoseTechDarkColorScheme else BoseTechLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalBoseTechPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BoseTechTypography,
            shapes = BoseTechShapes,
            content = content
        )
    }
}

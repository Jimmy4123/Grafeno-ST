package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalArcticTheme = staticCompositionLocalOf { ThemePreset.CRISTAL_ARTICO }

@Composable
fun KoriAnimeTheme(
    preset: ThemePreset = ThemePreset.CRISTAL_ARTICO,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = preset.primaryAccent,
        onPrimary = preset.onPrimaryAccent,
        primaryContainer = preset.activePillBg,
        onPrimaryContainer = preset.primaryAccent,
        secondary = preset.primaryAccent,
        onSecondary = preset.onPrimaryAccent,
        background = preset.bgBottom,
        onBackground = KoriPalette.TextPrimary,
        surface = preset.glassSurface,
        onSurface = KoriPalette.TextPrimary,
        surfaceVariant = preset.glassSurfaceElevated,
        onSurfaceVariant = KoriPalette.TextSecondary,
        outline = preset.glassBorder,
        outlineVariant = KoriPalette.DividerSubtle,
        error = KoriPalette.ErrorRed,
    )

    CompositionLocalProvider(LocalArcticTheme provides preset) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KoriTypography,
            content = content,
        )
    }
}

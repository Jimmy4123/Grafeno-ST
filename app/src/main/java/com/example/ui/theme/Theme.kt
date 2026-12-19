package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

private fun buildDesignTokens(
    selection: ThemeSelection,
    isDark: Boolean,
): AppDesignTokens = AppDesignTokens(
    selection = selection,
    isDark = isDark,
    colors = colorTokensFor(selection.style, isDark),
    shapes = shapeTokensFor(selection.style),
    elevation = elevationTokensFor(selection.style),
    motion = motionTokensForStyle(selection.style),
    typography = typographyForStyle(selection.style),
)

private val DefaultDarkTokens = buildDesignTokens(ThemeSelection.DEFAULT, isDark = true)

val LocalAppDesign = staticCompositionLocalOf { DefaultDarkTokens }

/**
 * Alias synchronized with [LocalAppDesign] so existing screens seamlessly
 * pick up colors, borders, and surfaces for all 3 styles and Light/Dark modes.
 */
val LocalArcticTheme = LocalAppDesign

@Composable
fun resolveIsDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun KoriAnimeTheme(
    selection: ThemeSelection = ThemeSelection.DEFAULT,
    content: @Composable () -> Unit,
) {
    val isDark = resolveIsDark(selection.mode)
    val tokens = remember(selection, isDark) {
        buildDesignTokens(selection = selection, isDark = isDark)
    }
    val c = tokens.colors
    val colorScheme = remember(tokens) {
        if (isDark) {
            darkColorScheme(
                primary = c.primaryAccent,
                onPrimary = c.onPrimaryAccent,
                primaryContainer = c.activePillBg,
                onPrimaryContainer = c.textPrimary,
                secondary = c.secondaryAccent,
                onSecondary = c.onSecondaryAccent,
                secondaryContainer = c.surfaceContainerHigh,
                onSecondaryContainer = c.textPrimary,
                background = c.bgBottom,
                onBackground = c.textPrimary,
                surface = c.surface,
                onSurface = c.textPrimary,
                surfaceVariant = c.surfaceElevated,
                onSurfaceVariant = c.textSecondary,
                surfaceContainerLowest = c.bgBottom,
                surfaceContainerLow = c.surfaceContainerLow,
                surfaceContainer = c.surface,
                surfaceContainerHigh = c.surfaceContainerHigh,
                surfaceContainerHighest = c.surfaceElevated,
                outline = c.border,
                outlineVariant = c.dividerSubtle,
                error = c.errorRed,
                scrim = c.scrimOverlay,
            )
        } else {
            lightColorScheme(
                primary = c.primaryAccent,
                onPrimary = c.onPrimaryAccent,
                primaryContainer = c.activePillBg,
                onPrimaryContainer = c.textPrimary,
                secondary = c.secondaryAccent,
                onSecondary = c.onSecondaryAccent,
                secondaryContainer = c.surfaceContainerHigh,
                onSecondaryContainer = c.textPrimary,
                background = c.bgBottom,
                onBackground = c.textPrimary,
                surface = c.surface,
                onSurface = c.textPrimary,
                surfaceVariant = c.surfaceElevated,
                onSurfaceVariant = c.textSecondary,
                surfaceContainerLowest = c.bgBottom,
                surfaceContainerLow = c.surfaceContainerLow,
                surfaceContainer = c.surface,
                surfaceContainerHigh = c.surfaceContainerHigh,
                surfaceContainerHighest = c.surfaceElevated,
                outline = c.border,
                outlineVariant = c.dividerSubtle,
                error = c.errorRed,
                scrim = c.scrimOverlay,
            )
        }
    }
    val shapes = remember(tokens.shapes) {
        Shapes(
            extraSmall = tokens.shapes.badge,
            small = tokens.shapes.input,
            medium = tokens.shapes.cardCompact,
            large = tokens.shapes.card,
            extraLarge = tokens.shapes.panel,
        )
    }

    CompositionLocalProvider(
        LocalAppDesign provides tokens,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tokens.typography,
            shapes = shapes,
            content = content,
        )
    }
}

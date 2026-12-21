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
import com.example.core.device.rememberPrefersReducedMotion

fun buildDesignTokens(
    selection: ThemeSelection,
    isDark: Boolean,
    reducedMotion: Boolean = false,
): AppDesignTokens {
    val palette = selection.resolvedPalette()
    return AppDesignTokens(
        selection = selection.copy(paletteId = palette.id),
        palette = palette,
        isDark = isDark,
        reducedMotion = reducedMotion,
        colors = colorTokensFor(style = selection.style, isDark = isDark, palette = palette),
        shapes = shapeTokensFor(selection.style),
        elevation = elevationTokensFor(selection.style),
        motion = motionTokensForStyle(selection.style, reducedMotion = reducedMotion),
        typography = typographyForStyle(selection.style),
    )
}

private val DefaultDarkTokens = buildDesignTokens(ThemeSelection.DEFAULT, isDark = true)

val LocalAppDesign = staticCompositionLocalOf { DefaultDarkTokens }

/**
 * Alias synchronized with [LocalAppDesign] so existing screens seamlessly
 * pick up colors, borders, palettes, and surfaces for all 3 styles and Light/Dark modes.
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
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val isDark = resolveIsDark(selection.mode)
    // Single root ContentObserver for system "Remove animations" setting — shared via LocalAppDesign.
    val systemReducedMotion = rememberPrefersReducedMotion()
    val reducedMotion = reducedMotionOverride ?: systemReducedMotion

    val tokens = remember(selection, isDark, reducedMotion) {
        buildDesignTokens(
            selection = selection,
            isDark = isDark,
            reducedMotion = reducedMotion,
        )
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
                onError = c.onError,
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
                onError = c.onError,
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

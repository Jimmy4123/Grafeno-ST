package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Dynamic semantic color facade backed by the active [AppDesignTokens].
 * Reading any property inside a Composable automatically adapts to the active
 * visual style (Glassmorphism, Neobrutalism, Material Design 3) and luminance
 * mode (Light, Dark, System) with verified contrast.
 */
object KoriPalette {
    val TextPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.textPrimary

    val TextSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.textSecondary

    val TextMuted: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.textMuted

    val DividerSubtle: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.dividerSubtle

    val FloatingGlassTint: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.floatingGlassTint

    val FloatingGlassChipBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.floatingGlassChipBg

    val FloatingGlassBorderTop: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.floatingGlassBorderTop

    val FloatingGlassBorderBottom: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.floatingGlassBorderBottom

    val BadgeCyan: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgeCyan

    val BadgePurple: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgePurple

    val BadgeAmber: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgeAmber

    val BadgeBlue: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgeBlue

    val BadgeEmerald: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgeEmerald

    val BadgeViolet: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgeViolet

    val BadgeTeal: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.badgeTeal

    val ErrorRed: Color
        @Composable @ReadOnlyComposable get() = LocalAppDesign.current.colors.errorRed
}

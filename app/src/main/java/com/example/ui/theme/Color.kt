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

    /** Elevated translucent glass fill for pills/buttons floating over media artwork. */
    val MediaOverlaySurface: Color
        @Composable @ReadOnlyComposable get() {
            val tokens = LocalAppDesign.current
            return if (tokens.isDark) {
                Color(0xC2091824)
            } else {
                tokens.colors.surfaceElevated.copy(alpha = 0.90f)
            }
        }

    /** Slightly lighter translucent glass fill for secondary media controls. */
    val MediaOverlaySurfaceSubtle: Color
        @Composable @ReadOnlyComposable get() {
            val tokens = LocalAppDesign.current
            return if (tokens.isDark) {
                Color(0x88091824)
            } else {
                tokens.colors.surfaceElevated.copy(alpha = 0.80f)
            }
        }

    /** Crisp hairline rim for glass controls floating over artwork across light and dark modes. */
    val MediaOverlayBorder: Color
        @Composable @ReadOnlyComposable get() {
            val tokens = LocalAppDesign.current
            return if (tokens.isDark || tokens.style == AppVisualStyle.NEOBRUTALISM) {
                tokens.colors.border
            } else {
                tokens.colors.borderStrong.copy(alpha = 0.28f)
            }
        }

    /** Subtle dimming wash over episode/video thumbnails behind a play indicator. */
    val MediaPlayScrim: Color
        @Composable @ReadOnlyComposable get() {
            val tokens = LocalAppDesign.current
            return if (tokens.isDark) {
                Color(0x55040B12)
            } else {
                Color(0x22040B12)
            }
        }

    /** High-contrast accent ink safe for text and icons on plain light/dark surfaces. */
    val AccentText: Color
        @Composable @ReadOnlyComposable get() {
            val tokens = LocalAppDesign.current
            return if (tokens.style == AppVisualStyle.NEOBRUTALISM && !tokens.isDark) {
                Color(0xFF7A5200)
            } else {
                tokens.colors.primaryAccent
            }
        }

    /** High-contrast foreground color safe on top of activePillBg containers. */
    val OnActivePill: Color
        @Composable @ReadOnlyComposable get() {
            val tokens = LocalAppDesign.current
            return if (tokens.style == AppVisualStyle.NEOBRUTALISM && !tokens.isDark) {
                tokens.colors.onPrimaryAccent
            } else {
                tokens.colors.primaryAccent
            }
        }
}

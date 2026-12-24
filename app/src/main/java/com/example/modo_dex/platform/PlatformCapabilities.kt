package com.example.modo_dex.platform

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.modo_dex.core.DexProfile

/**
 * Explicit capability and spacing contract distinguishing TV (10ft),
 * DeX/Desktop, and compact landscape profiles.
 */
data class PlatformCapabilities(
    val profile: DexProfile,
    val overscanHorizontal: Dp,
    val overscanVertical: Dp,
    val allowForcedOrientation: Boolean,
    val enableHoverFeedback: Boolean,
    val enableHoldToUnlock: Boolean,
    val preferDpadInitialFocus: Boolean,
    val useTenFootScale: Boolean,
    val recommendedSideRailWidth: Dp,
) {
    companion object {
        fun forProfile(profile: DexProfile): PlatformCapabilities = when (profile) {
            DexProfile.TV_10FT -> PlatformCapabilities(
                profile = profile,
                overscanHorizontal = 48.dp,
                overscanVertical = 27.dp,
                allowForcedOrientation = false,
                enableHoverFeedback = false,
                enableHoldToUnlock = false,
                preferDpadInitialFocus = true,
                useTenFootScale = true,
                recommendedSideRailWidth = 96.dp,
            )

            DexProfile.DEX_DESKTOP -> PlatformCapabilities(
                profile = profile,
                overscanHorizontal = 20.dp,
                overscanVertical = 16.dp,
                allowForcedOrientation = false,
                enableHoverFeedback = true,
                enableHoldToUnlock = false,
                preferDpadInitialFocus = false,
                useTenFootScale = false,
                recommendedSideRailWidth = 84.dp,
            )

            DexProfile.LANDSCAPE_COMPACT -> PlatformCapabilities(
                profile = profile,
                overscanHorizontal = 16.dp,
                overscanVertical = 12.dp,
                allowForcedOrientation = false,
                enableHoverFeedback = false,
                enableHoldToUnlock = true,
                preferDpadInitialFocus = false,
                useTenFootScale = false,
                recommendedSideRailWidth = 76.dp,
            )
        }
    }
}

package com.example.modo_dex.platform

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.modo_dex.core.DexProfile

/**
 * Dynamic layout metrics computed from available container width (never hardcoded display pixels)
 * so free-form DeX resizing, foldables, and TV screens adapt cleanly.
 */
data class DexWindowMetrics(
    val gridColumns: Int,
    val cardSpacing: Dp,
    val sectionSpacing: Dp,
    val heroHeight: Dp,
    val contentMaxWidth: Dp,
    val sidePanelWidthFraction: Float,
) {
    companion object {
        fun compute(
            availableWidthDp: Int,
            availableHeightDp: Int,
            profile: DexProfile,
        ): DexWindowMetrics {
            val cols = when (profile) {
                DexProfile.TV_10FT -> when {
                    availableWidthDp >= 1200 -> 5
                    availableWidthDp >= 900 -> 4
                    else -> 3
                }

                DexProfile.DEX_DESKTOP -> when {
                    availableWidthDp >= 1440 -> 6
                    availableWidthDp >= 1024 -> 5
                    availableWidthDp >= 720 -> 4
                    else -> 3
                }

                DexProfile.LANDSCAPE_COMPACT -> when {
                    availableWidthDp >= 780 -> 4
                    else -> 3
                }
            }

            val heroHeight = when (profile) {
                DexProfile.TV_10FT -> (availableHeightDp * 0.56f).coerceIn(260f, 380f).dp
                DexProfile.DEX_DESKTOP -> (availableHeightDp * 0.50f).coerceIn(250f, 390f).dp
                DexProfile.LANDSCAPE_COMPACT -> (availableHeightDp * 0.62f).coerceIn(210f, 290f).dp
            }

            val panelFraction = when (profile) {
                DexProfile.TV_10FT -> 0.36f
                DexProfile.DEX_DESKTOP -> 0.34f
                DexProfile.LANDSCAPE_COMPACT -> 0.42f
            }

            return DexWindowMetrics(
                gridColumns = cols,
                cardSpacing = if (profile == DexProfile.TV_10FT) 16.dp else 14.dp,
                sectionSpacing = if (profile == DexProfile.TV_10FT) 28.dp else 22.dp,
                heroHeight = heroHeight,
                contentMaxWidth = 1480.dp,
                sidePanelWidthFraction = panelFraction,
            )
        }
    }
}

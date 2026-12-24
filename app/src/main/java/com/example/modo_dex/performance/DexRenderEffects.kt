package com.example.modo_dex.performance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.modo_dex.core.DexEffectsMode
import com.example.modo_dex.core.DexProfile
import com.example.ui.theme.AppDesignTokens

/**
 * Provides the active [DexPerformanceBudget] across Modo DEX UI trees without
 * querying ActivityManager repeatedly during composition or scroll.
 */
val LocalDexBudget = staticCompositionLocalOf {
    DexPerformancePolicy.resolve(
        profile = DexProfile.TV_10FT,
        deviceTier = com.example.core.device.DeviceTier.LOW,
        isLowRamDevice = false,
        effectsMode = DexEffectsMode.AUTO,
        prefersReducedMotion = false,
    )
}

/**
 * Resolves a translucent panel background respecting Grafeno ST visual identity
 * while avoiding expensive realtime GPU blur on constrained TV hardware.
 */
@Composable
fun dexGlassSurfaceColor(
    tokens: AppDesignTokens,
    elevated: Boolean = false,
    budget: DexPerformanceBudget = LocalDexBudget.current,
): Color {
    val base = if (elevated) tokens.colors.surfaceElevated else tokens.colors.surface
    return if (budget.allowOpticalBlur) {
        base
    } else {
        val fallbackBg = if (elevated) tokens.colors.surfaceContainerHigh else tokens.colors.bgMid
        fallbackBg.copy(alpha = budget.surfaceAlphaFallback)
    }
}

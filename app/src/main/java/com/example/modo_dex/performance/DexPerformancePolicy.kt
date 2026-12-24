package com.example.modo_dex.performance

import com.example.core.device.DeviceTier
import com.example.modo_dex.core.DexEffectsMode
import com.example.modo_dex.core.DexProfile

/**
 * Coarse performance tier tailored for TV / DeX / landscape runtime budgets.
 */
enum class DexPerformanceTier {
    TV_LOW,
    TV_STANDARD,
    DESKTOP_STANDARD,
    DESKTOP_HIGH,
}

/**
 * Immutable rendering and media budget for Modo DEX screens.
 */
data class DexPerformanceBudget(
    val tier: DexPerformanceTier,
    val allowOpticalBlur: Boolean,
    val allowFocusScaleAnimation: Boolean,
    val animationDurationMs: Int,
    val allowInfiniteDecorativeMotion: Boolean,
    val coilCrossfadeMs: Int,
    val coilAllowRgb565: Boolean,
    val maxVideoWidthPx: Int?,
    val maxVideoHeightPx: Int?,
    val exoMinBufferMs: Int,
    val exoMaxBufferMs: Int,
    val exoBufferForPlaybackMs: Int,
    val exoBufferForPlaybackAfterRebufferMs: Int,
    val dpadSeekDebounceMs: Long,
    val surfaceAlphaFallback: Float,
)

/**
 * Pure policy mapping device capability + profile + user preference into concrete budgets.
 */
object DexPerformancePolicy {
    fun resolve(
        profile: DexProfile,
        deviceTier: DeviceTier,
        isLowRamDevice: Boolean,
        effectsMode: DexEffectsMode,
        prefersReducedMotion: Boolean,
    ): DexPerformanceBudget {
        val perfTier = when (profile) {
            DexProfile.TV_10FT -> if (isLowRamDevice || deviceTier == DeviceTier.LOW) {
                DexPerformanceTier.TV_LOW
            } else {
                DexPerformanceTier.TV_STANDARD
            }

            DexProfile.DEX_DESKTOP,
            DexProfile.LANDSCAPE_COMPACT,
            -> when {
                isLowRamDevice || deviceTier == DeviceTier.LOW -> DexPerformanceTier.TV_LOW
                deviceTier == DeviceTier.HIGH -> DexPerformanceTier.DESKTOP_HIGH
                else -> DexPerformanceTier.DESKTOP_STANDARD
            }
        }

        val allowBlurByTier = when (perfTier) {
            DexPerformanceTier.TV_LOW,
            DexPerformanceTier.TV_STANDARD,
            -> false

            DexPerformanceTier.DESKTOP_STANDARD,
            DexPerformanceTier.DESKTOP_HIGH,
            -> true
        }

        val allowOpticalBlur = when (effectsMode) {
            DexEffectsMode.PERFORMANCE -> false
            DexEffectsMode.STANDARD -> perfTier != DexPerformanceTier.TV_LOW
            DexEffectsMode.AUTO -> allowBlurByTier
        }

        val disableMotion = prefersReducedMotion || perfTier == DexPerformanceTier.TV_LOW
        val animDuration = when {
            disableMotion -> 0
            effectsMode == DexEffectsMode.PERFORMANCE -> 110
            perfTier == DexPerformanceTier.TV_STANDARD -> 160
            else -> 190
        }

        return when (perfTier) {
            DexPerformanceTier.TV_LOW -> DexPerformanceBudget(
                tier = perfTier,
                allowOpticalBlur = false,
                allowFocusScaleAnimation = !prefersReducedMotion && false,
                animationDurationMs = animDuration,
                allowInfiniteDecorativeMotion = false,
                coilCrossfadeMs = 0,
                coilAllowRgb565 = true,
                maxVideoWidthPx = 1280,
                maxVideoHeightPx = 720,
                exoMinBufferMs = 15_000,
                exoMaxBufferMs = 30_000,
                exoBufferForPlaybackMs = 2_000,
                exoBufferForPlaybackAfterRebufferMs = 4_000,
                dpadSeekDebounceMs = 300L,
                surfaceAlphaFallback = 0.94f,
            )

            DexPerformanceTier.TV_STANDARD -> DexPerformanceBudget(
                tier = perfTier,
                allowOpticalBlur = allowOpticalBlur,
                allowFocusScaleAnimation = !prefersReducedMotion,
                animationDurationMs = animDuration,
                allowInfiniteDecorativeMotion = false,
                coilCrossfadeMs = if (prefersReducedMotion) 0 else 110,
                coilAllowRgb565 = true,
                maxVideoWidthPx = if (isLowRamDevice) 1280 else null,
                maxVideoHeightPx = if (isLowRamDevice) 720 else null,
                exoMinBufferMs = 20_000,
                exoMaxBufferMs = 45_000,
                exoBufferForPlaybackMs = 2_500,
                exoBufferForPlaybackAfterRebufferMs = 4_500,
                dpadSeekDebounceMs = 300L,
                surfaceAlphaFallback = 0.91f,
            )

            DexPerformanceTier.DESKTOP_STANDARD -> DexPerformanceBudget(
                tier = perfTier,
                allowOpticalBlur = allowOpticalBlur,
                allowFocusScaleAnimation = !prefersReducedMotion,
                animationDurationMs = animDuration,
                allowInfiniteDecorativeMotion = !prefersReducedMotion,
                coilCrossfadeMs = if (prefersReducedMotion) 0 else 140,
                coilAllowRgb565 = false,
                maxVideoWidthPx = null,
                maxVideoHeightPx = null,
                exoMinBufferMs = 25_000,
                exoMaxBufferMs = 50_000,
                exoBufferForPlaybackMs = 2_500,
                exoBufferForPlaybackAfterRebufferMs = 5_000,
                dpadSeekDebounceMs = 300L,
                surfaceAlphaFallback = 0.88f,
            )

            DexPerformanceTier.DESKTOP_HIGH -> DexPerformanceBudget(
                tier = perfTier,
                allowOpticalBlur = allowOpticalBlur,
                allowFocusScaleAnimation = !prefersReducedMotion,
                animationDurationMs = animDuration,
                allowInfiniteDecorativeMotion = !prefersReducedMotion,
                coilCrossfadeMs = if (prefersReducedMotion) 0 else 180,
                coilAllowRgb565 = false,
                maxVideoWidthPx = null,
                maxVideoHeightPx = null,
                exoMinBufferMs = 30_000,
                exoMaxBufferMs = 65_000,
                exoBufferForPlaybackMs = 2_500,
                exoBufferForPlaybackAfterRebufferMs = 5_000,
                dpadSeekDebounceMs = 300L,
                surfaceAlphaFallback = 0.86f,
            )
        }
    }
}

package com.example.modo_dex

import com.example.core.device.DeviceTier
import com.example.modo_dex.core.DexEffectsMode
import com.example.modo_dex.core.DexProfile
import com.example.modo_dex.performance.DexPerformancePolicy
import com.example.modo_dex.performance.DexPerformanceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DexPerformancePolicyTest {
    @Test
    fun `low RAM TV disables blur, caps video at 720p, and zeros animation duration`() {
        val budget = DexPerformancePolicy.resolve(
            profile = DexProfile.TV_10FT,
            deviceTier = DeviceTier.LOW,
            isLowRamDevice = true,
            effectsMode = DexEffectsMode.AUTO,
            prefersReducedMotion = false,
        )
        assertEquals(DexPerformanceTier.TV_LOW, budget.tier)
        assertFalse(budget.allowOpticalBlur)
        assertFalse(budget.allowFocusScaleAnimation)
        assertFalse(budget.allowInfiniteDecorativeMotion)
        assertEquals(0, budget.animationDurationMs)
        assertEquals(0, budget.coilCrossfadeMs)
        assertTrue(budget.coilAllowRgb565)
        assertEquals(1280, budget.maxVideoWidthPx)
        assertEquals(720, budget.maxVideoHeightPx)
    }

    @Test
    fun `high-end DeX desktop keeps optical blur and uncapped video`() {
        val budget = DexPerformancePolicy.resolve(
            profile = DexProfile.DEX_DESKTOP,
            deviceTier = DeviceTier.HIGH,
            isLowRamDevice = false,
            effectsMode = DexEffectsMode.AUTO,
            prefersReducedMotion = false,
        )
        assertEquals(DexPerformanceTier.DESKTOP_HIGH, budget.tier)
        assertTrue(budget.allowOpticalBlur)
        assertNull(budget.maxVideoHeightPx)
        assertEquals(300L, budget.dpadSeekDebounceMs)
    }
}

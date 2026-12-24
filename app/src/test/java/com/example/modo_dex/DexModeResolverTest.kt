package com.example.modo_dex

import com.example.modo_dex.core.DexActivationReason
import com.example.modo_dex.core.DexLandscapePolicy
import com.example.modo_dex.core.DexManualPolicy
import com.example.modo_dex.core.DexModeConfig
import com.example.modo_dex.core.DexModeResolver
import com.example.modo_dex.core.DexProfile
import com.example.modo_dex.core.DexProfileOverride
import com.example.modo_dex.core.DexSessionMode
import com.example.modo_dex.core.PlatformEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DexModeResolverTest {
    private val phonePortrait = PlatformEnvironment(
        isTelevision = false,
        isDeskMode = false,
        isLandscape = false,
        widthDp = 412,
        heightDp = 915,
        smallestScreenWidthDp = 412,
        hasTouchscreen = true,
        hasHardwareKeyboard = false,
        hasDpadNavigation = false,
        hasMousePointer = false,
    )

    private val phoneLandscape = phonePortrait.copy(
        isLandscape = true,
        widthDp = 915,
        heightDp = 412,
    )

    private val tvEnv = PlatformEnvironment(
        isTelevision = true,
        isDeskMode = false,
        isLandscape = true,
        widthDp = 960,
        heightDp = 540,
        smallestScreenWidthDp = 540,
        hasTouchscreen = false,
        hasHardwareKeyboard = false,
        hasDpadNavigation = true,
        hasMousePointer = false,
    )

    private val dexEnv = PlatformEnvironment(
        isTelevision = false,
        isDeskMode = true,
        isLandscape = true,
        widthDp = 1280,
        heightDp = 720,
        smallestScreenWidthDp = 720,
        hasTouchscreen = false,
        hasHardwareKeyboard = true,
        hasDpadNavigation = false,
        hasMousePointer = true,
    )

    @Test
    fun `portrait phone stays in mobile vertical mode by default`() {
        val result = DexModeResolver.resolve(DexModeConfig(), phonePortrait)
        assertFalse(result.isActive)
        assertEquals(DexSessionMode.MobilePortrait, result)
    }

    @Test
    fun `plain landscape phone does not activate when landscape policy is NEVER`() {
        val result = DexModeResolver.resolve(
            DexModeConfig(landscapePolicy = DexLandscapePolicy.NEVER),
            phoneLandscape,
        )
        assertEquals(DexSessionMode.MobilePortrait, result)
    }

    @Test
    fun `TV activates TV_10FT automatically even if landscape policy is NEVER`() {
        val result = DexModeResolver.resolve(
            DexModeConfig(autoDetectTv = true, landscapePolicy = DexLandscapePolicy.NEVER),
            tvEnv,
        )
        assertTrue(result is DexSessionMode.Active)
        val active = result as DexSessionMode.Active
        assertEquals(DexProfile.TV_10FT, active.profile)
        assertEquals(DexActivationReason.AUTO_TV, active.reason)
    }

    @Test
    fun `DeX activates DEX_DESKTOP distinctly from TV`() {
        val result = DexModeResolver.resolve(
            DexModeConfig(autoDetectDex = true, landscapePolicy = DexLandscapePolicy.NEVER),
            dexEnv,
        )
        assertTrue(result is DexSessionMode.Active)
        val active = result as DexSessionMode.Active
        assertEquals(DexProfile.DEX_DESKTOP, active.profile)
        assertEquals(DexActivationReason.AUTO_DEX, active.reason)
    }

    @Test
    fun `manual FORCE_OFF overrides TV and DeX auto-detection`() {
        val tvResult = DexModeResolver.resolve(
            DexModeConfig(manualPolicy = DexManualPolicy.FORCE_OFF, autoDetectTv = true),
            tvEnv,
        )
        val dexResult = DexModeResolver.resolve(
            DexModeConfig(manualPolicy = DexManualPolicy.FORCE_OFF, autoDetectDex = true),
            dexEnv,
        )
        assertEquals(DexSessionMode.MobilePortrait, tvResult)
        assertEquals(DexSessionMode.MobilePortrait, dexResult)
    }

    @Test
    fun `manual FORCE_ON activates even on portrait phone honoring profile override`() {
        val result = DexModeResolver.resolve(
            DexModeConfig(
                manualPolicy = DexManualPolicy.FORCE_ON,
                profileOverride = DexProfileOverride.TV_10FT,
            ),
            phonePortrait,
        )
        val active = result as DexSessionMode.Active
        assertEquals(DexProfile.TV_10FT, active.profile)
        assertEquals(DexActivationReason.MANUAL_OVERRIDE, active.reason)
    }

    @Test
    fun `landscape policy TABLETS_ONLY ignores compact phone but activates wide screen`() {
        val compact = phoneLandscape.copy(widthDp = 720, heightDp = 360, smallestScreenWidthDp = 360)
        val tablet = phoneLandscape.copy(widthDp = 1024, heightDp = 640, smallestScreenWidthDp = 640)

        assertEquals(
            DexSessionMode.MobilePortrait,
            DexModeResolver.resolve(DexModeConfig(landscapePolicy = DexLandscapePolicy.TABLETS_ONLY), compact),
        )
        val tabletResult = DexModeResolver.resolve(
            DexModeConfig(landscapePolicy = DexLandscapePolicy.TABLETS_ONLY),
            tablet,
        ) as DexSessionMode.Active
        assertEquals(DexProfile.DEX_DESKTOP, tabletResult.profile)
    }

    @Test
    fun `default config activates DeX immediately in landscape without manual settings`() {
        val result = DexModeResolver.resolve(DexModeConfig(), phoneLandscape)
        assertTrue(result is DexSessionMode.Active)
        val active = result as DexSessionMode.Active
        assertEquals(DexProfile.DEX_DESKTOP, active.profile)
        assertEquals(DexActivationReason.AUTO_LANDSCAPE, active.reason)
    }

    @Test
    fun `external presentation display in landscape resolves as AUTO_DEX distinctly from plain landscape`() {
        val externalEnv = phoneLandscape.copy(hasExternalDisplay = true)
        val result = DexModeResolver.resolve(DexModeConfig(), externalEnv) as DexSessionMode.Active
        assertEquals(DexProfile.DEX_DESKTOP, result.profile)
        assertEquals(DexActivationReason.AUTO_DEX, result.reason)
    }

    @Test
    fun `manualPolicyForToggle sets FORCE_ON in portrait and clears to AUTO when matching environment`() {
        assertEquals(
            DexManualPolicy.FORCE_ON,
            DexModeResolver.manualPolicyForToggle(
                targetIsDex = true,
                config = DexModeConfig(manualPolicy = DexManualPolicy.AUTO),
                env = phonePortrait,
            ),
        )
        assertEquals(
            DexManualPolicy.AUTO,
            DexModeResolver.manualPolicyForToggle(
                targetIsDex = false,
                config = DexModeConfig(manualPolicy = DexManualPolicy.FORCE_ON),
                env = phonePortrait,
            ),
        )
        assertEquals(
            DexManualPolicy.FORCE_OFF,
            DexModeResolver.manualPolicyForToggle(
                targetIsDex = false,
                config = DexModeConfig(manualPolicy = DexManualPolicy.AUTO),
                env = phoneLandscape,
            ),
        )
        assertEquals(
            DexManualPolicy.AUTO,
            DexModeResolver.manualPolicyForToggle(
                targetIsDex = true,
                config = DexModeConfig(manualPolicy = DexManualPolicy.FORCE_OFF),
                env = phoneLandscape,
            ),
        )
    }
}

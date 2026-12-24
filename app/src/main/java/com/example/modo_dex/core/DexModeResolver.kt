package com.example.modo_dex.core

/**
 * Pure resolution function that determines whether Modo DEX is active and which
 * profile applies, without conflating TV, DeX/Desktop, and landscape orientation.
 *
 * Priority:
 * 1. Manual FORCE_ON -> active
 * 2. Manual FORCE_OFF -> inactive (always preserves mobile vertical experience)
 * 3. autoDetectTv && env.isTelevision -> TV_10FT (independent of width/orientation)
 * 4. autoDetectDex && env.isDeskMode -> DEX_DESKTOP (never confused with landscape)
 * 5. landscapePolicy match -> DEX_DESKTOP (>= 840dp) or LANDSCAPE_COMPACT
 * 6. Otherwise -> MobilePortrait (existing vertical UI untouched)
 */
object DexModeResolver {
    const val DESKTOP_MIN_WIDTH_DP = 840
    const val TABLET_MIN_SMALLEST_WIDTH_DP = 600

    fun resolve(
        config: DexModeConfig,
        env: PlatformEnvironment,
    ): DexSessionMode {
        return when (config.manualPolicy) {
            DexManualPolicy.FORCE_ON -> DexSessionMode.Active(
                profile = resolveProfile(
                    config = config,
                    env = env,
                    fallback = if (env.isTelevision) DexProfile.TV_10FT else DexProfile.DEX_DESKTOP,
                ),
                reason = DexActivationReason.MANUAL_OVERRIDE,
            )

            DexManualPolicy.FORCE_OFF -> DexSessionMode.MobilePortrait

            DexManualPolicy.AUTO -> when {
                config.autoDetectTv && env.isTelevision -> DexSessionMode.Active(
                    profile = resolveProfile(config, env, fallback = DexProfile.TV_10FT),
                    reason = DexActivationReason.AUTO_TV,
                )

                config.autoDetectDex && (env.isDeskMode || (env.hasExternalDisplay && env.isLandscape)) ->
                    DexSessionMode.Active(
                        profile = resolveProfile(config, env, fallback = DexProfile.DEX_DESKTOP),
                        reason = DexActivationReason.AUTO_DEX,
                    )

                matchesLandscapePolicy(config.landscapePolicy, env) -> DexSessionMode.Active(
                    profile = resolveProfile(
                        config = config,
                        env = env,
                        fallback = if (env.widthDp >= DESKTOP_MIN_WIDTH_DP) {
                            DexProfile.DEX_DESKTOP
                        } else {
                            DexProfile.LANDSCAPE_COMPACT
                        },
                    ),
                    reason = DexActivationReason.AUTO_LANDSCAPE,
                )

                else -> DexSessionMode.MobilePortrait
            }
        }
    }

    /**
     * Resolves the persisted [DexManualPolicy] when the user taps the direct DeX toggle button.
     * Clears any stale manual override back to [DexManualPolicy.AUTO] whenever automatic
     * detection in the current environment already matches [targetIsDex], so future orientation
     * changes continue working naturally.
     */
    fun manualPolicyForToggle(
        targetIsDex: Boolean,
        config: DexModeConfig,
        env: PlatformEnvironment,
    ): DexManualPolicy {
        val autoMode = resolve(config.copy(manualPolicy = DexManualPolicy.AUTO), env)
        return when {
            autoMode.isActive == targetIsDex -> DexManualPolicy.AUTO
            targetIsDex -> DexManualPolicy.FORCE_ON
            else -> DexManualPolicy.FORCE_OFF
        }
    }

    private fun matchesLandscapePolicy(
        policy: DexLandscapePolicy,
        env: PlatformEnvironment,
    ): Boolean {
        if (!env.isLandscape) return false
        return when (policy) {
            DexLandscapePolicy.NEVER -> false
            DexLandscapePolicy.TABLETS_ONLY ->
                env.smallestScreenWidthDp >= TABLET_MIN_SMALLEST_WIDTH_DP || env.widthDp >= DESKTOP_MIN_WIDTH_DP
            DexLandscapePolicy.ALWAYS_LANDSCAPE -> true
        }
    }

    private fun resolveProfile(
        config: DexModeConfig,
        env: PlatformEnvironment,
        fallback: DexProfile,
    ): DexProfile = when (config.profileOverride) {
        DexProfileOverride.AUTO -> fallback
        DexProfileOverride.TV_10FT -> DexProfile.TV_10FT
        DexProfileOverride.DEX_DESKTOP -> DexProfile.DEX_DESKTOP
    }
}

package com.example.modo_dex.core

import com.example.domain.model.AnimeCategory

/**
 * Explicit contracts decoupling Modo DEX UI/UX from the host app's ViewModels and navigation.
 */
interface DexPlaybackLauncher {
    fun playDirect(
        slug: String,
        episodeNumber: Int,
        title: String? = null,
        posterUrl: String? = null,
        categoryId: Int = AnimeCategory.TV_ANIME.categoryId,
    )

    fun openDetail(slug: String)
}

/**
 * Actions invoked by the Modo DEX settings UI without exposing repository internals.
 */
data class DexSettingsActions(
    val onUpdateManualPolicy: (DexManualPolicy) -> Unit,
    val onUpdateAutoDetectTv: (Boolean) -> Unit,
    val onUpdateAutoDetectDex: (Boolean) -> Unit,
    val onUpdateLandscapePolicy: (DexLandscapePolicy) -> Unit,
    val onUpdateProfileOverride: (DexProfileOverride) -> Unit,
    val onUpdateEffectsMode: (DexEffectsMode) -> Unit,
    val onUpdateShowVirtualKeyboard: (Boolean) -> Unit,
    val onResetDefaults: () -> Unit,
)

/**
 * Aggregated read-only state observed by the host Activity/root composable.
 */
data class DexRuntimeSnapshot(
    val config: DexModeConfig,
    val environment: PlatformEnvironment,
    val sessionMode: DexSessionMode,
) {
    val isDexActive: Boolean get() = sessionMode.isActive
    val activeProfile: DexProfile? get() = (sessionMode as? DexSessionMode.Active)?.profile
}

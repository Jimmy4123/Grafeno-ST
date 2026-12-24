package com.example.modo_dex.core

import kotlinx.serialization.Serializable

/**
 * Manual override state for Modo DEX.
 * - [AUTO]: Evaluate TV, DeX/Desktop, and landscape policies automatically.
 * - [FORCE_ON]: Always activate Modo DEX regardless of device form factor or orientation.
 * - [FORCE_OFF]: Always keep the standard mobile portrait interface.
 */
@Serializable
enum class DexManualPolicy(val label: String, val description: String) {
    AUTO("Automático", "Detecta TV, DeX u orientación según tus reglas."),
    FORCE_ON("Siempre activo", "Activa la experiencia horizontal/TV manualmente."),
    FORCE_OFF("Desactivado", "Mantiene siempre la experiencia móvil vertical."),
}

/**
 * Controls when plain landscape orientation (non-TV, non-DeX) activates Modo DEX.
 */
@Serializable
enum class DexLandscapePolicy(val label: String, val description: String) {
    NEVER("Nunca", "No cambiar al girar el móvil o tablet."),
    TABLETS_ONLY("Solo tablets (≥ 600 dp)", "Activa al usar pantalla ancha en horizontal."),
    ALWAYS_LANDSCAPE("Siempre en horizontal", "Activa en cualquier dispositivo en horizontal."),
}

/**
 * Visual & interaction profile selection when Modo DEX is active.
 */
@Serializable
enum class DexProfileOverride(val label: String, val description: String) {
    AUTO("Automático", "TV (10ft) en televisores y Escritorio en DeX/horizontal."),
    TV_10FT("TV (10 pies)", "Márgenes seguros de overscan, tarjetas amplias y foco D-pad."),
    DEX_DESKTOP("DeX / Escritorio", "Mayor densidad útil, hover de ratón y atajos de teclado."),
}

/**
 * Rendering effects policy for Modo DEX.
 */
@Serializable
enum class DexEffectsMode(val label: String, val description: String) {
    AUTO("Automático según hardware", "Desactiva efectos pesados en TVs o RAM limitada."),
    PERFORMANCE("Rendimiento (sin blur)", "Prioriza fluidez constante con superficies opacas."),
    STANDARD("Estándar", "Mantiene transparencias y transiciones según el estilo visual."),
}

/**
 * Immutable user configuration for Modo DEX.
 * Device-local (not synced to cloud) so a TV and a phone keep independent settings.
 */
@Serializable
data class DexModeConfig(
    val manualPolicy: DexManualPolicy = DexManualPolicy.AUTO,
    val autoDetectTv: Boolean = true,
    val autoDetectDex: Boolean = true,
    val landscapePolicy: DexLandscapePolicy = DexLandscapePolicy.ALWAYS_LANDSCAPE,
    val profileOverride: DexProfileOverride = DexProfileOverride.AUTO,
    val effectsMode: DexEffectsMode = DexEffectsMode.AUTO,
    val showVirtualSearchKeyboard: Boolean = true,
) {
    val isManuallyEnabled: Boolean
        get() = manualPolicy == DexManualPolicy.FORCE_ON

    val isManuallyDisabled: Boolean
        get() = manualPolicy == DexManualPolicy.FORCE_OFF
}

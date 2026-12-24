package com.example.modo_dex.core

/**
 * Distinct presentation profile resolved for the active window.
 * TV (10ft), DeX/Desktop, and compact landscape are kept strictly separate.
 */
enum class DexProfile {
    /** Living-room TV / Android TV / Google TV with overscan safe margins and D-pad priority. */
    TV_10FT,

    /** Samsung DeX, desktop windowing, or large external monitor with mouse + keyboard priority. */
    DEX_DESKTOP,

    /** Phone/small tablet rotated into landscape (compact height, optional touch + keyboard). */
    LANDSCAPE_COMPACT,
}

/**
 * Snapshot of the physical device and window environment reported by the platform detector.
 */
data class PlatformEnvironment(
    val isTelevision: Boolean,
    val isDeskMode: Boolean,
    val isLandscape: Boolean,
    val widthDp: Int,
    val heightDp: Int,
    val smallestScreenWidthDp: Int,
    val hasTouchscreen: Boolean,
    val hasHardwareKeyboard: Boolean,
    val hasDpadNavigation: Boolean,
    val hasMousePointer: Boolean,
    val densityDpi: Int = 0,
    val isLowRamDevice: Boolean = false,
    val hasExternalDisplay: Boolean = false,
)

/**
 * Resolved session decision for whether Modo DEX is active and which profile applies.
 */
sealed interface DexSessionMode {
    val isActive: Boolean

    data object MobilePortrait : DexSessionMode {
        override val isActive: Boolean = false
    }

    data class Active(
        val profile: DexProfile,
        val reason: DexActivationReason,
    ) : DexSessionMode {
        override val isActive: Boolean = true
    }
}

enum class DexActivationReason(val label: String) {
    MANUAL_OVERRIDE("Activado manualmente"),
    AUTO_TV("Televisor detectado automáticamente"),
    AUTO_DEX("Modo escritorio / DeX detectado"),
    AUTO_LANDSCAPE("Adaptación por orientación horizontal"),
}

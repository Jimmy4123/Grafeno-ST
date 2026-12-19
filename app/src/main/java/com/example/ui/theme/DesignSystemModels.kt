package com.example.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

enum class AppVisualStyle(
    val id: String,
    val displayName: String,
    val shortTagline: String,
    val technicalSummary: String,
    val traitChips: List<String>,
) {
    GLASSMORPHISM(
        id = "glassmorphism",
        displayName = "Glassmorphism",
        shortTagline = "Superficies translúcidas con desenfoque óptico y borde especular",
        technicalSummary = "Capas de cristal con gradiente ambiental, reflejos de borde y física de resortes suaves.",
        traitChips = listOf("Cristal", "Blur óptico", "Cápsulas"),
    ),
    NEOBRUTALISM(
        id = "neobrutalismo",
        displayName = "Neobrutalismo",
        shortTagline = "Bordes gruesos, sombras rígidas desplazadas y alto contraste",
        technicalSummary = "Geometría angular plana, bloques de sombra dura sin difuminado y presión mecánica instantánea.",
        traitChips = listOf("Borde grueso", "Sombra dura", "Angular"),
    ),
    MATERIAL_3(
        id = "material3",
        displayName = "Material Design 3",
        shortTagline = "Elevación tonal limpia, radios expresivos y resortes táctiles",
        technicalSummary = "Jerarquía por capas de tono, micro-interacciones fluidas con ondas táctiles y lectura equilibrada.",
        traitChips = listOf("Tonal", "Expresivo", "Fluido"),
    );

    companion object {
        fun fromId(raw: String?): AppVisualStyle {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == clean } ?: GLASSMORPHISM
        }
    }
}

enum class ThemeMode(
    val id: String,
    val displayName: String,
    val shortLabel: String,
) {
    SYSTEM(
        id = "system",
        displayName = "Según el sistema",
        shortLabel = "Sistema",
    ),
    LIGHT(
        id = "light",
        displayName = "Modo claro",
        shortLabel = "Claro",
    ),
    DARK(
        id = "dark",
        displayName = "Modo oscuro",
        shortLabel = "Oscuro",
    );

    companion object {
        fun fromId(raw: String?): ThemeMode {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == clean } ?: SYSTEM
        }
    }
}

@Immutable
data class ThemeSelection(
    val style: AppVisualStyle = AppVisualStyle.GLASSMORPHISM,
    val mode: ThemeMode = ThemeMode.SYSTEM,
) {
    /**
     * Serializes style and luminance mode into the existing `themePresetId` slot
     * (max 21 chars, safely within Firestore's `<= 40` char rule).
     */
    fun encode(): String = "${style.id}:${mode.id}"

    companion object {
        val DEFAULT = ThemeSelection(
            style = AppVisualStyle.GLASSMORPHISM,
            mode = ThemeMode.SYSTEM,
        )

        private val LEGACY_PRESET_IDS = setOf("cristal_artico", "azul_abisal", "obsidiana")

        fun decode(raw: String?): ThemeSelection {
            val clean = raw?.trim()?.lowercase().orEmpty()
            if (clean.isEmpty() || clean in LEGACY_PRESET_IDS) {
                return DEFAULT
            }
            val parts = clean.split(':', limit = 2)
            val style = AppVisualStyle.fromId(parts.getOrNull(0))
            val mode = ThemeMode.fromId(parts.getOrNull(1))
            return ThemeSelection(style = style, mode = mode)
        }
    }
}

@Immutable
data class DesignColorTokens(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowSecondary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceContainerLow: Color,
    val surfaceContainerHigh: Color,
    val border: Color,
    val borderStrong: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val shadowColor: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val secondaryAccent: Color,
    val onSecondaryAccent: Color,
    val activePillBg: Color,
    val activePillBorder: Color,
    val infoBannerBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val dividerSubtle: Color,
    val floatingGlassTint: Color,
    val floatingGlassChipBg: Color,
    val floatingGlassBorderTop: Color,
    val floatingGlassBorderBottom: Color,
    val badgeCyan: Color,
    val badgePurple: Color,
    val badgeAmber: Color,
    val badgeBlue: Color,
    val badgeEmerald: Color,
    val badgeViolet: Color,
    val badgeTeal: Color,
    val errorRed: Color,
    val scrimOverlay: Color,
)

@Immutable
data class DesignShapeTokens(
    val card: CornerBasedShape,
    val cardCompact: CornerBasedShape,
    val panel: CornerBasedShape,
    val sheet: CornerBasedShape,
    val pill: Shape,
    val button: Shape,
    val chip: Shape,
    val input: CornerBasedShape,
    val badge: CornerBasedShape,
    val dock: Shape,
    val dockItem: Shape,
    val dialog: CornerBasedShape,
    val notification: CornerBasedShape,
)

@Immutable
data class DesignElevationTokens(
    val borderWidth: Dp,
    val borderWidthSelected: Dp,
    val dividerThickness: Dp,
    val hardShadowOffsetX: Dp,
    val hardShadowOffsetY: Dp,
    val dockShadowElevation: Dp,
    val cardShadowElevation: Dp,
    val opticalBlurRadius: Dp,
    val useOpticalBlur: Boolean,
    val useHardShadow: Boolean,
    val useSpecularBorder: Boolean,
    val useAmbientMesh: Boolean,
)

@Immutable
data class DesignMotionTokens(
    val useRipple: Boolean,
    val pressScale: Float,
    val pressDurationMs: Int,
    val spatialFastSpec: FiniteAnimationSpec<Float>,
    val spatialDefaultDpSpec: FiniteAnimationSpec<Dp>,
    val colorEffectSpec: AnimationSpec<Color>,
)

@Immutable
data class AppDesignTokens(
    val selection: ThemeSelection,
    val isDark: Boolean,
    val colors: DesignColorTokens,
    val shapes: DesignShapeTokens,
    val elevation: DesignElevationTokens,
    val motion: DesignMotionTokens,
    val typography: Typography,
) {
    val style: AppVisualStyle get() = selection.style
    val mode: ThemeMode get() = selection.mode

    // Compatibility accessors consumed across existing screens
    val id: String get() = selection.encode()
    val displayName: String get() = style.displayName
    val bgTop: Color get() = colors.bgTop
    val bgMid: Color get() = colors.bgMid
    val bgBottom: Color get() = colors.bgBottom
    val ambientGlow: Color get() = colors.ambientGlowPrimary
    val glassSurface: Color get() = colors.surface
    val glassSurfaceElevated: Color get() = colors.surfaceElevated
    val glassBorder: Color get() = colors.border
    val primaryAccent: Color get() = colors.primaryAccent
    val onPrimaryAccent: Color get() = colors.onPrimaryAccent
    val activePillBg: Color get() = colors.activePillBg
    val infoBannerBg: Color get() = colors.infoBannerBg

    val resolvedModeLabel: String
        get() = when (mode) {
            ThemeMode.SYSTEM -> "Sistema (${if (isDark) "Oscuro" else "Claro"})"
            ThemeMode.LIGHT -> "Claro"
            ThemeMode.DARK -> "Oscuro"
        }
}

internal fun motionTokensForStyle(style: AppVisualStyle): DesignMotionTokens = when (style) {
    AppVisualStyle.GLASSMORPHISM -> DesignMotionTokens(
        useRipple = true,
        pressScale = 0.972f,
        pressDurationMs = 150,
        spatialFastSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        spatialDefaultDpSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
        colorEffectSpec = tween(durationMillis = 220, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
    )

    AppVisualStyle.NEOBRUTALISM -> DesignMotionTokens(
        useRipple = false,
        pressScale = 1.0f,
        pressDurationMs = 75,
        spatialFastSpec = tween(durationMillis = 75),
        spatialDefaultDpSpec = tween(durationMillis = 80),
        colorEffectSpec = tween(durationMillis = 70),
    )

    AppVisualStyle.MATERIAL_3 -> DesignMotionTokens(
        useRipple = true,
        pressScale = 0.985f,
        pressDurationMs = 140,
        spatialFastSpec = spring(dampingRatio = 0.62f, stiffness = 780f),
        spatialDefaultDpSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
        colorEffectSpec = spring(dampingRatio = 1.0f, stiffness = 1400f),
    )
}

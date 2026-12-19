package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemePreset(
    val id: String,
    val displayName: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val ambientGlow: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val activePillBg: Color,
    val infoBannerBg: Color,
) {
    CRISTAL_ARTICO(
        id = "cristal_artico",
        displayName = "Cristal Ártico",
        bgTop = Color(0xFF0C2233),
        bgMid = Color(0xFF091724),
        bgBottom = Color(0xFF07111A),
        ambientGlow = Color(0xFF1A5A7E),
        glassSurface = Color(0xCC112231),
        glassSurfaceElevated = Color(0xE615293B),
        glassBorder = Color(0x66305169),
        primaryAccent = Color(0xFF33C9FF),
        onPrimaryAccent = Color(0xFF031824),
        activePillBg = Color(0xFF123045),
        infoBannerBg = Color(0xCC0E2E42),
    ),
    AZUL_ABISAL(
        id = "azul_abisal",
        displayName = "Azul Abisal",
        bgTop = Color(0xFF0A1B38),
        bgMid = Color(0xFF071226),
        bgBottom = Color(0xFF050D1C),
        ambientGlow = Color(0xFF214A8F),
        glassSurface = Color(0xCC0E1D36),
        glassSurfaceElevated = Color(0xE6132645),
        glassBorder = Color(0x66324E7D),
        primaryAccent = Color(0xFF56B4FF),
        onPrimaryAccent = Color(0xFF041429),
        activePillBg = Color(0xFF152E52),
        infoBannerBg = Color(0xCC102546),
    ),
    OBSIDIANA(
        id = "obsidiana",
        displayName = "Obsidiana",
        bgTop = Color(0xFF151921),
        bgMid = Color(0xFF0E1117),
        bgBottom = Color(0xFF090B0F),
        ambientGlow = Color(0xFF254B5A),
        glassSurface = Color(0xCC161B23),
        glassSurfaceElevated = Color(0xE61D232E),
        glassBorder = Color(0x66333D4D),
        primaryAccent = Color(0xFF38D4B8),
        onPrimaryAccent = Color(0xFF031F1A),
        activePillBg = Color(0xFF16302E),
        infoBannerBg = Color(0xCC14292B),
    );

    companion object {
        fun fromId(id: String): ThemePreset =
            entries.firstOrNull { it.id == id } ?: CRISTAL_ARTICO
    }
}

object KoriPalette {
    val TextPrimary = Color(0xFFF1F7FB)
    val TextSecondary = Color(0xFF8AA2B5)
    val TextMuted = Color(0xFF5C7487)
    val DividerSubtle = Color(0x332D4B61)

    val FloatingGlassTint = Color(0xFF16181C)
    val FloatingGlassChipBg = Color(0x16FFFFFF)
    val FloatingGlassBorderTop = Color(0x28FFFFFF)
    val FloatingGlassBorderBottom = Color(0x10FFFFFF)

    val BadgeCyan = Color(0xFF33C9FF)
    val BadgePurple = Color(0xFFA77BFF)
    val BadgeAmber = Color(0xFFEAB308)
    val BadgeBlue = Color(0xFF38BDF8)
    val BadgeEmerald = Color(0xFF22C55E)
    val BadgeViolet = Color(0xFFC084FC)
    val BadgeTeal = Color(0xFF2DD4BF)
    val ErrorRed = Color(0xFFFF6B7A)
}

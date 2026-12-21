package com.example

import android.content.Context
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesRepository
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.DesignContrast
import com.example.ui.theme.KoriAnimeTheme
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.StyleAccentPalettes
import com.example.ui.theme.StyledAlertDialog
import com.example.ui.theme.StyledDropdownMenu
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeSelection
import com.example.ui.theme.buildDesignTokens
import com.example.ui.theme.motionTokensForStyle
import com.example.ui.theme.palettesForStyle
import com.example.ui.theme.resolvePaletteFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppearanceSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all 60 encoded theme selections round-trip cleanly within Firestore 40-char rule`() {
        for (style in AppVisualStyle.entries) {
            val palettes = palettesForStyle(style)
            assertEquals("Expected 4 palettes for ${style.id}", 4, palettes.size)
            for (mode in ThemeMode.entries) {
                for (palette in palettes) {
                    val original = ThemeSelection(
                        style = style,
                        mode = mode,
                        paletteId = palette.id,
                    )
                    val encoded = original.encode()
                    assertTrue(
                        "Encoded preset '$encoded' exceeds Firestore 40-char limit",
                        encoded.length in 1..40,
                    )
                    val decoded = ThemeSelection.decode(encoded)
                    assertEquals("Round-trip mismatch for '$encoded'", original, decoded)
                }
            }
        }
    }

    @Test
    fun `legacy, partial, blank, and cross-style mismatched preset IDs decode safely`() {
        assertEquals(ThemeSelection.DEFAULT, ThemeSelection.decode(null))
        assertEquals(ThemeSelection.DEFAULT, ThemeSelection.decode(""))
        assertEquals(ThemeSelection.DEFAULT, ThemeSelection.decode("   "))
        assertEquals(ThemeSelection.DEFAULT, ThemeSelection.decode("cristal_artico"))
        assertEquals(ThemeSelection.DEFAULT, ThemeSelection.decode("azul_abisal"))
        assertEquals(ThemeSelection.DEFAULT, ThemeSelection.decode("obsidiana"))

        val twoPart = ThemeSelection.decode("neobrutalismo:dark")
        assertEquals(AppVisualStyle.NEOBRUTALISM, twoPart.style)
        assertEquals(ThemeMode.DARK, twoPart.mode)
        assertEquals(StyleAccentPalettes.NeoVolt.id, twoPart.paletteId)

        val mismatched = ThemeSelection.decode("material3:light:volt")
        assertEquals(AppVisualStyle.MATERIAL_3, mismatched.style)
        assertEquals(ThemeMode.LIGHT, mismatched.mode)
        assertEquals(
            "Cross-style palette must fall back to style's default palette",
            StyleAccentPalettes.M3Sapphire.id,
            mismatched.paletteId,
        )

        val holoDecoded = ThemeSelection.decode("holographic:light:holo_spectrum")
        assertEquals(AppVisualStyle.HOLOGRAPHIC, holoDecoded.style)
        assertEquals(ThemeMode.LIGHT, holoDecoded.mode)
        assertEquals(StyleAccentPalettes.HoloSpectrum.id, holoDecoded.paletteId)

        val holoCrossStyle = ThemeSelection.decode("holographic:dark:aurora")
        assertEquals(AppVisualStyle.HOLOGRAPHIC, holoCrossStyle.style)
        assertEquals(ThemeMode.DARK, holoCrossStyle.mode)
        assertEquals(
            "Glass aurora ID must not leak into Holographic style",
            StyleAccentPalettes.HoloAurora.id,
            holoCrossStyle.paletteId,
        )

        val obsidianDecoded = ThemeSelection.decode("obsidian:light:obs_titanium")
        assertEquals(AppVisualStyle.OBSIDIAN, obsidianDecoded.style)
        assertEquals(ThemeMode.LIGHT, obsidianDecoded.mode)
        assertEquals(StyleAccentPalettes.TitaniumBlue.id, obsidianDecoded.paletteId)

        val obsidianCrossStyle = ThemeSelection.decode("obsidian:dark:holo_aurora")
        assertEquals(AppVisualStyle.OBSIDIAN, obsidianCrossStyle.style)
        assertEquals(ThemeMode.DARK, obsidianCrossStyle.mode)
        assertEquals(
            "Holographic palette must not leak into Obsidian style",
            StyleAccentPalettes.ObsidianSilver.id,
            obsidianCrossStyle.paletteId,
        )
    }

    @Test
    fun `each style owns 4 exclusive palettes with distinct IDs`() {
        val allPalettes = AppVisualStyle.entries.flatMap { palettesForStyle(it) }
        assertEquals(20, allPalettes.size)
        assertEquals(
            "Palette IDs must be globally unique across all styles",
            20,
            allPalettes.map { it.id }.toSet().size,
        )
        for (style in AppVisualStyle.entries) {
            val styleIds = palettesForStyle(style).map { it.id }.toSet()
            for (other in AppVisualStyle.entries.filter { it != style }) {
                val otherIds = palettesForStyle(other).map { it.id }.toSet()
                assertTrue(
                    "Styles ${style.id} and ${other.id} share palette IDs",
                    styleIds.intersect(otherIds).isEmpty(),
                )
            }
            // Verify resolvePaletteFor never returns another style's palette
            val resolved = resolvePaletteFor(style, "nonexistent")
            assertEquals(style, resolved.style)
        }
    }

    @Test
    fun `all 40 style x mode x palette combinations pass WCAG AA contrast checks`() {
        val failures = mutableListOf<String>()

        for (style in AppVisualStyle.entries) {
            for (isDark in listOf(true, false)) {
                for (palette in palettesForStyle(style)) {
                    val selection = ThemeSelection(
                        style = style,
                        mode = if (isDark) ThemeMode.DARK else ThemeMode.LIGHT,
                        paletteId = palette.id,
                    )
                    val tokens = buildDesignTokens(selection = selection, isDark = isDark, reducedMotion = false)
                    val c = tokens.colors
                    val tag = "${style.id}/${if (isDark) "dark" else "light"}/${palette.id}"

                    val surfaceBg = c.surface.compositeOver(c.bgMid)
                    val activePillEffective = c.activePillBg.compositeOver(surfaceBg)

                    fun check(name: String, ratio: Double, min: Double) {
                        if (ratio < min) {
                            failures += "$tag [$name]: ${"%.2f".format(ratio)} < $min"
                        }
                    }

                    check("onPrimary/primary", DesignContrast.contrastRatio(c.onPrimaryAccent, c.primaryAccent), DesignContrast.WCAG_AA_NORMAL_TEXT)
                    check("onSecondary/secondary", DesignContrast.contrastRatio(c.onSecondaryAccent, c.secondaryAccent), DesignContrast.WCAG_AA_NORMAL_TEXT)
                    check("textPrimary/surface", DesignContrast.contrastRatio(c.textPrimary, surfaceBg), DesignContrast.WCAG_AA_NORMAL_TEXT)
                    check("textSecondary/surface", DesignContrast.contrastRatio(c.textSecondary, surfaceBg), DesignContrast.WCAG_AA_NORMAL_TEXT)
                    check("textMuted/surface", DesignContrast.contrastRatio(c.textMuted, surfaceBg), DesignContrast.WCAG_AA_LARGE_OR_UI)
                    check("accentText/surface", DesignContrast.contrastRatio(c.accentText, surfaceBg), DesignContrast.WCAG_AA_NORMAL_TEXT)
                    check("onActivePill/activePill", DesignContrast.contrastRatio(c.onActivePill, activePillEffective), DesignContrast.WCAG_AA_NORMAL_TEXT)
                    check("onError/errorRed", DesignContrast.contrastRatio(c.onError, c.errorRed), DesignContrast.WCAG_AA_NORMAL_TEXT)
                }
            }
        }

        assertTrue(
            "WCAG contrast failures:\n${failures.joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    @Test
    fun `styles preserve distinct structural elevation and surface identities`() {
        val glass = buildDesignTokens(ThemeSelection(AppVisualStyle.GLASSMORPHISM, ThemeMode.DARK), isDark = true, reducedMotion = false)
        val neo = buildDesignTokens(ThemeSelection(AppVisualStyle.NEOBRUTALISM, ThemeMode.LIGHT), isDark = false, reducedMotion = false)
        val m3 = buildDesignTokens(ThemeSelection(AppVisualStyle.MATERIAL_3, ThemeMode.DARK), isDark = true, reducedMotion = false)
        val holo = buildDesignTokens(ThemeSelection(AppVisualStyle.HOLOGRAPHIC, ThemeMode.DARK), isDark = true, reducedMotion = false)
        val obsidian = buildDesignTokens(ThemeSelection(AppVisualStyle.OBSIDIAN, ThemeMode.DARK), isDark = true, reducedMotion = false)

        // Glassmorphism: optical blur + specular border + ambient mesh, no hard shadow
        assertTrue(glass.elevation.useOpticalBlur)
        assertTrue(glass.elevation.useSpecularBorder)
        assertTrue(glass.elevation.useAmbientMesh)
        assertFalse(glass.elevation.useHardShadow)
        assertFalse(glass.elevation.useIridescentBorder)
        assertFalse(glass.elevation.useMetallicMaterial)

        // Neobrutalism: hard shadow + thicker border, no blur/specular/ambient/iridescent/metallic
        assertTrue(neo.elevation.useHardShadow)
        assertFalse(neo.elevation.useOpticalBlur)
        assertFalse(neo.elevation.useSpecularBorder)
        assertFalse(neo.elevation.useAmbientMesh)
        assertFalse(neo.elevation.useIridescentBorder)
        assertFalse(neo.elevation.useMetallicMaterial)
        assertTrue(neo.elevation.borderWidth >= 2.dp)

        // Material 3: clean tonal elevation, no hard shadow, optical blur, iridescent, or metallic
        assertFalse(m3.elevation.useOpticalBlur)
        assertFalse(m3.elevation.useHardShadow)
        assertFalse(m3.elevation.useSpecularBorder)
        assertFalse(m3.elevation.useAmbientMesh)
        assertFalse(m3.elevation.useIridescentBorder)
        assertFalse(m3.elevation.useMetallicMaterial)

        // Holographic UI: iridescent border + ambient mesh, zero blur/hard shadow/specular/metallic
        assertTrue(holo.elevation.useIridescentBorder)
        assertTrue(holo.elevation.useAmbientMesh)
        assertFalse(holo.elevation.useOpticalBlur)
        assertFalse(holo.elevation.useHardShadow)
        assertFalse(holo.elevation.useSpecularBorder)
        assertFalse(holo.elevation.useMetallicMaterial)

        // Obsidian UI: metallic material hierarchy, zero blur/hard shadow/iridescent/ambient mesh
        assertTrue(obsidian.elevation.useMetallicMaterial)
        assertFalse(obsidian.elevation.useIridescentBorder)
        assertFalse(obsidian.elevation.useAmbientMesh)
        assertFalse(obsidian.elevation.useOpticalBlur)
        assertFalse(obsidian.elevation.useHardShadow)
        assertFalse(obsidian.elevation.useSpecularBorder)
        // Distinct surface depth tiers (not flat single black)
        assertNotEquals(obsidian.colors.bgBottom, obsidian.colors.surface)
        assertNotEquals(obsidian.colors.surface, obsidian.colors.surfaceElevated)
        assertNotEquals(obsidian.colors.surfaceElevated, obsidian.colors.surfaceContainerHigh)

        assertNotEquals(glass.shapes.dialog, neo.shapes.dialog)
        assertNotEquals(neo.shapes.dialog, m3.shapes.dialog)
        assertNotEquals(glass.shapes.dialog, holo.shapes.dialog)
        assertNotEquals(m3.shapes.dialog, holo.shapes.dialog)
        assertNotEquals(holo.shapes.dialog, obsidian.shapes.dialog)
        assertNotEquals(m3.shapes.dialog, obsidian.shapes.dialog)
        assertNotEquals(glass.shapes.button, holo.shapes.button)
        assertNotEquals(m3.shapes.button, holo.shapes.button)
        assertNotEquals(holo.shapes.button, obsidian.shapes.button)
    }

    @Test
    fun `motion physics differ per style and neutralize cleanly under reduced motion`() {
        val glass = motionTokensForStyle(AppVisualStyle.GLASSMORPHISM, reducedMotion = false)
        val neo = motionTokensForStyle(AppVisualStyle.NEOBRUTALISM, reducedMotion = false)
        val m3 = motionTokensForStyle(AppVisualStyle.MATERIAL_3, reducedMotion = false)
        val holo = motionTokensForStyle(AppVisualStyle.HOLOGRAPHIC, reducedMotion = false)
        val obsidian = motionTokensForStyle(AppVisualStyle.OBSIDIAN, reducedMotion = false)

        assertTrue(glass.useRipple)
        assertFalse(neo.useRipple)
        assertTrue(m3.useRipple)
        assertTrue(holo.useRipple)
        assertTrue(obsidian.useRipple)
        assertTrue(glass.pressScale < m3.pressScale)
        assertTrue(neo.pressDurationMs < m3.pressDurationMs)
        assertTrue(m3.pressDurationMs < glass.pressDurationMs)
        assertEquals(0.978f, holo.pressScale)
        assertEquals(135, holo.pressDurationMs)
        assertEquals(0.988f, obsidian.pressScale)
        assertEquals(110, obsidian.pressDurationMs)
        assertNotEquals(glass.pressDurationMs, holo.pressDurationMs)
        assertNotEquals(neo.pressDurationMs, holo.pressDurationMs)
        assertNotEquals(m3.pressDurationMs, holo.pressDurationMs)
        assertNotEquals(holo.pressDurationMs, obsidian.pressDurationMs)
        assertNotEquals(m3.pressDurationMs, obsidian.pressDurationMs)
        assertNotEquals(neo.pressDurationMs, obsidian.pressDurationMs)

        for (style in AppVisualStyle.entries) {
            val reduced = motionTokensForStyle(style, reducedMotion = true)
            assertTrue(reduced.reducedMotion)
            assertEquals("Reduced motion must eliminate pressScale for ${style.id}", 1.0f, reduced.pressScale)
            assertEquals("Reduced motion must snap pressDuration for ${style.id}", 0, reduced.pressDurationMs)
        }
    }

    @Test
    fun `atomic updateThemePresetTransform prevents lost updates under rapid consecutive changes`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = UserPreferencesRepository(context)

        // Reset baseline
        repo.updateThemePreset(ThemeSelection.DEFAULT.encode())

        // Fire concurrent style, mode, and palette mutations
        val jobs = listOf(
            async(Dispatchers.Default) {
                repo.updateThemePresetTransform { current ->
                    ThemeSelection.decode(current).copy(style = AppVisualStyle.NEOBRUTALISM).encode()
                }
            },
            async(Dispatchers.Default) {
                repo.updateThemePresetTransform { current ->
                    ThemeSelection.decode(current).copy(mode = ThemeMode.DARK).encode()
                }
            },
            async(Dispatchers.Default) {
                repo.updateThemePresetTransform { current ->
                    val decoded = ThemeSelection.decode(current)
                    val targetPalette = if (decoded.style == AppVisualStyle.NEOBRUTALISM) {
                        StyleAccentPalettes.NeoCobalt.id
                    } else {
                        decoded.paletteId
                    }
                    decoded.copy(paletteId = targetPalette).encode()
                }
            },
        )
        jobs.awaitAll()
        val finalSelection = ThemeSelection.decode(repo.settingsFlow.first().themePresetId)

        // Mode and style must both have persisted cleanly
        assertEquals(AppVisualStyle.NEOBRUTALISM, finalSelection.style)
        assertEquals(ThemeMode.DARK, finalSelection.mode)
        assertEquals(AppVisualStyle.NEOBRUTALISM, finalSelection.resolvedPalette().style)

        // Verify Holographic UI + Spectrum persists cleanly within Firestore rule limits
        val holoPersisted = repo.updateThemePresetTransform {
            ThemeSelection(AppVisualStyle.HOLOGRAPHIC, ThemeMode.SYSTEM, StyleAccentPalettes.HoloSpectrum.id).encode()
        }
        val holoDecoded = ThemeSelection.decode(holoPersisted)
        assertEquals(AppVisualStyle.HOLOGRAPHIC, holoDecoded.style)
        assertEquals(ThemeMode.SYSTEM, holoDecoded.mode)
        assertEquals(StyleAccentPalettes.HoloSpectrum.id, holoDecoded.paletteId)

        // Verify Obsidian UI + Champagne persists cleanly within Firestore rule limits
        val obsidianPersisted = repo.updateThemePresetTransform {
            ThemeSelection(AppVisualStyle.OBSIDIAN, ThemeMode.DARK, StyleAccentPalettes.ObsidianChampagne.id).encode()
        }
        val obsidianDecoded = ThemeSelection.decode(obsidianPersisted)
        assertEquals(AppVisualStyle.OBSIDIAN, obsidianDecoded.style)
        assertEquals(ThemeMode.DARK, obsidianDecoded.mode)
        assertEquals(StyleAccentPalettes.ObsidianChampagne.id, obsidianDecoded.paletteId)
    }

    @Test
    fun `KoriAnimeTheme switches reactively and renders styled overlays with reduced motion`() {
        var selection by mutableStateOf(ThemeSelection(AppVisualStyle.GLASSMORPHISM, ThemeMode.DARK, "glacier"))
        var observedStyle: AppVisualStyle? = null
        var observedPaletteId: String? = null
        var observedReducedMotion: Boolean? = null

        composeTestRule.setContent {
            KoriAnimeTheme(
                selection = selection,
                reducedMotionOverride = true,
            ) {
                val design = LocalAppDesign.current
                observedStyle = design.style
                observedPaletteId = design.palette.id
                observedReducedMotion = design.reducedMotion

                StyledAlertDialog(
                    onDismissRequest = {},
                    title = { Text("Título de prueba") },
                    text = { Text("Contenido accesible") },
                    confirmButton = {
                        TextButton(onClick = {}) { Text("Aceptar") }
                    },
                )
                StyledDropdownMenu(
                    expanded = false,
                    onDismissRequest = {},
                ) {
                    DropdownMenuItem(text = { Text("Opción") }, onClick = {})
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(AppVisualStyle.GLASSMORPHISM, observedStyle)
        assertEquals("glacier", observedPaletteId)
        assertEquals(true, observedReducedMotion)
        composeTestRule.onNodeWithText("Título de prueba").assertIsDisplayed()

        // Switch style & palette reactively at runtime
        composeTestRule.runOnIdle {
            selection = ThemeSelection(AppVisualStyle.NEOBRUTALISM, ThemeMode.LIGHT, "carmesi")
        }
        composeTestRule.waitForIdle()
        assertEquals(AppVisualStyle.NEOBRUTALISM, observedStyle)
        assertEquals("carmesi", observedPaletteId)
        assertEquals(true, observedReducedMotion)

        // Switch to Holographic UI reactively at runtime
        composeTestRule.runOnIdle {
            selection = ThemeSelection(AppVisualStyle.HOLOGRAPHIC, ThemeMode.DARK, StyleAccentPalettes.HoloNebula.id)
        }
        composeTestRule.waitForIdle()
        assertEquals(AppVisualStyle.HOLOGRAPHIC, observedStyle)
        assertEquals(StyleAccentPalettes.HoloNebula.id, observedPaletteId)
        assertEquals(true, observedReducedMotion)

        // Switch to Obsidian UI reactively at runtime
        composeTestRule.runOnIdle {
            selection = ThemeSelection(AppVisualStyle.OBSIDIAN, ThemeMode.LIGHT, StyleAccentPalettes.ObsidianRuby.id)
        }
        composeTestRule.waitForIdle()
        assertEquals(AppVisualStyle.OBSIDIAN, observedStyle)
        assertEquals(StyleAccentPalettes.ObsidianRuby.id, observedPaletteId)
        assertEquals(true, observedReducedMotion)
    }
}

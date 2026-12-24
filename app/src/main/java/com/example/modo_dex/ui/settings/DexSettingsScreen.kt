package com.example.modo_dex.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.modo_dex.core.DexActivationReason
import com.example.modo_dex.core.DexEffectsMode
import com.example.modo_dex.core.DexLandscapePolicy
import com.example.modo_dex.core.DexManualPolicy
import com.example.modo_dex.core.DexProfileOverride
import com.example.modo_dex.core.DexRuntimeSnapshot
import com.example.modo_dex.core.DexSessionMode
import com.example.modo_dex.core.DexSettingsActions
import com.example.modo_dex.focus.dexFocusable
import com.example.modo_dex.performance.LocalDexBudget
import com.example.modo_dex.performance.dexGlassSurfaceColor
import com.example.modo_dex.ui.components.DexActionButton
import com.example.modo_dex.ui.components.DexFilterPill
import com.example.modo_dex.ui.components.DexGlassPanel
import com.example.ui.theme.LocalAppDesign

/**
 * Dedicated 2-column D-pad-friendly Settings view for Modo DEX.
 * Also allows opening the classic vertical settings screen for account/server/appearance tasks.
 */
@Composable
fun DexSettingsScreen(
    snapshot: DexRuntimeSnapshot,
    actions: DexSettingsActions,
    onOpenFullSettings: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    enableHover: Boolean,
    entryFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAppDesign.current
    val budget = LocalDexBudget.current
    val config = snapshot.config
    val env = snapshot.environment

    val statusText = when (val mode = snapshot.sessionMode) {
        is DexSessionMode.Active -> "${mode.profile.name} • ${mode.reason.label}"
        DexSessionMode.MobilePortrait -> "Inactivo (vista móvil vertical)"
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Left column: live diagnostics + quick links
        LazyColumn(
            modifier = Modifier
                .weight(0.36f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Modo DEX y experiencia horizontal / TV",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary,
                )
            }

            item {
                DexGlassPanel(elevated = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (env.isTelevision) Icons.Rounded.Tv else Icons.Rounded.DesktopWindows,
                                contentDescription = null,
                                tint = tokens.colors.primaryAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Estado actual",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.colors.textPrimary,
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = tokens.colors.primaryAccent,
                        )
                        Text(
                            text = "Entorno: TV=${if (env.isTelevision) "Sí" else "No"} • " +
                                "DeX=${if (env.isDeskMode) "Sí" else "No"} • " +
                                "Horiz=${if (env.isLandscape) "Sí" else "No"} • " +
                                "Ext=${if (env.hasExternalDisplay) "Sí" else "No"} • " +
                                "Ventana=${env.widthDp}×${env.heightDp} dp",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.colors.textSecondary,
                        )
                        Text(
                            text = "Perfil rendimiento: ${budget.tier.name} • Blur=${if (budget.allowOpticalBlur) "On" else "Off"} • " +
                                "Cap=${budget.maxVideoHeightPx?.let { "${it}p" } ?: "Auto"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.colors.textMuted,
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DexActionButton(
                        label = "Apariencia y estilos",
                        icon = Icons.Rounded.Palette,
                        onClick = onOpenAppearanceStudio,
                        enableHover = enableHover,
                        testTag = "dex_settings_open_appearance",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DexActionButton(
                        label = "Todos los ajustes",
                        icon = Icons.Rounded.Settings,
                        onClick = onOpenFullSettings,
                        enableHover = enableHover,
                        testTag = "dex_settings_open_full",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DexActionButton(
                        label = "Restablecer Modo DEX",
                        icon = Icons.Rounded.RestartAlt,
                        onClick = actions.onResetDefaults,
                        enableHover = enableHover,
                        testTag = "dex_settings_reset",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Right column: interactive Modo DEX controls
        LazyColumn(
            modifier = Modifier.weight(0.64f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item {
                DexGlassPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Activación",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.textPrimary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DexManualPolicy.entries.forEachIndexed { idx, policy ->
                                DexFilterPill(
                                    label = policy.label,
                                    selected = config.manualPolicy == policy,
                                    enableHover = enableHover,
                                    testTag = "dex_manual_${policy.name.lowercase()}",
                                    onClick = { actions.onUpdateManualPolicy(policy) },
                                    modifier = if (idx == 0) {
                                        Modifier.focusRequester(entryFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }
                        Text(
                            text = config.manualPolicy.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.textSecondary,
                        )
                    }
                }
            }

            item {
                DexGlassPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Detección automática",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.textPrimary,
                        )
                        DexToggleRow(
                            icon = Icons.Rounded.Tv,
                            title = "Detectar Android TV / Google TV",
                            subtitle = "Activa perfil 10 pies con márgenes de overscan y D-pad.",
                            checked = config.autoDetectTv,
                            enableHover = enableHover,
                            testTag = "dex_toggle_auto_tv",
                            onToggle = { actions.onUpdateAutoDetectTv(!config.autoDetectTv) },
                        )
                        DexToggleRow(
                            icon = Icons.Rounded.DesktopWindows,
                            title = "Detectar Samsung DeX / Escritorio",
                            subtitle = "Activa perfil de escritorio con hover y atajos de teclado.",
                            checked = config.autoDetectDex,
                            enableHover = enableHover,
                            testTag = "dex_toggle_auto_dex",
                            onToggle = { actions.onUpdateAutoDetectDex(!config.autoDetectDex) },
                        )
                        DexToggleRow(
                            icon = Icons.Rounded.Keyboard,
                            title = "Teclado virtual en Buscador TV",
                            subtitle = "Muestra un teclado en pantalla navegable con control remoto.",
                            checked = config.showVirtualSearchKeyboard,
                            enableHover = enableHover,
                            testTag = "dex_toggle_virtual_kb",
                            onToggle = {
                                actions.onUpdateShowVirtualKeyboard(!config.showVirtualSearchKeyboard)
                            },
                        )
                    }
                }
            }

            item {
                DexGlassPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Adaptar en orientación horizontal",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.textPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DexLandscapePolicy.entries.forEach { policy ->
                                DexFilterPill(
                                    label = policy.label,
                                    selected = config.landscapePolicy == policy,
                                    enableHover = enableHover,
                                    testTag = "dex_landscape_${policy.name.lowercase()}",
                                    onClick = { actions.onUpdateLandscapePolicy(policy) },
                                )
                            }
                        }
                        Text(
                            text = config.landscapePolicy.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.textSecondary,
                        )
                    }
                }
            }

            item {
                DexGlassPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Perfil visual y rendimiento",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.colors.textPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DexProfileOverride.entries.forEach { profile ->
                                DexFilterPill(
                                    label = profile.label,
                                    selected = config.profileOverride == profile,
                                    enableHover = enableHover,
                                    testTag = "dex_profile_${profile.name.lowercase()}",
                                    onClick = { actions.onUpdateProfileOverride(profile) },
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DexEffectsMode.entries.forEach { mode ->
                                DexFilterPill(
                                    label = mode.label,
                                    selected = config.effectsMode == mode,
                                    enableHover = enableHover,
                                    testTag = "dex_effects_${mode.name.lowercase()}",
                                    onClick = { actions.onUpdateEffectsMode(mode) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable compact dialog opened from classic Settings (`Ajustes → Modo DEX`).
 */
@Composable
fun DexSettingsDialog(
    snapshot: DexRuntimeSnapshot,
    actions: DexSettingsActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAppDesign.current
    val config = snapshot.config

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("dex_settings_dialog"),
            shape = tokens.shapes.dialog,
            color = dexGlassSurfaceColor(tokens, elevated = true),
            border = BorderStroke(1.dp, tokens.colors.borderStrong),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = tokens.colors.primaryAccent,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "Modo DEX (TV y Horizontal)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.colors.textPrimary,
                            )
                            Text(
                                text = when (val mode = snapshot.sessionMode) {
                                    is DexSessionMode.Active -> "Activo: ${mode.profile.name} (${mode.reason.label})"
                                    DexSessionMode.MobilePortrait -> "Inactivo en esta pantalla"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.colors.primaryAccent,
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Activación",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.colors.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DexManualPolicy.entries.forEach { policy ->
                            DexFilterPill(
                                label = "${policy.label} — ${policy.description}",
                                selected = config.manualPolicy == policy,
                                onClick = { actions.onUpdateManualPolicy(policy) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                item {
                    DexToggleRow(
                        icon = Icons.Rounded.Tv,
                        title = "Detección automática de TV",
                        subtitle = "Android TV / Google TV",
                        checked = config.autoDetectTv,
                        enableHover = true,
                        testTag = "dex_dlg_auto_tv",
                        onToggle = { actions.onUpdateAutoDetectTv(!config.autoDetectTv) },
                    )
                    Spacer(Modifier.height(8.dp))
                    DexToggleRow(
                        icon = Icons.Rounded.DesktopWindows,
                        title = "Detección automática de DeX",
                        subtitle = "Samsung DeX / escritorio",
                        checked = config.autoDetectDex,
                        enableHover = true,
                        testTag = "dex_dlg_auto_dex",
                        onToggle = { actions.onUpdateAutoDetectDex(!config.autoDetectDex) },
                    )
                }

                item {
                    Text(
                        text = "Orientación horizontal",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.colors.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DexLandscapePolicy.entries.forEach { policy ->
                            DexFilterPill(
                                label = policy.label,
                                selected = config.landscapePolicy == policy,
                                onClick = { actions.onUpdateLandscapePolicy(policy) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        DexActionButton(
                            label = "Cerrar",
                            primary = true,
                            onClick = onDismiss,
                            testTag = "dex_settings_dialog_close",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DexToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enableHover: Boolean,
    testTag: String,
    onToggle: () -> Unit,
) {
    val tokens = LocalAppDesign.current
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .dexFocusable(
                shape = shape,
                onClick = onToggle,
                enableHover = enableHover,
                focusedScale = 1.015f,
                unfocusedBorderColor = tokens.colors.border.copy(alpha = 0.5f),
            ),
        shape = shape,
        color = tokens.colors.surfaceContainerLow.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) tokens.colors.primaryAccent else tokens.colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(4.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = tokens.colors.onPrimaryAccent,
                    checkedTrackColor = tokens.colors.primaryAccent,
                ),
            )
        }
    }
}

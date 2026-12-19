package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdminAuditLogEntry
import com.example.domain.model.AdminRoleRecord
import com.example.domain.model.EconomyConfig
import com.example.domain.model.PublicUserProfile
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun LazyListScope.adminEconomyTabItems(
    economyConfig: EconomyConfig,
    busy: Boolean,
    onSaveEconomy: (EconomyConfig) -> Unit,
) {
    item(key = "admin_economy_card") {
        AdminEconomyConfigCard(
            currentConfig = economyConfig,
            busy = busy,
            onSaveEconomy = onSaveEconomy,
        )
    }
}

@Composable
private fun AdminEconomyConfigCard(
    currentConfig: EconomyConfig,
    busy: Boolean,
    onSaveEconomy: (EconomyConfig) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var welcomeText by remember(currentConfig.updatedAtMs) { mutableStateOf(currentConfig.welcomeBonus.toString()) }
    var episodeText by remember(currentConfig.updatedAtMs) { mutableStateOf(currentConfig.pointsPerEpisode.toString()) }
    var completedText by remember(currentConfig.updatedAtMs) { mutableStateOf(currentConfig.pointsPerCompletedTitle.toString()) }
    var savedText by remember(currentConfig.updatedAtMs) { mutableStateOf(currentConfig.pointsPerSavedTitle.toString()) }
    var dailyCapText by remember(currentConfig.updatedAtMs) { mutableStateOf(currentConfig.dailyEarnedCap.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val previewCap = dailyCapText.toIntOrNull()?.coerceIn(0, 10_000) ?: 0
    val previewEp = episodeText.toIntOrNull()?.coerceIn(0, 500) ?: 0
    val epsToReachCap = if (previewCap > 0 && previewEp > 0) (previewCap + previewEp - 1) / previewEp else 0

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_economy_card"),
        shape = RoundedCornerShape(22.dp),
        borderColor = KoriPalette.BadgeAmber.copy(alpha = 0.45f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Savings, contentDescription = null, tint = KoriPalette.BadgeAmber)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Parámetros de Economía y Anti-Farming",
                        style = MaterialTheme.typography.titleMedium,
                        color = KoriPalette.TextPrimary,
                    )
                    Text(
                        text = "Controla los puntos otorgados por episodio, series y el límite diario global.",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextSecondary,
                    )
                }
            }

            // Quick economy presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Equilibrado" to EconomyConfig(
                        welcomeBonus = 150,
                        pointsPerEpisode = 15,
                        pointsPerCompletedTitle = 60,
                        pointsPerSavedTitle = 10,
                        dailyEarnedCap = 180,
                    ),
                    "Generoso" to EconomyConfig(
                        welcomeBonus = 250,
                        pointsPerEpisode = 25,
                        pointsPerCompletedTitle = 100,
                        pointsPerSavedTitle = 15,
                        dailyEarnedCap = 350,
                    ),
                    "Estricto" to EconomyConfig(
                        welcomeBonus = 100,
                        pointsPerEpisode = 10,
                        pointsPerCompletedTitle = 40,
                        pointsPerSavedTitle = 5,
                        dailyEarnedCap = 100,
                    ),
                ).forEach { (label, preset) ->
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                welcomeText = preset.welcomeBonus.toString()
                                episodeText = preset.pointsPerEpisode.toString()
                                completedText = preset.pointsPerCompletedTitle.toString()
                                savedText = preset.pointsPerSavedTitle.toString()
                                dailyCapText = preset.dailyEarnedCap.toString()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = presetTheme.primaryAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = welcomeText,
                    onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 4) welcomeText = raw },
                    label = { Text("Bono inicial") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_econ_welcome_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
                OutlinedTextField(
                    value = dailyCapText,
                    onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 5) dailyCapText = raw },
                    label = { Text("Tope diario (pts)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_econ_cap_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = episodeText,
                    onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 3) episodeText = raw },
                    label = { Text("Por episodio") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_econ_episode_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
                OutlinedTextField(
                    value = completedText,
                    onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 4) completedText = raw },
                    label = { Text("Serie completa") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_econ_completed_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
            }

            OutlinedTextField(
                value = savedText,
                onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 3) savedText = raw },
                label = { Text("Por guardar serie en lista") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("admin_econ_saved_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = presetTheme.infoBannerBg,
                border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.25f)),
            ) {
                Text(
                    text = if (previewCap == 0) {
                        "Sin tope diario activo (solo aplica unicidad de por vida por episodio y título)."
                    } else {
                        "Con $previewEp pts/episodio y tope de $previewCap pts/día, un usuario alcanza el límite diario con ~$epsToReachCap episodios nuevos."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextSecondary,
                    modifier = Modifier.padding(12.dp),
                )
            }

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
            }

            Button(
                onClick = {
                    val welcome = welcomeText.toIntOrNull()
                    val ep = episodeText.toIntOrNull()
                    val comp = completedText.toIntOrNull()
                    val saved = savedText.toIntOrNull()
                    val cap = dailyCapText.toIntOrNull()
                    if (welcome == null || ep == null || comp == null || saved == null || cap == null) {
                        errorMsg = "Completa todos los campos con números válidos."
                        return@Button
                    }
                    errorMsg = null
                    onSaveEconomy(
                        EconomyConfig(
                            welcomeBonus = welcome.coerceIn(0, 5_000),
                            pointsPerEpisode = ep.coerceIn(0, 500),
                            pointsPerCompletedTitle = comp.coerceIn(0, 1_000),
                            pointsPerSavedTitle = saved.coerceIn(0, 500),
                            dailyEarnedCap = cap.coerceIn(0, 10_000),
                        ),
                    )
                },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("admin_save_economy_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KoriPalette.BadgeAmber,
                    contentColor = presetTheme.onPrimaryAccent,
                ),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Guardar reglas de economía", fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun LazyListScope.adminRolesTabItems(
    roles: List<AdminRoleRecord>,
    users: List<PublicUserProfile>,
    busy: Boolean,
    onUpsertRole: (AdminRoleRecord, onSuccess: () -> Unit) -> Unit,
    onRevokeRole: (String) -> Unit,
) {
    item(key = "admin_roles_manager_card") {
        AdminRolesManagerCard(
            roles = roles,
            users = users,
            busy = busy,
            onUpsertRole = onUpsertRole,
            onRevokeRole = onRevokeRole,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminRolesManagerCard(
    roles: List<AdminRoleRecord>,
    users: List<PublicUserProfile>,
    busy: Boolean,
    onUpsertRole: (AdminRoleRecord, onSuccess: () -> Unit) -> Unit,
    onRevokeRole: (String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var targetUid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var displayLabel by remember { mutableStateOf("Moderador") }
    var active by remember { mutableStateOf(true) }
    var canCatalog by remember { mutableStateOf(false) }
    var canEvents by remember { mutableStateOf(false) }
    var canEconomy by remember { mutableStateOf(false) }
    var canGifts by remember { mutableStateOf(false) }
    var canModerate by remember { mutableStateOf(true) }
    var canCustomize by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var pendingRevokeRole by remember { mutableStateOf<AdminRoleRecord?>(null) }

    pendingRevokeRole?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRevokeRole = null },
            title = { Text("Revocar rol delegado") },
            text = {
                Text("Se eliminarán de inmediato los privilegios de ${target.displayLabel} (${target.email.ifBlank { target.userId }}).")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeRole(target.userId)
                        pendingRevokeRole = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                ) {
                    Text("Revocar", color = KoriPalette.TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRevokeRole = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_roles_form_card"),
            shape = RoundedCornerShape(22.dp),
            borderColor = presetTheme.primaryAccent.copy(alpha = 0.45f),
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = KoriPalette.BadgeAmber)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Delegar Permisos de Administrador",
                            style = MaterialTheme.typography.titleMedium,
                            color = KoriPalette.TextPrimary,
                        )
                        Text(
                            text = "Asigna capacidades específicas por cuenta. Solo el Super Admin puede editar roles.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextSecondary,
                        )
                    }
                }

                if (users.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        users.take(15).forEach { user ->
                            val selected = targetUid == user.userId
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        targetUid = user.userId
                                        val existing = roles.firstOrNull { it.userId == user.userId }
                                        if (existing != null) {
                                            email = existing.email
                                            displayLabel = existing.displayLabel
                                            active = existing.active
                                            canCatalog = existing.canManageCatalog
                                            canEvents = existing.canManageEvents
                                            canEconomy = existing.canManageEconomy
                                            canGifts = existing.canGrantRewards
                                            canModerate = existing.canModerateUsers
                                            canCustomize = existing.canCustomizeIdentity
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ModularFramedAvatar(
                                        avatarType = user.avatarType,
                                        avatarValue = user.avatarValue,
                                        username = user.username,
                                        frameConfig = user.activeFrame,
                                        size = 28.dp,
                                        animate = false,
                                    )
                                    com.example.ui.components.VerifiedIdentityName(
                                        text = if (user.formattedHandle.isNotBlank()) user.formattedHandle else user.username,
                                        profile = user,
                                        textStyle = MaterialTheme.typography.labelMedium,
                                        defaultColor = if (selected) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                        badgeSize = 13.dp,
                                        animateBadge = false,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = targetUid,
                    onValueChange = { targetUid = it },
                    label = { Text("UID de la cuenta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_role_uid_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = displayLabel,
                        onValueChange = { if (it.length <= 40) displayLabel = it },
                        label = { Text("Etiqueta del rol") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = adminInputColors(),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (it.length <= 120) email = it },
                        label = { Text("Correo (referencia)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(14.dp),
                        colors = adminInputColors(),
                    )
                }

                RoleToggleRow("Rol activo", active, { active = it })
                RoleToggleRow("Gestionar Catálogo de Tienda", canCatalog, { canCatalog = it })
                RoleToggleRow("Publicar Eventos Globales", canEvents, { canEvents = it })
                RoleToggleRow("Configurar Economía de Puntos", canEconomy, { canEconomy = it })
                RoleToggleRow("Enviar Monedas y Regalos", canGifts, { canGifts = it })
                RoleToggleRow("Moderar Cuentas y Renombrar @", canModerate, { canModerate = it })
                RoleToggleRow("Personalizar Identidad y Emblemas", canCustomize, { canCustomize = it })

                formError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
                }

                Button(
                    onClick = {
                        val cleanUid = targetUid.trim()
                        if (cleanUid.isEmpty() || cleanUid == "guest") {
                            formError = "Ingresa un UID de cuenta válido."
                            return@Button
                        }
                        if (displayLabel.trim().isEmpty()) {
                            formError = "Asigna una etiqueta al rol."
                            return@Button
                        }
                        formError = null
                        onUpsertRole(
                            AdminRoleRecord(
                                userId = cleanUid,
                                email = email.trim(),
                                displayLabel = displayLabel.trim(),
                                canManageCatalog = canCatalog,
                                canManageEvents = canEvents,
                                canManageEconomy = canEconomy,
                                canGrantRewards = canGifts,
                                canModerateUsers = canModerate,
                                canCustomizeIdentity = canCustomize,
                                active = active,
                            ),
                        ) {
                            targetUid = ""
                            email = ""
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("admin_save_role_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = presetTheme.primaryAccent,
                        contentColor = presetTheme.onPrimaryAccent,
                    ),
                ) {
                    Text("Guardar rol delegado", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(
            text = "Roles delegados (${roles.size})",
            style = MaterialTheme.typography.titleMedium,
            color = KoriPalette.TextPrimary,
        )

        if (roles.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "No hay administradores delegados configurados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        } else {
            roles.forEach { role ->
                val caps = buildList {
                    if (role.canManageCatalog) add("Catálogo")
                    if (role.canManageEvents) add("Eventos")
                    if (role.canManageEconomy) add("Economía")
                    if (role.canGrantRewards) add("Regalos")
                    if (role.canModerateUsers) add("Moderación")
                    if (role.canCustomizeIdentity) add("Personalizar")
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_role_row_${role.userId}"),
                    shape = RoundedCornerShape(18.dp),
                    borderColor = if (role.active) KoriPalette.BadgeAmber.copy(alpha = 0.45f) else presetTheme.glassBorder,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${role.displayLabel}${if (!role.active) " (Pausado)" else ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (role.active) KoriPalette.TextPrimary else KoriPalette.TextMuted,
                                )
                                Text(
                                    text = role.email.ifBlank { "UID: ${role.userId}" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        targetUid = role.userId
                                        email = role.email
                                        displayLabel = role.displayLabel
                                        active = role.active
                                        canCatalog = role.canManageCatalog
                                        canEvents = role.canManageEvents
                                        canEconomy = role.canManageEconomy
                                        canGifts = role.canGrantRewards
                                        canModerate = role.canModerateUsers
                                        canCustomize = role.canCustomizeIdentity
                                    },
                                    enabled = !busy,
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Editar rol",
                                        tint = presetTheme.primaryAccent,
                                    )
                                }
                                IconButton(
                                    onClick = { pendingRevokeRole = role },
                                    enabled = !busy,
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Revocar rol",
                                        tint = KoriPalette.ErrorRed,
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (caps.isEmpty()) {
                                Text(
                                    text = "Sin capacidades activas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextMuted,
                                )
                            } else {
                                caps.forEach { cap ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = presetTheme.activePillBg,
                                    ) {
                                        Text(
                                            text = cap,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = presetTheme.primaryAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = KoriPalette.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = presetTheme.onPrimaryAccent,
                checkedTrackColor = presetTheme.primaryAccent,
            ),
        )
    }
}

fun LazyListScope.adminAuditTabItems(
    logs: List<AdminAuditLogEntry>,
) {
    item(key = "admin_audit_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = KoriPalette.BadgeAmber)
            Text(
                text = "Registro de Auditoría (${logs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )
        }
    }

    if (logs.isEmpty()) {
        item(key = "admin_audit_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Aún no hay acciones registradas en auditoría.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        items(logs, key = { "audit_${it.logId}" }) { log ->
            AdminAuditLogCard(log = log)
        }
    }
}

@Composable
private fun AdminAuditLogCard(log: AdminAuditLogEntry) {
    val presetTheme = LocalArcticTheme.current
    val dateLabel = remember(log.createdAtMs) {
        if (log.createdAtMs <= 0L) "" else SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(log.createdAtMs))
    }
    val badgeColor = when {
        log.action.contains("BAN") -> KoriPalette.ErrorRed
        log.action.contains("ROLE") || log.action.contains("ECONOMY") -> KoriPalette.BadgeAmber
        log.action.contains("GIFT") -> KoriPalette.BadgeEmerald
        else -> presetTheme.primaryAccent
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_audit_row_${log.logId}"),
        shape = RoundedCornerShape(16.dp),
        borderColor = badgeColor.copy(alpha = 0.3f),
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = log.action,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextMuted,
                    )
                }
            }

            Text(
                text = log.summary,
                style = MaterialTheme.typography.bodySmall,
                color = KoriPalette.TextPrimary,
            )

            Text(
                text = "Actor: ${log.actorEmail} • Objetivo: ${log.targetId.take(24)}",
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

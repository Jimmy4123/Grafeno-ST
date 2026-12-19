package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BanDurationOption
import com.example.domain.model.HandleValidator
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.UserBanRecord
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BanReasonPresets = listOf(
    "Spam o abuso en comunidad",
    "Contenido inapropiado en perfil",
    "Conducta indebida",
    "Incumplimiento de normas",
)

fun LazyListScope.adminModerationTabItems(
    users: List<PublicUserProfile>,
    bansByUser: Map<String, UserBanRecord>,
    busy: Boolean,
    onSetBanStatus: (
        uid: String,
        username: String,
        banned: Boolean,
        reason: String,
        duration: BanDurationOption,
        purgeProfile: Boolean,
    ) -> Unit,
    onForceRenameHandle: (
        targetUid: String,
        newRawHandle: String,
        reason: String,
        onSuccess: () -> Unit,
    ) -> Unit,
) {
    item(key = "admin_manual_ban_card") {
        AdminManualBanCard(
            busy = busy,
            onBanUid = { uid, reason, duration, purge ->
                onSetBanStatus(uid, "", true, reason, duration, purge)
            },
        )
    }

    val activeBans = bansByUser.values.filter { it.isActiveAt() }.sortedByDescending { it.updatedAtMs }
    item(key = "admin_banned_header") {
        Text(
            text = "Cuentas suspendidas activas (${activeBans.size})",
            style = MaterialTheme.typography.titleMedium,
            color = KoriPalette.TextPrimary,
        )
    }

    if (activeBans.isEmpty()) {
        item(key = "admin_no_bans") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "No hay cuentas suspendidas actualmente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        items(activeBans, key = { "ban_${it.userId}" }) { ban ->
            var confirmUnban by remember(ban.userId) { mutableStateOf(false) }
            val expiresLabel = remember(ban.expiresAtMs) {
                if (ban.expiresAtMs <= 0L) {
                    "Permanente"
                } else {
                    val fmt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
                    "Expira: ${fmt.format(Date(ban.expiresAtMs))}"
                }
            }

            if (confirmUnban) {
                AlertDialog(
                    onDismissRequest = { confirmUnban = false },
                    title = { Text("Levantar suspensión") },
                    text = { Text("¿Permitir de nuevo el acceso a ${ban.username.ifBlank { ban.userId }}?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmUnban = false
                                onSetBanStatus(ban.userId, ban.username, false, "", BanDurationOption.PERMANENT, false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.BadgeEmerald),
                        ) {
                            Text("Desbanear", color = MaterialTheme.colorScheme.background)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmUnban = false }) { Text("Cancelar") }
                    },
                )
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth().testTag("admin_banned_row_${ban.userId}"),
                shape = RoundedCornerShape(18.dp),
                borderColor = KoriPalette.ErrorRed.copy(alpha = 0.5f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = ban.username.ifBlank { "Usuario ${ban.userId.take(12)}…" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KoriPalette.TextPrimary,
                        )
                        Text(
                            text = "UID: ${ban.userId} • $expiresLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = ban.reason.ifBlank { "Cuenta suspendida" },
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriPalette.ErrorRed,
                        )
                    }
                    OutlinedButton(
                        onClick = { confirmUnban = true },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_unban_${ban.userId}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KoriPalette.BadgeEmerald.copy(alpha = 0.65f)),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KoriPalette.BadgeEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Desbanear", color = KoriPalette.BadgeEmerald)
                    }
                }
            }
        }
    }

    item(key = "admin_community_accounts_card") {
        AdminCommunityAccountsDirectory(
            users = users,
            bansByUser = bansByUser,
            busy = busy,
            onBanUser = { user, reason, duration, purge ->
                onSetBanStatus(user.userId, user.username, true, reason, duration, purge)
            },
            onUnbanUser = { user ->
                onSetBanStatus(user.userId, user.username, false, "", BanDurationOption.PERMANENT, false)
            },
            onForceRenameHandle = onForceRenameHandle,
        )
    }
}

@Composable
private fun AdminManualBanCard(
    busy: Boolean,
    onBanUid: (uid: String, reason: String, duration: BanDurationOption, purgeProfile: Boolean) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var targetUid by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf(BanReasonPresets.first()) }
    var duration by remember { mutableStateOf(BanDurationOption.DAYS_7) }
    var purgeProfile by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingManualConfirm by remember { mutableStateOf<String?>(null) }

    pendingManualConfirm?.let { cleanUid ->
        AlertDialog(
            onDismissRequest = { pendingManualConfirm = null },
            title = { Text("Confirmar suspensión") },
            text = {
                Text("¿Suspender la cuenta $cleanUid durante ${duration.label}? Motivo: $reason")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingManualConfirm = null
                        onBanUid(cleanUid, reason, duration, purgeProfile)
                        targetUid = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                ) {
                    Text("Suspender", color = KoriPalette.TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingManualConfirm = null }) { Text("Cancelar") }
            },
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = KoriPalette.ErrorRed.copy(alpha = 0.4f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = KoriPalette.ErrorRed)
                Text(
                    text = "Moderación y Suspensión de Cuentas",
                    style = MaterialTheme.typography.titleMedium,
                    color = KoriPalette.TextPrimary,
                )
            }

            OutlinedTextField(
                value = targetUid,
                onValueChange = { targetUid = it },
                label = { Text("UID de la cuenta a suspender") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_ban_uid_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            Text(
                text = "Duración de la suspensión",
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.TextSecondary,
            )
            BanDurationSelectorRow(selected = duration, onSelect = { duration = it })

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BanReasonPresets.forEach { preset ->
                    val selected = reason == preset
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { reason = preset },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) KoriPalette.ErrorRed.copy(alpha = 0.2f) else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) KoriPalette.ErrorRed else presetTheme.glassBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) KoriPalette.ErrorRed else KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { if (it.length <= 240) reason = it },
                label = { Text("Motivo de suspensión") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Eliminar perfil público y @usuario al suspender",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = purgeProfile,
                    onCheckedChange = { purgeProfile = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent),
                )
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
            }

            Button(
                onClick = {
                    val cleanUid = targetUid.trim()
                    if (cleanUid.isEmpty()) {
                        error = "Ingresa un UID válido."
                        return@Button
                    }
                    error = null
                    pendingManualConfirm = cleanUid
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_ban_submit_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KoriPalette.ErrorRed,
                    contentColor = KoriPalette.TextPrimary,
                ),
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Suspender cuenta por UID", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BanDurationSelectorRow(
    selected: BanDurationOption,
    onSelect: (BanDurationOption) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BanDurationOption.entries.forEach { opt ->
            val isSelected = selected == opt
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(opt) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) KoriPalette.ErrorRed.copy(alpha = 0.22f) else presetTheme.glassSurfaceElevated,
                border = BorderStroke(1.dp, if (isSelected) KoriPalette.ErrorRed else presetTheme.glassBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) KoriPalette.ErrorRed else KoriPalette.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminCommunityAccountsDirectory(
    users: List<PublicUserProfile>,
    bansByUser: Map<String, UserBanRecord>,
    busy: Boolean,
    onBanUser: (PublicUserProfile, reason: String, duration: BanDurationOption, purgeProfile: Boolean) -> Unit,
    onUnbanUser: (PublicUserProfile) -> Unit,
    onForceRenameHandle: (
        targetUid: String,
        newRawHandle: String,
        reason: String,
        onSuccess: () -> Unit,
    ) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var search by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<PublicUserProfile?>(null) }
    var banDialogTarget by remember { mutableStateOf<PublicUserProfile?>(null) }

    renameTarget?.let { user ->
        ForceRenameHandleDialog(
            user = user,
            busy = busy,
            onDismiss = { renameTarget = null },
            onConfirm = { newHandle, reason ->
                onForceRenameHandle(user.userId, newHandle, reason) {
                    renameTarget = null
                }
            },
        )
    }

    banDialogTarget?.let { user ->
        var dialogDuration by remember(user.userId) { mutableStateOf(BanDurationOption.DAYS_7) }
        var dialogReason by remember(user.userId) { mutableStateOf(BanReasonPresets.first()) }
        var dialogPurge by remember(user.userId) { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { banDialogTarget = null },
            title = { Text("Suspender ${user.username}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Selecciona duración y motivo para ${if (user.formattedHandle.isNotBlank()) user.formattedHandle else user.userId}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextSecondary,
                    )
                    BanDurationSelectorRow(
                        selected = dialogDuration,
                        onSelect = { dialogDuration = it },
                    )
                    OutlinedTextField(
                        value = dialogReason,
                        onValueChange = { if (it.length <= 240) dialogReason = it },
                        label = { Text("Motivo") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = adminInputColors(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Eliminar perfil público", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = dialogPurge, onCheckedChange = { dialogPurge = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBanUser(user, dialogReason, dialogDuration, dialogPurge)
                        banDialogTarget = null
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                ) {
                    Text("Suspender", color = KoriPalette.TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { banDialogTarget = null }) { Text("Cancelar") }
            },
        )
    }

    val filtered = remember(users, search) {
        val q = search.trim()
        if (q.isEmpty()) users else users.filter {
            it.username.contains(q, ignoreCase = true) ||
                it.handle.contains(q.removePrefix("@"), ignoreCase = true) ||
                it.userId.contains(q, ignoreCase = true)
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Directorio de cuentas (${filtered.size})",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filtrar por @usuario, nombre o UID…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = presetTheme.primaryAccent) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )
            if (filtered.isEmpty()) {
                Text(
                    text = "Sin usuarios que coincidan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.TextSecondary,
                )
            } else {
                filtered.forEach { user ->
                    val isBanned = bansByUser[user.userId]?.isActiveAt() == true
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = presetTheme.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isBanned) KoriPalette.ErrorRed.copy(alpha = 0.55f) else presetTheme.glassBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ModularFramedAvatar(
                                avatarType = user.avatarType,
                                avatarValue = user.avatarValue,
                                username = user.username,
                                frameConfig = user.activeFrame,
                                size = 44.dp,
                                animate = false,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                com.example.ui.components.VerifiedIdentityName(
                                    text = user.username,
                                    profile = user,
                                    textStyle = MaterialTheme.typography.titleSmall,
                                    defaultColor = KoriPalette.TextPrimary,
                                    badgeSize = 14.dp,
                                    animateBadge = false,
                                )
                                Text(
                                    text = listOfNotNull(
                                        user.formattedHandle.takeIf { it.isNotBlank() },
                                        "UID: ${user.userId.take(10)}…",
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { renameTarget = user },
                                enabled = !busy,
                                modifier = Modifier.testTag("admin_rename_user_${user.userId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AlternateEmail,
                                    contentDescription = "Renombrar @usuario de ${user.username}",
                                    tint = presetTheme.primaryAccent,
                                )
                            }
                            if (isBanned) {
                                OutlinedButton(
                                    onClick = { onUnbanUser(user) },
                                    enabled = !busy,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, KoriPalette.BadgeEmerald.copy(alpha = 0.6f)),
                                ) {
                                    Text("Desbanear", color = KoriPalette.BadgeEmerald)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { banDialogTarget = user },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_ban_user_${user.userId}"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.6f)),
                                ) {
                                    Text("Banear", color = KoriPalette.ErrorRed)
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
private fun ForceRenameHandleDialog(
    user: PublicUserProfile,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newHandle: String, reason: String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var newHandleInput by remember(user.userId) { mutableStateOf(user.handle) }
    var reason by remember(user.userId) { mutableStateOf("Moderación de alias") }
    val normalized = HandleValidator.normalize(newHandleInput)
    val formatError = HandleValidator.validateFormat(normalized)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renombrar @usuario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Usuario actual: ${user.username} (${user.formattedHandle.ifBlank { "sin @" }})",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.TextSecondary,
                )
                OutlinedTextField(
                    value = newHandleInput,
                    onValueChange = { if (it.length <= 26) newHandleInput = it },
                    label = { Text("Nuevo @usuario") },
                    prefix = { Text("@") },
                    singleLine = true,
                    isError = formatError != null,
                    supportingText = {
                        Text(
                            text = formatError ?: "Vista previa: @$normalized",
                            color = if (formatError != null) KoriPalette.ErrorRed else presetTheme.primaryAccent,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_force_rename_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = adminInputColors(),
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 120) reason = it },
                    label = { Text("Motivo del cambio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = adminInputColors(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(normalized, reason) },
                enabled = !busy && formatError == null,
                modifier = Modifier.testTag("admin_force_rename_confirm"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = presetTheme.primaryAccent,
                    contentColor = presetTheme.onPrimaryAccent,
                ),
            ) {
                Text("Aplicar alias", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

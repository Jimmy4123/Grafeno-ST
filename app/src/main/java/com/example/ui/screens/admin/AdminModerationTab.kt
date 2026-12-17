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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.UserBanRecord
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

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
    onSetBanStatus: (uid: String, username: String, banned: Boolean, reason: String, purgeProfile: Boolean) -> Unit,
) {
    item(key = "admin_manual_ban_card") {
        AdminManualBanCard(
            busy = busy,
            onBanUid = { uid, reason, purge ->
                onSetBanStatus(uid, "", true, reason, purge)
            },
        )
    }

    val activeBans = bansByUser.values.filter { it.banned }.sortedByDescending { it.updatedAtMs }
    item(key = "admin_banned_header") {
        Text(
            text = "Cuentas suspendidas (${activeBans.size})",
            style = MaterialTheme.typography.titleMedium,
            color = KoriPalette.TextPrimary,
        )
    }

    if (activeBans.isEmpty()) {
        item(key = "admin_no_bans") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "No hay cuentas baneadas actualmente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        items(activeBans, key = { "ban_${it.userId}" }) { ban ->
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
                            text = "UID: ${ban.userId}",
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
                        onClick = { onSetBanStatus(ban.userId, ban.username, false, "", false) },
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
            onBanUser = { user, reason, purge ->
                onSetBanStatus(user.userId, user.username, true, reason, purge)
            },
            onUnbanUser = { user ->
                onSetBanStatus(user.userId, user.username, false, "", false)
            },
        )
    }
}

@Composable
private fun AdminManualBanCard(
    busy: Boolean,
    onBanUid: (uid: String, reason: String, purgeProfile: Boolean) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var targetUid by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf(BanReasonPresets.first()) }
    var purgeProfile by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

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
                    text = "Moderación y Ban de Cuentas",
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
                label = { Text("Motivo del baneo") },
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
                    text = "Eliminar perfil de Comunidad al banear",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextPrimary,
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
                    onBanUid(cleanUid, reason, purgeProfile)
                    targetUid = ""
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
                Text("Banear cuenta por UID", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminCommunityAccountsDirectory(
    users: List<PublicUserProfile>,
    bansByUser: Map<String, UserBanRecord>,
    busy: Boolean,
    onBanUser: (PublicUserProfile, reason: String, purgeProfile: Boolean) -> Unit,
    onUnbanUser: (PublicUserProfile) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var search by remember { mutableStateOf("") }
    val filtered = remember(users, search) {
        val q = search.trim()
        if (q.isEmpty()) users else users.filter {
            it.username.contains(q, ignoreCase = true) || it.userId.contains(q, ignoreCase = true)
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
                placeholder = { Text("Filtrar por nombre o UID…") },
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
                    val isBanned = bansByUser[user.userId]?.banned == true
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                Text(
                                    text = user.username,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KoriPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "UID: ${user.userId.take(16)}… • ${user.savedCount} títulos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextMuted,
                                    maxLines = 1,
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
                                    onClick = { onBanUser(user, BanReasonPresets.first(), true) },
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

package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccountPointsBreakdown
import com.example.domain.model.AdminRoleRecord
import com.example.domain.model.BanDurationOption
import com.example.domain.model.HandleValidator
import com.example.domain.model.ModerationNoteKind
import com.example.domain.model.ModerationReport
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.UserAdminGrant
import com.example.domain.model.UserBanRecord
import com.example.domain.model.UserWarningRecord
import com.example.domain.model.WarningSeverity
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.VerifiedIdentityName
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

private enum class AccountFilter(val label: String) {
    ALL("Todas"),
    ACTIVE("Activas"),
    BANNED("Suspendidas"),
    STAFF("Staff"),
    WITH_BONUS("Con bonus"),
    WITH_REPORTS("Con reportes"),
}

private enum class AccountSort(val label: String) {
    RECENT("Recientes"),
    POINTS("Más puntos"),
    EPISODES("Más episodios"),
    REPORTS("Más reportes"),
}

fun LazyListScope.adminModerationTabItems(
    users: List<PublicUserProfile>,
    bansByUser: Map<String, UserBanRecord>,
    grantsByUser: Map<String, UserAdminGrant>,
    staffRoles: List<AdminRoleRecord>,
    reports: List<ModerationReport>,
    warnings: List<UserWarningRecord>,
    breakdowns: Map<String, AccountPointsBreakdown>,
    initialInspectUid: String,
    busy: Boolean,
    onRequestBreakdown: (uid: String, forceRefresh: Boolean) -> Unit,
    onAddWarningOrNote: (uid: String, ModerationNoteKind, WarningSeverity, String, () -> Unit) -> Unit,
    onToggleWarningActive: (warningId: String, active: Boolean) -> Unit,
    onQuickGiftUser: (uid: String) -> Unit,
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
                Text("No hay cuentas suspendidas actualmente.", style = MaterialTheme.typography.bodyMedium, color = KoriPalette.TextSecondary)
            }
        }
    } else {
        items(activeBans, key = { "ban_${it.userId}" }) { ban ->
            var confirmUnban by remember(ban.userId) { mutableStateOf(false) }
            val expiresLabel = remember(ban.expiresAtMs) {
                if (ban.expiresAtMs <= 0L) "Permanente"
                else "Expira: ${SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(ban.expiresAtMs))}"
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
                    dismissButton = { TextButton(onClick = { confirmUnban = false }) { Text("Cancelar") } },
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
                        Text(ban.username.ifBlank { "Usuario ${ban.userId.take(12)}…" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = KoriPalette.TextPrimary)
                        Text("UID: ${ban.userId} • $expiresLabel", style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ban.reason.ifBlank { "Cuenta suspendida" }, style = MaterialTheme.typography.bodySmall, color = KoriPalette.ErrorRed)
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
            grantsByUser = grantsByUser,
            staffRoles = staffRoles,
            reports = reports,
            warnings = warnings,
            breakdowns = breakdowns,
            initialInspectUid = initialInspectUid,
            busy = busy,
            onRequestBreakdown = onRequestBreakdown,
            onAddWarningOrNote = onAddWarningOrNote,
            onToggleWarningActive = onToggleWarningActive,
            onQuickGiftUser = onQuickGiftUser,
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
            text = { Text("¿Suspender la cuenta $cleanUid durante ${duration.label}? Motivo: $reason") },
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
            dismissButton = { TextButton(onClick = { pendingManualConfirm = null }) { Text("Cancelar") } },
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = KoriPalette.ErrorRed.copy(alpha = 0.4f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = KoriPalette.ErrorRed)
                Text("Suspensión rápida por UID", style = MaterialTheme.typography.titleMedium, color = KoriPalette.TextPrimary)
            }
            OutlinedTextField(
                value = targetUid,
                onValueChange = { targetUid = it },
                label = { Text("UID de la cuenta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_ban_uid_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )
            BanDurationSelectorRow(selected = duration, onSelect = { duration = it })
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(preset, style = MaterialTheme.typography.labelSmall, color = if (selected) KoriPalette.ErrorRed else KoriPalette.TextSecondary)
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
                Text("Ocultar perfil público y @usuario al suspender", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = purgeProfile, onCheckedChange = { purgeProfile = it }, colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent))
            }
            error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed) }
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
                colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed, contentColor = KoriPalette.TextPrimary),
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Suspender cuenta", fontWeight = FontWeight.Bold)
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
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCommunityAccountsDirectory(
    users: List<PublicUserProfile>,
    bansByUser: Map<String, UserBanRecord>,
    grantsByUser: Map<String, UserAdminGrant>,
    staffRoles: List<AdminRoleRecord>,
    reports: List<ModerationReport>,
    warnings: List<UserWarningRecord>,
    breakdowns: Map<String, AccountPointsBreakdown>,
    initialInspectUid: String,
    busy: Boolean,
    onRequestBreakdown: (uid: String, forceRefresh: Boolean) -> Unit,
    onAddWarningOrNote: (uid: String, ModerationNoteKind, WarningSeverity, String, () -> Unit) -> Unit,
    onToggleWarningActive: (warningId: String, active: Boolean) -> Unit,
    onQuickGiftUser: (uid: String) -> Unit,
    onBanUser: (PublicUserProfile, reason: String, duration: BanDurationOption, purgeProfile: Boolean) -> Unit,
    onUnbanUser: (PublicUserProfile) -> Unit,
    onForceRenameHandle: (String, String, String, () -> Unit) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val clipboard = LocalClipboardManager.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AccountFilter.ALL) }
    var sort by remember { mutableStateOf(AccountSort.RECENT) }
    var expandedUid by remember(initialInspectUid) { mutableStateOf(initialInspectUid) }
    var renameTarget by remember { mutableStateOf<PublicUserProfile?>(null) }
    var banDialogTarget by remember { mutableStateOf<PublicUserProfile?>(null) }

    LaunchedEffect(initialInspectUid) {
        if (initialInspectUid.isNotBlank()) {
            expandedUid = initialInspectUid
            onRequestBreakdown(initialInspectUid, false)
        }
    }

    val staffUids = remember(staffRoles) { staffRoles.filter { it.active }.map { it.userId }.toSet() }
    val reportsReceivedByUid = remember(reports) {
        reports.groupBy { it.targetUserId.ifBlank { if (it.reportType.name == "PROFILE") it.targetId else "" } }
            .filterKeys { it.isNotBlank() }
    }
    val reportsFiledByUid = remember(reports) { reports.groupBy { it.reporterId }.filterKeys { it.isNotBlank() } }
    val warningsByUid = remember(warnings) { warnings.groupBy { it.targetUserId } }

    renameTarget?.let { user ->
        ForceRenameHandleDialog(
            user = user, busy = busy,
            onDismiss = { renameTarget = null },
            onConfirm = { newHandle, reason ->
                onForceRenameHandle(user.userId, newHandle, reason) { renameTarget = null }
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
                    BanDurationSelectorRow(selected = dialogDuration, onSelect = { dialogDuration = it })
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
                        Text("Ocultar perfil público", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = dialogPurge, onCheckedChange = { dialogPurge = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onBanUser(user, dialogReason, dialogDuration, dialogPurge); banDialogTarget = null },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                ) {
                    Text("Suspender", color = KoriPalette.TextPrimary)
                }
            },
            dismissButton = { TextButton(onClick = { banDialogTarget = null }) { Text("Cancelar") } },
        )
    }

    val filteredSorted = remember(users, search, filter, sort, bansByUser, grantsByUser, staffUids, reportsReceivedByUid) {
        val q = search.trim()
        val matched = users.filter { u ->
            val matchQuery = q.isEmpty() ||
                u.username.contains(q, ignoreCase = true) ||
                u.handle.contains(q.removePrefix("@"), ignoreCase = true) ||
                u.userId.contains(q, ignoreCase = true)
            val isBanned = bansByUser[u.userId]?.isActiveAt() == true
            val matchFilter = when (filter) {
                AccountFilter.ALL -> true
                AccountFilter.ACTIVE -> !isBanned
                AccountFilter.BANNED -> isBanned
                AccountFilter.STAFF -> u.userId in staffUids
                AccountFilter.WITH_BONUS -> (grantsByUser[u.userId]?.bonusPoints ?: 0) > 0
                AccountFilter.WITH_REPORTS -> !reportsReceivedByUid[u.userId].isNullOrEmpty()
            }
            matchQuery && matchFilter
        }
        when (sort) {
            AccountSort.RECENT -> matched.sortedByDescending { it.updatedAtMs }
            AccountSort.POINTS -> matched.sortedByDescending { grantsByUser[it.userId]?.bonusPoints ?: 0 }
            AccountSort.EPISODES -> matched.sortedByDescending { it.watchedEpisodesCount }
            AccountSort.REPORTS -> matched.sortedByDescending { reportsReceivedByUid[it.userId]?.size ?: 0 }
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("admin_accounts_directory"),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Expedientes de cuentas (${filteredSorted.size})",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filtrar por @usuario, nombre o UID…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = presetTheme.primaryAccent) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_accounts_search"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountFilter.entries.forEach { opt ->
                    val selected = filter == opt
                    Surface(
                        modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { filter = opt },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(opt.label, style = MaterialTheme.typography.labelSmall, color = if (selected) presetTheme.primaryAccent else KoriPalette.TextSecondary)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountSort.entries.forEach { opt ->
                    val selected = sort == opt
                    Surface(
                        modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { sort = opt },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) KoriPalette.BadgeAmber.copy(alpha = 0.2f) else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) KoriPalette.BadgeAmber else presetTheme.glassBorder),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(opt.label, style = MaterialTheme.typography.labelSmall, color = if (selected) KoriPalette.BadgeAmber else KoriPalette.TextSecondary)
                        }
                    }
                }
            }

            if (filteredSorted.isEmpty()) {
                Text("Sin usuarios que coincidan.", style = MaterialTheme.typography.bodySmall, color = KoriPalette.TextSecondary)
            } else {
                filteredSorted.forEach { user ->
                    val isBanned = bansByUser[user.userId]?.isActiveAt() == true
                    val isExpanded = expandedUid == user.userId
                    val isStaff = user.userId in staffUids
                    val userReportsRecv = reportsReceivedByUid[user.userId].orEmpty()
                    val userReportsFiled = reportsFiledByUid[user.userId].orEmpty()
                    val userWarnings = warningsByUid[user.userId].orEmpty()
                    val userGrant = grantsByUser[user.userId]
                    val breakdown = breakdowns[user.userId]

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = presetTheme.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isBanned -> KoriPalette.ErrorRed.copy(alpha = 0.55f)
                                isExpanded -> presetTheme.primaryAccent.copy(alpha = 0.6f)
                                else -> presetTheme.glassBorder
                            },
                        ),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedUid = if (isExpanded) "" else user.userId
                                        if (!isExpanded) onRequestBreakdown(user.userId, false)
                                    },
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ModularFramedAvatar(
                                    avatarType = user.avatarType, avatarValue = user.avatarValue,
                                    username = user.username, frameConfig = user.activeFrame,
                                    size = 44.dp, animate = false,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        VerifiedIdentityName(
                                            text = user.username, profile = user,
                                            textStyle = MaterialTheme.typography.titleSmall,
                                            defaultColor = KoriPalette.TextPrimary,
                                            badgeSize = 14.dp, animateBadge = false,
                                        )
                                        if (isStaff) BadgeTag("Staff", KoriPalette.BadgeAmber)
                                        if (isBanned) BadgeTag("Baneado", KoriPalette.ErrorRed)
                                    }
                                    Text(
                                        text = buildString {
                                            if (user.formattedHandle.isNotBlank()) append("${user.formattedHandle} • ")
                                            append("${user.watchedEpisodesCount} eps")
                                            if (userReportsRecv.isNotEmpty()) append(" • ${userReportsRecv.size} rep.")
                                            if (userWarnings.count { it.active && it.kind == ModerationNoteKind.WARNING } > 0) {
                                                append(" • ${userWarnings.count { it.active && it.kind == ModerationNoteKind.WARNING }} adv.")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriPalette.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        expandedUid = if (isExpanded) "" else user.userId
                                        if (!isExpanded) onRequestBreakdown(user.userId, false)
                                    },
                                    modifier = Modifier.testTag("admin_dossier_toggle_${user.userId}"),
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Expandir expediente",
                                        tint = presetTheme.primaryAccent,
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                AccountDossierPanel(
                                    user = user,
                                    banRecord = bansByUser[user.userId],
                                    grant = userGrant,
                                    breakdown = breakdown,
                                    reportsReceivedCount = userReportsRecv.size,
                                    reportsFiledCount = userReportsFiled.size,
                                    warnings = userWarnings,
                                    busy = busy,
                                    onCopyUid = { clipboard.setText(AnnotatedString(user.userId)) },
                                    onAddWarningOrNote = { kind, sev, msg, onDone ->
                                        onAddWarningOrNote(user.userId, kind, sev, msg, onDone)
                                    },
                                    onToggleWarningActive = onToggleWarningActive,
                                    onQuickGift = { onQuickGiftUser(user.userId) },
                                    onRename = { renameTarget = user },
                                    onBan = { banDialogTarget = user },
                                    onUnban = { onUnbanUser(user) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountDossierPanel(
    user: PublicUserProfile,
    banRecord: UserBanRecord?,
    grant: UserAdminGrant?,
    breakdown: AccountPointsBreakdown?,
    reportsReceivedCount: Int,
    reportsFiledCount: Int,
    warnings: List<UserWarningRecord>,
    busy: Boolean,
    onCopyUid: () -> Unit,
    onAddWarningOrNote: (ModerationNoteKind, WarningSeverity, String, () -> Unit) -> Unit,
    onToggleWarningActive: (String, Boolean) -> Unit,
    onQuickGift: () -> Unit,
    onRename: () -> Unit,
    onBan: () -> Unit,
    onUnban: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val isBanned = banRecord?.isActiveAt() == true
    var noteKind by remember(user.userId) { mutableStateOf(ModerationNoteKind.WARNING) }
    var severity by remember(user.userId) { mutableStateOf(WarningSeverity.NORMAL) }
    var message by remember(user.userId) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Copyable UID row
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = presetTheme.glassSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "UID: ${user.userId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCopyUid) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar UID", tint = presetTheme.primaryAccent, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Stats chips
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BadgeTag("Bonus: ${grant?.bonusPoints ?: 0} pts", KoriPalette.BadgeAmber)
            if (breakdown != null && !breakdown.isLoading && breakdown.errorMessage == null) {
                BadgeTag("Disp.: ${breakdown.availablePoints} pts", KoriPalette.BadgeEmerald)
                BadgeTag("Ítems: ${breakdown.ownedItemsCount}", presetTheme.primaryAccent)
            }
            BadgeTag("Rep. recibidos: $reportsReceivedCount", if (reportsReceivedCount > 0) KoriPalette.ErrorRed else KoriPalette.TextSecondary)
            BadgeTag("Rep. enviados: $reportsFiledCount", KoriPalette.TextSecondary)
            BadgeTag("Adv. activas: ${warnings.count { it.active && it.kind == ModerationNoteKind.WARNING }}", KoriPalette.BadgeAmber)
        }

        // Quick actions
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onQuickGift, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = KoriPalette.BadgeAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Regalar", color = KoriPalette.BadgeAmber)
            }
            OutlinedButton(onClick = onRename, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp).testTag("admin_rename_user_${user.userId}"), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = presetTheme.primaryAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Alias @", color = presetTheme.primaryAccent)
            }
            if (isBanned) {
                OutlinedButton(
                    onClick = onUnban, enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, KoriPalette.BadgeEmerald.copy(alpha = 0.6f)),
                ) {
                    Text("Desbanear", color = KoriPalette.BadgeEmerald)
                }
            } else {
                OutlinedButton(
                    onClick = onBan, enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ban_user_${user.userId}"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.6f)),
                ) {
                    Text("Banear", color = KoriPalette.ErrorRed)
                }
            }
        }

        // Warning / Internal note composer
        Surface(shape = RoundedCornerShape(12.dp), color = presetTheme.glassSurface, border = BorderStroke(1.dp, presetTheme.glassBorder)) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModerationNoteKind.entries.forEach { k ->
                        val selected = noteKind == k
                        Surface(
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable { noteKind = k },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = if (k == ModerationNoteKind.WARNING) "Advertencia" else "Nota interna",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }
                if (noteKind == ModerationNoteKind.WARNING) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WarningSeverity.entries.forEach { s ->
                            val selected = severity == s
                            val accent = when (s) {
                                WarningSeverity.LOW -> KoriPalette.BadgeCyan
                                WarningSeverity.NORMAL -> KoriPalette.BadgeAmber
                                WarningSeverity.HIGH -> KoriPalette.ErrorRed
                            }
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable { severity = s },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent.copy(alpha = 0.22f) else presetTheme.glassSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) accent else presetTheme.glassBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(s.label, style = MaterialTheme.typography.labelSmall, color = if (selected) accent else KoriPalette.TextSecondary)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 400) message = it },
                    placeholder = { Text(if (noteKind == ModerationNoteKind.WARNING) "Motivo de la advertencia…" else "Nota visible solo para staff…") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("admin_dossier_note_input_${user.userId}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = adminInputColors(),
                )
                Button(
                    onClick = {
                        if (message.trim().length >= 2) {
                            onAddWarningOrNote(noteKind, severity, message.trim()) { message = "" }
                        }
                    },
                    enabled = !busy && message.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_dossier_note_submit_${user.userId}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = presetTheme.primaryAccent, contentColor = presetTheme.onPrimaryAccent),
                ) {
                    Text("Registrar ${noteKind.label.lowercase()}", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Unified sanction history (warnings + notes + active ban)
        if (warnings.isNotEmpty() || banRecord != null) {
            Text("Historial de moderación", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
            if (banRecord != null && banRecord.banned) {
                Surface(shape = RoundedCornerShape(10.dp), color = KoriPalette.ErrorRed.copy(alpha = 0.14f)) {
                    Text(
                        text = "Suspensión (${if (banRecord.isActiveAt()) "activa" else "expirada"}): ${banRecord.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.ErrorRed,
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                    )
                }
            }
            warnings.forEach { w ->
                val isWarn = w.kind == ModerationNoteKind.WARNING
                val dateLabel = remember(w.createdAtMs) {
                    if (w.createdAtMs <= 0L) "" else SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(w.createdAtMs))
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isWarn) KoriPalette.BadgeAmber.copy(alpha = 0.12f) else presetTheme.glassSurface,
                    border = BorderStroke(1.dp, presetTheme.glassBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isWarn) Icons.Rounded.WarningAmber else Icons.Rounded.NoteAlt,
                            contentDescription = null,
                            tint = if (isWarn) KoriPalette.BadgeAmber else KoriPalette.TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${w.kind.label}${if (isWarn) " · ${w.severity.label}" else ""}${if (!w.active) " (archivada)" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (w.active) KoriPalette.TextPrimary else KoriPalette.TextMuted,
                            )
                            Text(w.message, style = MaterialTheme.typography.bodySmall, color = KoriPalette.TextSecondary)
                            Text("$dateLabel • ${w.createdBy}", style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextMuted)
                        }
                        TextButton(onClick = { onToggleWarningActive(w.warningId, !w.active) }, enabled = !busy) {
                            Text(if (w.active) "Archivar" else "Activar")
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
                Text("Actual: ${user.username} (${user.formattedHandle.ifBlank { "sin @" }})", style = MaterialTheme.typography.bodySmall, color = KoriPalette.TextSecondary)
                OutlinedTextField(
                    value = newHandleInput,
                    onValueChange = { if (it.length <= 26) newHandleInput = it },
                    label = { Text("Nuevo @usuario") },
                    prefix = { Text("@") },
                    singleLine = true,
                    isError = formatError != null,
                    supportingText = {
                        Text(formatError ?: "Vista previa: @$normalized", color = if (formatError != null) KoriPalette.ErrorRed else presetTheme.primaryAccent)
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
                colors = ButtonDefaults.buttonColors(containerColor = presetTheme.primaryAccent, contentColor = presetTheme.onPrimaryAccent),
            ) {
                Text("Aplicar alias", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

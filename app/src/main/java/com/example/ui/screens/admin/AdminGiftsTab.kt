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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.UserAdminGrant
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

private enum class GiftTargetScope(val label: String) {
    SINGLE_USER("Cuenta individual"),
    ALL_COMMUNITY("Toda la Comunidad"),
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminGiftsTabItems(
    users: List<PublicUserProfile>,
    catalogItems: List<StoreCosmeticItem>,
    grantsByUser: Map<String, UserAdminGrant>,
    busy: Boolean,
    onGiftUser: (targetUid: String, pointsDelta: Int, resetPoints: Boolean, itemIds: Set<String>, note: String) -> Unit,
    onGiftAllUsers: (pointsDelta: Int, itemIds: Set<String>, note: String) -> Unit,
) {
    item(key = "admin_gift_composer") {
        AdminGiftComposerCard(
            users = users,
            catalogItems = catalogItems,
            grantsByUser = grantsByUser,
            busy = busy,
            onGiftUser = onGiftUser,
            onGiftAllUsers = onGiftAllUsers,
        )
    }

    val nonEmptyGrants = grantsByUser.values
        .filter { it.bonusPoints > 0 || it.giftedItemIds.isNotEmpty() }
        .sortedByDescending { it.updatedAtMs }

    item(key = "admin_grants_history_header") {
        Text(
            text = "Cuentas con regalos activos (${nonEmptyGrants.size})",
            style = MaterialTheme.typography.titleMedium,
            color = KoriPalette.TextPrimary,
        )
    }

    if (nonEmptyGrants.isEmpty()) {
        item(key = "admin_grants_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Aún no se han entregado monedas o cosméticos desde administración.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        items(nonEmptyGrants, key = { "admin_grant_${it.userId}" }) { grant ->
            val matchedProfile = users.firstOrNull { it.userId == grant.userId }
            val matchedLabel = when {
                matchedProfile == null -> "UID: ${grant.userId.take(14)}…"
                matchedProfile.formattedHandle.isNotBlank() -> "${matchedProfile.username} (${matchedProfile.formattedHandle})"
                else -> matchedProfile.username
            }
            var confirmReset by remember(grant.userId) { mutableStateOf(false) }

            if (confirmReset) {
                AlertDialog(
                    onDismissRequest = { confirmReset = false },
                    title = { Text("Reiniciar puntos bonus") },
                    text = { Text("¿Dejar en 0 pts el saldo bonus de $matchedLabel?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmReset = false
                                onGiftUser(grant.userId, 0, true, emptySet(), "Bonus reiniciado")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                        ) {
                            Text("Reiniciar", color = KoriPalette.TextPrimary)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmReset = false }) { Text("Cancelar") }
                    },
                )
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = matchedLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KoriPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${grant.bonusPoints} pts bonus • ${grant.giftedItemIds.size} cosméticos regalados",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.BadgeAmber,
                        )
                        if (grant.lastGiftNote.isNotBlank()) {
                            Text(
                                text = grant.lastGiftNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Reiniciar pts", color = KoriPalette.ErrorRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminGiftComposerCard(
    users: List<PublicUserProfile>,
    catalogItems: List<StoreCosmeticItem>,
    grantsByUser: Map<String, UserAdminGrant>,
    busy: Boolean,
    onGiftUser: (targetUid: String, pointsDelta: Int, resetPoints: Boolean, itemIds: Set<String>, note: String) -> Unit,
    onGiftAllUsers: (pointsDelta: Int, itemIds: Set<String>, note: String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var scope by remember { mutableStateOf(GiftTargetScope.SINGLE_USER) }
    var selectedUid by remember(users) {
        mutableStateOf(users.firstOrNull()?.userId.orEmpty())
    }
    var userSearch by remember { mutableStateOf("") }
    var pointsText by remember { mutableStateOf("500") }
    var isDeductMode by remember { mutableStateOf(false) }
    var giftNote by remember { mutableStateOf("Regalo de administración") }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingMassConfirm by remember { mutableStateOf<Triple<Int, Set<String>, String>?>(null) }

    pendingMassConfirm?.let { (delta, itemIds, note) ->
        AlertDialog(
            onDismissRequest = { pendingMassConfirm = null },
            title = { Text("Confirmar envío masivo") },
            text = {
                val ptsLabel = when {
                    delta > 0 -> "+$delta pts"
                    delta < 0 -> "$delta pts"
                    else -> "0 pts"
                }
                Text("Se aplicará ($ptsLabel y ${itemIds.size} cosméticos) a todas las cuentas públicas registradas (${users.size}+ cuentas).")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingMassConfirm = null
                        onGiftAllUsers(delta, itemIds, note)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KoriPalette.BadgeAmber,
                        contentColor = presetTheme.onPrimaryAccent,
                    ),
                ) {
                    Text("Confirmar envío", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMassConfirm = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    val filteredUsers = remember(users, userSearch) {
        val q = userSearch.trim()
        if (q.isEmpty()) users else users.filter {
            it.username.contains(q, ignoreCase = true) ||
                it.handle.contains(q.removePrefix("@"), ignoreCase = true) ||
                it.userId.contains(q, ignoreCase = true)
        }
    }

    val currentGrant = grantsByUser[selectedUid]

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = KoriPalette.BadgeAmber.copy(alpha = 0.45f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = KoriPalette.BadgeAmber)
                Text(
                    text = "Ajustar Monedas y Cosméticos",
                    style = MaterialTheme.typography.titleMedium,
                    color = KoriPalette.TextPrimary,
                )
            }

            // Target scope toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GiftTargetScope.entries.forEach { option ->
                    val active = scope == option
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                scope = option
                                if (option == GiftTargetScope.ALL_COMMUNITY) isDeductMode = false
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (scope == GiftTargetScope.SINGLE_USER) {
                OutlinedTextField(
                    value = userSearch,
                    onValueChange = { userSearch = it },
                    label = { Text("Buscar por @usuario, nombre o UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )

                if (filteredUsers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filteredUsers.take(15).forEach { user ->
                            val selected = selectedUid == user.userId
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedUid = user.userId },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) presetTheme.primaryAccent else presetTheme.glassBorder,
                                ),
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
                                        size = 30.dp,
                                        animate = false,
                                    )
                                    Column {
                                        com.example.ui.components.VerifiedIdentityName(
                                            text = user.username,
                                            profile = user,
                                            textStyle = MaterialTheme.typography.labelMedium,
                                            defaultColor = if (selected) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                            badgeSize = 13.dp,
                                            animateBadge = false,
                                        )
                                        if (user.formattedHandle.isNotBlank()) {
                                            Text(
                                                text = user.formattedHandle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KoriPalette.TextMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = selectedUid,
                    onValueChange = { selectedUid = it },
                    label = { Text("UID destino") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_gift_uid_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )

                if (currentGrant != null) {
                    Text(
                        text = "Actual: +${currentGrant.bonusPoints} pts bonus • ${currentGrant.giftedItemIds.size} cosméticos regalados",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.BadgeEmerald,
                    )
                }
            } else {
                Text(
                    text = "Se consultarán todas las cuentas registradas en Firestore (paginado) y se aplicará este regalo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.BadgeAmber,
                )
            }

            // Sign mode (+ / -) + Coins section
            Text("Monedas (puntos)", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(false to "+ Sumar", true to "- Descontar").forEach { (deduct, label) ->
                    val active = isDeductMode == deduct
                    val accent = if (deduct) KoriPalette.ErrorRed else KoriPalette.BadgeEmerald
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { isDeductMode = deduct },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) accent.copy(alpha = 0.2f) else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (active) accent else presetTheme.glassBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) accent else KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(100, 250, 500, 1000, 5000).forEach { amount ->
                    val selected = pointsText == amount.toString()
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pointsText = amount.toString() },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) KoriPalette.BadgeAmber.copy(alpha = 0.24f) else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) KoriPalette.BadgeAmber else presetTheme.glassBorder,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val prefix = if (isDeductMode) "-" else "+"
                            Text(
                                text = "$prefix$amount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) KoriPalette.BadgeAmber else KoriPalette.TextPrimary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = pointsText,
                onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 7) pointsText = raw },
                label = { Text("Cantidad de monedas (0 para solo cosméticos)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("admin_gift_points_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            // Items selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Cosméticos (${selectedItemIds.size} seleccionados)",
                    style = MaterialTheme.typography.labelLarge,
                    color = KoriPalette.TextPrimary,
                )
                OutlinedButton(
                    onClick = {
                        selectedItemIds = if (selectedItemIds.size == catalogItems.size) {
                            emptySet()
                        } else {
                            catalogItems.map { it.itemId }.toSet()
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(if (selectedItemIds.size == catalogItems.size) "Limpiar" else "Todo el catálogo")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                catalogItems.forEach { item ->
                    val checked = item.itemId in selectedItemIds
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedItemIds = if (checked) {
                                    selectedItemIds - item.itemId
                                } else {
                                    selectedItemIds + item.itemId
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (checked) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (checked) presetTheme.primaryAccent else presetTheme.glassBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (checked) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = presetTheme.primaryAccent,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = "${item.category.singularLabel}: ${item.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (checked) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = giftNote,
                onValueChange = { if (it.length <= 160) giftNote = it },
                label = { Text("Nota de registro") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            validationError?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
            }

            Button(
                onClick = {
                    val rawPts = pointsText.toIntOrNull()?.coerceIn(0, 10_000_000) ?: 0
                    val signedDelta = if (isDeductMode) -rawPts else rawPts
                    if (rawPts <= 0 && selectedItemIds.isEmpty()) {
                        validationError = "Indica monedas o selecciona al menos un cosmético."
                        return@Button
                    }
                    if (scope == GiftTargetScope.SINGLE_USER) {
                        if (selectedUid.isBlank()) {
                            validationError = "Selecciona o escribe un UID destino."
                            return@Button
                        }
                        validationError = null
                        onGiftUser(selectedUid.trim(), signedDelta, false, selectedItemIds, giftNote)
                    } else {
                        validationError = null
                        pendingMassConfirm = Triple(signedDelta, selectedItemIds, giftNote)
                    }
                },
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("admin_send_gift_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KoriPalette.BadgeAmber,
                    contentColor = presetTheme.onPrimaryAccent,
                ),
            ) {
                Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (scope == GiftTargetScope.SINGLE_USER) {
                        if (isDeductMode) "Aplicar ajuste a usuario" else "Enviar regalo a usuario"
                    } else {
                        "Enviar regalo a Comunidad"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

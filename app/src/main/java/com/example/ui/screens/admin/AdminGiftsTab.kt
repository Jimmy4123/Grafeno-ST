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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
    onGiftUser: (targetUid: String, addPoints: Int, resetPoints: Boolean, itemIds: Set<String>, note: String) -> Unit,
    onGiftAllUsers: (addPoints: Int, itemIds: Set<String>, note: String) -> Unit,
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
            val matchedName = users.firstOrNull { it.userId == grant.userId }?.username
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
                            text = matchedName ?: "UID: ${grant.userId.take(14)}…",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KoriPalette.TextPrimary,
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
                        onClick = { onGiftUser(grant.userId, 0, true, emptySet(), "Bonus reiniciado") },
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
    onGiftUser: (targetUid: String, addPoints: Int, resetPoints: Boolean, itemIds: Set<String>, note: String) -> Unit,
    onGiftAllUsers: (addPoints: Int, itemIds: Set<String>, note: String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var scope by remember { mutableStateOf(GiftTargetScope.SINGLE_USER) }
    var selectedUid by remember(users) {
        mutableStateOf(users.firstOrNull()?.userId.orEmpty())
    }
    var userSearch by remember { mutableStateOf("") }
    var pointsText by remember { mutableStateOf("500") }
    var giftNote by remember { mutableStateOf("Regalo de administración") }
    var selectedItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val filteredUsers = remember(users, userSearch) {
        val q = userSearch.trim()
        if (q.isEmpty()) users else users.filter {
            it.username.contains(q, ignoreCase = true) || it.userId.contains(q, ignoreCase = true)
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
                    text = "Enviar Monedas y Cosméticos",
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
                            .clickable { scope = option },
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
                    label = { Text("Buscar usuario o pegar UID") },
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
                                    Text(
                                        text = user.username,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) presetTheme.primaryAccent else KoriPalette.TextPrimary,
                                    )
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
                    text = "Se enviará a las ${users.size} cuentas registradas visibles en Comunidad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.BadgeAmber,
                )
            }

            // Coins section
            Text("Monedas (puntos)", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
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
                            Text(
                                text = "+$amount",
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
                label = { Text("Nota de regalo") },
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
                    val pts = pointsText.toIntOrNull()?.coerceIn(0, 10_000_000) ?: 0
                    if (pts <= 0 && selectedItemIds.isEmpty()) {
                        validationError = "Indica monedas o selecciona al menos un cosmético."
                        return@Button
                    }
                    if (scope == GiftTargetScope.SINGLE_USER) {
                        if (selectedUid.isBlank()) {
                            validationError = "Selecciona o escribe un UID destino."
                            return@Button
                        }
                        validationError = null
                        onGiftUser(selectedUid.trim(), pts, false, selectedItemIds, giftNote)
                    } else {
                        validationError = null
                        onGiftAllUsers(pts, selectedItemIds, giftNote)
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
                    text = if (scope == GiftTargetScope.SINGLE_USER) "Enviar regalo a usuario" else "Enviar regalo a Comunidad",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

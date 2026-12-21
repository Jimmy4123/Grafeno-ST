package com.example.ui.screens.economy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.economy.GiftBadgeType
import com.example.domain.model.economy.GiftDailyLimitState
import com.example.domain.model.economy.GiftLimitPolicy
import com.example.domain.model.economy.PointGiftRecord
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.formatEconomyDate
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign

@Composable
fun EconomyGiftsTab(
    currentUserId: String,
    isSignedIn: Boolean,
    availableBalance: Int,
    policy: GiftLimitPolicy,
    dailyLimit: GiftDailyLimitState?,
    communityProfiles: List<PublicUserProfile>,
    receivedGifts: List<PointGiftRecord>,
    sentGifts: List<PointGiftRecord>,
    isBusy: Boolean,
    onSendGift: (receiver: PublicUserProfile, amount: Int, badge: GiftBadgeType, message: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val candidates = remember(communityProfiles, currentUserId) {
        communityProfiles.filter { it.userId != currentUserId && it.userId.isNotBlank() }.take(30)
    }
    var selectedBadge by remember { mutableStateOf(GiftBadgeType.RECOGNITION) }
    var selectedRecipientId by remember { mutableStateOf(candidates.firstOrNull()?.userId.orEmpty()) }
    var amountText by remember { mutableStateOf(selectedBadge.suggestedPoints.toString()) }
    var messageText by remember { mutableStateOf("") }
    var recipientQuery by remember { mutableStateOf("") }

    val filteredCandidates = remember(candidates, recipientQuery) {
        val q = recipientQuery.trim().lowercase()
        if (q.isBlank()) candidates else candidates.filter {
            it.username.lowercase().contains(q) || it.handleLower.contains(q)
        }
    }
    val recipient = candidates.firstOrNull { it.userId == selectedRecipientId }
        ?: filteredCandidates.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "gifts_limits") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Límites antifraude",
                        tint = design.colors.primaryAccent,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Regalos y transferencias protegidas",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = design.colors.textPrimary,
                        )
                        val used = dailyLimit?.sentPointsToday ?: 0
                        Text(
                            text = "Usado hoy: ${formatEconomyPoints(used)} / ${formatEconomyPoints(policy.dailySendCap)} pts · Máx. por envío: ${formatEconomyPoints(policy.maxSingleGift)} pts",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = design.colors.textSecondary,
                        )
                    }
                }
            }
        }

        item(key = "gifts_composer") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Enviar reconocimiento",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = design.colors.textPrimary,
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(GiftBadgeType.entries, key = { it.name }) { badge ->
                            FilterChip(
                                selected = selectedBadge == badge,
                                onClick = {
                                    selectedBadge = badge
                                    amountText = badge.suggestedPoints.toString()
                                },
                                label = { Text(badge.label) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = recipientQuery,
                        onValueChange = { recipientQuery = it },
                        label = { Text("Buscar usuario (@handle o nombre)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("econ_gift_search_input"),
                    )

                    if (filteredCandidates.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredCandidates.take(12), key = { it.userId }) { user ->
                                FilterChip(
                                    selected = recipient?.userId == user.userId,
                                    onClick = { selectedRecipientId = user.userId },
                                    label = { Text(user.displayIdentity) },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw -> amountText = raw.filter { it.isDigit() }.take(5) },
                        label = { Text("Cantidad (pts) · Disponible: ${formatEconomyPoints(availableBalance)}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("econ_gift_amount_input"),
                    )

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it.take(160) },
                        label = { Text("Nota de reconocimiento (opcional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("econ_gift_message_input"),
                    )

                    val parsedAmount = amountText.toIntOrNull() ?: 0
                    Button(
                        onClick = {
                            if (recipient != null) {
                                onSendGift(recipient, parsedAmount, selectedBadge, messageText)
                                messageText = ""
                            }
                        },
                        enabled = isSignedIn && !isBusy && recipient != null && parsedAmount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("econ_gift_send_button"),
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (recipient != null) " Enviar $parsedAmount pts a ${recipient.displayIdentity}" else " Selecciona un usuario",
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        }

        item(key = "gifts_received_header") {
            Text(
                text = "Regalos recibidos (${receivedGifts.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = design.colors.textPrimary,
            )
        }

        if (receivedGifts.isEmpty()) {
            item(key = "gifts_received_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.CardGiftcard,
                    title = "Aún no recibes regalos",
                    subtitle = "Los reconocimientos de otros miembros aparecerán en tu vitrina y perfil público.",
                )
            }
        } else {
            item(key = "gifts_received_list") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        receivedGifts.take(15).forEachIndexed { idx, gift ->
                            GiftHistoryRow(
                                headline = "De ${gift.senderName} · ${gift.badgeType.label}",
                                message = gift.message,
                                dateLabel = formatEconomyDate(gift.createdAtMs),
                                amountLabel = "+${formatEconomyPoints(gift.amountPoints)}",
                                accent = Color(0xFF22C55E),
                            )
                            if (idx < receivedGifts.take(15).lastIndex) {
                                HorizontalDivider(color = design.colors.dividerSubtle.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }

        if (sentGifts.isNotEmpty()) {
            item(key = "gifts_sent_header") {
                Text(
                    text = "Enviados (${sentGifts.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = design.colors.textPrimary,
                )
            }
            item(key = "gifts_sent_list") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        sentGifts.take(10).forEachIndexed { idx, gift ->
                            GiftHistoryRow(
                                headline = "Para ${gift.receiverName} · ${gift.badgeType.label}",
                                message = gift.message,
                                dateLabel = formatEconomyDate(gift.createdAtMs),
                                amountLabel = "-${formatEconomyPoints(gift.amountPoints)}",
                                accent = Color(0xFFF59E0B),
                            )
                            if (idx < sentGifts.take(10).lastIndex) {
                                HorizontalDivider(color = design.colors.dividerSubtle.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiftHistoryRow(
    headline: String,
    message: String,
    dateLabel: String,
    amountLabel: String,
    accent: Color,
) {
    val design = LocalAppDesign.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = design.colors.textPrimary,
            )
            if (message.isNotBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = design.colors.textSecondary,
                )
            }
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = design.colors.textSecondary.copy(alpha = 0.8f),
            )
        }
        Text(
            text = amountLabel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

package com.example.ui.screens.economy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.domain.model.economy.AuctionBidRecord
import com.example.domain.model.economy.AuctionBidValidator
import com.example.domain.model.economy.AuctionListing
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.EconomyCountdownChip
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.formatEconomyDate
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.components.economy.parseEconomyHex
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign
import kotlinx.coroutines.delay

@Composable
fun EconomyAuctionsTab(
    auctions: List<AuctionListing>,
    selectedAuctionBids: List<AuctionBidRecord>,
    selectedAuctionId: String,
    currentUserId: String,
    availableBalance: Int,
    minIncrementPercent: Float,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onToggleBids: (String) -> Unit,
    onPlaceBid: (AuctionListing, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "auctions_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Subastas de edición limitada",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                )
                Text(
                    text = "Si otra cuenta supera tu oferta, tus puntos en garantía se reembolsan automáticamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = design.colors.textSecondary,
                )
            }
        }

        if (auctions.isEmpty()) {
            item(key = "auctions_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.Gavel,
                    title = "No hay subastas activas",
                    subtitle = "Las próximas subastas de cosméticos exclusivos aparecerán aquí.",
                )
            }
        } else {
            items(auctions, key = { it.auctionId }) { auction ->
                val accent = remember(auction.accentColorHex) { parseEconomyHex(auction.accentColorHex) }
                val minNextBid = remember(auction, minIncrementPercent) {
                    AuctionBidValidator.computeMinNextBid(auction, minIncrementPercent)
                }
                var bidText by remember(auction.auctionId, minNextBid) {
                    mutableStateOf(minNextBid.toString())
                }
                val isLeading = auction.bidsCount > 0 && auction.highestBidderId == currentUserId
                val open = auction.isOpenAt(nowMs)
                val expanded = selectedAuctionId == auction.auctionId

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "${auction.rarityLabel} · ${auction.status.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            if (auction.endsAtMs > 0L) {
                                EconomyCountdownChip(remainingMs = auction.remainingMs(nowMs))
                            }
                        }

                        Text(
                            text = auction.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = design.colors.textPrimary,
                        )
                        Text(
                            text = auction.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = design.colors.textSecondary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = if (auction.bidsCount == 0) "Precio inicial" else "Oferta actual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = design.colors.textSecondary,
                                )
                                Text(
                                    text = "${formatEconomyPoints(auction.currentBid)} pts",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = accent,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Mínima siguiente",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = design.colors.textSecondary,
                                )
                                Text(
                                    text = "${formatEconomyPoints(minNextBid)} pts",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = design.colors.textPrimary,
                                )
                            }
                        }

                        if (auction.bidsCount > 0) {
                            Text(
                                text = "Líder: ${if (isLeading) "Tú" else auction.highestBidderName} · ${auction.bidsCount} ofertas",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLeading) Color(0xFF22C55E) else design.colors.textSecondary,
                            )
                        }

                        if (open && !isLeading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = bidText,
                                    onValueChange = { raw -> bidText = raw.filter { it.isDigit() }.take(7) },
                                    label = { Text("Tu oferta") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("econ_bid_input_${auction.auctionId}"),
                                )
                                val parsed = bidText.toIntOrNull() ?: 0
                                Button(
                                    onClick = { onPlaceBid(auction, parsed) },
                                    enabled = isSignedIn && !isBusy && parsed >= minNextBid && parsed <= availableBalance,
                                    modifier = Modifier.testTag("econ_bid_btn_${auction.auctionId}"),
                                ) {
                                    Text("Ofertar")
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { onToggleBids(auction.auctionId) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (expanded) "Ocultar historial de ofertas" else "Ver historial de ofertas")
                        }

                        if (expanded) {
                            if (selectedAuctionBids.isEmpty()) {
                                Text(
                                    text = "Aún no hay ofertas registradas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = design.colors.textSecondary,
                                )
                            } else {
                                selectedAuctionBids.take(10).forEachIndexed { idx, bid ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${bid.bidderName} · ${formatEconomyDate(bid.createdAtMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = design.colors.textSecondary,
                                        )
                                        Text(
                                            text = "${formatEconomyPoints(bid.amount)} pts",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = design.colors.textPrimary,
                                        )
                                    }
                                    if (idx < selectedAuctionBids.take(10).lastIndex) {
                                        HorizontalDivider(color = design.colors.dividerSubtle.copy(alpha = 0.3f))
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

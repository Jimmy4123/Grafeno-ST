package com.example.ui.screens.economy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.economy.EconomicRank
import com.example.domain.model.economy.EconomyLedgerEntry
import com.example.domain.model.economy.EconomySeason
import com.example.domain.model.economy.UnifiedEconomySnapshot
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.EconomicRankBadge
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.LedgerEntryRow
import com.example.ui.components.economy.SeasonProgressBanner
import com.example.ui.components.economy.ThreeDimensionEconomyCard
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign

@Composable
fun EconomyOverviewTab(
    snapshot: UnifiedEconomySnapshot,
    activeSeason: EconomySeason,
    ledger: List<EconomyLedgerEntry>,
    showBalance: Boolean,
    claimableMissionsCount: Int,
    activeAuctionsCount: Int,
    onNavigateTab: (EconomyTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "overview_dimensions") {
            ThreeDimensionEconomyCard(
                availablePoints = snapshot.availablePoints,
                rankProgress = snapshot.rankProgress,
                showBalance = showBalance,
            )
        }

        item(key = "overview_season") {
            SeasonProgressBanner(
                seasonName = activeSeason.name,
                seasonAccentHex = activeSeason.themeAccentHex,
                progress = snapshot.seasonLevel,
            )
        }

        item(key = "overview_shortcuts") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ecosistema",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = design.colors.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EconomyShortcutCard(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "Salón",
                        hint = "6 rankings",
                        accent = Color(0xFFF59E0B),
                        testTag = "econ_shortcut_rankings",
                        onClick = { onNavigateTab(EconomyTab.RANKINGS) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.TaskAlt,
                        label = "Misiones",
                        hint = if (claimableMissionsCount > 0) "$claimableMissionsCount listas" else "Progreso",
                        accent = Color(0xFF22C55E),
                        testTag = "econ_shortcut_missions",
                        onClick = { onNavigateTab(EconomyTab.MISSIONS) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.CardGiftcard,
                        label = "Regalos",
                        hint = "${snapshot.walletExt.receivedGiftsCount} recibidos",
                        accent = Color(0xFFFF6B9E),
                        testTag = "econ_shortcut_gifts",
                        onClick = { onNavigateTab(EconomyTab.GIFTS) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EconomyShortcutCard(
                        icon = Icons.Rounded.HowToVote,
                        label = "Votos y eventos",
                        hint = "Comunidad",
                        accent = Color(0xFF38BDF8),
                        testTag = "econ_shortcut_community",
                        onClick = { onNavigateTab(EconomyTab.COMMUNITY) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.Groups,
                        label = "Clubes",
                        hint = snapshot.walletExt.activeClubName.ifBlank { "Explorar" },
                        accent = Color(0xFF34D399),
                        testTag = "econ_shortcut_clubs",
                        onClick = { onNavigateTab(EconomyTab.CLUBS) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.Gavel,
                        label = "Subastas",
                        hint = if (activeAuctionsCount > 0) "$activeAuctionsCount activas" else "Próximas",
                        accent = Color(0xFFA78BFA),
                        testTag = "econ_shortcut_auctions",
                        onClick = { onNavigateTab(EconomyTab.AUCTIONS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "overview_ranks_scale") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Escala de rangos (puntos históricos)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = design.colors.textPrimary,
                    )
                    Text(
                        text = "Gastar en la tienda o participar en subastas no reduce tu rango ni tu prestigio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = design.colors.textSecondary,
                    )
                    EconomicRank.entries.forEach { tier ->
                        val rangeLabel = if (tier.maxLifetimePoints == null) {
                            "${formatEconomyPoints(tier.minLifetimePoints)}+ pts"
                        } else {
                            "${formatEconomyPoints(tier.minLifetimePoints)} – ${formatEconomyPoints(tier.maxLifetimePoints)} pts"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EconomicRankBadge(rank = tier, label = tier.displayName)
                            Text(
                                text = rangeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = design.colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        item(key = "overview_ledger_header") {
            Text(
                text = "Historial reciente de movimientos",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = design.colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (ledger.isEmpty()) {
            item(key = "overview_ledger_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.History,
                    title = "Sin movimientos aún",
                    subtitle = "Tus recompensas, compras, regalos y ofertas aparecerán aquí.",
                )
            }
        } else {
            item(key = "overview_ledger_card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        ledger.take(15).forEachIndexed { idx, entry ->
                            LedgerEntryRow(entry = entry)
                            if (idx < ledger.take(15).lastIndex) {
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
private fun EconomyShortcutCard(
    icon: ImageVector,
    label: String,
    hint: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    Surface(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = design.colors.surfaceElevated.copy(alpha = 0.7f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.32f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = design.colors.textPrimary,
                maxLines = 1,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = design.colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

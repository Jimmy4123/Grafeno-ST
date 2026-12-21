package com.example.ui.screens.economy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.economy.EconomicRank
import com.example.domain.model.economy.EconomyLedgerEntry
import com.example.domain.model.economy.EconomySeason
import com.example.domain.model.economy.UnifiedEconomySnapshot
import com.example.ui.components.economy.EconomicRankBadge
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.LedgerEntryRow
import com.example.ui.components.economy.SeasonProgressBanner
import com.example.ui.components.economy.ThreeDimensionEconomyCard
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.components.economy.rankAccentColor
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.StyledCard
import com.example.ui.theme.StyledDivider
import com.example.ui.theme.TintedIconBadge

@Composable
fun EconomyOverviewTab(
    snapshot: UnifiedEconomySnapshot,
    activeSeason: EconomySeason,
    ledger: List<EconomyLedgerEntry>,
    showBalance: Boolean,
    isSignedIn: Boolean,
    claimableMissionsCount: Int,
    activeAuctionsCount: Int,
    reduceMotion: Boolean,
    contentPadding: PaddingValues,
    onNavigateTab: (EconomyTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val receivedCount = snapshot.walletExt.receivedGiftsCount
    val recentLedger = ledger.take(15)

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "overview_hero_title") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Economía y Prestigio",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                )
                Text(
                    text = if (isSignedIn) {
                        "${snapshot.rankProgress.fullLabel} · ${activeSeason.name}"
                    } else {
                        "Modo exploración · Inicia sesión para participar"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = design.colors.textSecondary,
                )
            }
        }

        if (!showBalance && isSignedIn) {
            item(key = "overview_privacy_hint") {
                Surface(
                    shape = design.shapes.cardCompact,
                    color = design.colors.infoBannerBg,
                    border = BorderStroke(
                        width = if (design.style == AppVisualStyle.NEOBRUTALISM) 2.dp else 0.75.dp,
                        color = if (design.style == AppVisualStyle.NEOBRUTALISM) design.colors.border else design.colors.primaryAccent.copy(alpha = 0.3f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Saldo privado",
                            tint = design.colors.primaryAccent,
                        )
                        Text(
                            text = "Tu saldo disponible está oculto en rankings públicos (Ajustes > Economía).",
                            style = MaterialTheme.typography.labelSmall,
                            color = design.colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item(key = "overview_dimensions") {
            ThreeDimensionEconomyCard(
                availablePoints = snapshot.availablePoints,
                rankProgress = snapshot.rankProgress,
                showBalance = showBalance,
                reduceMotion = reduceMotion,
            )
        }

        item(key = "overview_season") {
            SeasonProgressBanner(
                seasonName = activeSeason.name,
                seasonAccentHex = activeSeason.themeAccentHex,
                progress = snapshot.seasonLevel,
                reduceMotion = reduceMotion,
            )
        }

        item(key = "overview_shortcuts") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ecosistema",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = design.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EconomyShortcutCard(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "Salón",
                        hint = "6 rankings",
                        accent = design.colors.badgeAmber,
                        testTag = "econ_shortcut_rankings",
                        onClick = { onNavigateTab(EconomyTab.RANKINGS) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.TaskAlt,
                        label = "Misiones",
                        hint = when {
                            claimableMissionsCount == 1 -> "1 lista"
                            claimableMissionsCount > 1 -> "$claimableMissionsCount listas"
                            else -> "Progreso"
                        },
                        accent = design.colors.badgeEmerald,
                        testTag = "econ_shortcut_missions",
                        onClick = { onNavigateTab(EconomyTab.MISSIONS) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.CardGiftcard,
                        label = "Regalos",
                        hint = if (receivedCount == 1) "1 recibido" else "$receivedCount recibidos",
                        accent = design.colors.secondaryAccent,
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
                        label = "Comunidad",
                        hint = "Votos y eventos",
                        accent = design.colors.badgeCyan,
                        testTag = "econ_shortcut_community",
                        onClick = { onNavigateTab(EconomyTab.COMMUNITY) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.Groups,
                        label = "Clubes",
                        hint = snapshot.walletExt.activeClubName.ifBlank { "Explorar" },
                        accent = design.colors.badgeTeal,
                        testTag = "econ_shortcut_clubs",
                        onClick = { onNavigateTab(EconomyTab.CLUBS) },
                        modifier = Modifier.weight(1f),
                    )
                    EconomyShortcutCard(
                        icon = Icons.Rounded.Gavel,
                        label = "Subastas",
                        hint = when {
                            activeAuctionsCount == 1 -> "1 activa"
                            activeAuctionsCount > 1 -> "$activeAuctionsCount activas"
                            else -> "Próximas"
                        },
                        accent = design.colors.badgePurple,
                        testTag = "econ_shortcut_auctions",
                        onClick = { onNavigateTab(EconomyTab.AUCTIONS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "overview_ranks_scale") {
            StyledCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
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
                        val isCurrent = tier == snapshot.rankProgress.rank
                        val tierAccent = rankAccentColor(tier)
                        val rangeLabel = if (tier.maxLifetimePoints == null) {
                            "${formatEconomyPoints(tier.minLifetimePoints)}+ pts"
                        } else {
                            "${formatEconomyPoints(tier.minLifetimePoints)} – ${formatEconomyPoints(tier.maxLifetimePoints)} pts"
                        }
                        val rowShape = design.shapes.cardCompact
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isCurrent) {
                                        Modifier
                                            .clip(rowShape)
                                            .background(tierAccent.copy(alpha = if (design.isDark) 0.14f else 0.11f), rowShape)
                                            .border(
                                                width = if (design.style == AppVisualStyle.NEOBRUTALISM) 2.dp else 1.dp,
                                                color = if (design.style == AppVisualStyle.NEOBRUTALISM) design.colors.border else tierAccent.copy(alpha = 0.48f),
                                                shape = rowShape,
                                            )
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    } else {
                                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    },
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                EconomicRankBadge(rank = tier, label = tier.displayName)
                                if (isCurrent) {
                                    Text(
                                        text = "Actual",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = tierAccent,
                                    )
                                }
                            }
                            Text(
                                text = rangeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isCurrent) design.colors.textPrimary else design.colors.textSecondary,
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
                modifier = Modifier.padding(top = 4.dp, start = 2.dp),
            )
        }

        if (recentLedger.isEmpty()) {
            item(key = "overview_ledger_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.History,
                    title = "Sin movimientos aún",
                    subtitle = "Tus recompensas, compras, regalos y ofertas aparecerán aquí.",
                )
            }
        } else {
            item(key = "overview_ledger_card") {
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        recentLedger.forEachIndexed { idx, entry ->
                            LedgerEntryRow(entry = entry)
                            if (idx < recentLedger.lastIndex) {
                                StyledDivider(color = design.colors.dividerSubtle.copy(alpha = 0.45f))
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
    StyledCard(
        modifier = modifier.testTag(testTag),
        shape = design.shapes.cardCompact,
        borderColor = if (design.style == AppVisualStyle.NEOBRUTALISM) design.colors.border else accent.copy(alpha = 0.36f),
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TintedIconBadge(
                icon = icon,
                tint = accent,
                contentDescription = label,
                size = 34.dp,
                cornerRadius = 10.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = design.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

package com.example.ui.screens.economy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.economy.EconomyLeaderboardEntry
import com.example.domain.model.economy.LeaderboardCategory
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.CompactRankChip
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.components.economy.parseEconomyHex
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign

@Composable
fun EconomyRankingsTab(
    selectedCategory: LeaderboardCategory,
    entries: List<EconomyLeaderboardEntry>,
    currentUserId: String,
    onSelectCategory: (LeaderboardCategory) -> Unit,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val visibleEntries = remember(entries, selectedCategory) {
        if (selectedCategory == LeaderboardCategory.BALANCE) {
            entries.filter { it.showBalancePublicly }
        } else {
            entries
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "rank_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Salón de la fama",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                )
                Text(
                    text = "${selectedCategory.subtitle} · ${if (selectedCategory.isPermanent) "Permanente" else "Actualizable"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = design.colors.textSecondary,
                )
            }
        }

        item(key = "rank_chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(LeaderboardCategory.entries, key = { it.name }) { category ->
                    FilterChip(
                        selected = category == selectedCategory,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.shortName) },
                        modifier = Modifier.testTag("econ_rank_cat_${category.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = design.colors.primaryAccent.copy(alpha = 0.2f),
                            selectedLabelColor = design.colors.primaryAccent,
                        ),
                    )
                }
            }
        }

        if (visibleEntries.isEmpty()) {
            item(key = "rank_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Sin registros todavía",
                    subtitle = "Cuando los miembros participen en Grafeno ST aparecerán en esta clasificación.",
                )
            }
        } else {
            itemsIndexed(visibleEntries, key = { _, e -> "${selectedCategory.name}_${e.userId}" }) { index, entry ->
                val isMe = entry.userId == currentUserId
                val position = index + 1
                val medalColor = when (position) {
                    1 -> Color(0xFFF59E0B)
                    2 -> Color(0xFF94A3B8)
                    3 -> Color(0xFFCD7F32)
                    else -> design.colors.textSecondary
                }
                val nameTint = remember(entry.equippedNameColorHex, design.colors.textPrimary) {
                    if (entry.equippedNameColorHex.isNotBlank()) {
                        parseEconomyHex(entry.equippedNameColorHex, design.colors.textPrimary)
                    } else {
                        design.colors.textPrimary
                    }
                }
                Surface(
                    onClick = { onOpenProfile(entry.userId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("econ_rank_row_$position"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isMe) design.colors.primaryAccent.copy(alpha = 0.1f) else design.colors.surfaceElevated.copy(alpha = 0.68f),
                    border = BorderStroke(
                        width = if (isMe || position <= 3) 1.dp else 0.75.dp,
                        color = if (isMe) design.colors.primaryAccent.copy(alpha = 0.55f) else medalColor.copy(alpha = if (position <= 3) 0.45f else 0.22f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(medalColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "#$position",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = medalColor,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = entry.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = nameTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                CompactRankChip(rank = entry.rank, rankLabel = entry.rankLabel)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (entry.formattedHandle.isNotBlank()) {
                                    Text(
                                        text = entry.formattedHandle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = design.colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                                if (entry.equippedTitle.isNotBlank()) {
                                    Text(
                                        text = "· ${entry.equippedTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = design.colors.primaryAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatEconomyPoints(entry.metricFor(selectedCategory)),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (position <= 3) medalColor else design.colors.textPrimary,
                            )
                            Text(
                                text = selectedCategory.metricUnit,
                                style = MaterialTheme.typography.labelSmall,
                                color = design.colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

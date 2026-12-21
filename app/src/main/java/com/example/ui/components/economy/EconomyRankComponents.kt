package com.example.ui.components.economy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.economy.EconomicRank
import com.example.domain.model.economy.EconomyLedgerEntry
import com.example.domain.model.economy.RankProgress
import com.example.domain.model.economy.SeasonLevelProgress
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parseEconomyHex(hex: String, fallback: Color = Color(0xFF38BDF8)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

fun formatEconomyPoints(value: Int): String =
    rememberedPointFormatter.format(value.toLong())

private val rememberedPointFormatter: NumberFormat =
    NumberFormat.getIntegerInstance(Locale("es", "ES"))

fun formatEconomyDate(timeMs: Long): String {
    if (timeMs <= 0L) return "Reciente"
    val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale("es", "ES"))
    return fmt.format(Date(timeMs))
}

fun formatCountdown(remainingMs: Long): String {
    if (remainingMs <= 0L) return "Finalizada"
    val totalSec = remainingMs / 1_000L
    val days = totalSec / 86_400L
    val hours = (totalSec % 86_400L) / 3_600L
    val mins = (totalSec % 3_600L) / 60L
    return when {
        days > 0L -> "${days}d ${hours}h"
        hours > 0L -> "${hours}h ${mins}m"
        else -> "${mins}m ${totalSec % 60L}s"
    }
}

@Composable
fun EconomicRankBadge(
    rank: EconomicRank,
    label: String = rank.displayName,
    modifier: Modifier = Modifier,
) {
    val accent = remember(rank.accentHex) { parseEconomyHex(rank.accentHex) }
    val secondary = remember(rank.secondaryHex) { parseEconomyHex(rank.secondaryHex, accent) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), secondary.copy(alpha = 0.5f)))),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (rank == EconomicRank.ELITE) Icons.Rounded.WorkspacePremium else Icons.Rounded.Shield,
                contentDescription = "Rango $label",
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CompactRankChip(
    rank: EconomicRank,
    rankLabel: String = rank.displayName,
    modifier: Modifier = Modifier,
) {
    val accent = remember(rank.accentHex) { parseEconomyHex(rank.accentHex) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MilitaryTech,
                contentDescription = "Rango $rankLabel",
                tint = accent,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = rankLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 12.sp,
                ),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ThreeDimensionEconomyCard(
    availablePoints: Int,
    rankProgress: RankProgress,
    showBalance: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val accent = remember(rankProgress.rank.accentHex) { parseEconomyHex(rankProgress.rank.accentHex) }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Economía de prestigio",
                        style = MaterialTheme.typography.labelMedium,
                        color = design.colors.textSecondary,
                    )
                    Text(
                        text = rankProgress.fullLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = design.colors.textPrimary,
                    )
                }
                EconomicRankBadge(
                    rank = rankProgress.rank,
                    label = rankProgress.fullLabel,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DimensionMetricTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "Disponibles",
                    value = if (showBalance) formatEconomyPoints(availablePoints) else "Oculto",
                    accent = design.colors.primaryAccent,
                    modifier = Modifier.weight(1f),
                )
                DimensionMetricTile(
                    icon = Icons.Rounded.Timeline,
                    label = "Históricos",
                    value = formatEconomyPoints(rankProgress.lifetimePoints),
                    accent = accent,
                    modifier = Modifier.weight(1f),
                )
                DimensionMetricTile(
                    icon = Icons.Rounded.WorkspacePremium,
                    label = "Prestigio",
                    value = formatEconomyPoints(rankProgress.prestigeScore),
                    accent = Color(0xFFA78BFA),
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (rankProgress.isMaxTier) {
                            "Rango máximo alcanzado"
                        } else {
                            "Siguiente nivel: ${formatEconomyPoints(rankProgress.nextTierTarget ?: 0)} pts históricos"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = design.colors.textSecondary,
                    )
                    if (!rankProgress.isMaxTier) {
                        Text(
                            text = "Faltan ${formatEconomyPoints(rankProgress.pointsToNextTier)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = accent,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { rankProgress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = design.colors.dividerSubtle.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun DimensionMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = design.colors.surfaceElevated.copy(alpha = 0.65f),
        border = BorderStroke(0.75.dp, design.colors.dividerSubtle.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = design.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = design.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SeasonProgressBanner(
    seasonName: String,
    seasonAccentHex: String,
    progress: SeasonLevelProgress,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val accent = remember(seasonAccentHex) { parseEconomyHex(seasonAccentHex) }
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.5.dp, accent.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "N${progress.level}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = seasonName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = design.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatEconomyPoints(progress.seasonPoints)} / ${formatEconomyPoints(progress.nextLevelPoints)} pts",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = accent,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = design.colors.dividerSubtle.copy(alpha = 0.4f),
                )
            }
        }
    }
}

@Composable
fun LedgerEntryRow(
    entry: EconomyLedgerEntry,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val isCredit = entry.isCredit
    val tint = if (isCredit) Color(0xFF22C55E) else Color(0xFFF59E0B)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                contentDescription = if (isCredit) "Ingreso" else "Gasto",
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.note.ifBlank { entry.type.displayName },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = design.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${entry.type.displayName} · ${formatEconomyDate(entry.createdAtMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = design.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = "${if (isCredit) "+" else ""}${formatEconomyPoints(entry.amountDelta)}",
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = tint,
        )
    }
}

@Composable
fun EconomyCountdownChip(
    remainingMs: Long,
    modifier: Modifier = Modifier,
) {
    val accent = if (remainingMs <= 0L) Color(0xFF94A3B8) else if (remainingMs < 3_600_000L) Color(0xFFEF4444) else Color(0xFF38BDF8)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = "Tiempo restante",
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = formatCountdown(remainingMs),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = accent,
            )
        }
    }
}

@Composable
fun EconomyEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = design.colors.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = design.colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = design.colors.textSecondary,
            )
        }
    }
}

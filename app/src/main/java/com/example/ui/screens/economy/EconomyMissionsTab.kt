package com.example.ui.screens.economy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.economy.EvaluatedMission
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign

@Composable
fun EconomyMissionsTab(
    missions: List<EvaluatedMission>,
    isBusy: Boolean,
    isSignedIn: Boolean,
    onClaim: (EvaluatedMission) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "missions_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Misiones y contratos",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                )
                Text(
                    text = "Recompensas por participación real, colecciones y eventos. Sin incentivos de spam.",
                    style = MaterialTheme.typography.bodySmall,
                    color = design.colors.textSecondary,
                )
            }
        }

        if (missions.isEmpty()) {
            item(key = "missions_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No hay misiones activas",
                    subtitle = "Vuelve más tarde para nuevos contratos de temporada.",
                )
            }
        } else {
            items(missions, key = { "${it.definition.missionId}_${it.periodKey}" }) { item ->
                val def = item.definition
                val accent = when {
                    item.claimed -> Color(0xFF94A3B8)
                    item.canClaim -> Color(0xFF22C55E)
                    else -> design.colors.primaryAccent
                }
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
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = def.period.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = def.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = design.colors.textPrimary,
                                )
                                Text(
                                    text = def.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = design.colors.textSecondary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+${formatEconomyPoints(def.rewardPoints)} pts",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF22C55E),
                                )
                                if (def.seasonPointsReward > 0) {
                                    Text(
                                        text = "+${def.seasonPointsReward} temp.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = design.colors.textSecondary,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { item.progressFraction },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = accent,
                                trackColor = design.colors.dividerSubtle.copy(alpha = 0.45f),
                            )
                            Text(
                                text = "${item.currentProgress}/${item.targetCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = design.colors.textSecondary,
                            )
                        }

                        when {
                            item.claimed -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Reclamada",
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Recompensa reclamada",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF22C55E),
                                    )
                                }
                            }
                            item.canClaim -> {
                                Button(
                                    onClick = { onClaim(item) },
                                    enabled = !isBusy && isSignedIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("econ_claim_${def.missionId}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                                ) {
                                    Text(if (isSignedIn) "Reclamar recompensa" else "Inicia sesión para reclamar")
                                }
                            }
                            else -> {
                                Text(
                                    text = "Completa ${def.targetCount} ${def.triggerType.unitLabel} para desbloquear",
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
}

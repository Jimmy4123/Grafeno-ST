package com.example.ui.screens.economy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.economy.CommunityPoll
import com.example.domain.model.economy.EconomicRank
import com.example.domain.model.economy.EventEntryRecord
import com.example.domain.model.economy.ExclusiveEvent
import com.example.domain.model.economy.ExclusiveEventType
import com.example.domain.model.economy.PollVoteRecord
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.components.economy.parseEconomyHex
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign

@Composable
fun EconomyCommunityTab(
    polls: List<CommunityPoll>,
    userVotes: Map<String, PollVoteRecord>,
    events: List<ExclusiveEvent>,
    userEventEntries: Map<String, EventEntryRecord>,
    userRank: EconomicRank,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onVote: (poll: CommunityPoll, optionId: String, votes: Int) -> Unit,
    onJoinEvent: (event: ExclusiveEvent, predictionNote: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val nowMs = remember { System.currentTimeMillis() }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "polls_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Votaciones comunitarias",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                )
                Text(
                    text = "Participa con límites justos por cuenta para decidir los próximos marcos y eventos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = design.colors.textSecondary,
                )
            }
        }

        if (polls.isEmpty()) {
            item(key = "polls_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.HowToVote,
                    title = "Sin votaciones activas",
                    subtitle = "Pronto abriremos nuevas encuestas para la comunidad.",
                )
            }
        } else {
            items(polls, key = { it.pollId }) { poll ->
                val myVote = userVotes[poll.pollId]
                val usedVotes = myVote?.votesCast ?: 0
                val remainingVotes = (poll.maxVotesPerUser - usedVotes).coerceAtLeast(0)
                val open = poll.isOpenAt(nowMs)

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
                                color = design.colors.primaryAccent.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = poll.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = design.colors.primaryAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = "Usados $usedVotes/${poll.maxVotesPerUser} · ${poll.costPerVote} pts/voto",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = design.colors.textSecondary,
                            )
                        }

                        Text(
                            text = poll.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = design.colors.textPrimary,
                        )
                        Text(
                            text = poll.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = design.colors.textSecondary,
                        )

                        poll.options.forEach { option ->
                            val share = poll.voteShareFor(option)
                            val pct = (share * 100).toInt()
                            Surface(
                                onClick = { if (open && remainingVotes > 0) onVote(poll, option.optionId, 1) },
                                enabled = isSignedIn && !isBusy && open && remainingVotes > 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("econ_vote_${poll.pollId}_${option.optionId}"),
                                shape = RoundedCornerShape(12.dp),
                                color = design.colors.surfaceElevated.copy(alpha = 0.6f),
                                border = BorderStroke(0.75.dp, design.colors.dividerSubtle.copy(alpha = 0.55f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = design.colors.textPrimary,
                                        )
                                        Text(
                                            text = "$pct% (${option.votesCount})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = design.colors.primaryAccent,
                                        )
                                    }
                                    if (option.description.isNotBlank()) {
                                        Text(
                                            text = option.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = design.colors.textSecondary,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { share },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = design.colors.primaryAccent,
                                        trackColor = design.colors.dividerSubtle.copy(alpha = 0.35f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "events_header") {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Eventos exclusivos",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = design.colors.textPrimary,
                )
                Text(
                    text = "Actividades de temporada, competiciones de coleccionistas y rondas de predicciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = design.colors.textSecondary,
                )
            }
        }

        if (events.isEmpty()) {
            item(key = "events_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.Celebration,
                    title = "No hay eventos activos",
                    subtitle = "Vuelve pronto para nuevos torneos y celebraciones de Grafeno ST.",
                )
            }
        } else {
            items(events, key = { it.eventId }) { event ->
                val accent = remember(event.accentColorHex) { parseEconomyHex(event.accentColorHex) }
                val enrolled = userEventEntries.containsKey(event.eventId)
                val meetsRank = userRank.ordinal >= event.minRankRequired.ordinal
                var predictionText by remember(event.eventId) { mutableStateOf("") }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                    text = event.type.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = event.statusLabel(nowMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (event.isOpenAt(nowMs)) Color(0xFF22C55E) else design.colors.textSecondary,
                            )
                        }

                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = design.colors.textPrimary,
                        )
                        Text(
                            text = event.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = design.colors.textSecondary,
                        )
                        Text(
                            text = buildString {
                                append("Entrada: ")
                                append(if (event.entryCostPoints == 0) "Gratis" else "${formatEconomyPoints(event.entryCostPoints)} pts")
                                append(" · Premio ref.: ${formatEconomyPoints(event.rewardPointsHint)} pts")
                                append(" · Mín.: ${event.minRankRequired.displayName}")
                                if (event.maxParticipants > 0) append(" · Cupo ${event.participantsCount}/${event.maxParticipants}")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = design.colors.textSecondary,
                        )

                        if (enrolled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Inscrito", tint = Color(0xFF22C55E))
                                Text(
                                    text = "Ya estás inscrito en este evento",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF22C55E),
                                )
                            }
                        } else {
                            if (event.type == ExclusiveEventType.PREDICTION) {
                                OutlinedTextField(
                                    value = predictionText,
                                    onValueChange = { predictionText = it.take(180) },
                                    label = { Text("Tu predicción (opcional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Button(
                                onClick = { onJoinEvent(event, predictionText) },
                                enabled = isSignedIn && !isBusy && event.isOpenAt(nowMs) && meetsRank,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("econ_join_event_${event.eventId}"),
                            ) {
                                val label = when {
                                    !isSignedIn -> "Inicia sesión para participar"
                                    !meetsRank -> "Requiere rango ${event.minRankRequired.displayName}"
                                    !event.isOpenAt(nowMs) -> "No disponible"
                                    event.entryCostPoints == 0 -> "Inscribirme gratis"
                                    else -> "Inscribirme (${formatEconomyPoints(event.entryCostPoints)} pts)"
                                }
                                Text(label)
                            }
                        }
                    }
                }
            }
        }
    }
}

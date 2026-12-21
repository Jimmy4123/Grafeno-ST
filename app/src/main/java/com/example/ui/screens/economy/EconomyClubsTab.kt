package com.example.ui.screens.economy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.economy.ClubMembership
import com.example.domain.model.economy.CommunityClub
import com.example.ui.theme.GlassCard
import com.example.ui.components.economy.EconomyEmptyState
import com.example.ui.components.economy.formatEconomyPoints
import com.example.ui.components.economy.parseEconomyHex
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAppDesign

@Composable
fun EconomyClubsTab(
    clubs: List<CommunityClub>,
    memberships: Map<String, ClubMembership>,
    currentUserId: String,
    createCost: Int,
    expandCost: Int,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onCreateClub: (name: String, description: String, badge: String, accentHex: String) -> Unit,
    onJoinClub: (CommunityClub) -> Unit,
    onLeaveClub: (CommunityClub) -> Unit,
    onExpandClub: (CommunityClub) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    var showCreateForm by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var badgeInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "clubs_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clubes y membresías",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = design.colors.textPrimary,
                    )
                    Text(
                        text = "Sin cuotas de mantenimiento abusivas. Solo pagas si fundas o amplías cupos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = design.colors.textSecondary,
                    )
                }
                OutlinedButton(
                    onClick = { showCreateForm = !showCreateForm },
                    modifier = Modifier.testTag("econ_club_toggle_create"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(if (showCreateForm) " Cerrar" else " Crear")
                }
            }
        }

        if (showCreateForm) {
            item(key = "clubs_create_form") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Fundar un club (${formatEconomyPoints(createCost)} pts)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = design.colors.textPrimary,
                        )
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(50) },
                            label = { Text("Nombre del club") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("econ_club_name_input"),
                        )
                        OutlinedTextField(
                            value = descInput,
                            onValueChange = { descInput = it.take(200) },
                            label = { Text("Descripción") },
                            modifier = Modifier.fillMaxWidth().testTag("econ_club_desc_input"),
                        )
                        OutlinedTextField(
                            value = badgeInput,
                            onValueChange = { badgeInput = it.uppercase().take(4) },
                            label = { Text("Sigla de insignia (2–4 letras)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("econ_club_badge_input"),
                        )
                        Button(
                            onClick = {
                                onCreateClub(nameInput, descInput, badgeInput, "#38BDF8")
                                nameInput = ""
                                descInput = ""
                                badgeInput = ""
                                showCreateForm = false
                            },
                            enabled = isSignedIn && !isBusy && nameInput.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth().testTag("econ_club_create_submit"),
                        ) {
                            Text("Crear club por ${formatEconomyPoints(createCost)} pts")
                        }
                    }
                }
            }
        }

        if (clubs.isEmpty()) {
            item(key = "clubs_empty") {
                EconomyEmptyState(
                    icon = Icons.Rounded.Groups,
                    title = "No hay clubes disponibles",
                    subtitle = "Crea el primer club comunitario para reunir a otros miembros.",
                )
            }
        } else {
            items(clubs, key = { it.clubId }) { club ->
                val accent = remember(club.accentColorHex) { parseEconomyHex(club.accentColorHex) }
                val isMember = memberships.containsKey(club.clubId)
                val isOwner = club.ownerId == currentUserId

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = club.badgeLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = accent,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = club.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = design.colors.textPrimary,
                                )
                                Text(
                                    text = "${club.membersCount}/${club.maxMembers} miembros · Fundado por ${club.ownerName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = design.colors.textSecondary,
                                )
                            }
                        }

                        if (club.description.isNotBlank()) {
                            Text(
                                text = club.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = design.colors.textSecondary,
                            )
                        }
                        if (club.internalEventNote.isNotBlank()) {
                            Text(
                                text = "Actividad: ${club.internalEventNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when {
                                isOwner -> {
                                    OutlinedButton(
                                        onClick = { onExpandClub(club) },
                                        enabled = isSignedIn && !isBusy && club.maxMembers < 500,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("+15 cupos (${formatEconomyPoints(expandCost)} pts)")
                                    }
                                }
                                isMember -> {
                                    OutlinedButton(
                                        onClick = { onLeaveClub(club) },
                                        enabled = isSignedIn && !isBusy,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Salir del club")
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onJoinClub(club) },
                                        enabled = isSignedIn && !isBusy && club.hasOpenSlot,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("econ_join_club_${club.clubId}"),
                                    ) {
                                        Text(if (club.hasOpenSlot) "Unirme" else "Club lleno")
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

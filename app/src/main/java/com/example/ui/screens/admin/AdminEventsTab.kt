package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.domain.model.GlobalEventAnnouncement
import com.example.ui.components.parseHexColorOrFallback
import com.example.ui.screens.profile.ColorSwatchPickerRow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

private val EventBadgeOptions = listOf("Evento", "Drop", "Promo", "Aviso", "Torneo")

fun LazyListScope.adminEventsTabItems(
    events: List<GlobalEventAnnouncement>,
    busy: Boolean,
    editingEvent: GlobalEventAnnouncement?,
    onEditEvent: (GlobalEventAnnouncement?) -> Unit,
    onSaveEvent: (GlobalEventAnnouncement) -> Unit,
    onPublishCollection: (String) -> Unit,
    onToggleActive: (GlobalEventAnnouncement) -> Unit,
    onTogglePinned: (GlobalEventAnnouncement) -> Unit,
    onDeleteEvent: (String) -> Unit,
) {
    item(key = "admin_event_composer") {
        AdminEventComposerCard(
            editingEvent = editingEvent,
            busy = busy,
            onSaveEvent = onSaveEvent,
            onCancelEdit = { onEditEvent(null) },
            onPublishCollection = onPublishCollection,
        )
    }

    item(key = "admin_events_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Eventos globales (${events.size})",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )
            Text(
                text = "${events.count { it.active }} activos",
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.BadgeEmerald,
            )
        }
    }

    if (events.isEmpty()) {
        item(key = "admin_events_empty") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Aún no hay eventos o anuncios globales publicados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        }
    } else {
        items(events, key = { "admin_evt_${it.eventId}" }) { event ->
            var confirmDelete by remember(event.eventId) { mutableStateOf(false) }
            if (confirmDelete) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Eliminar evento") },
                    text = { Text("¿Eliminar el evento \"${event.title}\"?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmDelete = false
                                onDeleteEvent(event.eventId)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KoriPalette.ErrorRed),
                        ) {
                            Text("Eliminar", color = KoriPalette.TextPrimary)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancelar")
                        }
                    },
                )
            }
            AdminEventRowCard(
                event = event,
                busy = busy,
                onEdit = { onEditEvent(event) },
                onToggleActive = { onToggleActive(event) },
                onTogglePinned = { onTogglePinned(event) },
                onDelete = { confirmDelete = true },
            )
        }
    }
}

@Composable
private fun AdminEventComposerCard(
    editingEvent: GlobalEventAnnouncement?,
    busy: Boolean,
    onSaveEvent: (GlobalEventAnnouncement) -> Unit,
    onCancelEdit: () -> Unit,
    onPublishCollection: (String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var title by remember(editingEvent) { mutableStateOf(editingEvent?.title ?: "") }
    var message by remember(editingEvent) { mutableStateOf(editingEvent?.message ?: "") }
    var badgeLabel by remember(editingEvent) { mutableStateOf(editingEvent?.badgeLabel ?: "Evento") }
    var accentHex by remember(editingEvent) { mutableStateOf(editingEvent?.accentColorHex ?: "#33C9FF") }
    var bonusHintText by remember(editingEvent) {
        mutableStateOf(
            if (editingEvent != null && editingEvent.bonusPointsHint > 0) {
                editingEvent.bonusPointsHint.toString()
            } else {
                ""
            },
        )
    }
    var active by remember(editingEvent) { mutableStateOf(editingEvent?.active ?: true) }
    var pinned by remember(editingEvent) { mutableStateOf(editingEvent?.pinned ?: true) }
    var burstTag by remember { mutableStateOf("") }
    var errorMsg by remember(editingEvent) { mutableStateOf<String?>(null) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        borderColor = presetTheme.primaryAccent.copy(alpha = 0.4f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = presetTheme.primaryAccent)
                Text(
                    text = if (editingEvent == null) "Publicar evento o anuncio global" else "Editar evento",
                    style = MaterialTheme.typography.titleMedium,
                    color = KoriPalette.TextPrimary,
                )
            }

            // Quick templates
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple("Drop de Tienda", "Nuevos marcos y banners limitados disponibles en Tienda.", "Drop"),
                    Triple("Bono de Puntos", "Mira episodios hoy y revisa tu bandeja de recompensas.", "Promo"),
                    Triple("Aviso de Plataforma", "Nuevas mejoras de rendimiento y sincronización activas.", "Aviso"),
                ).forEach { (presetTitle, presetMsg, presetBadge) ->
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                title = presetTitle
                                message = presetMsg
                                badgeLabel = presetBadge
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(presetTitle, style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextPrimary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventBadgeOptions.forEach { badge ->
                    val selected = badgeLabel == badge
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { badgeLabel = badge },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurfaceElevated,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Título del anuncio") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_event_title_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 280) message = it },
                label = { Text("Mensaje visible para todos los usuarios") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("admin_event_message_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            OutlinedTextField(
                value = bonusHintText,
                onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 6) bonusHintText = raw },
                label = { Text("Insignia de recompensa opcional (pts, 0 = ocultar)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            ColorSwatchPickerRow(
                label = "Color del banner",
                selectedHex = accentHex,
                onSelectHex = { accentHex = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Activo (visible ahora)", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
                Switch(
                    checked = active,
                    onCheckedChange = { active = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Fijar arriba en Inicio/Perfil", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
                Switch(
                    checked = pinned,
                    onCheckedChange = { pinned = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = presetTheme.onPrimaryAccent, checkedTrackColor = presetTheme.primaryAccent),
                )
            }

            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (editingEvent != null) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Cancelar", color = KoriPalette.TextSecondary)
                    }
                }
                Button(
                    onClick = {
                        if (title.trim().length < 2) {
                            errorMsg = "Escribe un título de al menos 2 caracteres."
                            return@Button
                        }
                        if (message.trim().isEmpty()) {
                            errorMsg = "Escribe el mensaje del anuncio."
                            return@Button
                        }
                        errorMsg = null
                        onSaveEvent(
                            GlobalEventAnnouncement(
                                eventId = editingEvent?.eventId.orEmpty(),
                                title = title.trim(),
                                message = message.trim(),
                                badgeLabel = badgeLabel,
                                accentColorHex = accentHex,
                                bonusPointsHint = bonusHintText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0,
                                active = active,
                                pinned = pinned,
                            ),
                        )
                        if (editingEvent == null) {
                            title = ""
                            message = ""
                            bonusHintText = ""
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_publish_event_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = presetTheme.primaryAccent,
                        contentColor = presetTheme.onPrimaryAccent,
                    ),
                ) {
                    Text(if (editingEvent == null) "Publicar evento" else "Actualizar evento", fontWeight = FontWeight.Bold)
                }
            }

            // Quick multi-announcement pack
            if (editingEvent == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = burstTag,
                        onValueChange = { if (it.length <= 20) burstTag = it },
                        label = { Text("Etiqueta de colección") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = adminInputColors(),
                    )
                    OutlinedButton(
                        onClick = { onPublishCollection(burstTag) },
                        enabled = !busy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_publish_events_collection_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KoriPalette.BadgeAmber.copy(alpha = 0.65f)),
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = KoriPalette.BadgeAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Publicar x3", color = KoriPalette.BadgeAmber, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEventRowCard(
    event: GlobalEventAnnouncement,
    busy: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onTogglePinned: () -> Unit,
    onDelete: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val accent = parseHexColorOrFallback(event.accentColorHex, presetTheme.primaryAccent)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_event_row_${event.eventId}"),
        shape = RoundedCornerShape(18.dp),
        borderColor = if (event.active) accent.copy(alpha = 0.45f) else presetTheme.glassBorder,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = event.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (!event.active) {
                        Text("Pausado", style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed)
                    }
                    if (event.pinned) {
                        Text("• Fijado", style = MaterialTheme.typography.labelSmall, color = KoriPalette.BadgeAmber)
                    }
                }
                Row {
                    IconButton(onClick = onTogglePinned, enabled = !busy) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Fijar evento",
                            tint = if (event.pinned) KoriPalette.BadgeAmber else KoriPalette.TextMuted,
                        )
                    }
                    IconButton(onClick = onToggleActive, enabled = !busy) {
                        Icon(
                            imageVector = if (event.active) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Alternar visibilidad",
                            tint = if (event.active) KoriPalette.BadgeEmerald else KoriPalette.TextMuted,
                        )
                    }
                    IconButton(onClick = onEdit, enabled = !busy) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar evento",
                            tint = presetTheme.primaryAccent,
                        )
                    }
                    IconButton(onClick = onDelete, enabled = !busy) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar evento",
                            tint = KoriPalette.ErrorRed,
                        )
                    }
                }
            }
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = KoriPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = event.message,
                style = MaterialTheme.typography.bodySmall,
                color = KoriPalette.TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

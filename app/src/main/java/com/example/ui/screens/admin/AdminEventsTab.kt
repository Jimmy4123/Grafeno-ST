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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.example.domain.model.EventCtaType
import com.example.domain.model.EventOperationalStatus
import com.example.domain.model.EventTargetAudience
import com.example.domain.model.GlobalEventAnnouncement
import com.example.ui.components.GlobalEventsBannerStrip
import com.example.ui.components.parseHexColorOrFallback
import com.example.ui.screens.profile.ColorSwatchPickerRow
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EventBadgeOptions = listOf("Evento", "Drop", "Promo", "Aviso", "Torneo")
private const val HOUR_MS = 60L * 60L * 1000L
private const val DAY_MS = 24L * HOUR_MS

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

    item(key = "admin_events_list_root") {
        AdminEventsFilteredList(
            events = events,
            busy = busy,
            onEditEvent = onEditEvent,
            onToggleActive = onToggleActive,
            onTogglePinned = onTogglePinned,
            onDeleteEvent = onDeleteEvent,
        )
    }
}

@Composable
private fun AdminEventsFilteredList(
    events: List<GlobalEventAnnouncement>,
    busy: Boolean,
    onEditEvent: (GlobalEventAnnouncement) -> Unit,
    onToggleActive: (GlobalEventAnnouncement) -> Unit,
    onTogglePinned: (GlobalEventAnnouncement) -> Unit,
    onDeleteEvent: (String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    var selectedFilter by remember { mutableStateOf<EventOperationalStatus?>(null) }
    val nowMs = remember(events) { System.currentTimeMillis() }

    val filtered = remember(events, selectedFilter, nowMs) {
        if (selectedFilter == null) events else events.filter { it.operationalStatusAt(nowMs) == selectedFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Eventos globales (${filtered.size})",
                style = MaterialTheme.typography.titleMedium,
                color = KoriPalette.TextPrimary,
            )
            Text(
                text = "${events.count { it.operationalStatusAt(nowMs) == EventOperationalStatus.ACTIVE_NOW }} activos ahora",
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.BadgeEmerald,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EventFilterChip("Todos (${events.size})", selectedFilter == null, presetTheme.primaryAccent) {
                selectedFilter = null
            }
            EventOperationalStatus.entries.forEach { status ->
                val count = events.count { it.operationalStatusAt(nowMs) == status }
                EventFilterChip(
                    label = "${status.label} ($count)",
                    selected = selectedFilter == status,
                    accent = eventStatusColor(status),
                ) {
                    selectedFilter = if (selectedFilter == status) null else status
                }
            }
        }

        if (filtered.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = if (events.isEmpty()) {
                        "Aún no hay eventos o anuncios globales publicados."
                    } else {
                        "No hay eventos en estado ${selectedFilter?.label.orEmpty()}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriPalette.TextSecondary,
                )
            }
        } else {
            filtered.forEach { event ->
                var confirmDelete by remember(event.eventId) { mutableStateOf(false) }
                if (confirmDelete) {
                    AlertDialog(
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
                            TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
                        },
                    )
                }
                AdminEventRowCard(
                    event = event,
                    status = event.operationalStatusAt(nowMs),
                    busy = busy,
                    onEdit = { onEditEvent(event) },
                    onToggleActive = { onToggleActive(event) },
                    onTogglePinned = { onTogglePinned(event) },
                    onDelete = { confirmDelete = true },
                )
            }
        }
    }
}

@Composable
private fun EventFilterChip(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else presetTheme.glassSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else presetTheme.glassBorder),
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else KoriPalette.TextSecondary,
                maxLines = 1,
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
    var title by remember(editingEvent) { mutableStateOf(editingEvent?.title.orEmpty()) }
    var message by remember(editingEvent) { mutableStateOf(editingEvent?.message.orEmpty()) }
    var badgeLabel by remember(editingEvent) { mutableStateOf(editingEvent?.badgeLabel ?: "Evento") }
    var accentHex by remember(editingEvent) { mutableStateOf(editingEvent?.accentColorHex ?: "#33C9FF") }
    var bonusHintText by remember(editingEvent) {
        mutableStateOf(if (editingEvent != null && editingEvent.bonusPointsHint > 0) editingEvent.bonusPointsHint.toString() else "")
    }
    var priorityText by remember(editingEvent) { mutableStateOf((editingEvent?.priority ?: 0).toString()) }
    var audience by remember(editingEvent) { mutableStateOf(editingEvent?.targetAudience ?: EventTargetAudience.ALL) }
    var ctaType by remember(editingEvent) { mutableStateOf(editingEvent?.ctaType ?: EventCtaType.NONE) }
    var ctaTarget by remember(editingEvent) { mutableStateOf(editingEvent?.ctaTarget.orEmpty()) }
    var startsAtMs by remember(editingEvent) { mutableStateOf(editingEvent?.startsAtMs ?: 0L) }
    var endsAtMs by remember(editingEvent) { mutableStateOf(editingEvent?.endsAtMs ?: 0L) }
    var active by remember(editingEvent) { mutableStateOf(editingEvent?.active ?: true) }
    var pinned by remember(editingEvent) { mutableStateOf(editingEvent?.pinned ?: true) }
    var burstTag by remember { mutableStateOf("") }
    var errorMsg by remember(editingEvent) { mutableStateOf<String?>(null) }

    val previewEvent = remember(
        editingEvent, title, message, badgeLabel, accentHex, bonusHintText, priorityText,
        audience, ctaType, ctaTarget, startsAtMs, endsAtMs, active, pinned,
    ) {
        GlobalEventAnnouncement(
            eventId = editingEvent?.eventId ?: "preview",
            title = title.ifBlank { "Título de vista previa" },
            message = message.ifBlank { "Así verán los usuarios este anuncio en Inicio y Perfil." },
            badgeLabel = badgeLabel,
            accentColorHex = accentHex,
            bonusPointsHint = bonusHintText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0,
            priority = priorityText.toIntOrNull()?.coerceIn(0, 100) ?: 0,
            targetAudience = audience,
            ctaType = ctaType,
            ctaTarget = ctaTarget.trim(),
            startsAtMs = startsAtMs,
            endsAtMs = endsAtMs,
            active = active,
            pinned = pinned,
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("admin_event_composer_card"),
        shape = RoundedCornerShape(22.dp),
        borderColor = presetTheme.primaryAccent.copy(alpha = 0.4f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = presetTheme.primaryAccent)
                Text(
                    text = if (editingEvent == null) "Publicar evento o anuncio global" else "Editar evento",
                    style = MaterialTheme.typography.titleMedium,
                    color = KoriPalette.TextPrimary,
                )
            }

            // Quick templates
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(presetTitle, style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextPrimary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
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
                label = { Text("Mensaje visible para la audiencia") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("admin_event_message_input"),
                shape = RoundedCornerShape(14.dp),
                colors = adminInputColors(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = bonusHintText,
                    onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 6) bonusHintText = raw },
                    label = { Text("Insignia pts") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { raw -> if (raw.all { it.isDigit() } && raw.length <= 3) priorityText = raw },
                    label = { Text("Prioridad (0-100)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_event_priority_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
            }

            // Audience selector
            Text("Audiencia", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventTargetAudience.entries.forEach { aud ->
                    val selected = audience == aud
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { audience = aud },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) presetTheme.activePillBg else presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) presetTheme.primaryAccent else presetTheme.glassBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = aud.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // CTA selector
            Text("Acción del banner (CTA)", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventCtaType.entries.forEach { opt ->
                    val selected = ctaType == opt
                    EventFilterChip(opt.label, selected, presetTheme.primaryAccent) { ctaType = opt }
                }
            }
            if (ctaType == EventCtaType.ANIME) {
                OutlinedTextField(
                    value = ctaTarget,
                    onValueChange = { if (it.length <= 120) ctaTarget = it },
                    label = { Text("Slug del anime destino") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_event_cta_target_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = adminInputColors(),
                )
            }

            // Schedule controls
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = presetTheme.primaryAccent, modifier = Modifier.size(16.dp))
                Text("Programación horaria", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
            }
            Text(
                text = "Inicio: ${formatScheduleMs(startsAtMs, "Inmediato")} • Fin: ${formatScheduleMs(endsAtMs, "Sin vencimiento")}",
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val now = System.currentTimeMillis()
                listOf(
                    "Ahora / Sin fin" to (0L to 0L),
                    "24 h desde ahora" to (0L to now + DAY_MS),
                    "7 días" to (0L to now + 7L * DAY_MS),
                    "En 1 h · dura 24 h" to (now + HOUR_MS to now + 25L * HOUR_MS),
                    "Mañana · dura 3 d" to (now + DAY_MS to now + 4L * DAY_MS),
                ).forEach { (label, range) ->
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                startsAtMs = range.first
                                endsAtMs = range.second
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = presetTheme.glassSurfaceElevated,
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextPrimary)
                        }
                    }
                }
            }

            ColorSwatchPickerRow(label = "Color del banner", selectedHex = accentHex, onSelectHex = { accentHex = it })

            // Real-time banner preview reusing GlobalEventsBannerStrip
            Text("Vista previa en vivo", style = MaterialTheme.typography.labelLarge, color = KoriPalette.TextPrimary)
            GlobalEventsBannerStrip(
                events = listOf(previewEvent),
                maxItems = 1,
                ignoreScheduleFilter = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Activo (habilitado)", style = MaterialTheme.typography.labelMedium, color = KoriPalette.TextPrimary)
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

            errorMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = KoriPalette.ErrorRed) }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        if (endsAtMs > 0L && startsAtMs > 0L && endsAtMs <= startsAtMs) {
                            errorMsg = "La fecha de fin debe ser posterior a la fecha de inicio."
                            return@Button
                        }
                        if (ctaType == EventCtaType.ANIME && ctaTarget.trim().isEmpty()) {
                            errorMsg = "Indica el slug del anime para el botón CTA."
                            return@Button
                        }
                        errorMsg = null
                        onSaveEvent(previewEvent.copy(eventId = editingEvent?.eventId.orEmpty()))
                        if (editingEvent == null) {
                            title = ""
                            message = ""
                            bonusHintText = ""
                            ctaTarget = ""
                            startsAtMs = 0L
                            endsAtMs = 0L
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("admin_publish_event_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = presetTheme.primaryAccent, contentColor = presetTheme.onPrimaryAccent),
                ) {
                    Text(if (editingEvent == null) "Publicar evento" else "Actualizar evento", fontWeight = FontWeight.Bold)
                }
            }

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
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_publish_events_collection_button"),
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
    status: EventOperationalStatus,
    busy: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onTogglePinned: () -> Unit,
    onDelete: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val accent = parseHexColorOrFallback(event.accentColorHex, presetTheme.primaryAccent)
    val statusAccent = eventStatusColor(status)

    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("admin_event_row_${event.eventId}"),
        shape = RoundedCornerShape(18.dp),
        borderColor = if (status == EventOperationalStatus.ACTIVE_NOW) accent.copy(alpha = 0.45f) else presetTheme.glassBorder,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    BadgeTag(event.badgeLabel, accent)
                    BadgeTag(status.label, statusAccent)
                    if (event.pinned) BadgeTag("Fijado", KoriPalette.BadgeAmber)
                }
                Row {
                    IconButton(onClick = onTogglePinned, enabled = !busy) {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Fijar evento", tint = if (event.pinned) KoriPalette.BadgeAmber else KoriPalette.TextMuted)
                    }
                    IconButton(onClick = onToggleActive, enabled = !busy) {
                        Icon(
                            imageVector = if (event.active) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Alternar visibilidad",
                            tint = if (event.active) KoriPalette.BadgeEmerald else KoriPalette.TextMuted,
                        )
                    }
                    IconButton(onClick = onEdit, enabled = !busy) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar evento", tint = presetTheme.primaryAccent)
                    }
                    IconButton(onClick = onDelete, enabled = !busy) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar evento", tint = KoriPalette.ErrorRed)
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
            Text(
                text = buildString {
                    append("Audiencia: ${event.targetAudience.label}")
                    append(" • Prio: ${event.priority}")
                    if (event.ctaType != EventCtaType.NONE) append(" • CTA: ${event.ctaType.label}")
                    if (event.startsAtMs > 0L || event.endsAtMs > 0L) {
                        append(" • ${formatScheduleMs(event.startsAtMs, "Ahora")} → ${formatScheduleMs(event.endsAtMs, "∞")}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun eventStatusColor(status: EventOperationalStatus) = when (status) {
    EventOperationalStatus.ACTIVE_NOW -> KoriPalette.BadgeEmerald
    EventOperationalStatus.SCHEDULED -> KoriPalette.BadgeCyan
    EventOperationalStatus.PAUSED -> KoriPalette.BadgeAmber
    EventOperationalStatus.EXPIRED -> KoriPalette.ErrorRed
}

private fun formatScheduleMs(ms: Long, fallback: String): String {
    if (ms <= 0L) return fallback
    return SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ms))
}

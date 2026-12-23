package com.example.ui.screens.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AudioTrackType
import com.example.domain.model.EpisodeItem
import com.example.domain.model.EpisodeSources
import com.example.domain.model.PlayerPresentationMode
import com.example.domain.model.PreparedServerEntry
import com.example.domain.model.ResolvedPlayback
import com.example.domain.model.ServerHealthState
import com.example.domain.model.VideoSource
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.StyledDivider

enum class PlayerModalSheet {
    NONE,
    SPEED,
    EPISODES,
    AUDIO_AND_SERVERS,
}

data class NativeTrackOption(
    val id: String,
    val label: String,
    val selected: Boolean,
    val groupIndex: Int,
    val trackIndex: Int,
    val isDisableOption: Boolean = false,
)

data class NativeTrackSelections(
    val audioTracks: List<NativeTrackOption> = emptyList(),
    val textTracks: List<NativeTrackOption> = emptyList(),
    val videoQualities: List<NativeTrackOption> = emptyList(),
)

@Composable
fun PlayerSheetModalHost(
    activeSheet: PlayerModalSheet,
    playbackSpeed: Float,
    currentEpisodeNumber: Int,
    episodes: List<EpisodeItem>,
    sources: EpisodeSources?,
    selectedAudio: AudioTrackType,
    preparedServers: List<PreparedServerEntry>,
    selectedSource: VideoSource?,
    resolvedPlayback: ResolvedPlayback?,
    presentationMode: PlayerPresentationMode,
    capturedNativeAvailable: Boolean,
    directTouchPassthrough: Boolean,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onSelectAudio: (AudioTrackType) -> Unit,
    onSelectServer: (PreparedServerEntry) -> Unit,
    onSwitchToNative: () -> Unit,
    onReturnToIframe: () -> Unit,
    onToggleDirectTouch: () -> Unit,
    onOpenExternalBrowser: (() -> Unit)? = null,
    nativeTrackSelections: NativeTrackSelections = NativeTrackSelections(),
    onSelectNativeAudioTrack: ((NativeTrackOption) -> Unit)? = null,
    onSelectNativeTextTrack: ((NativeTrackOption) -> Unit)? = null,
    onSelectNativeVideoQuality: ((NativeTrackOption) -> Unit)? = null,
) {
    if (activeSheet == PlayerModalSheet.NONE) return
    val design = LocalAppDesign.current
    val c = design.colors
    val itemShape = design.shapes.cardCompact

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.scrimOverlay)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = design.shapes.dialog,
            color = c.surfaceContainerHigh,
            border = BorderStroke(design.elevation.borderWidth, c.borderStrong),
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (activeSheet) {
                            PlayerModalSheet.SPEED -> "Velocidad de reproducción"
                            PlayerModalSheet.EPISODES -> "Capítulos"
                            PlayerModalSheet.AUDIO_AND_SERVERS -> "Audio, subtítulos y servidor"
                            PlayerModalSheet.NONE -> ""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = c.textPrimary,
                        )
                    }
                }
                StyledDivider()

                when (activeSheet) {
                    PlayerModalSheet.SPEED -> {
                        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(speeds) { speed ->
                                val selected = kotlin.math.abs(playbackSpeed - speed) < 0.01f
                                Surface(
                                    shape = itemShape,
                                    color = if (selected) c.activePillBg else Color.Transparent,
                                    border = if (selected) {
                                        BorderStroke(design.elevation.borderWidthSelected, c.activePillBorder)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(itemShape)
                                        .clickable {
                                            onSelectSpeed(speed)
                                            onDismiss()
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) c.primaryAccent else c.textPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Seleccionado",
                                                tint = c.primaryAccent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlayerModalSheet.EPISODES -> {
                        if (episodes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Cargando lista de capítulos…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary,
                                )
                            }
                        } else {
                            val listState = rememberLazyListState()
                            LaunchedEffect(episodes, currentEpisodeNumber) {
                                val targetIdx = episodes.indexOfFirst { it.number == currentEpisodeNumber }
                                if (targetIdx >= 0) {
                                    listState.scrollToItem(targetIdx)
                                }
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(episodes, key = { idx, ep -> "${ep.number}_$idx" }) { _, ep ->
                                    val isCurrent = ep.number == currentEpisodeNumber
                                    Surface(
                                        shape = itemShape,
                                        color = if (isCurrent) c.activePillBg else c.surface,
                                        border = if (isCurrent) {
                                            BorderStroke(design.elevation.borderWidthSelected, c.activePillBorder)
                                        } else {
                                            BorderStroke(design.elevation.borderWidth, c.border)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(itemShape)
                                            .clickable {
                                                onSelectEpisode(ep.number)
                                                onDismiss()
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (isCurrent) c.primaryAccent else c.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Text(
                                                    text = "Episodio ${ep.number}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = c.textPrimary,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                )
                                            }
                                            if (isCurrent) {
                                                Text(
                                                    text = "Reproduciendo",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.primaryAccent,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlayerModalSheet.AUDIO_AND_SERVERS -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                Text(
                                    text = "Pista de audio",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.textSecondary,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(AudioTrackType.SUB, AudioTrackType.DUB).forEach { audio ->
                                        val count = sources?.embedsFor(audio)?.size ?: 0
                                        val selected = selectedAudio == audio
                                        Surface(
                                            shape = design.shapes.chip,
                                            color = if (selected) c.primaryAccent else c.surface,
                                            border = BorderStroke(
                                                design.elevation.borderWidth,
                                                if (selected) c.primaryAccent else c.border,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(design.shapes.chip)
                                                .clickable(enabled = count > 0) { onSelectAudio(audio) },
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "${audio.label} ($count)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = when {
                                                        count == 0 -> c.textMuted
                                                        selected -> c.onPrimaryAccent
                                                        else -> c.textPrimary
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (resolvedPlayback is ResolvedPlayback.WebEmbed) {
                                item {
                                    Text(
                                        text = "Modo de reproducción",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textSecondary,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (presentationMode == PlayerPresentationMode.IFRAME_WITH_HUD && capturedNativeAvailable) {
                                            Surface(
                                                shape = design.shapes.button,
                                                color = c.primaryAccent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(design.shapes.button)
                                                    .clickable {
                                                        onSwitchToNative()
                                                        onDismiss()
                                                    }
                                                    .testTag("player_mode_chip"),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = "Cambiar a Nativo",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = c.onPrimaryAccent,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        } else if (presentationMode == PlayerPresentationMode.NATIVE_WITH_HUD) {
                                            Surface(
                                                shape = design.shapes.button,
                                                color = c.surface,
                                                border = BorderStroke(design.elevation.borderWidthSelected, c.primaryAccent),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(design.shapes.button)
                                                    .clickable {
                                                        onReturnToIframe()
                                                        onDismiss()
                                                    }
                                                    .testTag("player_mode_chip"),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = "Volver a Iframe",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = c.textPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }

                                        if (presentationMode == PlayerPresentationMode.IFRAME_WITH_HUD) {
                                            Surface(
                                                shape = design.shapes.button,
                                                color = if (directTouchPassthrough) c.primaryAccent else c.surface,
                                                border = BorderStroke(
                                                    design.elevation.borderWidth,
                                                    if (directTouchPassthrough) c.primaryAccent else c.borderStrong,
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(design.shapes.button)
                                                    .clickable {
                                                        onToggleDirectTouch()
                                                        onDismiss()
                                                    }
                                                    .testTag("player_direct_touch_button"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.TouchApp,
                                                        contentDescription = null,
                                                        tint = if (directTouchPassthrough) c.onPrimaryAccent else c.textPrimary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = if (directTouchPassthrough) "Volver a HUD" else "Toque directo",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (directTouchPassthrough) c.onPrimaryAccent else c.textPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (preparedServers.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Servidores",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.textSecondary,
                                        )
                                        if (selectedSource != null && onOpenExternalBrowser != null) {
                                            IconButton(
                                                onClick = onOpenExternalBrowser,
                                                modifier = Modifier.testTag("player_open_external_browser"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.OpenInBrowser,
                                                    contentDescription = "Abrir en navegador externo",
                                                    tint = c.primaryAccent,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                itemsIndexed(preparedServers, key = { idx, entry -> "${entry.source.url}_$idx" }) { _, entry ->
                                    val isSelected = entry.source == selectedSource
                                    val dotColor = when (entry.healthState) {
                                        ServerHealthState.READY -> KoriPalette.BadgeEmerald
                                        ServerHealthState.EMBED_READY -> KoriPalette.BadgeAmber
                                        ServerHealthState.PROBING -> KoriPalette.BadgeCyan
                                        ServerHealthState.UNHEALTHY -> KoriPalette.ErrorRed
                                    }
                                    Surface(
                                        shape = itemShape,
                                        color = if (isSelected) c.activePillBg else c.surface,
                                        border = if (isSelected) {
                                            BorderStroke(design.elevation.borderWidthSelected, c.activePillBorder)
                                        } else {
                                            BorderStroke(design.elevation.borderWidth, c.border)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(itemShape)
                                            .clickable(enabled = entry.playback != null) {
                                                onSelectServer(entry)
                                                onDismiss()
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor),
                                                )
                                                Text(
                                                    text = entry.source.server,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (entry.playback != null) c.textPrimary else c.textMuted,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = entry.latencyMs?.let { "${it} ms" } ?: entry.healthState.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = dotColor,
                                            )
                                        }
                                    }
                                }
                            }

                            if (nativeTrackSelections.audioTracks.isNotEmpty() && onSelectNativeAudioTrack != null) {
                                item(key = "native_audio_header") {
                                    Text(
                                        text = "Pistas de audio del stream",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textSecondary,
                                    )
                                }
                                itemsIndexed(
                                    nativeTrackSelections.audioTracks,
                                    key = { idx, t -> "na_${t.id}_$idx" },
                                ) { _, option ->
                                    NativeTrackRow(
                                        option = option,
                                        onClick = { onSelectNativeAudioTrack(option) },
                                    )
                                }
                            }

                            if (nativeTrackSelections.textTracks.isNotEmpty() && onSelectNativeTextTrack != null) {
                                item(key = "native_text_header") {
                                    Text(
                                        text = "Subtítulos",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textSecondary,
                                    )
                                }
                                itemsIndexed(
                                    nativeTrackSelections.textTracks,
                                    key = { idx, t -> "nt_${t.id}_$idx" },
                                ) { _, option ->
                                    NativeTrackRow(
                                        option = option,
                                        onClick = { onSelectNativeTextTrack(option) },
                                    )
                                }
                            }

                            if (nativeTrackSelections.videoQualities.isNotEmpty() && onSelectNativeVideoQuality != null) {
                                item(key = "native_quality_header") {
                                    Text(
                                        text = "Calidad de vídeo",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textSecondary,
                                    )
                                }
                                itemsIndexed(
                                    nativeTrackSelections.videoQualities,
                                    key = { idx, t -> "nq_${t.id}_$idx" },
                                ) { _, option ->
                                    NativeTrackRow(
                                        option = option,
                                        onClick = { onSelectNativeVideoQuality(option) },
                                    )
                                }
                            }
                        }
                    }

                    PlayerModalSheet.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun NativeTrackRow(
    option: NativeTrackOption,
    onClick: () -> Unit,
) {
    val design = LocalAppDesign.current
    val c = design.colors
    val itemShape = design.shapes.cardCompact
    Surface(
        shape = itemShape,
        color = if (option.selected) c.activePillBg else c.surface,
        border = BorderStroke(
            width = if (option.selected) design.elevation.borderWidthSelected else design.elevation.borderWidth,
            color = if (option.selected) c.activePillBorder else c.border,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(itemShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = option.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (option.selected) c.primaryAccent else c.textPrimary,
                fontWeight = if (option.selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (option.selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Seleccionado",
                    tint = c.primaryAccent,
                )
            }
        }
    }
}

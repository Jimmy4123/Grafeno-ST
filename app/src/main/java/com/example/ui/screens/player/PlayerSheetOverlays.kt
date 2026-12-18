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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.domain.model.AudioTrackType
import com.example.domain.model.EpisodeItem
import com.example.domain.model.EpisodeSources
import com.example.domain.model.PlayerPresentationMode
import com.example.domain.model.PreparedServerEntry
import com.example.domain.model.ResolvedPlayback
import com.example.domain.model.ServerHealthState
import com.example.domain.model.VideoSource
import com.example.ui.theme.KoriPalette

enum class PlayerModalSheet {
    NONE,
    SPEED,
    EPISODES,
    AUDIO_AND_SERVERS,
}

private val SheetOverlayScrim = Color(0xBD000000)
private val SheetPanelBg = Color(0xF2121214)
private val SheetPanelCard = Color(0xFF1E1E22)
private val SheetAccentRed = Color(0xFFE50914)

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
) {
    if (activeSheet == PlayerModalSheet.NONE) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SheetOverlayScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SheetPanelBg,
            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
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
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar",
                            tint = Color.White,
                        )
                    }
                }
                HorizontalDivider(color = Color(0x1FFFFFFF))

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
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) Color(0xFF2B2B31) else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, Color.White) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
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
                                            color = Color.White,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Seleccionado",
                                                tint = SheetAccentRed,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlayerModalSheet.EPISODES -> {
                        val displayEpisodes = remember(episodes, currentEpisodeNumber) {
                            if (episodes.isNotEmpty()) {
                                episodes
                            } else {
                                (1..maxOf(currentEpisodeNumber + 4, 12)).map { EpisodeItem(id = it, number = it) }
                            }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(displayEpisodes, key = { it.number }) { ep ->
                                val isCurrent = ep.number == currentEpisodeNumber
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrent) Color(0xFF2B2B31) else SheetPanelCard,
                                    border = if (isCurrent) BorderStroke(1.dp, SheetAccentRed) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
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
                                                tint = if (isCurrent) SheetAccentRed else Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = "Episodio ${ep.number}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        }
                                        if (isCurrent) {
                                            Text(
                                                text = "Reproduciendo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SheetAccentRed,
                                                fontWeight = FontWeight.Bold,
                                            )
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
                                    color = Color(0xFFB3B3B3),
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(AudioTrackType.SUB, AudioTrackType.DUB).forEach { audio ->
                                        val count = sources?.embedsFor(audio)?.size ?: 0
                                        val selected = selectedAudio == audio
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) Color.White else SheetPanelCard,
                                            border = BorderStroke(1.dp, if (selected) Color.White else Color(0x33FFFFFF)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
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
                                                        count == 0 -> Color(0xFF666666)
                                                        selected -> Color.Black
                                                        else -> Color.White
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
                                        color = Color(0xFFB3B3B3),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (presentationMode == PlayerPresentationMode.IFRAME_WITH_HUD && capturedNativeAvailable) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = SheetAccentRed,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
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
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        } else if (presentationMode == PlayerPresentationMode.NATIVE_WITH_HUD) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = SheetPanelCard,
                                                border = BorderStroke(1.dp, Color.White),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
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
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }

                                        if (presentationMode == PlayerPresentationMode.IFRAME_WITH_HUD) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (directTouchPassthrough) Color.White else SheetPanelCard,
                                                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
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
                                                        tint = if (directTouchPassthrough) Color.Black else Color.White,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = if (directTouchPassthrough) "Volver a HUD" else "Toque directo",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (directTouchPassthrough) Color.Black else Color.White,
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
                                            color = Color(0xFFB3B3B3),
                                        )
                                        if (selectedSource != null && onOpenExternalBrowser != null) {
                                            IconButton(
                                                onClick = onOpenExternalBrowser,
                                                modifier = Modifier.testTag("player_open_external_browser"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.OpenInBrowser,
                                                    contentDescription = "Abrir en navegador externo",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                items(preparedServers, key = { it.source.url }) { entry ->
                                    val isSelected = entry.source == selectedSource
                                    val dotColor = when (entry.healthState) {
                                        ServerHealthState.READY -> KoriPalette.BadgeEmerald
                                        ServerHealthState.EMBED_READY -> KoriPalette.BadgeAmber
                                        ServerHealthState.PROBING -> KoriPalette.BadgeCyan
                                        ServerHealthState.UNHEALTHY -> KoriPalette.ErrorRed
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) Color(0xFF2B2B31) else SheetPanelCard,
                                        border = if (isSelected) BorderStroke(1.dp, Color.White) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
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
                                                    color = if (entry.playback != null) Color.White else Color(0xFF777777),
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
                        }
                    }

                    PlayerModalSheet.NONE -> Unit
                }
            }
        }
    }
}

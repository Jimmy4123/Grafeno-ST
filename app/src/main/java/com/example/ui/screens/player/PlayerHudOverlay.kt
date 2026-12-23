package com.example.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppDesign
import kotlinx.coroutines.delay

@Composable
fun PlayerHudOverlay(
    animeTitle: String,
    episodeNumber: Int,
    isPlaying: Boolean,
    isBuffering: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    seekSeconds: Int,
    playbackSpeed: Float,
    useCropScale: Boolean,
    brightness: Float,
    isFullscreen: Boolean,
    isLocked: Boolean,
    isInPipMode: Boolean,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onKeepControlsAlive: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekBySeconds: (Int) -> Unit,
    onSeekToPositionMs: (Long) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenAudioServersSheet: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onBack: () -> Unit,
    onNextEpisode: () -> Unit,
    autoPlayNext: Boolean,
    directTouchPassthrough: Boolean,
    canSeek: Boolean = durationMs > 0L,
    hasNextEpisode: Boolean = false,
    autoNextCancelled: Boolean = false,
    onCancelAutoNext: (() -> Unit)? = null,
    isBridgeDegraded: Boolean = false,
    onToggleDirectTouch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var doubleTapFeedback by remember { mutableStateOf<String?>(null) }
    var doubleTapAccumulatedSec by remember { mutableIntStateOf(0) }
    var doubleTapNonce by remember { mutableIntStateOf(0) }
    var showLockedPrompt by remember(isLocked) { mutableStateOf(false) }
    var showAutoNextOverlay by remember(episodeNumber) { mutableStateOf(false) }
    var localAutoNextCancelled by remember(episodeNumber) { mutableStateOf(false) }
    var countdownSec by remember(episodeNumber) { mutableIntStateOf(5) }
    var pendingSeekTargetMs by remember(episodeNumber) { mutableStateOf<Long?>(null) }
    var dragPreviewFraction by remember { mutableStateOf<Float?>(null) }

    val effectiveAutoNextCancelled = autoNextCancelled || localAutoNextCancelled

    if (isInPipMode) return

    LaunchedEffect(doubleTapNonce) {
        if (doubleTapNonce > 0) {
            delay(750L)
            doubleTapFeedback = null
            doubleTapAccumulatedSec = 0
        }
    }

    LaunchedEffect(showLockedPrompt, isLocked) {
        if (showLockedPrompt && isLocked) {
            delay(2_600L)
            showLockedPrompt = false
        }
    }

    // Guardia optimista de seek para evitar que la barra rebote atrás mientras el stream salta
    LaunchedEffect(pendingSeekTargetMs) {
        val target = pendingSeekTargetMs ?: return@LaunchedEffect
        delay(1_200L)
        if (pendingSeekTargetMs == target) {
            pendingSeekTargetMs = null
        }
    }

    LaunchedEffect(currentPositionMs) {
        val target = pendingSeekTargetMs ?: return@LaunchedEffect
        if (kotlin.math.abs(currentPositionMs - target) <= 2_500L) {
            pendingSeekTargetMs = null
        }
    }

    val effectivePositionMs = when {
        dragPreviewFraction != null && durationMs > 0L -> (dragPreviewFraction!! * durationMs).toLong()
        pendingSeekTargetMs != null -> pendingSeekTargetMs!!
        else -> currentPositionMs
    }

    val currentShowControls by rememberUpdatedState(showControls)
    val currentSeekSeconds by rememberUpdatedState(seekSeconds)
    val currentDurationMs by rememberUpdatedState(durationMs)
    val currentEffectivePositionMs by rememberUpdatedState(effectivePositionMs)
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnKeepControlsAlive by rememberUpdatedState(onKeepControlsAlive)
    val currentOnPlayPause by rememberUpdatedState(onPlayPause)
    val currentOnSeekBySeconds by rememberUpdatedState(onSeekBySeconds)

    LaunchedEffect(effectivePositionMs, durationMs, autoPlayNext, effectiveAutoNextCancelled, hasNextEpisode) {
        if (autoPlayNext && hasNextEpisode && !effectiveAutoNextCancelled &&
            durationMs > AutoNextController.MIN_MAIN_CONTENT_DURATION_MS &&
            (durationMs - effectivePositionMs) <= AutoNextController.COUNTDOWN_WINDOW_MS
        ) {
            showAutoNextOverlay = true
            countdownSec = (((durationMs - effectivePositionMs) + 999L) / 1000L).toInt().coerceIn(1, 10)
        } else {
            showAutoNextOverlay = false
        }
    }

    val currentCanSeek by rememberUpdatedState(canSeek)

    fun triggerSeekBySeconds(delta: Int) {
        if (!currentCanSeek) return
        val dur = currentDurationMs
        val rawTarget = (currentEffectivePositionMs + delta * 1000L).coerceAtLeast(0L)
        val clampedTarget = if (dur > 0L) rawTarget.coerceAtMost(dur) else rawTarget
        pendingSeekTargetMs = clampedTarget
        currentOnSeekBySeconds(delta)
    }

    fun triggerSeekToPosition(targetMs: Long) {
        if (!currentCanSeek) return
        val clamped = if (durationMs > 0L) targetMs.coerceIn(0L, durationMs) else targetMs.coerceAtLeast(0L)
        pendingSeekTargetMs = clamped
        onSeekToPositionMs(clamped)
    }

    val cutoutModifier = if (isFullscreen) Modifier.displayCutoutPadding() else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        val design = LocalAppDesign.current
        // Capa de gestos del reproductor
        when {
            directTouchPassthrough && onToggleDirectTouch != null -> {
                Surface(
                    shape = design.shapes.chip,
                    color = Color(0xE6141414),
                    border = BorderStroke(design.elevation.borderWidth, Color(0x88FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .then(cutoutModifier)
                        .padding(10.dp)
                        .minimumInteractiveComponentSize()
                        .clip(design.shapes.chip)
                        .clickable(onClick = onToggleDirectTouch)
                        .testTag("player_exit_direct_touch"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Mostrar controles",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            isLocked -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { showLockedPrompt = !showLockedPrompt })
                        },
                ) {
                    AnimatedVisibility(
                        visible = showLockedPrompt,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(cutoutModifier)
                            .padding(bottom = if (isFullscreen) 24.dp else 14.dp, start = 16.dp, end = 16.dp),
                    ) {
                        Surface(
                            shape = design.shapes.pill,
                            color = Color(0xE6141414),
                            border = BorderStroke(design.elevation.borderWidth, Color(0x66FFFFFF)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(design.shapes.pill)
                                .clickable {
                                    showLockedPrompt = false
                                    onToggleLock()
                                }
                                .testTag("player_unlock_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Pantalla bloqueada • Toca para desbloquear",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { currentOnToggleControls() },
                                onDoubleTap = { offset ->
                                    val sec = currentSeekSeconds
                                    val delta = when {
                                        offset.x < size.width * 0.35f -> -sec
                                        offset.x > size.width * 0.65f -> sec
                                        else -> 0
                                    }
                                    if (delta != 0 && currentCanSeek) {
                                        triggerSeekBySeconds(delta)
                                        val sameDirection = (delta > 0 && doubleTapAccumulatedSec >= 0) ||
                                            (delta < 0 && doubleTapAccumulatedSec <= 0)
                                        doubleTapAccumulatedSec = if (sameDirection) {
                                            doubleTapAccumulatedSec + delta
                                        } else {
                                            delta
                                        }
                                        doubleTapFeedback = if (doubleTapAccumulatedSec > 0) {
                                            "+${doubleTapAccumulatedSec}s"
                                        } else {
                                            "${doubleTapAccumulatedSec}s"
                                        }
                                        doubleTapNonce++
                                        if (currentShowControls) {
                                            currentOnKeepControlsAlive()
                                        }
                                    } else if (delta != 0 && !currentCanSeek) {
                                        doubleTapFeedback = "Controles no disponibles aún"
                                        doubleTapNonce++
                                    } else if (!currentShowControls) {
                                        currentOnToggleControls()
                                    } else {
                                        currentOnPlayPause()
                                        currentOnKeepControlsAlive()
                                    }
                                },
                            )
                        },
                )
            }
        }

        // Indicador de carga/buffering discreto cuando el HUD está oculto
        AnimatedVisibility(
            visible = isBuffering && !showControls && !isLocked && !directTouchPassthrough,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(34.dp),
            )
        }

        // Indicador breve de doble toque
        AnimatedVisibility(
            visible = doubleTapFeedback != null && !isLocked && !directTouchPassthrough,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xCC000000),
            ) {
                Text(
                    text = doubleTapFeedback.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // Aviso "Siguiente episodio"
        AnimatedVisibility(
            visible = showAutoNextOverlay && !isLocked && !directTouchPassthrough,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(cutoutModifier)
                .padding(
                    end = 18.dp,
                    bottom = when {
                        isFullscreen && showControls -> 114.dp
                        showControls -> 54.dp
                        else -> 18.dp
                    },
                ),
        ) {
            Surface(
                shape = design.shapes.button,
                color = design.colors.primaryAccent,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Siguiente episodio (${countdownSec}s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = design.colors.onPrimaryAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onNextEpisode)
                            .padding(vertical = 6.dp),
                    )
                    IconButton(onClick = {
                        localAutoNextCancelled = true
                        showAutoNextOverlay = false
                        onCancelAutoNext?.invoke()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancelar siguiente episodio",
                            tint = design.colors.onPrimaryAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // HUD principal (Horizontal y adaptado a Vertical)
        AnimatedVisibility(
            visible = showControls && !isLocked && !directTouchPassthrough,
            enter = fadeIn(animationSpec = tween(160)),
            exit = fadeOut(animationSpec = tween(160)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xBD000000),
                                Color(0x47000000),
                                Color(0xC9000000),
                            ),
                        ),
                    )
                    .then(cutoutModifier),
            ) {
                // Barra superior: Flecha volver + Título | Rotar + PiP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(
                            horizontal = if (isFullscreen) 12.dp else 4.dp,
                            vertical = if (isFullscreen) 8.dp else 2.dp,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver",
                                tint = Color.White,
                            )
                        }
                        Text(
                            text = if (isFullscreen) animeTitle else "$animeTitle • Ep. $episodeNumber",
                            style = if (isFullscreen) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.titleSmall
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onToggleFullscreen()
                                onKeepControlsAlive()
                            },
                            modifier = Modifier.testTag("player_toggle_fullscreen"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = if (isFullscreen) "Salir de horizontal" else "Pantalla horizontal",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                onEnterPip()
                                onKeepControlsAlive()
                            },
                            modifier = Modifier.testTag("player_pip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Ventana flotante PiP",
                                tint = Color.White,
                            )
                        }
                    }
                }

                // Control vertical de brillo izquierdo (en Horizontal, igual que la captura)
                if (isFullscreen) {
                    VerticalBrightnessBar(
                        brightness = brightness,
                        onBrightnessChange = {
                            onBrightnessChange(it)
                            onKeepControlsAlive()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 18.dp),
                    )
                }

                // Controles centrales limpios (ReplayXs - Play/Pause blanco - ForwardXs)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 44.dp else 26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SeekDeltaIconButton(
                        seekSeconds = seekSeconds,
                        isForward = false,
                        isFullscreen = isFullscreen,
                        enabled = canSeek,
                        onClick = {
                            triggerSeekBySeconds(-seekSeconds)
                            onKeepControlsAlive()
                        },
                    )

                    Box(contentAlignment = Alignment.Center) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = Color(0xCCFFFFFF),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(if (isFullscreen) 64.dp else 52.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                onPlayPause()
                                onKeepControlsAlive()
                            },
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("player_play_pause"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                tint = Color.White,
                                modifier = Modifier.size(if (isFullscreen) 56.dp else 44.dp),
                            )
                        }
                    }

                    SeekDeltaIconButton(
                        seekSeconds = seekSeconds,
                        isForward = true,
                        isFullscreen = isFullscreen,
                        enabled = canSeek,
                        onClick = {
                            triggerSeekBySeconds(seekSeconds)
                            onKeepControlsAlive()
                        },
                    )
                }

                if (isBridgeDegraded && onToggleDirectTouch != null) {
                    Surface(
                        shape = design.shapes.chip,
                        color = Color(0xCC141416),
                        border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 112.dp)
                            .minimumInteractiveComponentSize()
                            .clip(design.shapes.chip)
                            .clickable(onClick = onToggleDirectTouch),
                    ) {
                        Text(
                            text = "Control remoto limitado • Usar toque directo",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                // Zona inferior: Barra de progreso + Tiempos + acciones en horizontal
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = if (isFullscreen) 18.dp else 10.dp,
                            end = if (isFullscreen) 18.dp else 10.dp,
                            bottom = if (isFullscreen) 10.dp else 2.dp,
                        ),
                ) {
                    // Burbuja de vista previa durante arrastre
                    AnimatedVisibility(
                        visible = dragPreviewFraction != null && durationMs > 0L,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xE6141416),
                            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            Text(
                                text = formatHudDuration(effectivePositionMs),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    val remainingMs = if (durationMs > 0L) (durationMs - effectivePositionMs).coerceAtLeast(0L) else 0L
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = formatHudDuration(effectivePositionMs),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            ),
                            color = Color.White,
                        )

                        PlayerSeekBar(
                            progress = if (durationMs > 0L) {
                                (effectivePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            },
                            enabled = canSeek && durationMs > 0L,
                            onDragFractionChange = { frac ->
                                dragPreviewFraction = frac
                                if (frac != null) onKeepControlsAlive()
                            },
                            onSeekFraction = { frac ->
                                dragPreviewFraction = null
                                if (canSeek && durationMs > 0L) {
                                    triggerSeekToPosition((frac * durationMs).toLong())
                                    onKeepControlsAlive()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )

                        Text(
                            text = when {
                                durationMs > 0L -> "-${formatHudDuration(remainingMs)}"
                                isBuffering -> "--:--"
                                else -> "00:00"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            ),
                            color = Color.White,
                        )

                        if (!isFullscreen) {
                            IconButton(
                                onClick = {
                                    onToggleAspectRatio()
                                    onKeepControlsAlive()
                                },
                                modifier = Modifier.testTag("player_aspect_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AspectRatio,
                                    contentDescription = if (useCropScale) "Original" else "Ajustar",
                                    tint = if (useCropScale) Color(0xFF38BDF8) else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    if (isFullscreen) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayerBottomActionItem(
                                icon = Icons.Rounded.Speed,
                                label = if (playbackSpeed != 1.0f) "Vel. ${playbackSpeed}x" else "Velocidad",
                                onClick = {
                                    onOpenSpeedSheet()
                                    onKeepControlsAlive()
                                },
                                modifier = Modifier.testTag("player_speed_button"),
                            )
                            PlayerBottomActionItem(
                                icon = Icons.Rounded.LockOpen,
                                label = "Bloquear",
                                onClick = onToggleLock,
                                modifier = Modifier.testTag("player_lock_button"),
                            )
                            PlayerBottomActionItem(
                                icon = Icons.Rounded.VideoLibrary,
                                label = "Capítulos",
                                onClick = {
                                    onOpenEpisodesSheet()
                                    onKeepControlsAlive()
                                },
                                modifier = Modifier.testTag("player_episodes_button"),
                            )
                            PlayerBottomActionItem(
                                icon = Icons.Rounded.Subtitles,
                                label = "Audio y subtítulos",
                                onClick = {
                                    onOpenAudioServersSheet()
                                    onKeepControlsAlive()
                                },
                                modifier = Modifier.testTag("player_audio_subtitles_button"),
                            )
                            PlayerBottomActionItem(
                                icon = Icons.Rounded.AspectRatio,
                                label = if (useCropScale) "Original" else "Ajustar",
                                onClick = {
                                    onToggleAspectRatio()
                                    onKeepControlsAlive()
                                },
                                modifier = Modifier.testTag("player_aspect_button"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeekDeltaIconButton(
    seekSeconds: Int,
    isForward: Boolean,
    isFullscreen: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val icon = when (seekSeconds) {
        5 -> if (isForward) Icons.Rounded.Forward5 else Icons.Rounded.Replay5
        10 -> if (isForward) Icons.Rounded.Forward10 else Icons.Rounded.Replay10
        30 -> if (isForward) Icons.Rounded.Forward30 else Icons.Rounded.Replay30
        else -> Icons.Rounded.Replay
    }
    val customSeconds = seekSeconds !in listOf(5, 10, 30)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(56.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = if (isForward) "Adelantar ${seekSeconds}s" else "Retroceder ${seekSeconds}s",
                tint = if (enabled) Color.White else Color(0x66FFFFFF),
                modifier = Modifier
                    .size(if (isFullscreen) 38.dp else 32.dp)
                    .then(if (customSeconds && isForward) Modifier.graphicsLayer(scaleX = -1f) else Modifier),
            )
            if (customSeconds) {
                Text(
                    text = if (isForward) "+${seekSeconds}s" else "-${seekSeconds}s",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun VerticalBrightnessBar(
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAdjusting by remember { mutableStateOf(false) }

    LaunchedEffect(isAdjusting, brightness) {
        if (isAdjusting) {
            delay(900L)
            isAdjusting = false
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = isAdjusting, enter = fadeIn(), exit = fadeOut()) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xCC000000),
            ) {
                Text(
                    text = "${(brightness * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .width(48.dp)
                .height(132.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { isAdjusting = true },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            isAdjusting = true
                            val fraction = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            onBrightnessChange(fraction.coerceIn(0.05f, 1f))
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        isAdjusting = true
                        val fraction = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onBrightnessChange(fraction.coerceIn(0.05f, 1f))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val clamped = brightness.coerceIn(0.05f, 1f)
            Canvas(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight(),
            ) {
                val trackW = 3.dp.toPx()
                val centerX = size.width / 2f
                val activeTop = size.height * (1f - clamped)

                drawRoundRect(
                    color = Color(0x55FFFFFF),
                    topLeft = Offset(centerX - trackW / 2f, 0f),
                    size = Size(trackW, size.height),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(centerX - trackW / 2f, activeTop),
                    size = Size(trackW, size.height - activeTop),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
                )
                drawCircle(
                    color = Color(0xFF4FD1C5),
                    radius = 6.dp.toPx(),
                    center = Offset(centerX, activeTop.coerceIn(6.dp.toPx(), size.height - 6.dp.toPx())),
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(centerX, activeTop.coerceIn(6.dp.toPx(), size.height - 6.dp.toPx())),
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.Brightness6,
            contentDescription = "Brillo de pantalla",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PlayerSeekBar(
    progress: Float,
    enabled: Boolean,
    onDragFractionChange: (Float?) -> Unit,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    val accentStart = design.colors.primaryAccent
    val accentEnd = design.colors.secondaryAccent
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val displayFraction = if (isDragging) dragFraction else progress

    val currentOnDragFractionChange by rememberUpdatedState(onDragFractionChange)
    val currentOnSeekFraction by rememberUpdatedState(onSeekFraction)

    Box(
        modifier = modifier
            .height(48.dp)
            .then(
                if (enabled) {
                    Modifier
                        .semantics {
                            progressBarRangeInfo = ProgressBarRangeInfo(
                                current = displayFraction.coerceIn(0f, 1f),
                                range = 0f..1f,
                            )
                            setProgress { target ->
                                currentOnSeekFraction(target.coerceIn(0f, 1f))
                                true
                            }
                        }
                        .pointerInput(enabled) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                currentOnSeekFraction(frac)
                            }
                        }
                        .pointerInput(enabled) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    currentOnDragFractionChange(dragFraction)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    currentOnDragFractionChange(dragFraction)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    currentOnSeekFraction(dragFraction)
                                },
                                onDragCancel = {
                                    isDragging = false
                                    currentOnDragFractionChange(null)
                                },
                            )
                        }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
        ) {
            val trackH = 3.dp.toPx()
            val centerY = size.height / 2f
            val activeW = (size.width * displayFraction.coerceIn(0f, 1f))

            drawRoundRect(
                color = Color(0x59FFFFFF),
                topLeft = Offset(0f, centerY - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            )
            if (activeW > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentStart, accentEnd),
                        startX = 0f,
                        endX = activeW.coerceAtLeast(1f),
                    ),
                    topLeft = Offset(0f, centerY - trackH / 2f),
                    size = Size(activeW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                )
            }
            val thumbRadius = if (isDragging) 9.dp.toPx() else 6.5.dp.toPx()
            val thumbX = activeW.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
            drawCircle(
                color = if (enabled) accentEnd else Color(0x66FFFFFF),
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
            )
        }
    }
}

@Composable
private fun PlayerBottomActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
            ),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun formatHudDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

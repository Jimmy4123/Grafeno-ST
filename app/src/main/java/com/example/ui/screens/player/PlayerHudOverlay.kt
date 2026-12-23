package com.example.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Replay5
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppDesign
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
    bufferedPositionMs: Long = 0L,
    volume: Float = 0.5f,
    onVolumeChange: ((Float) -> Unit)? = null,
    onReadCurrentVolume: (() -> Float)? = null,
    activeVideoQualityLabel: String? = null,
    onScrubbingChanged: ((Boolean) -> Unit)? = null,
    hasNextEpisode: Boolean = false,
    autoNextCancelled: Boolean = false,
    onCancelAutoNext: (() -> Unit)? = null,
    isBridgeDegraded: Boolean = false,
    onToggleDirectTouch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var doubleTapIsForward by remember { mutableStateOf<Boolean?>(null) }
    var doubleTapLeftSec by remember { mutableIntStateOf(0) }
    var doubleTapLeftOrigin by remember { mutableStateOf(Offset.Zero) }
    var doubleTapLeftNonce by remember { mutableIntStateOf(0) }
    var doubleTapRightSec by remember { mutableIntStateOf(0) }
    var doubleTapRightOrigin by remember { mutableStateOf(Offset.Zero) }
    var doubleTapRightNonce by remember { mutableIntStateOf(0) }
    var doubleTapViewportWidth by remember { mutableFloatStateOf(0f) }
    var doubleTapHideNonce by remember { mutableIntStateOf(0) }
    var doubleTapErrorNotice by remember { mutableStateOf<String?>(null) }
    var doubleTapErrorNonce by remember { mutableIntStateOf(0) }
    var showLockedPrompt by remember(isLocked) { mutableStateOf(false) }
    var isHoldingUnlock by remember(isLocked) { mutableStateOf(false) }
    var showAutoNextOverlay by remember(episodeNumber) { mutableStateOf(false) }
    var localAutoNextCancelled by remember(episodeNumber) { mutableStateOf(false) }
    var countdownSec by remember(episodeNumber) { mutableIntStateOf(5) }
    var pendingSeekTargetMs by remember(episodeNumber) { mutableStateOf<Long?>(null) }
    var dragPreviewFraction by remember { mutableStateOf<Float?>(null) }
    var dragAnchorPositionMs by remember { mutableLongStateOf(0L) }
    var lastScrubFraction by remember { mutableFloatStateOf(0f) }
    var lastScrubPositionMs by remember { mutableLongStateOf(0L) }
    var lastScrubDeltaMs by remember { mutableLongStateOf(0L) }
    var seekBarWidthPx by remember { mutableIntStateOf(0) }
    var seekIndicatorWidthPx by remember { mutableIntStateOf(0) }

    var activeSideGesture by remember { mutableStateOf(SideGestureKind.NONE) }
    var lastRenderedSideGesture by remember { mutableStateOf(SideGestureKind.BRIGHTNESS) }
    var sideGestureValue by remember { mutableFloatStateOf(0f) }
    var sideGestureHideNonce by remember { mutableIntStateOf(0) }
    var isDraggingSideGesture by remember { mutableStateOf(false) }
    var boundaryBounceNonce by remember { mutableIntStateOf(0) }
    var lastBoundaryHit by remember { mutableIntStateOf(0) }

    val haptic = LocalHapticFeedback.current
    val isReducedMotion = rememberReducedMotion()
    val fadeMs = if (isReducedMotion) 0 else 160
    val effectiveAutoNextCancelled = autoNextCancelled || localAutoNextCancelled

    if (isInPipMode) return

    LaunchedEffect(doubleTapHideNonce) {
        if (doubleTapHideNonce > 0) {
            delay(780L)
            doubleTapIsForward = null
        }
    }

    LaunchedEffect(doubleTapErrorNonce) {
        if (doubleTapErrorNonce > 0) {
            delay(950L)
            doubleTapErrorNotice = null
        }
    }

    LaunchedEffect(showLockedPrompt, isLocked, isHoldingUnlock) {
        if (showLockedPrompt && isLocked && !isHoldingUnlock) {
            delay(2_600L)
            showLockedPrompt = false
        }
    }

    LaunchedEffect(sideGestureHideNonce, isDraggingSideGesture) {
        if (!isDraggingSideGesture && activeSideGesture != SideGestureKind.NONE) {
            delay(850L)
            activeSideGesture = SideGestureKind.NONE
        }
    }

    // Optimistic seek guard avoids timeline bounce while decoder jumps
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
    val currentBrightness by rememberUpdatedState(brightness)
    val currentVolume by rememberUpdatedState(volume)
    val currentOnBrightnessChange by rememberUpdatedState(onBrightnessChange)
    val currentOnVolumeChange by rememberUpdatedState(onVolumeChange)
    val currentOnReadVolume by rememberUpdatedState(onReadCurrentVolume)
    val currentCanSeek by rememberUpdatedState(canSeek)

    LaunchedEffect(effectivePositionMs, durationMs, autoPlayNext, effectiveAutoNextCancelled, hasNextEpisode) {
        val remaining = durationMs - effectivePositionMs
        if (autoPlayNext && hasNextEpisode && !effectiveAutoNextCancelled &&
            durationMs > AutoNextController.MIN_MAIN_CONTENT_DURATION_MS &&
            remaining <= AutoNextController.COUNTDOWN_WINDOW_MS
        ) {
            showAutoNextOverlay = true
            countdownSec = ((remaining + 999L) / 1000L).toInt().coerceIn(1, 10)
        } else {
            showAutoNextOverlay = false
        }
    }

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
    val density = LocalDensity.current
    val edgeExclusionPx = with(density) { 14.dp.toPx() }
    val topDeadZonePx = with(density) { if (isFullscreen) 58.dp.toPx() else 36.dp.toPx() }
    val bottomDeadZonePx = with(density) { if (isFullscreen) 92.dp.toPx() else 52.dp.toPx() }
    val osExclusionStripPx = with(density) { 28.dp.toPx() }
    val osExclusionMaxHeightPx = with(density) { 190.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (!isLocked && !directTouchPassthrough) {
                    // Narrow strips centered vertically keep within Android's 200dp per-edge cap
                    Modifier
                        .systemGestureExclusion { coords ->
                            val w = coords.size.width.toFloat()
                            val h = coords.size.height.toFloat()
                            val stripH = h.coerceAtMost(osExclusionMaxHeightPx)
                            val top = ((h - stripH) * 0.5f).coerceAtLeast(0f)
                            Rect(0f, top, osExclusionStripPx.coerceAtMost(w * 0.2f), top + stripH)
                        }
                        .systemGestureExclusion { coords ->
                            val w = coords.size.width.toFloat()
                            val h = coords.size.height.toFloat()
                            val stripH = h.coerceAtMost(osExclusionMaxHeightPx)
                            val top = ((h - stripH) * 0.5f).coerceAtLeast(0f)
                            Rect((w - osExclusionStripPx).coerceAtLeast(w * 0.8f), top, w, top + stripH)
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        val design = LocalAppDesign.current

        // Touch gesture layer (tap, double-tap seek, and independent side vertical drags)
        when {
            directTouchPassthrough && onToggleDirectTouch != null -> {
                Surface(
                    shape = design.shapes.chip,
                    color = Color(0xE0121318),
                    border = BorderStroke(1.dp, Color(0x66FFFFFF)),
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
                        enter = fadeIn(tween(fadeMs)),
                        exit = fadeOut(tween(fadeMs)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(cutoutModifier)
                            .padding(bottom = if (isFullscreen) 26.dp else 14.dp, start = 16.dp, end = 16.dp),
                    ) {
                        HoldToUnlockPill(
                            isReducedMotion = isReducedMotion,
                            onHoldingChanged = { holding -> isHoldingUnlock = holding },
                            onUnlocked = {
                                showLockedPrompt = false
                                isHoldingUnlock = false
                                onToggleLock()
                            },
                        )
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
                                        val isFwd = delta > 0
                                        if (isFwd) {
                                            doubleTapRightSec = if (doubleTapIsForward == true) {
                                                doubleTapRightSec + delta
                                            } else {
                                                delta
                                            }
                                            doubleTapRightOrigin = offset
                                            doubleTapRightNonce++
                                        } else {
                                            doubleTapLeftSec = if (doubleTapIsForward == false) {
                                                doubleTapLeftSec + delta
                                            } else {
                                                delta
                                            }
                                            doubleTapLeftOrigin = offset
                                            doubleTapLeftNonce++
                                        }
                                        doubleTapIsForward = isFwd
                                        doubleTapViewportWidth = size.width.toFloat()
                                        doubleTapErrorNotice = null
                                        doubleTapHideNonce++
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (currentShowControls) {
                                            currentOnKeepControlsAlive()
                                        }
                                    } else if (delta != 0 && !currentCanSeek) {
                                        doubleTapIsForward = null
                                        doubleTapErrorNotice = "Controles no disponibles aún"
                                        doubleTapErrorNonce++
                                    } else if (!currentShowControls) {
                                        currentOnToggleControls()
                                    } else {
                                        currentOnPlayPause()
                                        currentOnKeepControlsAlive()
                                    }
                                },
                            )
                        }
                        .pointerInput(isFullscreen) {
                            val config = SideGestureConfig(
                                edgeExclusionPx = edgeExclusionPx,
                                topDeadZonePx = topDeadZonePx,
                                bottomDeadZonePx = bottomDeadZonePx,
                                centerNeutralFraction = 0.16f,
                                touchSlopPx = viewConfiguration.touchSlop * 1.25f,
                                verticalDominanceRatio = 1.35f,
                                fullSwipeHeightFraction = 0.65f,
                            )
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startPos = down.position
                                val pointerId = down.id
                                var resolvedKind = SideGestureKind.NONE
                                var cancelledByDirectionOrMultiTouch = false
                                var startValue = 0f

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break
                                        // Abort immediately on multi-touch (pinch/accidental grip)
                                        if (pressed.size > 1) {
                                            cancelledByDirectionOrMultiTouch = true
                                            break
                                        }
                                        val change = pressed.firstOrNull { it.id == pointerId } ?: break
                                        val totalDx = change.position.x - startPos.x
                                        val totalDy = change.position.y - startPos.y

                                        if (resolvedKind == SideGestureKind.NONE) {
                                            if (cancelledByDirectionOrMultiTouch) continue
                                            val absDx = kotlin.math.abs(totalDx)
                                            val absDy = kotlin.math.abs(totalDy)
                                            // Bail out early if gesture is clearly horizontal
                                            if (absDx > config.touchSlopPx && absDx >= absDy * 0.9f) {
                                                cancelledByDirectionOrMultiTouch = true
                                                continue
                                            }
                                            val candidate = SideGesturePolicy.evaluateGestureStart(
                                                startX = startPos.x,
                                                startY = startPos.y,
                                                containerWidth = size.width.toFloat(),
                                                containerHeight = size.height.toFloat(),
                                                totalDx = totalDx,
                                                totalDy = totalDy,
                                                config = config,
                                            )
                                            if (candidate == SideGestureKind.VOLUME && currentOnVolumeChange == null) {
                                                cancelledByDirectionOrMultiTouch = true
                                                continue
                                            }
                                            if (candidate != SideGestureKind.NONE) {
                                                resolvedKind = candidate
                                                startValue = if (candidate == SideGestureKind.BRIGHTNESS) {
                                                    currentBrightness
                                                } else {
                                                    currentOnReadVolume?.invoke() ?: currentVolume
                                                }
                                                activeSideGesture = candidate
                                                lastRenderedSideGesture = candidate
                                                sideGestureValue = startValue
                                                val minVal = if (candidate == SideGestureKind.BRIGHTNESS) 0.05f else 0f
                                                lastBoundaryHit = when {
                                                    startValue <= minVal + 0.001f -> -1
                                                    startValue >= 0.999f -> 1
                                                    else -> 0
                                                }
                                                isDraggingSideGesture = true
                                                change.consume()
                                            }
                                        } else {
                                            change.consume()
                                            val minVal = if (resolvedKind == SideGestureKind.BRIGHTNESS) 0.05f else 0f
                                            val nextValue = SideGesturePolicy.computeUpdatedValue(
                                                initialValue = startValue,
                                                totalDeltaY = totalDy,
                                                containerHeight = size.height.toFloat(),
                                                minValue = minVal,
                                                maxValue = 1f,
                                                fullSwipeHeightFraction = config.fullSwipeHeightFraction,
                                            )
                                            sideGestureValue = nextValue
                                            val hitBound = when {
                                                nextValue <= minVal + 0.001f -> -1
                                                nextValue >= 0.999f -> 1
                                                else -> 0
                                            }
                                            if (hitBound != 0 && hitBound != lastBoundaryHit) {
                                                lastBoundaryHit = hitBound
                                                boundaryBounceNonce++
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else if (hitBound == 0) {
                                                lastBoundaryHit = 0
                                            }
                                            if (resolvedKind == SideGestureKind.BRIGHTNESS) {
                                                currentOnBrightnessChange(nextValue)
                                            } else {
                                                currentOnVolumeChange?.invoke(nextValue)
                                            }
                                        }
                                    }
                                } finally {
                                    if (resolvedKind != SideGestureKind.NONE) {
                                        isDraggingSideGesture = false
                                        lastBoundaryHit = 0
                                        sideGestureHideNonce++
                                    }
                                }
                            }
                        },
                )
            }
        }

        // Transient floating indicator for brightness/volume placed opposite the user's thumb
        AnimatedVisibility(
            visible = activeSideGesture != SideGestureKind.NONE && !isLocked && !directTouchPassthrough,
            enter = fadeIn(tween(fadeMs)),
            exit = fadeOut(tween(fadeMs)),
            modifier = Modifier
                .align(
                    if (lastRenderedSideGesture == SideGestureKind.BRIGHTNESS) {
                        Alignment.CenterEnd
                    } else {
                        Alignment.CenterStart
                    },
                )
                .then(cutoutModifier)
                .padding(horizontal = if (isFullscreen) 28.dp else 16.dp),
        ) {
            SideGestureIndicatorPill(
                kind = lastRenderedSideGesture,
                value = sideGestureValue,
                boundaryBounceNonce = boundaryBounceNonce,
                isReducedMotion = isReducedMotion,
            )
        }

        // Discrete buffering spinner when HUD is hidden
        AnimatedVisibility(
            visible = isBuffering && !showControls && !isLocked && !directTouchPassthrough,
            enter = fadeIn(tween(fadeMs)),
            exit = fadeOut(tween(fadeMs)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(34.dp),
            )
        }

        // Lateral double-tap seek arcs with cascading chevron wave (leaves center unobstructed)
        AnimatedVisibility(
            visible = doubleTapIsForward == false && !isLocked && !directTouchPassthrough,
            enter = fadeIn(tween(fadeMs)),
            exit = fadeOut(tween(fadeMs)),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            DoubleTapSeekRippleOverlay(
                isForward = false,
                accumulatedSeconds = doubleTapLeftSec,
                tapOrigin = doubleTapLeftOrigin,
                pulseNonce = doubleTapLeftNonce,
                isReducedMotion = isReducedMotion,
            )
        }

        AnimatedVisibility(
            visible = doubleTapIsForward == true && !isLocked && !directTouchPassthrough,
            enter = fadeIn(tween(fadeMs)),
            exit = fadeOut(tween(fadeMs)),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            val localOrigin = if (doubleTapViewportWidth > 0f && doubleTapRightOrigin != Offset.Zero) {
                Offset(doubleTapRightOrigin.x - doubleTapViewportWidth * 0.58f, doubleTapRightOrigin.y)
            } else {
                Offset.Zero
            }
            DoubleTapSeekRippleOverlay(
                isForward = true,
                accumulatedSeconds = doubleTapRightSec,
                tapOrigin = localOrigin,
                pulseNonce = doubleTapRightNonce,
                isReducedMotion = isReducedMotion,
            )
        }

        // Compact notice only when seek controls are temporarily unavailable
        AnimatedVisibility(
            visible = doubleTapErrorNotice != null && !isLocked && !directTouchPassthrough,
            enter = fadeIn(tween(fadeMs)),
            exit = fadeOut(tween(fadeMs)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = design.shapes.chip,
                color = Color(0xCC0E0F13),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            ) {
                Text(
                    text = doubleTapErrorNotice.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        // Auto-next countdown badge
        AnimatedVisibility(
            visible = showAutoNextOverlay && !isLocked && !directTouchPassthrough,
            enter = fadeIn(tween(fadeMs)),
            exit = fadeOut(tween(fadeMs)),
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
                shadowElevation = 6.dp,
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

        // Main HUD: dual top/bottom cinema gradients leave the center of the anime untouched
        AnimatedVisibility(
            visible = showControls && !isLocked && !directTouchPassthrough,
            enter = fadeIn(animationSpec = tween(fadeMs)),
            exit = fadeOut(animationSpec = tween(fadeMs)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient scrim (legibility for title & top actions only)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isFullscreen) 112.dp else 68.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xB3000000),
                                    Color(0x3D000000),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                // Bottom gradient scrim (legibility for seekbar, times & fullscreen strip only)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isFullscreen) 156.dp else 88.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x4D000000),
                                    Color(0xCC000000),
                                ),
                            ),
                        ),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(cutoutModifier),
                ) {
                    // Top bar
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
                            Column(modifier = Modifier.padding(end = 8.dp)) {
                                Text(
                                    text = if (isFullscreen) animeTitle else "$animeTitle • Ep. $episodeNumber",
                                    style = if (isFullscreen) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleSmall
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isFullscreen) {
                                    Text(
                                        text = activeVideoQualityLabel?.let { "Episodio $episodeNumber · $it" }
                                            ?: "Episodio $episodeNumber",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xCCFFFFFF),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isFullscreen) {
                                IconButton(
                                    onClick = {
                                        onToggleFullscreen()
                                        onKeepControlsAlive()
                                    },
                                    modifier = Modifier.testTag("player_toggle_fullscreen"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FullscreenExit,
                                        contentDescription = "Salir de pantalla completa",
                                        tint = Color.White,
                                    )
                                }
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

                    // Center transport controls (no dark veil behind them)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 48.dp else 28.dp),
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
                            color = Color(0xCC121318),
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

                    // Bottom bar: anchored frame preview card + seekbar + times + fullscreen strip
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
                        val remainingMs = if (durationMs > 0L) (durationMs - effectivePositionMs).coerceAtLeast(0L) else 0L
                        val bufferedFraction = if (durationMs > 0L && bufferedPositionMs > 0L) {
                            (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Animated floating timestamp indicator tracks the thumb with edge clamping
                            val showTimeIndicator = dragPreviewFraction != null && durationMs > 0L && seekBarWidthPx > 0
                            val indicatorEnterMs = if (isReducedMotion) 0 else 160
                            val indicatorExitMs = if (isReducedMotion) 0 else 120
                            val leftMarginPx = with(density) { 54.dp.toPx() }
                            val rightMarginPx = with(density) { (if (isFullscreen) 58.dp else 112.dp).toPx() }
                            val trackWidthPx = (seekBarWidthPx - leftMarginPx - rightMarginPx).coerceAtLeast(0f)
                            val activeFrac = dragPreviewFraction ?: lastScrubFraction
                            val thumbXPx = leftMarginPx + activeFrac * trackWidthPx
                            val fallbackPillWidthPx = with(density) { 78.dp.toPx() }
                            val measuredWidthPx = if (seekIndicatorWidthPx > 0) seekIndicatorWidthPx.toFloat() else fallbackPillWidthPx
                            val maxOffset = (seekBarWidthPx - measuredWidthPx).coerceAtLeast(0f)
                            val clampedOffsetX = (thumbXPx - measuredWidthPx / 2f).coerceIn(0f, maxOffset)
                            val maxPointerShiftPx = (measuredWidthPx / 2f - with(density) { 14.dp.toPx() }).coerceAtLeast(0f)
                            val pointerShiftPx = (thumbXPx - (clampedOffsetX + measuredWidthPx / 2f))
                                .coerceIn(-maxPointerShiftPx, maxPointerShiftPx)
                            val bottomLiftPx = with(density) { 44.dp.toPx() }.roundToInt()

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showTimeIndicator,
                                enter = if (isReducedMotion) {
                                    fadeIn(tween(0))
                                } else {
                                    fadeIn(tween(130, easing = FastOutSlowInEasing)) +
                                        scaleIn(tween(indicatorEnterMs, easing = FastOutSlowInEasing), initialScale = 0.84f) +
                                        slideInVertically(tween(indicatorEnterMs, easing = FastOutSlowInEasing)) { it / 2 }
                                },
                                exit = if (isReducedMotion) {
                                    fadeOut(tween(0))
                                } else {
                                    fadeOut(tween(indicatorExitMs)) +
                                        scaleOut(tween(indicatorExitMs), targetScale = 0.88f) +
                                        slideOutVertically(tween(indicatorExitMs)) { it / 2 }
                                },
                                modifier = Modifier.offset { IntOffset(clampedOffsetX.roundToInt(), -bottomLiftPx) },
                            ) {
                                SeekTimeIndicatorPill(
                                    positionMs = lastScrubPositionMs,
                                    deltaMs = lastScrubDeltaMs,
                                    pointerShiftPx = pointerShiftPx,
                                    modifier = Modifier.onSizeChanged { seekIndicatorWidthPx = it.width },
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { seekBarWidthPx = it.width },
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
                                    bufferedProgress = bufferedFraction,
                                    enabled = canSeek && durationMs > 0L,
                                    isReducedMotion = isReducedMotion,
                                    onDragFractionChange = { frac ->
                                        val wasDragging = dragPreviewFraction != null
                                        if (frac != null && durationMs > 0L) {
                                            if (!wasDragging) {
                                                dragAnchorPositionMs = pendingSeekTargetMs ?: currentPositionMs
                                            }
                                            val targetMs = (frac * durationMs).toLong().coerceIn(0L, durationMs)
                                            lastScrubFraction = frac
                                            lastScrubPositionMs = targetMs
                                            lastScrubDeltaMs = targetMs - dragAnchorPositionMs
                                            dragPreviewFraction = frac
                                            onScrubbingChanged?.invoke(true)
                                            onKeepControlsAlive()
                                        } else {
                                            dragPreviewFraction = null
                                            onScrubbingChanged?.invoke(false)
                                        }
                                    },
                                    onSeekFraction = { frac ->
                                        dragPreviewFraction = null
                                        onScrubbingChanged?.invoke(false)
                                        if (canSeek && durationMs > 0L) {
                                            val targetMs = (frac * durationMs).toLong().coerceIn(0L, durationMs)
                                            lastScrubFraction = frac
                                            lastScrubPositionMs = targetMs
                                            triggerSeekToPosition(targetMs)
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
                                            onToggleFullscreen()
                                            onKeepControlsAlive()
                                        },
                                        modifier = Modifier.testTag("player_toggle_fullscreen"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = "Pantalla completa",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (isFullscreen) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerBottomActionItem(
                                    icon = Icons.Rounded.Speed,
                                    label = if (playbackSpeed != 1.0f) "${playbackSpeed}x" else "Velocidad",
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
                                    label = "Audio y calidad",
                                    onClick = {
                                        onOpenAudioServersSheet()
                                        onKeepControlsAlive()
                                    },
                                    modifier = Modifier.testTag("player_audio_subtitles_button"),
                                )
                                PlayerBottomActionItem(
                                    icon = Icons.Rounded.AspectRatio,
                                    label = if (useCropScale) "Original" else "Ajustar",
                                    tint = if (useCropScale) design.colors.primaryAccent else Color.White,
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
private fun PlayerSeekBar(
    progress: Float,
    bufferedProgress: Float,
    enabled: Boolean,
    isReducedMotion: Boolean,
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

    val trackHeightDp by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 3.dp,
        animationSpec = tween(if (isReducedMotion) 0 else 120),
        label = "seekbar_track_height",
    )
    val thumbRadiusDp by animateDpAsState(
        targetValue = if (isDragging) 9.5.dp else 6.5.dp,
        animationSpec = tween(if (isReducedMotion) 0 else 120),
        label = "seekbar_thumb_radius",
    )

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
                .height(22.dp),
        ) {
            val trackH = trackHeightDp.toPx()
            val centerY = size.height / 2f
            val corner = CornerRadius(trackH / 2f, trackH / 2f)
            val activeW = size.width * displayFraction.coerceIn(0f, 1f)
            val bufferedW = size.width * bufferedProgress.coerceIn(0f, 1f)

            // Base track
            drawRoundRect(
                color = Color(0x42FFFFFF),
                topLeft = Offset(0f, centerY - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = corner,
            )
            // Buffered segment
            if (bufferedW > 0f) {
                drawRoundRect(
                    color = Color(0x70FFFFFF),
                    topLeft = Offset(0f, centerY - trackH / 2f),
                    size = Size(bufferedW, trackH),
                    cornerRadius = corner,
                )
            }
            // Played gradient segment
            if (activeW > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentStart, accentEnd),
                        startX = 0f,
                        endX = activeW.coerceAtLeast(1f),
                    ),
                    topLeft = Offset(0f, centerY - trackH / 2f),
                    size = Size(activeW, trackH),
                    cornerRadius = corner,
                )
            }
            val thumbRadius = thumbRadiusDp.toPx()
            val thumbX = activeW.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
            if (isDragging) {
                drawCircle(
                    color = accentEnd.copy(alpha = 0.28f),
                    radius = thumbRadius + 5.dp.toPx(),
                    center = Offset(thumbX, centerY),
                )
            }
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
    tint: Color = Color.White,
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
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
            ),
            color = tint,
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

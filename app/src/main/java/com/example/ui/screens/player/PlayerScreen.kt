package com.example.ui.screens.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.compose.ContentFrame
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.media3.common.AudioAttributes
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import com.example.core.network.UrlSecurity
import com.example.domain.model.PlayerPresentationMode
import com.example.domain.model.ResolvedPlayback
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.StyledDivider
import kotlinx.coroutines.delay

/**
 * True mientras el reproductor principal (nativo o iframe) está reproduciendo activamente.
 * Permite pausar decodificadores/prefetches secundarios en comentarios para evitar microcortes.
 */
val LocalMainPlaybackActive = compositionLocalOf { false }

private val PlayerVideoBg = Color(0xFF000000)

@Composable
fun PlayerScreen(
    animeTitle: String,
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onReportEpisode: ((episodeNumber: Int, serverName: String) -> Unit)? = null,
    onPlaybackUiModeChanged: ((isFullscreen: Boolean, isInPipMode: Boolean) -> Unit)? = null,
    commentsContent: (@Composable (episodeNumber: Int) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val design = LocalAppDesign.current

    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var isInPipMode by remember { mutableStateOf(false) }
    var isLocked by rememberSaveable { mutableStateOf(false) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(1.0f) }
    var useCropScale by rememberSaveable { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerModalSheet.NONE) }
    var isMainPlaybackActivelyPlaying by remember { mutableStateOf(false) }
    val playbackPositionMsRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    var lastTrackedEpisodeRef by remember { mutableIntStateOf(state.episodeNumber) }

    val hasActivePlaybackSession = state.resolvedPlayback != null
    LaunchedEffect(hasActivePlaybackSession) {
        viewModel.repository.setPlaybackSessionActive(hasActivePlaybackSession)
        if (!hasActivePlaybackSession) {
            isMainPlaybackActivelyPlaying = false
        }
    }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.repository.setPlaybackSessionActive(false)
            isMainPlaybackActivelyPlaying = false
        }
    }

    var brightness by remember {
        val current = context.findActivity()?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0.01f..1.0f) current else 0.55f)
    }

    LaunchedEffect(state.episodeNumber) {
        if (lastTrackedEpisodeRef != state.episodeNumber) {
            lastTrackedEpisodeRef = state.episodeNumber
            playbackPositionMsRef.set(state.savedPositionMs)
        } else if (playbackPositionMsRef.get() <= 0L && state.savedPositionMs > 0L) {
            playbackPositionMsRef.set(state.savedPositionMs)
        }
    }

    LaunchedEffect(state.savedPositionMs) {
        if (playbackPositionMsRef.get() <= 0L && state.savedPositionMs > 0L) {
            playbackPositionMsRef.set(state.savedPositionMs)
        }
    }

    LaunchedEffect(isLocked) {
        if (isLocked) {
            activeSheet = PlayerModalSheet.NONE
        }
    }

    BackHandler(enabled = activeSheet != PlayerModalSheet.NONE || state.useDirectIframeTouch || isFullscreen) {
        when {
            activeSheet != PlayerModalSheet.NONE -> activeSheet = PlayerModalSheet.NONE
            state.useDirectIframeTouch -> viewModel.toggleDirectIframeTouch()
            isFullscreen -> {
                isLocked = false
                isFullscreen = false
            }
        }
    }

    // Seguimiento de modo Picture-in-Picture
    DisposableEffect(context) {
        val componentActivity = context.findActivity() as? ComponentActivity
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
        }
        componentActivity?.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            componentActivity?.removeOnPictureInPictureModeChangedListener(listener)
        }
    }

    LaunchedEffect(isFullscreen, isInPipMode, onPlaybackUiModeChanged) {
        onPlaybackUiModeChanged?.invoke(isFullscreen, isInPipMode)
    }
    DisposableEffect(onPlaybackUiModeChanged) {
        onDispose {
            onPlaybackUiModeChanged?.invoke(false, false)
        }
    }

    // Brillo de ventana controlado solo mientras el reproductor está activo
    DisposableEffect(context) {
        onDispose {
            context.findActivity()?.let { act ->
                val lp = act.window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                act.window.attributes = lp
            }
        }
    }

    fun updateWindowBrightness(newBrightness: Float) {
        val clamped = newBrightness.coerceIn(0.05f, 1.0f)
        brightness = clamped
        context.findActivity()?.let { act ->
            val lp = act.window.attributes
            lp.screenBrightness = clamped
            act.window.attributes = lp
        }
    }

    fun requestEnterPip() {
        val act = context.findActivity() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                act.enterPictureInPictureMode(params)
            }
        } else {
            isFullscreen = !isFullscreen
        }
    }

    LaunchedEffect(isFullscreen, isInPipMode) {
        val activity = context.findActivity()
        if (activity != null && !isInPipMode) {
            activity.requestedOrientation = if (isFullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(context) {
        onDispose {
            context.findActivity()?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(state.failoverNotice) {
        if (state.failoverNotice != null) {
            delay(4_000L)
            viewModel.dismissFailoverNotice()
        }
    }

    val rootContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isFullscreen && !isInPipMode) {
                        Modifier.navigationBarsPadding()
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Viewport de Video (Horizontal pantalla completa, PiP o Vertical 16:9)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PlayerVideoBg)
                    .then(
                        if (!isFullscreen && !isInPipMode) Modifier.statusBarsPadding()
                        else Modifier,
                    )
                    .then(
                        if (isFullscreen || isInPipMode) Modifier.fillMaxSize()
                        else Modifier.aspectRatio(16f / 9f),
                    ),
            ) {
                when (val playback = state.resolvedPlayback) {
                    is ResolvedPlayback.DirectStream -> {
                        NativeExoPlayerSurface(
                            animeTitle = animeTitle,
                            playback = playback,
                            viewModel = viewModel,
                            episodeNumber = state.episodeNumber,
                            initialPositionMs = state.savedPositionMs,
                            shouldAutoPlayOnLoad = state.shouldAutoPlayOnLoad,
                            seekSeconds = state.seekSeconds,
                            playbackSpeed = playbackSpeed,
                            useCropScale = useCropScale,
                            brightness = brightness,
                            autoPlayNext = state.autoPlayNext,
                            isFullscreen = isFullscreen,
                            isLocked = isLocked,
                            isInPipMode = isInPipMode,
                            onBrightnessChange = ::updateWindowBrightness,
                            onOpenSpeedSheet = { activeSheet = PlayerModalSheet.SPEED },
                            onToggleLock = { isLocked = !isLocked },
                            onOpenEpisodesSheet = { activeSheet = PlayerModalSheet.EPISODES },
                            onOpenAudioServersSheet = { activeSheet = PlayerModalSheet.AUDIO_AND_SERVERS },
                            onToggleAspectRatio = { useCropScale = !useCropScale },
                            onToggleFullscreen = {
                                isLocked = false
                                isFullscreen = !isFullscreen
                            },
                            onEnterPip = ::requestEnterPip,
                            onNextEpisode = { viewModel.loadEpisode(state.episodeNumber + 1) },
                            onPlaybackIntentChanged = { viewModel.setPlaybackIntent(it) },
                            onIsPlayingChanged = { isMainPlaybackActivelyPlaying = it },
                            onPositionChanged = { pos, dur ->
                                playbackPositionMsRef.set(pos)
                                viewModel.onLivePositionChanged(pos, dur, episodeNumber = state.episodeNumber)
                            },
                            onExplicitSeek = { pos, dur ->
                                playbackPositionMsRef.set(pos)
                                viewModel.onExplicitSeek(pos, dur, episodeNumber = state.episodeNumber)
                            },
                            onBack = {
                                if (isFullscreen) {
                                    isLocked = false
                                    isFullscreen = false
                                } else {
                                    onBack()
                                }
                            },
                            onStreamFailed = { reason ->
                                viewModel.onActivePlaybackFailed(
                                    reason = reason,
                                    statusCode = 404,
                                    currentPositionMs = playbackPositionMsRef.get(),
                                    expectedSourceUrl = playback.source.url,
                                )
                            },
                        )
                    }

                    is ResolvedPlayback.WebEmbed -> {
                        val captured = state.capturedNativeCandidate
                        if (state.presentationMode == PlayerPresentationMode.NATIVE_WITH_HUD && captured != null) {
                            val nativeFromCapture = remember(captured.streamUrl, captured.source.url) {
                                ResolvedPlayback.DirectStream(
                                    streamUrl = captured.streamUrl,
                                    isHls = captured.isHls,
                                    headers = captured.headers,
                                    source = captured.source,
                                )
                            }
                            NativeExoPlayerSurface(
                                animeTitle = animeTitle,
                                playback = nativeFromCapture,
                                viewModel = viewModel,
                                episodeNumber = state.episodeNumber,
                                initialPositionMs = state.savedPositionMs,
                                shouldAutoPlayOnLoad = state.shouldAutoPlayOnLoad,
                                seekSeconds = state.seekSeconds,
                                playbackSpeed = playbackSpeed,
                                useCropScale = useCropScale,
                                brightness = brightness,
                                autoPlayNext = state.autoPlayNext,
                                isFullscreen = isFullscreen,
                                isLocked = isLocked,
                                isInPipMode = isInPipMode,
                                onBrightnessChange = ::updateWindowBrightness,
                                onOpenSpeedSheet = { activeSheet = PlayerModalSheet.SPEED },
                                onToggleLock = { isLocked = !isLocked },
                                onOpenEpisodesSheet = { activeSheet = PlayerModalSheet.EPISODES },
                                onOpenAudioServersSheet = { activeSheet = PlayerModalSheet.AUDIO_AND_SERVERS },
                                onToggleAspectRatio = { useCropScale = !useCropScale },
                                onToggleFullscreen = {
                                    isLocked = false
                                    isFullscreen = !isFullscreen
                                },
                                onEnterPip = ::requestEnterPip,
                                onNextEpisode = { viewModel.loadEpisode(state.episodeNumber + 1) },
                                onPlaybackIntentChanged = { viewModel.setPlaybackIntent(it) },
                                onIsPlayingChanged = { isMainPlaybackActivelyPlaying = it },
                                onPositionChanged = { pos, dur ->
                                    playbackPositionMsRef.set(pos)
                                    viewModel.onLivePositionChanged(pos, dur, episodeNumber = state.episodeNumber)
                                },
                                onExplicitSeek = { pos, dur ->
                                    playbackPositionMsRef.set(pos)
                                    viewModel.onExplicitSeek(pos, dur, episodeNumber = state.episodeNumber)
                                },
                                onBack = {
                                    if (isFullscreen) {
                                        isLocked = false
                                        isFullscreen = false
                                    } else {
                                        onBack()
                                    }
                                },
                                onStreamFailed = { reason ->
                                    viewModel.onActivePlaybackFailed(
                                        reason = reason,
                                        statusCode = 403,
                                        currentPositionMs = playbackPositionMsRef.get(),
                                        expectedSourceUrl = nativeFromCapture.source.url,
                                    )
                                },
                            )
                        } else {
                            val activeEpForEmbed = state.episodeNumber
                            EmbedIframeWebView(
                                animeTitle = animeTitle,
                                episodeNumber = activeEpForEmbed,
                                embedUrl = playback.embedUrl,
                                headers = playback.headers,
                                initialPositionMs = state.savedPositionMs,
                                shouldAutoPlayOnLoad = state.shouldAutoPlayOnLoad,
                                seekSeconds = state.seekSeconds,
                                playbackSpeed = playbackSpeed,
                                useCropScale = useCropScale,
                                brightness = brightness,
                                autoPlayNext = state.autoPlayNext,
                                isFullscreen = isFullscreen,
                                isLocked = isLocked,
                                isInPipMode = isInPipMode,
                                directTouchPassthrough = state.useDirectIframeTouch,
                                onBrightnessChange = ::updateWindowBrightness,
                                onOpenSpeedSheet = { activeSheet = PlayerModalSheet.SPEED },
                                onToggleLock = { isLocked = !isLocked },
                                onOpenEpisodesSheet = { activeSheet = PlayerModalSheet.EPISODES },
                                onOpenAudioServersSheet = { activeSheet = PlayerModalSheet.AUDIO_AND_SERVERS },
                                onToggleAspectRatio = { useCropScale = !useCropScale },
                                onToggleDirectTouch = { viewModel.toggleDirectIframeTouch() },
                                onToggleFullscreen = {
                                    isLocked = false
                                    isFullscreen = !isFullscreen
                                },
                                onEnterPip = ::requestEnterPip,
                                onNextEpisode = { viewModel.loadEpisode(activeEpForEmbed + 1) },
                                onBack = {
                                    if (isFullscreen) {
                                        isLocked = false
                                        isFullscreen = false
                                    } else {
                                        onBack()
                                    }
                                },
                                onLoaded = { viewModel.onPlaybackStarted(playback.source) },
                                onPlaybackIntentChanged = { viewModel.setPlaybackIntent(it) },
                                onIsPlayingChanged = { isMainPlaybackActivelyPlaying = it },
                                onActiveTick = { deltaMs, speed -> viewModel.onEmbedActiveTick(deltaMs, speed) },
                                onPersistProgress = { posMs, durMs ->
                                    viewModel.persistProgress(posMs, durMs, episodeNumber = activeEpForEmbed)
                                },
                                onPositionChanged = { pos, dur ->
                                    playbackPositionMsRef.set(pos)
                                    viewModel.onLivePositionChanged(pos, dur, episodeNumber = activeEpForEmbed)
                                },
                                onExplicitSeek = { pos, dur ->
                                    playbackPositionMsRef.set(pos)
                                    viewModel.onExplicitSeek(pos, dur, episodeNumber = activeEpForEmbed)
                                },
                                onFlushTelemetry = { viewModel.flushTelemetry(resetSegment = true) },
                                onPassiveStreamDetected = { observed -> viewModel.onPassiveStreamDetected(observed) },
                                onEmbedFailed = { reason, code ->
                                    viewModel.onActivePlaybackFailed(
                                        reason = reason,
                                        statusCode = code,
                                        currentPositionMs = playbackPositionMsRef.get(),
                                        expectedSourceUrl = playback.source.url,
                                    )
                                },
                            )
                        }
                    }

                    null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.isLoadingSources || state.isProbingServers) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(color = design.colors.primaryAccent)
                                    Text(
                                        text = if (state.isLoadingSources) {
                                            "Cargando servidores…"
                                        } else {
                                            "Preparando reproducción…"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFB3B3B3),
                                    )
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp),
                                ) {
                                    Text(
                                        text = state.errorMessage ?: "Selecciona un servidor en Audio y subt.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFB3B3B3),
                                    )
                                    Button(
                                        onClick = { viewModel.loadEpisode(state.episodeNumber, bypassCache = true) },
                                        shape = design.shapes.button,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = design.colors.primaryAccent,
                                            contentColor = design.colors.onPrimaryAccent,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reintentar")
                                    }
                                }
                            }

                            IconButton(
                                onClick = { if (isFullscreen) isFullscreen = false else onBack() },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }

                // Aviso discreto de conmutación / failover
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.failoverNotice != null && !isInPipMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 56.dp, end = 56.dp),
                ) {
                    Surface(
                        shape = design.shapes.badge,
                        color = KoriPalette.MediaOverlaySurface,
                        border = BorderStroke(design.elevation.borderWidth, KoriPalette.MediaOverlayBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = design.colors.primaryAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = state.failoverNotice.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Contenido inferior en Vertical (barra de acciones tematizada + comentarios)
            if (!isFullscreen && !isInPipMode) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PortraitPlayerActionStrip(
                        playbackSpeed = playbackSpeed,
                        isLocked = isLocked,
                        useCropScale = useCropScale,
                        onOpenSpeedSheet = { activeSheet = PlayerModalSheet.SPEED },
                        onToggleLock = { isLocked = !isLocked },
                        onOpenEpisodesSheet = { activeSheet = PlayerModalSheet.EPISODES },
                        onOpenAudioServersSheet = { activeSheet = PlayerModalSheet.AUDIO_AND_SERVERS },
                        onToggleAspectRatio = { useCropScale = !useCropScale },
                        onReportEpisode = onReportEpisode?.let { cb ->
                            { cb(state.episodeNumber, state.selectedSource?.server.orEmpty()) }
                        },
                    )
                    StyledDivider()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("player_comments_slot"),
                    ) {
                        CompositionLocalProvider(LocalMainPlaybackActive provides isMainPlaybackActivelyPlaying) {
                            commentsContent?.invoke(state.episodeNumber)
                        }
                    }
                }
            }
        }
    }

    val sheetOverlayHost: @Composable () -> Unit = {
        // Hojas modales (Velocidad, Capítulos, Audio/Subtítulos/Servidores) sobre horizontal y vertical
        PlayerSheetModalHost(
            activeSheet = activeSheet,
            playbackSpeed = playbackSpeed,
            currentEpisodeNumber = state.episodeNumber,
            episodes = state.episodes,
            sources = state.sources,
            selectedAudio = state.selectedAudio,
            preparedServers = state.preparedServers,
            selectedSource = state.selectedSource,
            resolvedPlayback = state.resolvedPlayback,
            presentationMode = state.presentationMode,
            capturedNativeAvailable = state.capturedNativeCandidate != null,
            directTouchPassthrough = state.useDirectIframeTouch,
            onDismiss = { activeSheet = PlayerModalSheet.NONE },
            onSelectSpeed = { playbackSpeed = it },
            onSelectEpisode = { epNum -> viewModel.loadEpisode(epNum) },
            onSelectAudio = { audio -> viewModel.selectAudio(audio, playbackPositionMsRef.get()) },
            onSelectServer = { entry -> viewModel.selectPreparedServer(entry, playbackPositionMsRef.get()) },
            onSwitchToNative = { viewModel.switchToCapturedNative(playbackPositionMsRef.get()) },
            onReturnToIframe = { viewModel.returnToIframeMode(playbackPositionMsRef.get()) },
            onToggleDirectTouch = { viewModel.toggleDirectIframeTouch() },
            onOpenExternalBrowser = state.selectedSource?.let { currentSource ->
                { UrlSecurity.openExternalHttpsUrl(context, currentSource.url) }
            },
        )
    }

    // Un único Box raíz evita que Compose destruya ExoPlayer/WebView al alternar vertical ↔ horizontal ↔ PiP
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen || isInPipMode) PlayerVideoBg else design.colors.bgBottom),
    ) {
        rootContent()
        sheetOverlayHost()
    }
}

@Composable
private fun PortraitPlayerActionStrip(
    playbackSpeed: Float,
    isLocked: Boolean,
    useCropScale: Boolean,
    onOpenSpeedSheet: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenAudioServersSheet: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onReportEpisode: (() -> Unit)? = null,
) {
    val design = LocalAppDesign.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(design.colors.bgMid)
            .alpha(if (isLocked) 0.38f else 1f)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortraitActionChip(
            icon = Icons.Rounded.Speed,
            label = if (playbackSpeed != 1.0f) "${playbackSpeed}x" else "Velocidad",
            enabled = !isLocked,
            onClick = onOpenSpeedSheet,
            modifier = Modifier.testTag("portrait_speed_button"),
        )
        PortraitActionChip(
            icon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            label = if (isLocked) "Bloqueado" else "Bloquear",
            enabled = !isLocked,
            onClick = onToggleLock,
            modifier = Modifier.testTag("portrait_lock_button"),
        )
        PortraitActionChip(
            icon = Icons.Rounded.VideoLibrary,
            label = "Capítulos",
            enabled = !isLocked,
            onClick = onOpenEpisodesSheet,
            modifier = Modifier.testTag("portrait_episodes_button"),
        )
        PortraitActionChip(
            icon = Icons.Rounded.Subtitles,
            label = "Audio y subt.",
            enabled = !isLocked,
            onClick = onOpenAudioServersSheet,
            modifier = Modifier.testTag("portrait_audio_subtitles_button"),
        )
        PortraitActionChip(
            icon = Icons.Rounded.AspectRatio,
            label = if (useCropScale) "Original" else "Ajustar",
            enabled = !isLocked,
            onClick = onToggleAspectRatio,
            modifier = Modifier.testTag("portrait_aspect_button"),
        )
        if (onReportEpisode != null) {
            PortraitActionChip(
                icon = Icons.Rounded.Flag,
                label = "Reportar enlace",
                enabled = !isLocked,
                onClick = onReportEpisode,
                modifier = Modifier.testTag("portrait_report_button"),
            )
        }
    }
}

@Composable
private fun PortraitActionChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = LocalAppDesign.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(design.shapes.chip)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = KoriPalette.TextPrimary,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
            ),
            color = KoriPalette.TextPrimary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NativeExoPlayerSurface(
    animeTitle: String,
    playback: ResolvedPlayback.DirectStream,
    viewModel: PlayerViewModel,
    episodeNumber: Int,
    initialPositionMs: Long,
    shouldAutoPlayOnLoad: Boolean,
    seekSeconds: Int,
    playbackSpeed: Float,
    useCropScale: Boolean,
    brightness: Float,
    autoPlayNext: Boolean,
    isFullscreen: Boolean,
    isLocked: Boolean,
    isInPipMode: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenAudioServersSheet: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onNextEpisode: () -> Unit,
    onPlaybackIntentChanged: (Boolean) -> Unit,
    onIsPlayingChanged: (Boolean) -> Unit = {},
    onPositionChanged: (Long, Long) -> Unit,
    onExplicitSeek: (Long, Long) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    onStreamFailed: (String) -> Unit,
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsInPipMode by androidx.compose.runtime.rememberUpdatedState(isInPipMode)
    val currentPlaybackSource by androidx.compose.runtime.rememberUpdatedState(playback.source)
    val currentAutoPlayNext by androidx.compose.runtime.rememberUpdatedState(autoPlayNext)
    val currentOnNextEpisode by androidx.compose.runtime.rememberUpdatedState(onNextEpisode)
    val currentOnStreamFailed by androidx.compose.runtime.rememberUpdatedState(onStreamFailed)
    val currentOnIsPlayingChanged by androidx.compose.runtime.rememberUpdatedState(onIsPlayingChanged)

    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var isPlaying by remember(playback.streamUrl, episodeNumber) { mutableStateOf(shouldAutoPlayOnLoad) }
    var isBuffering by remember(playback.streamUrl, episodeNumber) { mutableStateOf(true) }
    var currentPosition by remember(playback.streamUrl, episodeNumber) { mutableLongStateOf(initialPositionMs) }
    var duration by remember(playback.streamUrl, episodeNumber) { mutableLongStateOf(0L) }

    val exoPlayer = remember(playback.streamUrl, episodeNumber) {
        val dataSourceFactory = viewModel.repository.videoPreloadManager
            .createPlaybackDataSourceFactory(playback.headers)

        val mediaItem = MediaItem.Builder()
            .setUri(playback.streamUrl)
            .apply {
                if (playback.isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            .build()

        val loadErrorPolicy = DefaultLoadErrorHandlingPolicy(4)
        val mediaSource = if (playback.isHls) {
            HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItem)
        } else {
            ProgressiveMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItem)
        }

        val profile = com.example.core.device.DevicePerformance.profile(appContext)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                profile.exoMinBufferMs,
                profile.exoMaxBufferMs,
                profile.exoBufferForPlaybackMs,
                profile.exoBufferForPlaybackAfterRebufferMs,
            )
            .setTargetBufferBytes(profile.exoTargetBufferBytes)
            .setBackBuffer(profile.exoBackBufferMs, false)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        ExoPlayer.Builder(appContext)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setMediaSource(mediaSource)
                if (initialPositionMs > 3_000L) {
                    seekTo(initialPositionMs)
                }
                playWhenReady = shouldAutoPlayOnLoad
                prepare()
            }
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(showControls, isPlaying, interactionNonce, isLocked) {
        if (showControls && isPlaying && !isLocked) {
            delay(3_800L)
            showControls = false
        }
    }

    // Pausar reproducción nativa al minimizar la app salvo cuando está en PiP
    DisposableEffect(lifecycleOwner, exoPlayer, episodeNumber) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (!currentIsInPipMode) {
                    exoPlayer.pause()
                    viewModel.persistProgress(
                        positionMs = exoPlayer.currentPosition,
                        durationMs = exoPlayer.duration.coerceAtLeast(0L),
                        episodeNumber = episodeNumber,
                    )
                    viewModel.flushTelemetry()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(exoPlayer, episodeNumber, playback.streamUrl) {
        var reportedSuccess = false
        var isDisposed = false
        viewModel.repository.setActivePlaybackUrl(playback.streamUrl)
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                if (isDisposed) return
                isPlaying = playing
                currentOnIsPlayingChanged(playing)
                if (playing && !reportedSuccess) {
                    reportedSuccess = true
                    viewModel.onPlaybackStarted(currentPlaybackSource)
                } else if (!playing) {
                    viewModel.flushTelemetry()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (isDisposed) return
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED && currentAutoPlayNext) {
                    viewModel.persistProgress(
                        positionMs = exoPlayer.duration,
                        durationMs = exoPlayer.duration,
                        episodeNumber = episodeNumber,
                    )
                    viewModel.flushTelemetry(resetSegment = true)
                    currentOnNextEpisode()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (isDisposed) return
                viewModel.flushTelemetry(resetSegment = true)
                currentOnStreamFailed("ExoPlayer: ${error.errorCodeName}")
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            isDisposed = true
            currentOnIsPlayingChanged(false)
            viewModel.persistProgress(
                positionMs = exoPlayer.currentPosition,
                durationMs = exoPlayer.duration.coerceAtLeast(0L),
                episodeNumber = episodeNumber,
            )
            viewModel.flushTelemetry(resetSegment = true)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val currentShowControls by androidx.compose.runtime.rememberUpdatedState(showControls)

    LaunchedEffect(exoPlayer, showControls) {
        if (showControls) {
            currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        }
    }

    LaunchedEffect(exoPlayer, episodeNumber) {
        var elapsedSincePersistMs = 0L
        var lastWallMs = System.currentTimeMillis()
        while (true) {
            val nowWallMs = System.currentTimeMillis()
            val wallDelta = (nowWallMs - lastWallMs).coerceIn(0L, 2_500L)
            lastWallMs = nowWallMs

            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            onPositionChanged(pos, dur)
            if (currentShowControls) {
                if (currentPosition != pos) currentPosition = pos
                if (duration != dur) duration = dur
            }
            if (exoPlayer.isPlaying && exoPlayer.playbackState == Player.STATE_READY) {
                viewModel.onActivePlaybackTick(wallDelta, playbackSpeed)
                elapsedSincePersistMs += wallDelta
                if (elapsedSincePersistMs >= 5_000L) {
                    elapsedSincePersistMs = 0L
                    viewModel.persistProgress(pos, dur, episodeNumber = episodeNumber)
                    viewModel.checkPrewarmNextEpisode(pos, dur)
                }
            }
            delay(if (currentShowControls) 500L else 1_000L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ContentFrame(
            player = exoPlayer,
            modifier = Modifier.fillMaxSize(),
            contentScale = if (useCropScale) ContentScale.Crop else ContentScale.Fit,
        )

        PlayerHudOverlay(
            animeTitle = animeTitle,
            episodeNumber = episodeNumber,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            currentPositionMs = currentPosition,
            durationMs = duration,
            seekSeconds = seekSeconds,
            playbackSpeed = playbackSpeed,
            useCropScale = useCropScale,
            brightness = brightness,
            isFullscreen = isFullscreen,
            isLocked = isLocked,
            isInPipMode = isInPipMode,
            showControls = showControls,
            onToggleControls = {
                showControls = !showControls
                if (showControls) interactionNonce++
            },
            onKeepControlsAlive = { interactionNonce++ },
            onPlayPause = {
                val wantsPlay = !exoPlayer.isPlaying
                onPlaybackIntentChanged(wantsPlay)
                if (wantsPlay) {
                    exoPlayer.play()
                } else {
                    exoPlayer.pause()
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                    viewModel.persistProgress(pos, dur, episodeNumber = episodeNumber)
                }
            },
            onSeekBySeconds = { delta ->
                val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: duration
                val target = (exoPlayer.currentPosition + delta * 1000L).coerceAtLeast(0L)
                val clamped = if (dur > 0L) target.coerceAtMost(dur) else target
                exoPlayer.seekTo(clamped)
                currentPosition = clamped
                onExplicitSeek(clamped, dur)
            },
            onSeekToPositionMs = { targetMs ->
                val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: duration
                val clamped = if (dur > 0L) targetMs.coerceIn(0L, dur) else targetMs.coerceAtLeast(0L)
                exoPlayer.seekTo(clamped)
                currentPosition = clamped
                onExplicitSeek(clamped, dur)
            },
            onBrightnessChange = onBrightnessChange,
            onOpenSpeedSheet = onOpenSpeedSheet,
            onToggleLock = onToggleLock,
            onOpenEpisodesSheet = onOpenEpisodesSheet,
            onOpenAudioServersSheet = onOpenAudioServersSheet,
            onToggleAspectRatio = onToggleAspectRatio,
            onToggleFullscreen = onToggleFullscreen,
            onEnterPip = onEnterPip,
            onBack = onBack,
            onNextEpisode = onNextEpisode,
            autoPlayNext = autoPlayNext,
            directTouchPassthrough = false,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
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
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.compose.ContentFrame
import com.example.core.network.UrlSecurity
import com.example.domain.model.AudioTrackType
import com.example.domain.model.PlayerPresentationMode
import com.example.domain.model.PreparedServerEntry
import com.example.domain.model.ResolvedPlayback
import com.example.domain.model.ServerHealthState
import com.example.domain.model.VideoSource
import com.example.ui.theme.KoriPalette
import kotlinx.coroutines.delay

private val NetflixBg = Color(0xFF000000)
private val NetflixSurface = Color(0xFF141416)
private val NetflixSurfaceElevated = Color(0xFF202024)
private val NetflixBorder = Color(0x22FFFFFF)
private val NetflixRed = Color(0xFFE50914)

@Composable
fun PlayerScreen(
    animeTitle: String,
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var isFullscreen by remember { mutableStateOf(false) }
    var isInPipMode by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var useCropScale by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerModalSheet.NONE) }
    var currentPlaybackPositionMs by remember { mutableLongStateOf(0L) }

    var brightness by remember {
        val current = context.findActivity()?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current in 0.01f..1.0f) current else 0.55f)
    }

    LaunchedEffect(state.episodeNumber) {
        currentPlaybackPositionMs = state.savedPositionMs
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

    DisposableEffect(isFullscreen, isInPipMode) {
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
        onDispose {
            activity?.let { act ->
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NetflixBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isFullscreen && !isInPipMode) {
                        Modifier.statusBarsPadding().navigationBarsPadding()
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Viewport de Video (Horizontal pantalla completa, PiP o Vertical 16:9)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isFullscreen || isInPipMode) Modifier.fillMaxSize()
                        else Modifier.aspectRatio(16f / 9f),
                    )
                    .background(NetflixBg),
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
                            onPositionChanged = { pos -> currentPlaybackPositionMs = pos },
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
                                    currentPositionMs = currentPlaybackPositionMs,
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
                                onPositionChanged = { pos -> currentPlaybackPositionMs = pos },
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
                                        currentPositionMs = currentPlaybackPositionMs,
                                    )
                                },
                            )
                        } else {
                            EmbedIframeWebView(
                                animeTitle = animeTitle,
                                episodeNumber = state.episodeNumber,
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
                                onNextEpisode = { viewModel.loadEpisode(state.episodeNumber + 1) },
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
                                onActiveTick = { deltaMs, speed -> viewModel.onEmbedActiveTick(deltaMs, speed) },
                                onPersistProgress = { posMs, durMs -> viewModel.persistProgress(posMs, durMs) },
                                onPositionChanged = { pos -> currentPlaybackPositionMs = pos },
                                onFlushTelemetry = { viewModel.flushTelemetry(resetSegment = true) },
                                onPassiveStreamDetected = { observed -> viewModel.onPassiveStreamDetected(observed) },
                                onEmbedFailed = { reason, code ->
                                    viewModel.onActivePlaybackFailed(
                                        reason = reason,
                                        statusCode = code,
                                        currentPositionMs = currentPlaybackPositionMs,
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
                                    CircularProgressIndicator(color = NetflixRed)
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
                                        text = state.errorMessage ?: "Selecciona un servidor disponible abajo",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFB3B3B3),
                                    )
                                    Button(
                                        onClick = { viewModel.loadEpisode(state.episodeNumber, bypassCache = true) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NetflixRed,
                                            contentColor = Color.White,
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
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xE6141416),
                        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = NetflixRed,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = state.failoverNotice.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Contenido adaptado para Vertical (Portrait) debajo del reproductor 16:9
            if (!isFullscreen && !isInPipMode) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Barra de 5 acciones rápidas estilo Netflix adaptada a Vertical
                    PortraitNetflixActionStrip(
                        playbackSpeed = playbackSpeed,
                        isLocked = isLocked,
                        useCropScale = useCropScale,
                        onOpenSpeedSheet = { activeSheet = PlayerModalSheet.SPEED },
                        onToggleLock = { isLocked = !isLocked },
                        onOpenEpisodesSheet = { activeSheet = PlayerModalSheet.EPISODES },
                        onOpenAudioServersSheet = { activeSheet = PlayerModalSheet.AUDIO_AND_SERVERS },
                        onToggleAspectRatio = { useCropScale = !useCropScale },
                    )
                    HorizontalDivider(color = NetflixBorder)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NetflixBg),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Título, Episodio y Siguiente/Anterior
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = animeTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Episodio ${state.episodeNumber}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFFB3B3B3),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (state.episodeNumber > 1) {
                                            OutlinedButton(
                                                onClick = { viewModel.loadEpisode(state.episodeNumber - 1) },
                                                modifier = Modifier.heightIn(min = 42.dp),
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                                            ) {
                                                Text("Anterior", color = Color.White)
                                            }
                                        }
                                        Button(
                                            onClick = { viewModel.loadEpisode(state.episodeNumber + 1) },
                                            modifier = Modifier.heightIn(min = 42.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = Color.Black,
                                            ),
                                        ) {
                                            Text("Siguiente", fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.SkipNext,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Pista de Audio (SUB / DUB)
                        state.sources?.let { epSources ->
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Audio y subtítulos",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        listOf(AudioTrackType.SUB, AudioTrackType.DUB).forEach { audio ->
                                            val count = epSources.embedsFor(audio).size
                                            val selected = state.selectedAudio == audio
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (selected) Color.White else NetflixSurfaceElevated,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) Color.White else NetflixBorder,
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable(enabled = count > 0) {
                                                        viewModel.selectAudio(audio, currentPlaybackPositionMs)
                                                    },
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
                            }

                            // Servidores disponibles
                            if (state.preparedServers.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Servidores (${state.selectedAudio.name})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            if (state.isProbingServers) {
                                                Text(
                                                    text = "Verificando…",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFB3B3B3),
                                                )
                                            }
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(state.preparedServers, key = { it.source.url }) { entry ->
                                                NetflixServerChip(
                                                    entry = entry,
                                                    isSelected = entry.source == state.selectedSource,
                                                    onClick = {
                                                        viewModel.selectPreparedServer(entry, currentPlaybackPositionMs)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Estado del servidor y cambio Nativo / Iframe
                            state.selectedSource?.let { currentSource ->
                                val activeEntry = state.preparedServers.firstOrNull { it.source == currentSource }
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = NetflixSurface,
                                        border = BorderStroke(1.dp, NetflixBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                val modeLabel = when {
                                                    state.resolvedPlayback is ResolvedPlayback.DirectStream ->
                                                        "Reproductor Nativo • ${currentSource.server}"
                                                    state.presentationMode == PlayerPresentationMode.NATIVE_WITH_HUD &&
                                                        state.capturedNativeCandidate != null ->
                                                        "Nativo Capturado • ${currentSource.server}"
                                                    state.capturedNativeCandidate != null ->
                                                        "Iframe • Flujo nativo listo (${currentSource.server})"
                                                    else ->
                                                        "Reproductor Integrado • ${currentSource.server}"
                                                }
                                                Text(
                                                    text = modeLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = Color.White,
                                                )
                                                Text(
                                                    text = activeEntry?.diagnosticNote ?: currentSource.url,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF999999),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (state.resolvedPlayback is ResolvedPlayback.WebEmbed) {
                                                if (state.presentationMode == PlayerPresentationMode.IFRAME_WITH_HUD &&
                                                    state.capturedNativeCandidate != null
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = NetflixRed,
                                                        modifier = Modifier
                                                            .padding(end = 4.dp)
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable {
                                                                viewModel.switchToCapturedNative(currentPlaybackPositionMs)
                                                            }
                                                            .testTag("player_mode_chip"),
                                                    ) {
                                                        Text(
                                                            text = "Usar Nativo",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        )
                                                    }
                                                } else if (state.presentationMode == PlayerPresentationMode.NATIVE_WITH_HUD) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = NetflixSurfaceElevated,
                                                        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                                                        modifier = Modifier
                                                            .padding(end = 4.dp)
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .clickable {
                                                                viewModel.returnToIframeMode(currentPlaybackPositionMs)
                                                            }
                                                            .testTag("player_mode_chip"),
                                                    ) {
                                                        Text(
                                                            text = "Usar Iframe",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    UrlSecurity.openExternalHttpsUrl(context, currentSource.url)
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.OpenInBrowser,
                                                    contentDescription = "Abrir en navegador externo",
                                                    tint = Color.White,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Enlaces de descarga
                            val downloads = epSources.downloadsFor(state.selectedAudio)
                            if (downloads.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Descargas (${state.selectedAudio.name})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        downloads.forEach { dl ->
                                            NetflixDownloadLinkRow(
                                                source = dl,
                                                onClick = {
                                                    UrlSecurity.openExternalHttpsUrl(context, dl.url)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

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
            onSelectAudio = { audio -> viewModel.selectAudio(audio, currentPlaybackPositionMs) },
            onSelectServer = { entry -> viewModel.selectPreparedServer(entry, currentPlaybackPositionMs) },
            onSwitchToNative = { viewModel.switchToCapturedNative(currentPlaybackPositionMs) },
            onReturnToIframe = { viewModel.returnToIframeMode(currentPlaybackPositionMs) },
            onToggleDirectTouch = { viewModel.toggleDirectIframeTouch() },
        )
    }
}

@Composable
private fun PortraitNetflixActionStrip(
    playbackSpeed: Float,
    isLocked: Boolean,
    useCropScale: Boolean,
    onOpenSpeedSheet: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenAudioServersSheet: () -> Unit,
    onToggleAspectRatio: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0C))
            .alpha(if (isLocked) 0.38f else 1f)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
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
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
            ),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun NetflixServerChip(
    entry: PreparedServerEntry,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val healthDotColor = when (entry.healthState) {
        ServerHealthState.READY -> KoriPalette.BadgeEmerald
        ServerHealthState.EMBED_READY -> KoriPalette.BadgeAmber
        ServerHealthState.PROBING -> KoriPalette.BadgeCyan
        ServerHealthState.UNHEALTHY -> KoriPalette.ErrorRed
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = when {
            entry.healthState == ServerHealthState.UNHEALTHY -> Color(0x28FF4D4D)
            isSelected -> Color(0xFF2B2B31)
            else -> NetflixSurface
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isSelected -> Color.White
                entry.healthState == ServerHealthState.UNHEALTHY -> Color(0x55FF4D4D)
                else -> NetflixBorder
            },
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = entry.playback != null, onClick = onClick)
            .testTag("server_chip_${entry.source.server}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(healthDotColor),
            )
            Column {
                Text(
                    text = entry.source.server,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (entry.playback != null) Color.White else Color(0xFF777777),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
                val meta = when (entry.healthState) {
                    ServerHealthState.PROBING -> "Verificando…"
                    ServerHealthState.UNHEALTHY -> "HTTP ${entry.statusCode ?: 404}"
                    else -> entry.latencyMs?.let { "${it} ms" } ?: entry.healthState.label
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = healthDotColor,
                )
            }
        }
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
    onPositionChanged: (Long) -> Unit,
    onBack: () -> Unit,
    onStreamFailed: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsInPipMode by androidx.compose.runtime.rememberUpdatedState(isInPipMode)

    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var isPlaying by remember(playback.streamUrl, episodeNumber) { mutableStateOf(shouldAutoPlayOnLoad) }
    var isBuffering by remember(playback.streamUrl, episodeNumber) { mutableStateOf(true) }
    var currentPosition by remember(playback.streamUrl, episodeNumber) { mutableLongStateOf(initialPositionMs) }
    var duration by remember(playback.streamUrl, episodeNumber) { mutableLongStateOf(0L) }

    val exoPlayer = remember(playback.streamUrl, episodeNumber) {
        val okHttpFactory = OkHttpDataSource.Factory(viewModel.repository.httpClient.okHttpClient)
            .setDefaultRequestProperties(playback.headers)

        val mediaItem = MediaItem.Builder()
            .setUri(playback.streamUrl)
            .apply {
                if (playback.isHls) setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            .build()

        val mediaSource = if (playback.isHls) {
            HlsMediaSource.Factory(okHttpFactory).createMediaSource(mediaItem)
        } else {
            ProgressiveMediaSource.Factory(okHttpFactory).createMediaSource(mediaItem)
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 45_000, 1_000, 2_000)
            .build()

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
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
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (!currentIsInPipMode) {
                    exoPlayer.pause()
                    viewModel.persistProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    viewModel.flushTelemetry()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(exoPlayer) {
        var reportedSuccess = false
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing && !reportedSuccess) {
                    reportedSuccess = true
                    viewModel.onPlaybackStarted(playback.source)
                } else if (!playing) {
                    viewModel.flushTelemetry()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED && autoPlayNext) {
                    viewModel.persistProgress(exoPlayer.duration, exoPlayer.duration)
                    viewModel.flushTelemetry(resetSegment = true)
                    onNextEpisode()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                viewModel.flushTelemetry(resetSegment = true)
                onStreamFailed("ExoPlayer: ${error.errorCodeName}")
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            viewModel.persistProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            viewModel.flushTelemetry(resetSegment = true)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        var ticks = 0
        var lastWallMs = System.currentTimeMillis()
        while (true) {
            val nowWallMs = System.currentTimeMillis()
            val wallDelta = (nowWallMs - lastWallMs).coerceIn(0L, 2_000L)
            lastWallMs = nowWallMs

            currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            onPositionChanged(currentPosition)
            duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            ticks++
            if (exoPlayer.isPlaying && exoPlayer.playbackState == Player.STATE_READY) {
                viewModel.onActivePlaybackTick(wallDelta, playbackSpeed)
            }
            if (ticks % 10 == 0 && exoPlayer.isPlaying) {
                viewModel.persistProgress(currentPosition, duration)
                viewModel.checkPrewarmNextEpisode(currentPosition, duration)
            }
            delay(500L)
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
                if (wantsPlay) exoPlayer.play() else exoPlayer.pause()
            },
            onSeekBySeconds = { delta ->
                val target = (exoPlayer.currentPosition + delta * 1000L).coerceAtLeast(0L)
                exoPlayer.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
            },
            onSeekToPositionMs = { targetMs ->
                exoPlayer.seekTo(targetMs.coerceAtLeast(0L))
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

@Composable
private fun NetflixDownloadLinkRow(
    source: VideoSource,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = NetflixSurface,
        border = BorderStroke(1.dp, NetflixBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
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
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = Color.White,
                )
                Column {
                    Text(
                        text = source.server,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Text(
                        text = source.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF999999),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.OpenInBrowser,
                contentDescription = "Descargar",
                tint = Color(0xFFB3B3B3),
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

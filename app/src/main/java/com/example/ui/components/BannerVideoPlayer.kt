package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.KoriAnimeApp
import com.example.core.concurrency.AppDispatchers
import com.example.core.media.ProfileMediaFormatUtils
import com.example.core.media.ProfileMediaLimits
import com.example.core.network.UrlSecurity
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicReference

private val posterExtractSemaphore = Semaphore(permits = 2)
private const val POSTER_EXTRACT_TIMEOUT_MS = 4_500L
private const val BANNER_VIDEO_MAX_WIDTH = 1280
private const val BANNER_VIDEO_MAX_HEIGHT = 720
private const val BANNER_VIDEO_MAX_FPS = 30
private const val BANNER_VIDEO_BUFFER_BYTES = 4 * 1024 * 1024

private object VideoPosterCache {
    private const val MAX_ENTRIES = 16
    private val map = object : LinkedHashMap<String, ImageBitmap>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    @Synchronized
    fun get(key: String): ImageBitmap? = map[key]

    @Synchronized
    fun put(key: String, value: ImageBitmap) {
        map[key] = value
    }

    @Synchronized
    fun clear() {
        map.clear()
    }
}

internal fun clearVideoPosterCache() {
    VideoPosterCache.clear()
}

/**
 * Extracts and caches a lightweight static poster frame for video banner thumbnails
 * so store grids and admin lists never spawn multiple idle ExoPlayer instances.
 */
@Composable
fun rememberVideoBannerPoster(
    context: Context,
    mediaValue: String,
): State<ImageBitmap?> {
    val cached = remember(mediaValue) { VideoPosterCache.get(mediaValue) }
    return produceState<ImageBitmap?>(initialValue = cached, key1 = mediaValue) {
        if (value != null || mediaValue.isBlank()) return@produceState
        val appContext = context.applicationContext
        val extracted = withContext(AppDispatchers.io) {
            posterExtractSemaphore.withPermit {
                withTimeoutOrNull(POSTER_EXTRACT_TIMEOUT_MS) {
                    runCatching {
                        val uri: Uri = when {
                            ProfileMediaFormatUtils.isVideoDataUri(mediaValue) -> {
                                materializeVideoDataUriToCache(appContext, mediaValue)
                            }
                            ProfileMediaFormatUtils.isVideoUrl(mediaValue) -> {
                                val validUrl = UrlSecurity.validatePublicHttpsUrl(mediaValue) ?: return@runCatching null
                                val httpClient = (appContext as? KoriAnimeApp)?.container?.httpClient
                                if (httpClient != null) {
                                    // Ensure host resolves exclusively to public IPs before invoking native retriever
                                    httpClient.prewarmHosts(listOf(validUrl))
                                }
                                if (!UrlSecurity.isPublicHttpsUrl(validUrl)) return@runCatching null
                                Uri.parse(validUrl.substringBefore('#'))
                            }
                            else -> null
                        } ?: return@runCatching null

                        if (uri.scheme != "file") {
                            val host = uri.host ?: return@runCatching null
                            val addresses = java.net.InetAddress.getAllByName(host)
                            if (addresses.isEmpty() || addresses.any {
                                    it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress ||
                                        it.isSiteLocalAddress || it.isMulticastAddress
                                }
                            ) {
                                return@runCatching null
                            }
                        }

                        val retriever = MediaMetadataRetriever()
                        try {
                            if (uri.scheme == "file") {
                                retriever.setDataSource(uri.path)
                            } else {
                                retriever.setDataSource(uri.toString(), emptyMap())
                            }
                            val bmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                                retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 480, 240)
                            } else {
                                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            }
                            bmp?.asImageBitmap()
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }.getOrNull()
                }
            }
        }
        if (extracted != null) {
            VideoPosterCache.put(mediaValue, extracted)
            value = extracted
        }
    }
}

/**
 * TextureView-backed Media3 ExoPlayer for looping WebM/MP4 profile banners.
 * Uses TextureView (not SurfaceView) so Compose clipping, zoom, and DstIn edge fades compose cleanly.
 */
@OptIn(UnstableApi::class)
@Composable
fun ProfileBannerVideoSurface(
    mediaValue: String,
    modifier: Modifier = Modifier,
    directUri: Uri? = null,
    enabled: Boolean = true,
    muted: Boolean = true,
    volume: Float = 0.8f,
    alignX: Float = 0f,
    alignY: Float = 0f,
    zoom: Float = 1f,
    trimStartMs: Long = 0L,
    trimEndMs: Long? = null,
    maxDurationMs: Long = ProfileMediaLimits.MAX_EXTERNAL_MEDIA_DURATION_MS,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentAlignX by rememberUpdatedState(alignX)
    val currentAlignY by rememberUpdatedState(alignY)
    val currentZoom by rememberUpdatedState(zoom)

    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }
    val currentVideoWidth by rememberUpdatedState(videoWidth)
    val currentVideoHeight by rememberUpdatedState(videoHeight)
    val boundTextureViewRef = remember { AtomicReference<TextureView?>(null) }

    val player = remember(context) {
        val appContext = context.applicationContext
        val okHttpClient = (appContext as? KoriAnimeApp)?.container?.httpClient?.okHttpClient
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 2_500,
                /* maxBufferMs = */ 8_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000,
            )
            .setTargetBufferBytes(BANNER_VIDEO_BUFFER_BYTES)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        val trackSelector = DefaultTrackSelector(appContext).apply {
            parameters = buildUponParameters()
                .setMaxVideoSize(BANNER_VIDEO_MAX_WIDTH, BANNER_VIDEO_MAX_HEIGHT)
                .setMaxVideoFrameRate(BANNER_VIDEO_MAX_FPS)
                .build()
        }
        val builder = ExoPlayer.Builder(appContext)
            .setLoadControl(loadControl)
            .setTrackSelector(trackSelector)
        if (okHttpClient != null) {
            val dataSourceFactory = DefaultDataSource.Factory(
                appContext,
                OkHttpDataSource.Factory(okHttpClient),
            )
            builder.setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        }
        builder.build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = false
            addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        videoWidth = videoSize.width
                        videoHeight = videoSize.height
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY && isCurrentMediaItemLive) {
                        // Reject unbounded live streams so decorative banners never run indefinitely.
                        runCatching {
                            stop()
                            clearMediaItems()
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    // Leave the static poster visible if a concurrent codec slot fails on low-end devices.
                    runCatching {
                        stop()
                        clearMediaItems()
                    }
                }
            })
        }
    }

    LaunchedEffect(player, mediaValue, directUri, enabled, trimStartMs, trimEndMs, maxDurationMs) {
        if (!enabled) {
            player.pause()
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }

        val isExternalHttps = directUri == null && ProfileMediaFormatUtils.isVideoUrl(mediaValue)
        val resolvedUri: Uri? = directUri ?: withContext(AppDispatchers.io) {
            when {
                ProfileMediaFormatUtils.isVideoDataUri(mediaValue) -> {
                    materializeVideoDataUriToCache(context.applicationContext, mediaValue)
                }
                isExternalHttps -> {
                    UrlSecurity.validatePublicHttpsUrl(mediaValue)
                        ?.substringBefore('#')
                        ?.let(Uri::parse)
                }
                else -> null
            }
        }

        if (resolvedUri == null) {
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }

        val safeStartMs = trimStartMs.coerceAtLeast(0L)
        val effectiveEndMs: Long? = if (isExternalHttps) {
            val hardCapEnd = safeStartMs + maxDurationMs.coerceAtLeast(1_000L)
            if (trimEndMs != null) minOf(trimEndMs, hardCapEnd) else hardCapEnd
        } else {
            trimEndMs
        }

        val itemBuilder = MediaItem.Builder().setUri(resolvedUri)
        if (safeStartMs > 0L || effectiveEndMs != null) {
            val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(safeStartMs)
            if (effectiveEndMs != null && effectiveEndMs > safeStartMs + 300L) {
                clipBuilder.setEndPositionMs(effectiveEndMs)
            }
            itemBuilder.setClippingConfiguration(clipBuilder.build())
        }

        player.repeatMode = Player.REPEAT_MODE_ONE
        player.volume = if (muted) 0f else volume.coerceIn(0f, 1f)
        player.setMediaItem(itemBuilder.build())
        player.prepare()
        player.playWhenReady = true
    }

    LaunchedEffect(player, muted, volume) {
        player.volume = if (muted) 0f else volume.coerceIn(0f, 1f)
    }

    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_RESUME -> if (currentEnabled) player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(player) {
        onDispose {
            runCatching {
                val tv = boundTextureViewRef.getAndSet(null)
                if (tv != null) {
                    player.clearVideoTextureView(tv)
                }
                player.stop()
                player.release()
            }
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        if (boundTextureViewRef.getAndSet(this@apply) !== this@apply) {
                            player.setVideoTextureView(this@apply)
                        }
                        applyCenterCropMatrix(
                            this@apply,
                            currentVideoWidth,
                            currentVideoHeight,
                            currentAlignX,
                            currentAlignY,
                            currentZoom,
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        applyCenterCropMatrix(
                            this@apply,
                            currentVideoWidth,
                            currentVideoHeight,
                            currentAlignX,
                            currentAlignY,
                            currentZoom,
                        )
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        if (boundTextureViewRef.compareAndSet(this@apply, null)) {
                            runCatching { player.clearVideoTextureView(this@apply) }
                        }
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        update = { textureView ->
            if (textureView.isAvailable) {
                if (boundTextureViewRef.getAndSet(textureView) !== textureView) {
                    player.setVideoTextureView(textureView)
                }
                applyCenterCropMatrix(textureView, videoWidth, videoHeight, alignX, alignY, zoom)
            }
        },
    )
}

private fun applyCenterCropMatrix(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int,
    alignX: Float,
    alignY: Float,
    zoom: Float,
) {
    val viewW = textureView.width.toFloat()
    val viewH = textureView.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val safeZoom = zoom.coerceIn(1f, 3f)
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val viewRatio = viewW / viewH

    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = (videoRatio / viewRatio) * safeZoom
        scaleY = safeZoom
    } else {
        scaleX = safeZoom
        scaleY = (viewRatio / videoRatio) * safeZoom
    }

    val scaledW = viewW * scaleX
    val scaledH = viewH * scaleY
    val biasX = (alignX.coerceIn(-1f, 1f) + 1f) * 0.5f
    val biasY = (alignY.coerceIn(-1f, 1f) + 1f) * 0.5f
    val dx = -((scaledW - viewW) * biasX)
    val dy = -((scaledH - viewH) * biasY)

    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, 0f, 0f)
        postTranslate(dx, dy)
    }
    textureView.setTransform(matrix)
}

private val videoCacheLock = Any()

private fun materializeVideoDataUriToCache(
    context: Context,
    dataUri: String,
): Uri? = runCatching {
    val base64Part = dataUri.substringAfter("base64,", "")
    if (base64Part.isBlank()) return@runCatching null
    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
    if (bytes.isEmpty()) return@runCatching null

    val cacheFolder = File(context.cacheDir, "banner_video").apply { mkdirs() }
    val mime = ProfileMediaFormatUtils.dataUriMimeType(dataUri)
    val ext = when {
        mime.contains("webm") -> "webm"
        mime.contains("mp4") -> "mp4"
        mime.contains("quicktime") -> "mov"
        else -> "webm"
    }
    val hash = sha256VideoShortHex(bytes)
    val targetFile = File(cacheFolder, "banner_$hash.$ext")
    synchronized(videoCacheLock) {
        if (!targetFile.exists() || targetFile.length() != bytes.size.toLong()) {
            val tmpFile = File(cacheFolder, "banner_${hash}_${Thread.currentThread().id}.tmp")
            try {
                tmpFile.writeBytes(bytes)
                if (!tmpFile.renameTo(targetFile)) {
                    targetFile.writeBytes(bytes)
                }
            } finally {
                if (tmpFile.exists()) tmpFile.delete()
            }
        }
        targetFile.setLastModified(System.currentTimeMillis())
        trimVideoCache(cacheFolder, maxFiles = 16, keepFile = targetFile)
    }
    Uri.fromFile(targetFile)
}.getOrNull()

private fun sha256VideoShortHex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return buildString(32) {
        for (i in 0 until 16) {
            append(((digest[i].toInt() and 0xFF) or 0x100).toString(16).substring(1))
        }
    }
}

private fun trimVideoCache(folder: File, maxFiles: Int, keepFile: File) {
    val files = folder.listFiles()?.toList().orEmpty().filter { it.extension != "tmp" }
    if (files.size <= maxFiles) return
    val activeCutoffMs = System.currentTimeMillis() - 30_000L
    files
        .filter { it.absolutePath != keepFile.absolutePath && it.lastModified() < activeCutoffMs }
        .sortedBy { it.lastModified() }
        .take((files.size - maxFiles).coerceAtLeast(0))
        .forEach { it.delete() }
}

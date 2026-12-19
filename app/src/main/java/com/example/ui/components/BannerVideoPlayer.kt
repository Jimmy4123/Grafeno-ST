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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.concurrency.AppDispatchers
import com.example.core.media.ProfileMediaFormatUtils
import com.example.core.network.UrlSecurity
import kotlinx.coroutines.withContext
import java.io.File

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
        val extracted = withContext(AppDispatchers.io) {
            runCatching {
                val uri: Uri = when {
                    ProfileMediaFormatUtils.isVideoDataUri(mediaValue) -> {
                        materializeVideoDataUriToCache(context, mediaValue)
                    }
                    ProfileMediaFormatUtils.isVideoUrl(mediaValue) -> {
                        UrlSecurity.validatePublicHttpsUrl(mediaValue)?.let(Uri::parse)
                    }
                    else -> null
                } ?: return@runCatching null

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
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }

    val player = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = false
            addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        videoWidth = videoSize.width
                        videoHeight = videoSize.height
                    }
                }
            })
        }
    }

    LaunchedEffect(player, mediaValue, directUri, enabled, trimStartMs, trimEndMs) {
        if (!enabled) {
            player.pause()
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }

        val resolvedUri: Uri? = directUri ?: withContext(AppDispatchers.io) {
            when {
                ProfileMediaFormatUtils.isVideoDataUri(mediaValue) -> {
                    materializeVideoDataUriToCache(context, mediaValue)
                }
                ProfileMediaFormatUtils.isVideoUrl(mediaValue) -> {
                    UrlSecurity.validatePublicHttpsUrl(mediaValue)?.let(Uri::parse)
                }
                else -> null
            }
        }

        if (resolvedUri == null) {
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }

        val itemBuilder = MediaItem.Builder().setUri(resolvedUri)
        if (trimStartMs > 0L || trimEndMs != null) {
            val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(trimStartMs.coerceAtLeast(0L))
            if (trimEndMs != null && trimEndMs > trimStartMs + 300L) {
                clipBuilder.setEndPositionMs(trimEndMs)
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

    DisposableEffect(lifecycleOwner, player, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_RESUME -> if (enabled) player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                player.clearVideoTextureView(null)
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
                        player.setVideoTextureView(this@apply)
                        applyCenterCropMatrix(this@apply, videoWidth, videoHeight, alignX, alignY, zoom)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        applyCenterCropMatrix(this@apply, videoWidth, videoHeight, alignX, alignY, zoom)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching { player.clearVideoTextureView(this@apply) }
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        update = { textureView ->
            if (textureView.isAvailable) {
                player.setVideoTextureView(textureView)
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
    val hash = Integer.toHexString(dataUri.hashCode())
    val targetFile = File(cacheFolder, "banner_$hash.$ext")
    if (!targetFile.exists() || targetFile.length() != bytes.size.toLong()) {
        targetFile.writeBytes(bytes)
    }
    trimVideoCache(cacheFolder, maxFiles = 8, keepFile = targetFile)
    Uri.fromFile(targetFile)
}.getOrNull()

private fun trimVideoCache(folder: File, maxFiles: Int, keepFile: File) {
    val files = folder.listFiles()?.toList().orEmpty()
    if (files.size <= maxFiles) return
    files
        .filter { it.absolutePath != keepFile.absolutePath }
        .sortedBy { it.lastModified() }
        .take((files.size - maxFiles).coerceAtLeast(0))
        .forEach { it.delete() }
}

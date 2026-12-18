package com.example.ui.components

import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.concurrency.AppDispatchers
import com.example.core.network.UrlSecurity
import com.example.domain.model.BannerAudioConfig
import com.example.domain.model.BannerAudioSourceType
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Plays a profile's BannerAudioConfig ONLY while mounted with [enabled] = true.
 * Never mount or enable this inside comments or community directory cards.
 */
@Composable
fun ProfileBannerAudioPlayer(
    audioConfig: BannerAudioConfig,
    enabled: Boolean,
    muted: Boolean = false,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val safeConfig = remember(audioConfig) { audioConfig.clamped() }

    val player = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            playWhenReady = false
        }
    }

    LaunchedEffect(player, safeConfig, enabled) {
        if (!enabled || !safeConfig.hasAudio) {
            player.pause()
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }

        val mediaUri: Uri? = withContext(AppDispatchers.io) {
            when (safeConfig.sourceType) {
                BannerAudioSourceType.NONE -> null
                BannerAudioSourceType.HTTPS_URL -> {
                    UrlSecurity.validatePublicHttpsUrl(safeConfig.audioValue)?.let(Uri::parse)
                }
                BannerAudioSourceType.DATA_URI -> {
                    materializeDataUriToCache(context, safeConfig.audioValue, safeConfig.mimeType)
                }
            }
        }

        if (mediaUri == null) {
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }

        player.repeatMode = if (safeConfig.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.volume = if (muted) 0f else safeConfig.volume.coerceIn(0f, 1f)
        player.setMediaItem(MediaItem.fromUri(mediaUri))
        player.prepare()
        player.playWhenReady = true
    }

    LaunchedEffect(player, muted, safeConfig.volume) {
        player.volume = if (muted) 0f else safeConfig.volume.coerceIn(0f, 1f)
    }

    DisposableEffect(lifecycleOwner, player, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_RESUME -> if (enabled && safeConfig.hasAudio) player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                player.stop()
                player.release()
            }
        }
    }
}

private fun materializeDataUriToCache(
    context: android.content.Context,
    dataUri: String,
    mimeType: String,
): Uri? = runCatching {
    val base64Part = dataUri.substringAfter("base64,", "")
    if (base64Part.isBlank()) return@runCatching null
    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
    if (bytes.isEmpty()) return@runCatching null

    val cacheFolder = File(context.cacheDir, "banner_audio").apply { mkdirs() }
    val ext = when {
        mimeType.contains("ogg") -> "ogg"
        mimeType.contains("mp4") || mimeType.contains("m4a") || mimeType.contains("aac") -> "m4a"
        mimeType.contains("wav") -> "wav"
        else -> "mp3"
    }
    val hash = Integer.toHexString(dataUri.hashCode())
    val targetFile = File(cacheFolder, "banner_$hash.$ext")
    if (!targetFile.exists() || targetFile.length() != bytes.size.toLong()) {
        targetFile.writeBytes(bytes)
    }
    trimAudioCache(cacheFolder, maxFiles = 8, keepFile = targetFile)
    Uri.fromFile(targetFile)
}.getOrNull()

private fun trimAudioCache(folder: File, maxFiles: Int, keepFile: File) {
    val files = folder.listFiles()?.toList().orEmpty()
    if (files.size <= maxFiles) return
    files
        .filter { it.absolutePath != keepFile.absolutePath }
        .sortedBy { it.lastModified() }
        .take((files.size - maxFiles).coerceAtLeast(0))
        .forEach { it.delete() }
}

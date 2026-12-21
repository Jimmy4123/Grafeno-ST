package com.example.data.player

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.example.core.concurrency.AppDispatchers
import com.example.core.network.AnimeAv1HttpClient
import com.example.core.network.UrlSecurity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

/**
 * Gestor acotado de caché y precarga multimedia para streams directos (HLS/MP4).
 *
 * - Usa una única instancia de [SimpleCache] en disco con política LRU (48 MB en dispositivos
 *   de poca RAM, 128 MB en estándar) compartida entre la precarga y ExoPlayer.
 * - Ajusta automáticamente el presupuesto de bytes según si la red es medida o no medida.
 * - Evita competir con el stream en reproducción activa y limita la concurrencia a 1 tarea.
 */
@OptIn(UnstableApi::class)
class VideoPreloadManager(
    context: Context,
    private val httpClient: AnimeAv1HttpClient,
) {
    private val appContext = context.applicationContext
    private val preloadScope = CoroutineScope(SupervisorJob() + AppDispatchers.io)
    private val concurrencyGate = Semaphore(permits = 1)
    private val inFlightJobs = ConcurrentHashMap<String, Job>()
    private val recentlyPreloadedAt = ConcurrentHashMap<String, Long>()
    private val activePlaybackUrl = AtomicReference<String?>(null)

    private val isLowRamDevice: Boolean by lazy {
        com.example.core.device.DevicePerformance.isLowRamDevice(appContext)
    }

    private val isConstrainedRamDevice: Boolean by lazy {
        com.example.core.device.DevicePerformance.isConstrainedMemoryDevice(appContext)
    }

    private val cacheMaxBytes: Long by lazy {
        when {
            isLowRamDevice -> 48L * 1024L * 1024L
            isConstrainedRamDevice -> 72L * 1024L * 1024L
            else -> 128L * 1024L * 1024L
        }
    }

    private val cacheDir: File by lazy {
        File(appContext.cacheDir, CACHE_DIR_NAME)
    }

    @Volatile
    private var cacheInstance: SimpleCache? = null
    private val cacheLock = Any()

    fun getOrCreateCache(): SimpleCache {
        cacheInstance?.let { return it }
        synchronized(cacheLock) {
            cacheInstance?.let { return it }
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val evictor = LeastRecentlyUsedCacheEvictor(cacheMaxBytes)
            val dbProvider = StandaloneDatabaseProvider(appContext)
            return SimpleCache(cacheDir, evictor, dbProvider).also {
                cacheInstance = it
            }
        }
    }

    /**
     * Construye una [CacheDataSource.Factory] respaldada por la misma caché en disco
     * usada por la precarga para que ExoPlayer consuma inmediatamente los bytes cacheados.
     */
    fun createPlaybackDataSourceFactory(headers: Map<String, String>): CacheDataSource.Factory {
        val upstream = OkHttpDataSource.Factory(httpClient.okHttpClient)
            .setDefaultRequestProperties(sanitizeHeaders(headers))
        return CacheDataSource.Factory()
            .setCache(getOrCreateCache())
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /**
     * Marca el stream actualmente en reproducción para evitar que la precarga en segundo plano
     * escriba concurrentemente sobre el mismo [SimpleCache] y genere bloqueos o microcortes.
     */
    fun setActivePlaybackUrl(streamUrl: String?) {
        val normalized = streamUrl?.let { UrlSecurity.validatePublicHttpsUrl(it) }
        activePlaybackUrl.set(normalized)
        if (normalized != null) {
            inFlightJobs.remove(normalized)?.cancel()
        }
    }

    /**
     * Precarga en segundo plano un stream directo (manifest + primer segmento HLS o cabecera MP4).
     * Deduplica peticiones recientes dentro de una ventana de 10 minutos y nunca compite con el stream activo.
     */
    fun preloadStreamAsync(
        streamUrl: String,
        isHls: Boolean,
        headers: Map<String, String> = emptyMap(),
        priorityKey: String = streamUrl,
    ) {
        val safeUrl = UrlSecurity.validatePublicHttpsUrl(streamUrl) ?: return
        if (activePlaybackUrl.get() == safeUrl) return
        val now = System.currentTimeMillis()
        val lastAt = recentlyPreloadedAt[safeUrl]
        if (lastAt != null && (now - lastAt) < PRELOAD_DEDUP_TTL_MS) return
        if (inFlightJobs.containsKey(safeUrl)) return

        val job = preloadScope.launch {
            try {
                concurrencyGate.withPermit {
                    if (activePlaybackUrl.get() == safeUrl) return@withPermit
                    if (isHls) {
                        preloadHlsHead(safeUrl, headers)
                    } else {
                        preloadBytesToCache(
                            url = safeUrl,
                            headers = headers,
                            maxBytes = progressivePreloadBudgetBytes(),
                        )
                    }
                    recentlyPreloadedAt[safeUrl] = System.currentTimeMillis()
                    trimDedupMap()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // La precarga es estrictamente de mejor esfuerzo y nunca interrumpe la reproducción.
            } finally {
                inFlightJobs.remove(safeUrl)
            }
        }
        inFlightJobs[safeUrl] = job
    }

    /**
     * Cancela precargas pendientes (por ejemplo, al cambiar rápidamente de episodio o bajo trim de memoria).
     */
    fun cancelPendingPreloads() {
        inFlightJobs.values.forEach { it.cancel() }
        inFlightJobs.clear()
    }

    fun clearCache() {
        cancelPendingPreloads()
        recentlyPreloadedAt.clear()
        val acquired = concurrencyGate.tryAcquire()
        try {
            synchronized(cacheLock) {
                runCatching { cacheInstance?.release() }
                cacheInstance = null
                runCatching {
                    if (cacheDir.exists()) cacheDir.deleteRecursively()
                }
            }
        } finally {
            if (acquired) {
                concurrencyGate.release()
            }
        }
    }

    fun measureCacheBytes(): Long {
        if (!cacheDir.exists()) return 0L
        return runCatching {
            cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun isNetworkMetered(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        return runCatching { cm.isActiveNetworkMetered }.getOrDefault(false)
    }

    private fun progressivePreloadBudgetBytes(): Long = when {
        isLowRamDevice -> 256L * 1024L
        isNetworkMetered() -> 256L * 1024L
        isConstrainedRamDevice -> 512L * 1024L
        else -> 1_024L * 1024L // 1 MB en Wi-Fi / red no medida
    }

    private fun segmentPreloadCount(): Int = when {
        isLowRamDevice || isNetworkMetered() -> 0
        else -> 1
    }

    private suspend fun preloadHlsHead(masterOrMediaUrl: String, headers: Map<String, String>) =
        withContext(AppDispatchers.io) {
            if (activePlaybackUrl.get() == masterOrMediaUrl) return@withContext
            val manifestBody = fetchPlaylistTextOnce(masterOrMediaUrl, headers) ?: return@withContext
            val parsed = parseHlsPlaylist(masterOrMediaUrl, manifestBody)
            if (parsed.variantUrls.isNotEmpty()) {
                val chosenVariant = parsed.variantUrls.first()
                if (activePlaybackUrl.get() == masterOrMediaUrl) return@withContext
                val mediaBody = fetchPlaylistTextOnce(chosenVariant, headers) ?: return@withContext
                val mediaParsed = parseHlsPlaylist(chosenVariant, mediaBody)
                prefetchSegments(mediaParsed, headers, rootUrl = masterOrMediaUrl)
            } else {
                prefetchSegments(parsed, headers, rootUrl = masterOrMediaUrl)
            }
        }

    private fun prefetchSegments(
        parsed: ParsedPlaylist,
        headers: Map<String, String>,
        rootUrl: String,
    ) {
        val maxSegmentBytes = progressivePreloadBudgetBytes()
        var spent = 0L

        parsed.initSegmentUrl?.let { initUrl ->
            if (activePlaybackUrl.get() == rootUrl) return
            if (spent < maxSegmentBytes) {
                val fetched = preloadBytesToCache(initUrl, headers, maxSegmentBytes - spent)
                spent += fetched
            }
        }

        val count = segmentPreloadCount()
        if (count <= 0) return
        parsed.segmentUrls.take(count).forEach { segUrl ->
            if (activePlaybackUrl.get() == rootUrl || spent >= maxSegmentBytes) return
            spent += preloadBytesToCache(segUrl, headers, maxSegmentBytes - spent)
        }
    }

    private fun fetchPlaylistTextOnce(url: String, headers: Map<String, String>): String? {
        val safeUrl = UrlSecurity.validatePublicHttpsUrl(url) ?: return null
        val sanitized = sanitizeHeaders(headers)
        val request = Request.Builder()
            .url(safeUrl)
            .apply {
                sanitized.forEach { (k, v) -> header(k, v) }
            }
            .get()
            .build()

        return runCatching {
            httpClient.okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body ?: return@use null
                val contentLength = body.contentLength()
                if (contentLength > MAX_MANIFEST_BYTES) return@use null
                val bytes = body.byteStream().use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_MANIFEST_BYTES) return@use null
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                } ?: return@use null
                val text = String(bytes, Charsets.UTF_8)
                if (!text.contains("#EXTM3U")) return@use null
                text
            }
        }.getOrNull()
    }

    private fun preloadBytesToCache(
        url: String,
        headers: Map<String, String>,
        maxBytes: Long,
    ): Long {
        if (maxBytes <= 0L) return 0L
        val safeUrl = UrlSecurity.validatePublicHttpsUrl(url) ?: return 0L
        return runCatching {
            val dataSource = createPlaybackDataSourceFactory(headers).createDataSource()
            val dataSpec = DataSpec.Builder()
                .setUri(Uri.parse(safeUrl))
                .setPosition(0L)
                .setLength(maxBytes)
                .build()
            var cachedBytes = 0L
            val writer = CacheWriter(
                dataSource,
                dataSpec,
                ByteArray(16 * 1024),
            ) { _, bytesCached, _ ->
                cachedBytes = bytesCached
            }
            writer.cache()
            cachedBytes
        }.getOrDefault(0L)
    }

    private fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> = buildMap {
        val ua = headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
            ?.value?.trim()?.takeIf { it.isNotEmpty() && !it.any(Char::isISOControl) }
            ?: httpClient.activeUserAgent
        put("User-Agent", ua)

        headers.forEach { (k, v) ->
            if (k.equals("User-Agent", ignoreCase = true)) return@forEach
            val clean = v.trim()
            if (clean.isEmpty() || clean.any(Char::isISOControl)) return@forEach
            if (k.equals("Referer", ignoreCase = true)) {
                UrlSecurity.validatePublicHttpsUrl(clean)?.let { put("Referer", it) }
            } else if (k.equals("Origin", ignoreCase = true)) {
                UrlSecurity.normalizePublicBaseUrl(clean)?.let { put("Origin", it) }
            } else {
                put(k, clean)
            }
        }
    }

    private data class ParsedPlaylist(
        val variantUrls: List<String> = emptyList(),
        val initSegmentUrl: String? = null,
        val segmentUrls: List<String> = emptyList(),
    )

    private fun parseHlsPlaylist(baseUrl: String, content: String): ParsedPlaylist {
        val baseHttpUrl = baseUrl.toHttpUrlOrNull() ?: return ParsedPlaylist()
        val variants = mutableListOf<Pair<Long, String>>()
        val segments = mutableListOf<String>()
        var initUrl: String? = null
        var pendingBandwidth = -1L

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            when {
                line.startsWith("#EXT-X-STREAM-INF:") -> {
                    pendingBandwidth = BANDWIDTH_REGEX.find(line)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                }
                line.startsWith("#EXT-X-MAP:") -> {
                    val uri = URI_ATTR_REGEX.find(line)?.groupValues?.getOrNull(1)
                    if (!uri.isNullOrBlank()) {
                        resolveSafeUrl(baseHttpUrl, uri)?.let { initUrl = it }
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val resolved = resolveSafeUrl(baseHttpUrl, line)
                    if (resolved != null) {
                        if (pendingBandwidth >= 0L) {
                            variants.add(pendingBandwidth to resolved)
                            pendingBandwidth = -1L
                        } else {
                            segments.add(resolved)
                        }
                    } else {
                        pendingBandwidth = -1L
                    }
                }
            }
        }

        // Prioriza variante intermedia (arranque más rápido que 4K/1080p pesado, mejor que audio/240p)
        val sortedVariants = variants.sortedBy { it.first }
        val chosenVariants = if (sortedVariants.size >= 3) {
            listOf(sortedVariants[sortedVariants.size / 2].second)
        } else {
            sortedVariants.map { it.second }
        }

        return ParsedPlaylist(
            variantUrls = chosenVariants,
            initSegmentUrl = initUrl,
            segmentUrls = segments,
        )
    }

    private fun resolveSafeUrl(base: okhttp3.HttpUrl, relative: String): String? {
        val resolved = base.resolve(relative)?.toString() ?: return null
        return UrlSecurity.validatePublicHttpsUrl(resolved)
    }

    private fun trimDedupMap() {
        val now = System.currentTimeMillis()
        recentlyPreloadedAt.entries.removeIf { now - it.value > PRELOAD_DEDUP_TTL_MS }
        while (recentlyPreloadedAt.size > MAX_DEDUP_ENTRIES) {
            val oldest = recentlyPreloadedAt.entries.minByOrNull { it.value }?.key ?: break
            recentlyPreloadedAt.remove(oldest)
        }
    }

    companion object {
        private const val CACHE_DIR_NAME = "video_preload_cache"
        private const val PRELOAD_DEDUP_TTL_MS = 10L * 60L * 1000L
        private const val MAX_DEDUP_ENTRIES = 64
        private const val MAX_MANIFEST_BYTES = 512L * 1024L
        private val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")
        private val URI_ATTR_REGEX = Regex("""URI="([^"]+)"""")
    }
}

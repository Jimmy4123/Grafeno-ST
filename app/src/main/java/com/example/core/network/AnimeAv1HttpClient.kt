package com.example.core.network

import android.content.Context
import com.example.core.concurrency.AppDispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class ScraperException(message: String, cause: Throwable? = null) : IOException(message, cause) {
    class Blocked(val statusCode: Int, message: String) : ScraperException(message)
    class NotFound(message: String) : ScraperException(message)
    class Network(message: String, cause: Throwable? = null) : ScraperException(message)
}

data class HttpFetchResult(
    val url: String,
    val finalUrl: String,
    val statusCode: Int,
    val contentType: String,
    val body: String,
    val latencyMs: Long = 0L,
)

data class HttpProbeResult(
    val url: String,
    val finalUrl: String,
    val statusCode: Int,
    val contentType: String,
    val isReachable: Boolean,
    val latencyMs: Long,
)

class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val host = url.host
        val existing = store.getOrPut(host) { mutableListOf() }
        synchronized(existing) {
            cookies.forEach { fresh ->
                existing.removeAll { it.name == fresh.name }
                if (fresh.expiresAt > System.currentTimeMillis()) {
                    existing.add(fresh)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val existing = store[url.host] ?: return emptyList()
        return synchronized(existing) {
            existing.removeAll { it.expiresAt <= now }
            existing.filter { it.matches(url) }
        }
    }

    fun clear() {
        store.clear()
    }
}

class AnimeAv1HttpClient(context: Context) {
    private val appContext = context.applicationContext
    private val httpCache: Cache by lazy {
        Cache(File(appContext.cacheDir, "animeav1_http_cache"), 24L * 1024L * 1024L)
    }
    private val cookieJar = InMemoryCookieJar()

    @Volatile
    var activeUserAgent: String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

    @Volatile
    var activeReferer: String = "${UrlSecurity.DEFAULT_BASE_URL}/"

    private val publicDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (!UrlSecurity.isPublicHost(hostname)) {
                throw UnknownHostException("Host no público bloqueado: $hostname")
            }
            val resolved = Dns.SYSTEM.lookup(hostname)
            val safe = resolved.filter { isPublicResolvedAddress(it) }
            if (safe.isEmpty()) {
                throw UnknownHostException("Dirección IP no pública bloqueada para $hostname")
            }
            return safe
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        val boundedDispatcher = Dispatcher().apply {
            maxRequests = 24
            maxRequestsPerHost = 6
        }
        OkHttpClient.Builder()
            .cache(httpCache)
            .cookieJar(cookieJar)
            .dns(publicDns)
            .dispatcher(boundedDispatcher)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                val req = chain.request()
                if (!UrlSecurity.isAllowedHttpUrl(req.url)) {
                    throw IOException("URL bloqueada por política HTTPS público.")
                }
                chain.proceed(req)
            }
            .build()
    }

    private val probeClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .callTimeout(3_500L, TimeUnit.MILLISECONDS)
            .connectTimeout(3_000L, TimeUnit.MILLISECONDS)
            .readTimeout(3_000L, TimeUnit.MILLISECONDS)
            .build()
    }

    suspend fun prewarmHosts(urls: List<String>) = withContext(AppDispatchers.io) {
        val hosts = urls.mapNotNull { UrlSecurity.validatePublicHttpsUrl(it) }
            .mapNotNull { runCatching { java.net.URI(it).host?.lowercase() }.getOrNull() }
            .distinct()
        hosts.forEach { host ->
            runCatching { publicDns.lookup(host) }
        }
    }

    suspend fun fetchText(
        url: String,
        referer: String? = null,
        bypassCache: Boolean = false,
    ): HttpFetchResult = withContext(AppDispatchers.io) {
        val safeUrl = UrlSecurity.validatePublicHttpsUrl(url)
            ?: throw ScraperException.Network("URL rechazada por política HTTPS público.")
        val safeReferer = referer?.let { UrlSecurity.validatePublicHttpsUrl(it) }
        var lastError: Throwable? = null
        repeat(2) { attempt ->
            val started = System.currentTimeMillis()
            val builder = Request.Builder()
                .url(safeUrl)
                .header("User-Agent", activeUserAgent)
                .header(
                    "Accept",
                    "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8",
                )
                .header("Accept-Language", "es-ES,es;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Upgrade-Insecure-Requests", "1")
                .header("Sec-Fetch-Dest", "document")
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", if (safeReferer != null) "same-origin" else "none")
            if (safeReferer != null) {
                builder.header("Referer", safeReferer)
            }
            if (bypassCache) {
                builder.header("Cache-Control", "no-cache")
            }

            try {
                okHttpClient.newCall(builder.build()).execute().use { response ->
                    val code = response.code
                    val contentType = response.header("Content-Type").orEmpty()
                    val body = response.body?.string().orEmpty()
                    val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)

                    when {
                        code == 404 || code == 410 -> throw ScraperException.NotFound(
                            "Recurso no encontrado en $url (HTTP $code).",
                        )
                        code == 403 || code == 429 || looksLikeBotChallenge(code, body) -> {
                            throw ScraperException.Blocked(
                                statusCode = code,
                                message = "Acceso bloqueado por protección anti-bot/Cloudflare (HTTP $code).",
                            )
                        }
                        code == 408 || code >= 500 -> {
                            lastError = ScraperException.Network("El servidor respondió HTTP $code.")
                            if (attempt == 0) {
                                delay(350L)
                                return@repeat
                            }
                            throw lastError!!
                        }
                        !response.isSuccessful -> {
                            throw ScraperException.Network("Error HTTP $code al consultar $url")
                        }
                    }

                    return@withContext HttpFetchResult(
                        url = url,
                        finalUrl = response.request.url.toString(),
                        statusCode = code,
                        contentType = contentType,
                        body = body,
                        latencyMs = elapsed,
                    )
                }
            } catch (e: ScraperException) {
                throw e
            } catch (e: IOException) {
                lastError = ScraperException.Network(
                    "Error de red: ${e.message ?: "sin conexión"}",
                    e,
                )
                if (attempt == 0) {
                    delay(350L)
                } else {
                    throw lastError!!
                }
            }
        }
        throw lastError ?: ScraperException.Network("No se pudo completar la petición.")
    }

    suspend fun probeUrl(
        url: String,
        headers: Map<String, String> = emptyMap(),
        useRangeHeader: Boolean = true,
    ): HttpProbeResult = withContext(AppDispatchers.io) {
        val safeUrl = UrlSecurity.validatePublicHttpsUrl(url)
            ?: return@withContext HttpProbeResult(
                url = url,
                finalUrl = url,
                statusCode = 400,
                contentType = "",
                isReachable = false,
                latencyMs = 1L,
            )
        val started = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder()
                .url(safeUrl)
                .header("User-Agent", headers["User-Agent"] ?: activeUserAgent)
                .header("Connection", "keep-alive")
                .apply {
                    if (useRangeHeader) {
                        header("Range", "bytes=0-511")
                    }
                    headers.forEach { (k, v) ->
                        if (!k.equals("User-Agent", ignoreCase = true)) {
                            val sanitizedValue = if (k.equals("Referer", ignoreCase = true)) {
                                UrlSecurity.validatePublicHttpsUrl(v) ?: return@forEach
                            } else {
                                v
                            }
                            header(k, sanitizedValue)
                        }
                    }
                }
                .get()
                .build()

            probeClient.newCall(req).execute().use { response ->
                val code = response.code
                val contentType = response.header("Content-Type").orEmpty()
                // Read a small prefix so Range responses drain cleanly and return the socket to ConnectionPool
                runCatching { response.body?.source()?.request(512L) }
                val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
                val ok = code in 200..399 || code == 416
                HttpProbeResult(
                    url = url,
                    finalUrl = response.request.url.toString(),
                    statusCode = code,
                    contentType = contentType,
                    isReachable = ok,
                    latencyMs = elapsed,
                )
            }
        }.getOrElse {
            HttpProbeResult(
                url = url,
                finalUrl = url,
                statusCode = 0,
                contentType = "",
                isReachable = false,
                latencyMs = (System.currentTimeMillis() - started).coerceAtLeast(1L),
            )
        }
    }

    private fun looksLikeBotChallenge(statusCode: Int, body: String): Boolean {
        if (statusCode == 503 && body.contains("cf-browser-verification", ignoreCase = true)) {
            return true
        }
        return body.contains("Just a moment...", ignoreCase = true) &&
            (body.contains("cloudflare", ignoreCase = true) || body.contains("_cf_chl_opt", ignoreCase = true))
    }

    private fun isPublicResolvedAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }
        if (address is Inet4Address) {
            val bytes = address.address
            val a = bytes[0].toInt() and 0xFF
            val b = bytes[1].toInt() and 0xFF
            if (a == 100 && b in 64..127) return false
        } else {
            val bytes = address.address
            if ((bytes[0].toInt() and 0xFE) == 0xFC) return false
        }
        return true
    }

    fun measureTotalCacheBytes(appCacheDir: File): Long {
        fun folderSize(dir: File): Long {
            if (!dir.exists()) return 0L
            return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
        return folderSize(appCacheDir)
    }

    fun clearCaches() {
        runCatching { httpCache.evictAll() }
        cookieJar.clear()
    }
}

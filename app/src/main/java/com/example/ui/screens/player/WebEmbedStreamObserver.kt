package com.example.ui.screens.player

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import com.example.core.network.UrlSecurity

/**
 * Observador pasivo de red para detectar streams directos (.m3u8 / .mp4)
 * emitidos por un embed sin modificar las peticiones originales del WebView.
 */
object WebEmbedStreamObserver {

    data class ObservedMediaRequest(
        val streamUrl: String,
        val isHls: Boolean,
        val headers: Map<String, String>,
    )

    private val ignoredExtensions = listOf(
        ".ts",
        ".m4s",
        ".m4a",
        ".aac",
        ".vtt",
        ".srt",
        ".ass",
        ".jpg",
        ".jpeg",
        ".png",
        ".webp",
        ".gif",
        ".svg",
        ".css",
        ".js",
        ".woff",
        ".woff2",
        ".json",
    )

    fun inspectRequest(
        request: WebResourceRequest?,
        fallbackReferer: String,
        defaultUserAgent: String,
    ): ObservedMediaRequest? {
        val url = request?.url?.toString() ?: return null
        val headers = request.requestHeaders ?: emptyMap()
        val cookieHeader = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
        return inspectUrlAndHeaders(
            rawUrl = url,
            requestHeaders = headers,
            cookieHeader = cookieHeader,
            fallbackReferer = fallbackReferer,
            defaultUserAgent = defaultUserAgent,
        )
    }

    fun inspectUrlAndHeaders(
        rawUrl: String?,
        requestHeaders: Map<String, String>,
        cookieHeader: String? = null,
        fallbackReferer: String,
        defaultUserAgent: String,
    ): ObservedMediaRequest? {
        val safeUrl = UrlSecurity.validatePublicHttpsUrl(rawUrl) ?: return null
        val pathLower = safeUrl.substringBefore('?').substringBefore('#').lowercase()
        val fullLower = safeUrl.lowercase()

        if (ignoredExtensions.any { pathLower.endsWith(it) }) {
            return null
        }

        val isHls = pathLower.endsWith(".m3u8") ||
            fullLower.contains(".m3u8?") ||
            fullLower.contains("/playlist.m3u8") ||
            fullLower.contains("/master.m3u8")

        val isMp4 = pathLower.endsWith(".mp4") ||
            fullLower.contains(".mp4?")

        if (!isHls && !isMp4) {
            return null
        }

        // Evitar falsos positivos de trailers o previews mínimos
        if (fullLower.contains("thumb") || fullLower.contains("preview") || fullLower.contains("sprite")) {
            return null
        }

        val sanitizedHeaders = buildMap {
            val ua = requestHeaders.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.value
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.any(Char::isISOControl) }
                ?: defaultUserAgent
            put("User-Agent", ua)

            val rawReferer = requestHeaders.entries
                .firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                ?.value
            val validReferer = UrlSecurity.validatePublicHttpsUrl(rawReferer)
                ?: UrlSecurity.validatePublicHttpsUrl(fallbackReferer)
            if (validReferer != null) {
                put("Referer", validReferer)
            }

            val rawOrigin = requestHeaders.entries
                .firstOrNull { it.key.equals("Origin", ignoreCase = true) }
                ?.value
            val validOrigin = UrlSecurity.normalizePublicBaseUrl(rawOrigin)
            if (validOrigin != null) {
                put("Origin", validOrigin)
            }

            val safeCookie = cookieHeader
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.any(Char::isISOControl) }
            if (safeCookie != null) {
                put("Cookie", safeCookie)
            }
        }

        return ObservedMediaRequest(
            streamUrl = safeUrl,
            isHls = isHls,
            headers = sanitizedHeaders,
        )
    }
}

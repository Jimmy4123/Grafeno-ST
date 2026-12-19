package com.example.ui.screens.player

import android.annotation.SuppressLint
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.core.network.UrlSecurity
import com.example.domain.model.WebVideoBridgeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayInputStream
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private fun isSameOriginUrl(candidate: String, reference: String): Boolean {
    val a = candidate.toHttpUrlOrNull() ?: return false
    val b = reference.toHttpUrlOrNull() ?: return false
    return a.scheme == b.scheme && a.host.equals(b.host, ignoreCase = true) && a.port == b.port
}

private fun isSameOriginOrExactUrl(candidate: String, allowedBase: String, exactUrl: String): Boolean {
    return isSameOriginUrl(candidate, allowedBase) || candidate == exactUrl
}

private fun safeOriginPatternFor(url: String): String? {
    val parsed = url.toHttpUrlOrNull() ?: return null
    val defaultPort = (parsed.scheme == "https" && parsed.port == 443) || (parsed.scheme == "http" && parsed.port == 80)
    return if (defaultPort) {
        "${parsed.scheme}://${parsed.host}"
    } else {
        "${parsed.scheme}://${parsed.host}:${parsed.port}"
    }
}

@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
@Composable
fun EmbedIframeWebView(
    animeTitle: String,
    episodeNumber: Int,
    embedUrl: String,
    headers: Map<String, String>,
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
    directTouchPassthrough: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenAudioServersSheet: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onToggleDirectTouch: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onNextEpisode: () -> Unit,
    onBack: () -> Unit,
    onLoaded: () -> Unit,
    onPlaybackIntentChanged: (Boolean) -> Unit,
    onActiveTick: (Long, Float) -> Unit,
    onPersistProgress: (Long, Long) -> Unit,
    onPositionChanged: (Long, Long) -> Unit,
    onExplicitSeek: (Long, Long) -> Unit = { _, _ -> },
    onFlushTelemetry: () -> Unit,
    onPassiveStreamDetected: (WebEmbedStreamObserver.ObservedMediaRequest) -> Unit,
    onEmbedFailed: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val refererBase = remember(headers) {
        UrlSecurity.normalizePublicBaseUrl(headers["Referer"])?.let { "$it/" }
            ?: "${UrlSecurity.DEFAULT_BASE_URL}/"
    }
    val defaultUserAgent = remember(headers) {
        headers["User-Agent"]?.takeIf { it.isNotBlank() }
            ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
    }

    val currentEmbedUrl by rememberUpdatedState(embedUrl)
    val currentRefererBase by rememberUpdatedState(refererBase)
    val currentUserAgent by rememberUpdatedState(defaultUserAgent)
    val currentInitialPositionMs by rememberUpdatedState(initialPositionMs)
    val currentIsFullscreen by rememberUpdatedState(isFullscreen)
    val currentIsInPipMode by rememberUpdatedState(isInPipMode)
    val currentShouldAutoPlay by rememberUpdatedState(shouldAutoPlayOnLoad)
    val currentPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    val currentUseCropScale by rememberUpdatedState(useCropScale)
    val currentOnToggleFullscreen by rememberUpdatedState(onToggleFullscreen)
    val currentOnLoaded by rememberUpdatedState(onLoaded)
    val currentOnPlaybackIntentChanged by rememberUpdatedState(onPlaybackIntentChanged)
    val currentOnActiveTick by rememberUpdatedState(onActiveTick)
    val currentOnPersistProgress by rememberUpdatedState(onPersistProgress)
    val currentOnPositionChanged by rememberUpdatedState(onPositionChanged)
    val currentOnExplicitSeek by rememberUpdatedState(onExplicitSeek)
    val currentOnFlushTelemetry by rememberUpdatedState(onFlushTelemetry)
    val currentOnPassiveStreamDetected by rememberUpdatedState(onPassiveStreamDetected)
    val currentOnEmbedFailed by rememberUpdatedState(onEmbedFailed)

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var didTriggerError by remember { mutableStateOf(false) }
    var hasLoaded by remember { mutableStateOf(false) }
    var didAutoTap by remember { mutableStateOf(false) }
    var didInitialSeek by remember { mutableStateOf(false) }
    var lockedResumePositionMs by remember(embedUrl, episodeNumber) { mutableStateOf(initialPositionMs) }
    var renderRecoveryCount by remember { mutableIntStateOf(0) }
    var loadGeneration by remember { mutableIntStateOf(0) }
    var primaryProxyVersion by remember { mutableIntStateOf(0) }

    var bridgeState by remember { mutableStateOf(WebVideoBridgeState()) }
    val currentBridgeState by rememberUpdatedState(bridgeState)
    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    val isDisposedRef = remember { AtomicBoolean(false) }
    val lastReportedPosRef = remember { java.util.concurrent.atomic.AtomicLong(-1L) }

    val replyProxies = remember { CopyOnWriteArrayList<JavaScriptReplyProxy>() }
    val retiredProxies = remember { Collections.synchronizedSet(Collections.newSetFromMap(IdentityHashMap<JavaScriptReplyProxy, Boolean>())) }
    val primaryVideoProxyRef = remember { AtomicReference<JavaScriptReplyProxy?>(null) }
    val scriptHandlerRef = remember { AtomicReference<ScriptHandler?>(null) }

    LaunchedEffect(embedUrl, refererBase, episodeNumber) {
        didTriggerError = false
        hasLoaded = false
        didAutoTap = false
        didInitialSeek = false
        lockedResumePositionMs = currentInitialPositionMs
        bridgeState = WebVideoBridgeState()
        primaryProxyVersion = 0
        lastReportedPosRef.set(-1L)
    }

    val allowedOriginRules = remember(refererBase, embedUrl) {
        buildSet {
            safeOriginPatternFor(refererBase)?.let(::add)
            safeOriginPatternFor(embedUrl)?.let(::add)
        }.ifEmpty { setOf("*") }
    }

    val webView = remember(renderRecoveryCount) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            val targetWebView = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(targetWebView, true)
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                userAgentString = defaultUserAgent
            }

            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                runCatching {
                    WebViewCompat.addWebMessageListener(
                        targetWebView,
                        WebEmbedBridge.CHANNEL_OBJECT_NAME,
                        allowedOriginRules,
                    ) { _, message, sourceOrigin, _, replyProxy ->
                        if (retiredProxies.contains(replyProxy)) {
                            return@addWebMessageListener
                        }
                        val parsed = WebEmbedBridge.parseIncomingMessage(
                            rawMessage = message.data,
                            sourceOrigin = sourceOrigin.toString(),
                        ) ?: return@addWebMessageListener

                        val basePrefix = currentRefererBase.trimEnd('/')
                        val isOuterShell = when (parsed) {
                            is WebEmbedBridge.ParsedBridgeMessage.Hello ->
                                parsed.isTopFrame && isSameOriginUrl(parsed.frameHref, basePrefix)
                            is WebEmbedBridge.ParsedBridgeMessage.State ->
                                parsed.isTopFrame && !parsed.state.hasVideo && isSameOriginUrl(parsed.frameHref, basePrefix)
                        }
                        if (isOuterShell) {
                            return@addWebMessageListener
                        }

                        if (!replyProxies.contains(replyProxy)) {
                            replyProxies.add(replyProxy)
                        }
                        when (parsed) {
                            is WebEmbedBridge.ParsedBridgeMessage.Hello -> Unit
                            is WebEmbedBridge.ParsedBridgeMessage.State -> {
                                val currentPrimary = primaryVideoProxyRef.get()
                                if (parsed.state.hasVideo) {
                                    // Promueve este proxy si no hay uno activo, es el mismo, o tiene vídeo de mayor peso/duración
                                    val shouldPromote = currentPrimary == null ||
                                        currentPrimary === replyProxy ||
                                        (!bridgeState.isPlaying && parsed.state.isPlaying) ||
                                        (parsed.state.durationSec > bridgeState.durationSec + 5f)
                                    if (shouldPromote) {
                                        val changed = currentPrimary !== replyProxy
                                        primaryVideoProxyRef.set(replyProxy)
                                        if (changed) primaryProxyVersion++
                                        bridgeState = parsed.state
                                        if (parsed.state.currentTimeSec > 0.5f || didInitialSeek || lockedResumePositionMs <= 3_000L) {
                                            val posMs = (parsed.state.currentTimeSec * 1000f).toLong().coerceAtLeast(0L)
                                            val durMs = (parsed.state.durationSec * 1000f).toLong().coerceAtLeast(0L)
                                            val prev = lastReportedPosRef.get()
                                            if (prev < 0L || kotlin.math.abs(posMs - prev) >= 500L) {
                                                lastReportedPosRef.set(posMs)
                                                currentOnPositionChanged(posMs, durMs)
                                            }
                                        }
                                    }
                                } else if (currentPrimary == null || currentPrimary === replyProxy) {
                                    // Solo un frame sin vídeo compite si aún no hay ningún vídeo enlazado o el mismo proxy perdió su vídeo
                                    bridgeState = parsed.state
                                }
                            }
                        }
                    }
                }
            }

            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                runCatching {
                    val handler = WebViewCompat.addDocumentStartJavaScript(
                        targetWebView,
                        WebEmbedBridge.buildDocumentStartScript(),
                        allowedOriginRules,
                    )
                    scriptHandlerRef.set(handler)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?,
                ): Boolean = false

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    customFullscreenView = view
                    customViewCallback = callback
                    if (!currentIsFullscreen) currentOnToggleFullscreen()
                }

                override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customFullscreenView = null
                    customViewCallback = null
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val target = request?.url?.toString() ?: return true
                    if (!UrlSecurity.isPublicHttpsUrl(target)) {
                        return true
                    }
                    // Bloquea secuestros del frame raíz hacia dominios publicitarios externos
                    if (request.isForMainFrame) {
                        val allowedBase = currentRefererBase.trimEnd('/')
                        if (!isSameOriginOrExactUrl(target, allowedBase, currentEmbedUrl)) {
                            return true
                        }
                    }
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val uri = request?.url ?: return null
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "blob" || scheme == "data") {
                        return null
                    }
                    if (!UrlSecurity.isPublicHttpsUrl(uri.toString())) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            403,
                            "Blocked",
                            emptyMap(),
                            ByteArrayInputStream(ByteArray(0)),
                        )
                    }

                    WebEmbedStreamObserver.inspectRequest(
                        request = request,
                        fallbackReferer = currentRefererBase,
                        defaultUserAgent = currentUserAgent,
                    )?.let { observed ->
                        currentOnPassiveStreamDetected(observed)
                    }
                    return null
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?,
                ) {
                    val code = errorResponse?.statusCode ?: return
                    val reqUrl = request?.url?.toString().orEmpty()
                    val matchesTarget = request?.isForMainFrame == true ||
                        isSameOriginOrExactUrl(reqUrl, currentEmbedUrl, currentEmbedUrl)
                    if (!didTriggerError && matchesTarget && code >= 400) {
                        didTriggerError = true
                        currentOnEmbedFailed("Iframe HTTP $code", code)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    val reqUrl = request?.url?.toString().orEmpty()
                    val desc = error?.description?.toString().orEmpty()
                    if (desc.contains("ERR_ABORTED", ignoreCase = true)) return
                    val matchesTarget = request?.isForMainFrame == true ||
                        isSameOriginOrExactUrl(reqUrl, currentEmbedUrl, currentEmbedUrl)
                    if (!didTriggerError && matchesTarget) {
                        didTriggerError = true
                        currentOnEmbedFailed("Error de red en servidor (${desc.ifBlank { error?.errorCode }})", 408)
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    handler?.cancel()
                    val reqUrl = error?.url.orEmpty()
                    if (!didTriggerError && (reqUrl.isBlank() || isSameOriginOrExactUrl(reqUrl, currentEmbedUrl, currentEmbedUrl))) {
                        didTriggerError = true
                        currentOnEmbedFailed("Certificado SSL inválido", 495)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (!didTriggerError) {
                        hasLoaded = true
                        currentOnLoaded()
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?,
                ): Boolean {
                    retiredProxies.addAll(replyProxies)
                    replyProxies.clear()
                    primaryVideoProxyRef.set(null)
                    if (renderRecoveryCount < 2) {
                        renderRecoveryCount++
                    } else if (!didTriggerError) {
                        didTriggerError = true
                        currentOnEmbedFailed("Renderizador WebView detenido", 500)
                    }
                    return true
                }
            }
        }
    }

    fun sendBridgeCommand(command: WebEmbedBridge.Command) {
        val json = command.toJsonString()
        val primary = primaryVideoProxyRef.get()
        if (primary != null && !retiredProxies.contains(primary)) {
            runCatching { primary.postMessage(json) }
        } else if (replyProxies.isNotEmpty()) {
            replyProxies.forEach { proxy ->
                if (!retiredProxies.contains(proxy)) {
                    runCatching { proxy.postMessage(json) }
                }
            }
        } else {
            webView.evaluateJavascript(WebEmbedBridge.buildEvaluateJsCommand(command), null)
        }
    }

    // Reaplica velocidad y relación de aspecto apenas aparece o cambia el proxy de vídeo
    LaunchedEffect(playbackSpeed, bridgeState.hasVideo, primaryProxyVersion) {
        if (bridgeState.hasVideo) {
            sendBridgeCommand(WebEmbedBridge.Command.SetPlaybackRate(playbackSpeed))
        }
    }

    LaunchedEffect(useCropScale, bridgeState.hasVideo, primaryProxyVersion) {
        if (bridgeState.hasVideo) {
            sendBridgeCommand(WebEmbedBridge.Command.SetObjectFit(useCropScale))
        }
    }

    // Recupera el minuto exacto al cambiar de servidor o reanudar episodio (con verificación de reintento)
    LaunchedEffect(embedUrl, loadGeneration, episodeNumber, bridgeState.hasVideo, bridgeState.durationSec) {
        val resumeMs = lockedResumePositionMs
        if (!didInitialSeek && resumeMs > 3_000L && bridgeState.hasVideo && bridgeState.durationSec > 5f) {
            didInitialSeek = true
            val targetSec = (resumeMs / 1000f).coerceAtMost((bridgeState.durationSec - 2f).coerceAtLeast(0f))
            sendBridgeCommand(WebEmbedBridge.Command.SeekTo(targetSec))
            sendBridgeCommand(WebEmbedBridge.Command.SetPlaybackRate(currentPlaybackSpeed))
            sendBridgeCommand(WebEmbedBridge.Command.SetObjectFit(currentUseCropScale))
            if (currentShouldAutoPlay && !bridgeState.isPlaying) {
                sendBridgeCommand(WebEmbedBridge.Command.Play)
            }
            // Algunos players HLS/JS descartan el primer seek antes de cargar el buffer inicial
            repeat(3) {
                delay(800L)
                if (isDisposedRef.get()) return@LaunchedEffect
                val latest = currentBridgeState
                if (!latest.hasVideo) return@repeat
                if (kotlin.math.abs(latest.currentTimeSec - targetSec) <= 6f || latest.currentTimeSec > 5f) {
                    return@LaunchedEffect
                }
                sendBridgeCommand(WebEmbedBridge.Command.SeekTo(targetSec))
                if (currentShouldAutoPlay && !latest.isPlaying) {
                    sendBridgeCommand(WebEmbedBridge.Command.Play)
                }
            }
        }
    }

    LaunchedEffect(showControls, bridgeState.isPlaying, interactionNonce, directTouchPassthrough, isLocked) {
        if (showControls && bridgeState.isPlaying && !directTouchPassthrough && !isLocked) {
            delay(3_800L)
            showControls = false
        }
    }

    // Arranque automático respetando si el usuario venía reproduciendo o pausado
    LaunchedEffect(embedUrl, loadGeneration, hasLoaded, didTriggerError) {
        if (!hasLoaded || didTriggerError || didAutoTap) return@LaunchedEffect
        delay(1_050L)
        if (!currentShouldAutoPlay) {
            didAutoTap = true
            if (bridgeState.hasVideo && bridgeState.isPlaying) {
                sendBridgeCommand(WebEmbedBridge.Command.Pause)
            }
            return@LaunchedEffect
        }
        if (!bridgeState.isPlaying && !didAutoTap && !directTouchPassthrough) {
            didAutoTap = true
            if (bridgeState.hasVideo) {
                sendBridgeCommand(WebEmbedBridge.Command.Play)
                delay(650L)
            }
            if (!bridgeState.isPlaying) {
                WebEmbedBridge.dispatchHumanTap(webView)
            }
        }
        // Segundo intento discreto si el embed retrasa la inyección de <video> tras un primer overlay
        delay(3_500L)
        if (!didTriggerError && !bridgeState.hasVideo && !bridgeState.isPlaying && !directTouchPassthrough && currentShouldAutoPlay) {
            WebEmbedBridge.dispatchHumanTap(webView)
            sendBridgeCommand(WebEmbedBridge.Command.Sync)
        }
    }

    // Watchdog: si el servidor tarda demasiado sin entregar un <video> válido, conmuta automáticamente
    LaunchedEffect(embedUrl, loadGeneration, didTriggerError) {
        if (didTriggerError) return@LaunchedEffect
        delay(18_000L)
        if (!didTriggerError && (!hasLoaded || !bridgeState.hasVideo)) {
            didTriggerError = true
            currentOnEmbedFailed("Tiempo de espera agotado sin vídeo activo", 408)
        }
    }

    // Telemetría y guardado periódico solo con vídeo activo reproduciendo
    LaunchedEffect(embedUrl, loadGeneration, hasLoaded, didTriggerError) {
        if (!hasLoaded || didTriggerError) return@LaunchedEffect
        var ticks = 0
        while (true) {
            delay(1_000L)
            val isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            val activePlayback = bridgeState.hasVideo && bridgeState.isPlaying
            if (isResumed && activePlayback) {
                currentOnActiveTick(1_000L, currentPlaybackSpeed)
                ticks++
                if (ticks % 5 == 0 && bridgeState.durationSec > 0f) {
                    currentOnPersistProgress(
                        (bridgeState.currentTimeSec * 1000f).toLong(),
                        (bridgeState.durationSec * 1000f).toLong(),
                    )
                }
            }
        }
    }

    // Pausa el WebView al minimizar la app o apagar pantalla salvo en PiP
    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    if (!currentIsInPipMode) {
                        val latestState = currentBridgeState
                        if (latestState.durationSec > 0f && latestState.currentTimeSec > 0f) {
                            currentOnPersistProgress(
                                (latestState.currentTimeSec * 1000f).toLong(),
                                (latestState.durationSec * 1000f).toLong(),
                            )
                        }
                        currentOnFlushTelemetry()
                        sendBridgeCommand(WebEmbedBridge.Command.Pause)
                        webView.onPause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    webView.onResume()
                    sendBridgeCommand(WebEmbedBridge.Command.Sync)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(embedUrl, refererBase, renderRecoveryCount) {
        webView.stopLoading()
        loadGeneration++
        didTriggerError = false
        hasLoaded = false
        didAutoTap = false
        didInitialSeek = false
        lockedResumePositionMs = currentInitialPositionMs
        bridgeState = WebVideoBridgeState()
        retiredProxies.addAll(replyProxies)
        replyProxies.clear()
        primaryVideoProxyRef.set(null)

        val safeEmbedUrl = UrlSecurity.validatePublicHttpsUrl(embedUrl)
        if (safeEmbedUrl == null) {
            didTriggerError = true
            currentOnEmbedFailed("URL de embed no permitida", 400)
            return@LaunchedEffect
        }
        val escapedSrc = safeEmbedUrl
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        val embedOrigin = safeOriginPatternFor(safeEmbedUrl)
        val preconnectTags = if (embedOrigin != null) {
            """
              <link rel="dns-prefetch" href="$embedOrigin">
              <link rel="preconnect" href="$embedOrigin" crossorigin>
            """.trimIndent()
        } else {
            ""
        }
        val iframeDocument = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
              $preconnectTags
              <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                html, body { width: 100%; height: 100%; background: #000; overflow: hidden; }
                iframe { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; display: block; }
              </style>
            </head>
            <body>
              <iframe
                id="kori-embed-frame"
                src="$escapedSrc"
                allowfullscreen
                webkitallowfullscreen
                mozallowfullscreen
                allow="autoplay; fullscreen; encrypted-media; picture-in-picture; accelerometer; gyroscope"
                referrerpolicy="origin">
              </iframe>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(refererBase, iframeDocument, "text/html", "UTF-8", refererBase)
    }

    DisposableEffect(webView) {
        isDisposedRef.set(false)
        onDispose {
            isDisposedRef.set(true)
            val latestState = currentBridgeState
            if (latestState.durationSec > 0f && latestState.currentTimeSec > 0f) {
                currentOnPersistProgress(
                    (latestState.currentTimeSec * 1000f).toLong(),
                    (latestState.durationSec * 1000f).toLong(),
                )
            }
            currentOnFlushTelemetry()
            customViewCallback?.onCustomViewHidden()
            customFullscreenView = null
            customViewCallback = null
            runCatching { scriptHandlerRef.getAndSet(null)?.remove() }
            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                runCatching {
                    WebViewCompat.removeWebMessageListener(webView, WebEmbedBridge.CHANNEL_OBJECT_NAME)
                }
            }
            retiredProxies.clear()
            replyProxies.clear()
            primaryVideoProxyRef.set(null)
            runCatching {
                webView.onPause()
                webView.stopLoading()
                webView.webChromeClient = null
                webView.webViewClient = WebViewClient()
                webView.loadUrl("about:blank")
                webView.clearHistory()
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView.removeAllViews()
                webView.destroy()
            }
        }
    }

    val rawPosMs = (bridgeState.currentTimeSec * 1000f).toLong().coerceAtLeast(0L)
    val displayPosMs = if (!bridgeState.hasVideo && initialPositionMs > 0L) initialPositionMs else rawPosMs
    val durationMs = (bridgeState.durationSec * 1000f).toLong().coerceAtLeast(0L)

    Box(modifier = Modifier.fillMaxSize()) {
        val activeCustomView = customFullscreenView
        if (activeCustomView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (activeCustomView.parent as? ViewGroup)?.removeView(activeCustomView)
                        addView(
                            activeCustomView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AndroidView(
                factory = {
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        PlayerHudOverlay(
            animeTitle = animeTitle,
            episodeNumber = episodeNumber,
            isPlaying = bridgeState.isPlaying,
            isBuffering = !hasLoaded || !bridgeState.hasVideo,
            currentPositionMs = displayPosMs,
            durationMs = durationMs,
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
                val wantsPlay = !bridgeState.isPlaying
                currentOnPlaybackIntentChanged(wantsPlay)
                if (!wantsPlay && bridgeState.hasVideo && bridgeState.currentTimeSec > 0f) {
                    currentOnPersistProgress(
                        (bridgeState.currentTimeSec * 1000f).toLong(),
                        (bridgeState.durationSec * 1000f).toLong(),
                    )
                }
                if (bridgeState.hasVideo) {
                    sendBridgeCommand(
                        if (wantsPlay) WebEmbedBridge.Command.Play else WebEmbedBridge.Command.Pause,
                    )
                } else {
                    sendBridgeCommand(WebEmbedBridge.Command.TogglePlay)
                }
                if (wantsPlay) {
                    coroutineScope.launch {
                        delay(450L)
                        if (!isDisposedRef.get() && webView.isAttachedToWindow && !currentBridgeState.isPlaying) {
                            WebEmbedBridge.dispatchHumanTap(webView)
                        }
                    }
                }
            },
            onSeekBySeconds = { delta ->
                val targetSec = (bridgeState.currentTimeSec + delta.toFloat()).coerceAtLeast(0f).let {
                    if (bridgeState.durationSec > 0f) it.coerceAtMost(bridgeState.durationSec) else it
                }
                val targetMs = (targetSec * 1000f).toLong()
                val durMs = (bridgeState.durationSec * 1000f).toLong().coerceAtLeast(0L)
                lastReportedPosRef.set(targetMs)
                currentOnExplicitSeek(targetMs, durMs)
                sendBridgeCommand(WebEmbedBridge.Command.SeekBy(delta.toFloat()))
            },
            onSeekToPositionMs = { targetMs ->
                val durMs = (bridgeState.durationSec * 1000f).toLong().coerceAtLeast(0L)
                val safeTarget = if (durMs > 0L) targetMs.coerceIn(0L, durMs) else targetMs.coerceAtLeast(0L)
                lastReportedPosRef.set(safeTarget)
                currentOnExplicitSeek(safeTarget, durMs)
                sendBridgeCommand(WebEmbedBridge.Command.SeekTo(safeTarget / 1000f))
            },
            onBrightnessChange = onBrightnessChange,
            onOpenSpeedSheet = onOpenSpeedSheet,
            onToggleLock = onToggleLock,
            onOpenEpisodesSheet = onOpenEpisodesSheet,
            onOpenAudioServersSheet = onOpenAudioServersSheet,
            onToggleAspectRatio = onToggleAspectRatio,
            onToggleFullscreen = {
                if (customFullscreenView != null && isFullscreen) {
                    customViewCallback?.onCustomViewHidden()
                    customFullscreenView = null
                    customViewCallback = null
                }
                onToggleFullscreen()
            },
            onEnterPip = onEnterPip,
            onBack = {
                if (customFullscreenView != null) {
                    customViewCallback?.onCustomViewHidden()
                    customFullscreenView = null
                    customViewCallback = null
                }
                onBack()
            },
            onNextEpisode = onNextEpisode,
            autoPlayNext = autoPlayNext,
            directTouchPassthrough = directTouchPassthrough,
            onToggleDirectTouch = onToggleDirectTouch,
        )
    }
}

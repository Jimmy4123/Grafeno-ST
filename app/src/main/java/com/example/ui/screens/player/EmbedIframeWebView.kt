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
import java.io.ByteArrayInputStream
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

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
    onIsPlayingChanged: (Boolean) -> Unit = {},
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
    val currentOnIsPlayingChanged by rememberUpdatedState(onIsPlayingChanged)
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
    var hasActiveMediaTraffic by remember { mutableStateOf(false) }
    var didAutoTap by remember { mutableStateOf(false) }
    var didInitialSeek by remember { mutableStateOf(false) }
    var lockedResumePositionMs by remember(embedUrl, episodeNumber) { mutableStateOf(initialPositionMs) }
    var renderRecoveryCount by remember { mutableIntStateOf(0) }
    var loadGeneration by remember { mutableIntStateOf(0) }
    var primaryProxyVersion by remember { mutableIntStateOf(0) }

    var bridgeState by remember { mutableStateOf(WebVideoBridgeState()) }
    val latestBridgeStateRef = remember { AtomicReference(WebVideoBridgeState()) }
    val currentBridgeState by rememberUpdatedState(bridgeState)
    val currentHasActiveMediaTraffic by rememberUpdatedState(hasActiveMediaTraffic)
    var showControls by remember { mutableStateOf(true) }
    val currentShowControls by rememberUpdatedState(showControls)
    var interactionNonce by remember { mutableIntStateOf(0) }
    val isDisposedRef = remember { AtomicBoolean(false) }
    val lastReportedPosRef = remember { AtomicLong(-1L) }
    val observedMediaHitsRef = remember { AtomicInteger(0) }
    val lastMediaActivityMsRef = remember { AtomicLong(0L) }
    val registeredOriginsRef = remember { AtomicReference<Set<String>>(emptySet()) }
    val listenerAttachedRef = remember { AtomicBoolean(false) }
    val reportedStartedForLoadRef = remember { AtomicBoolean(false) }
    val activeEmbedUrlRef = remember { AtomicReference(embedUrl) }

    val replyProxies = remember { CopyOnWriteArrayList<JavaScriptReplyProxy>() }
    val retiredProxies = remember { Collections.synchronizedSet(Collections.newSetFromMap(IdentityHashMap<JavaScriptReplyProxy, Boolean>())) }
    val primaryVideoProxyRef = remember { AtomicReference<JavaScriptReplyProxy?>(null) }
    val scriptHandlerRef = remember { AtomicReference<ScriptHandler?>(null) }

    val allowedOriginRules = remember(refererBase, embedUrl) {
        EmbedNavigationPolicy.buildAllowedOriginRules(refererBase, embedUrl)
    }

    fun registerBridgeForOrigins(targetWebView: WebView, origins: Set<String>) {
        if (origins.isEmpty()) return
        if (listenerAttachedRef.get() && registeredOriginsRef.get() == origins) return

        val messageListener = WebViewCompat.WebMessageListener { _, message, sourceOrigin, _, replyProxy ->
            if (retiredProxies.contains(replyProxy)) {
                return@WebMessageListener
            }
            val parsed = WebEmbedBridge.parseIncomingMessage(
                rawMessage = message.data,
                sourceOrigin = sourceOrigin.toString(),
            ) ?: return@WebMessageListener

            val basePrefix = currentRefererBase.trimEnd('/')
            val isOuterShell = when (parsed) {
                is WebEmbedBridge.ParsedBridgeMessage.Hello ->
                    parsed.isTopFrame && EmbedNavigationPolicy.isSameOriginUrl(parsed.frameHref, basePrefix)
                is WebEmbedBridge.ParsedBridgeMessage.State ->
                    parsed.isTopFrame && !parsed.state.hasVideo &&
                        EmbedNavigationPolicy.isSameOriginUrl(parsed.frameHref, basePrefix)
            }
            if (isOuterShell) {
                return@WebMessageListener
            }

            if (!replyProxies.contains(replyProxy)) {
                replyProxies.add(replyProxy)
            }
            when (parsed) {
                is WebEmbedBridge.ParsedBridgeMessage.Hello -> Unit
                is WebEmbedBridge.ParsedBridgeMessage.State -> {
                    val latestState = latestBridgeStateRef.get()
                    val currentPrimary = primaryVideoProxyRef.get()
                    if (parsed.state.hasVideo) {
                        val shouldPromote = currentPrimary == null ||
                            currentPrimary === replyProxy ||
                            (!latestState.isPlaying && parsed.state.isPlaying) ||
                            (parsed.state.durationSec > latestState.durationSec + 5f)
                        if (shouldPromote) {
                            val changed = currentPrimary !== replyProxy
                            primaryVideoProxyRef.set(replyProxy)
                            if (changed) primaryProxyVersion++
                            latestBridgeStateRef.set(parsed.state)
                            val discreteChanged = latestState.hasVideo != parsed.state.hasVideo ||
                                latestState.isPlaying != parsed.state.isPlaying ||
                                latestState.controlsHidden != parsed.state.controlsHidden ||
                                kotlin.math.abs(latestState.durationSec - parsed.state.durationSec) >= 0.5f ||
                                kotlin.math.abs(latestState.playbackRate - parsed.state.playbackRate) >= 0.01f
                            val nearAutoNext = parsed.state.durationSec > 30f &&
                                (parsed.state.durationSec - parsed.state.currentTimeSec) <= 15f
                            // Evita recomponer el subtree de Compose cada 400 ms cuando el HUD está oculto.
                            if (currentShowControls || discreteChanged || nearAutoNext || changed) {
                                bridgeState = parsed.state
                            }
                            if (parsed.state.isPlaying && reportedStartedForLoadRef.compareAndSet(false, true)) {
                                currentOnLoaded()
                            }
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
                        latestBridgeStateRef.set(parsed.state)
                        if (currentShowControls || latestState.hasVideo != parsed.state.hasVideo || latestState.isPlaying != parsed.state.isPlaying) {
                            bridgeState = parsed.state
                        }
                    }
                }
            }
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            runCatching {
                WebViewCompat.removeWebMessageListener(targetWebView, WebEmbedBridge.CHANNEL_OBJECT_NAME)
            }
            runCatching {
                WebViewCompat.addWebMessageListener(
                    targetWebView,
                    WebEmbedBridge.CHANNEL_OBJECT_NAME,
                    origins,
                    messageListener,
                )
            }
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            runCatching { scriptHandlerRef.getAndSet(null)?.remove() }
            runCatching {
                val handler = WebViewCompat.addDocumentStartJavaScript(
                    targetWebView,
                    WebEmbedBridge.buildDocumentStartScript(),
                    origins,
                )
                scriptHandlerRef.set(handler)
            }
        }

        registeredOriginsRef.set(origins)
        listenerAttachedRef.set(true)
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

            registeredOriginsRef.set(emptySet())
            listenerAttachedRef.set(false)
            registerBridgeForOrigins(targetWebView, allowedOriginRules)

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
                        if (!EmbedNavigationPolicy.isSameOriginOrExactUrl(target, allowedBase, currentEmbedUrl)) {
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
                    val rawUrl = uri.toString()
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "blob" || scheme == "data") {
                        return null
                    }
                    if (!UrlSecurity.isPublicHttpsUrl(rawUrl)) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            403,
                            "Blocked",
                            emptyMap(),
                            ByteArrayInputStream(ByteArray(0)),
                        )
                    }

                    val isMediaTraffic = !currentHasActiveMediaTraffic &&
                        EmbedNavigationPolicy.isObservedMediaTrafficUrl(rawUrl)
                    if (isMediaTraffic) {
                        val hits = observedMediaHitsRef.incrementAndGet()
                        lastMediaActivityMsRef.set(System.currentTimeMillis())
                        if (hits >= 2) {
                            view?.post {
                                if (!isDisposedRef.get() && activeEmbedUrlRef.get() == currentEmbedUrl) {
                                    hasActiveMediaTraffic = true
                                    if (reportedStartedForLoadRef.compareAndSet(false, true)) {
                                        currentOnLoaded()
                                    }
                                }
                            }
                        }
                    }

                    // Filtro sin IPC para no invocar CookieManager ni parseos extra en cada segmento .ts/.m4s.
                    if (WebEmbedStreamObserver.isPotentialStreamManifestUrl(rawUrl)) {
                        WebEmbedStreamObserver.inspectRequest(
                            request = request,
                            fallbackReferer = currentRefererBase,
                            defaultUserAgent = currentUserAgent,
                        )?.let { observed ->
                            currentOnPassiveStreamDetected(observed)
                        }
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
                    val secFetchDest = request?.requestHeaders?.entries
                        ?.firstOrNull { it.key.equals("Sec-Fetch-Dest", ignoreCase = true) }
                        ?.value
                    val shouldFail = EmbedNavigationPolicy.shouldTriggerFailover(
                        isForMainFrame = request?.isForMainFrame == true,
                        requestUrl = reqUrl,
                        currentEmbedUrl = currentEmbedUrl,
                        hasActiveVideo = currentBridgeState.hasVideo || currentHasActiveMediaTraffic,
                        statusCode = code,
                        secFetchDest = secFetchDest,
                    )
                    if (!didTriggerError && shouldFail) {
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
                    val secFetchDest = request?.requestHeaders?.entries
                        ?.firstOrNull { it.key.equals("Sec-Fetch-Dest", ignoreCase = true) }
                        ?.value
                    val shouldFail = EmbedNavigationPolicy.shouldTriggerFailover(
                        isForMainFrame = request?.isForMainFrame == true,
                        requestUrl = reqUrl,
                        currentEmbedUrl = currentEmbedUrl,
                        hasActiveVideo = currentBridgeState.hasVideo || currentHasActiveMediaTraffic,
                        statusCode = null,
                        errorDescription = desc,
                        secFetchDest = secFetchDest,
                    )
                    if (!didTriggerError && shouldFail) {
                        didTriggerError = true
                        val mappedStatus = when (error?.errorCode) {
                            WebViewClient.ERROR_TIMEOUT -> 408
                            WebViewClient.ERROR_HOST_LOOKUP -> 502
                            WebViewClient.ERROR_CONNECT,
                            WebViewClient.ERROR_IO,
                            -> 503
                            WebViewClient.ERROR_FAILED_SSL_HANDSHAKE -> 495
                            WebViewClient.ERROR_FILE_NOT_FOUND -> 404
                            else -> 500
                        }
                        currentOnEmbedFailed("Error de red en servidor (${desc.ifBlank { error?.errorCode }})", mappedStatus)
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    handler?.cancel()
                    val reqUrl = error?.url.orEmpty()
                    val isTargetEmbed = reqUrl.isBlank() ||
                        EmbedNavigationPolicy.isExactDocumentUrl(reqUrl, currentEmbedUrl)
                    if (!didTriggerError && isTargetEmbed) {
                        didTriggerError = true
                        currentOnEmbedFailed("Certificado SSL inválido", 495)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    // Only marks the wrapper document as parsed; server success is reported
                    // once a real video/media stream is confirmed active.
                    if (!didTriggerError) {
                        hasLoaded = true
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?,
                ): Boolean {
                    retiredProxies.addAll(replyProxies)
                    replyProxies.clear()
                    primaryVideoProxyRef.set(null)
                    registeredOriginsRef.set(emptySet())
                    listenerAttachedRef.set(false)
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
                val latest = latestBridgeStateRef.get()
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

    LaunchedEffect(showControls) {
        if (showControls) {
            bridgeState = latestBridgeStateRef.get()
        }
    }

    val effectiveIsPlaying = bridgeState.isPlaying || (!bridgeState.hasVideo && hasActiveMediaTraffic)
    LaunchedEffect(effectiveIsPlaying) {
        currentOnIsPlayingChanged(effectiveIsPlaying)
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
        delay(1_150L)
        val latest = latestBridgeStateRef.get()
        if (!currentShouldAutoPlay) {
            didAutoTap = true
            if (latest.hasVideo && latest.isPlaying) {
                sendBridgeCommand(WebEmbedBridge.Command.Pause)
            }
            return@LaunchedEffect
        }
        if (!latest.isPlaying && !currentHasActiveMediaTraffic && !didAutoTap && !directTouchPassthrough) {
            didAutoTap = true
            if (latest.hasVideo) {
                sendBridgeCommand(WebEmbedBridge.Command.Play)
                delay(650L)
            }
            if (!latestBridgeStateRef.get().isPlaying && !currentHasActiveMediaTraffic) {
                WebEmbedBridge.dispatchHumanTap(webView)
            }
        }
        // Segundo intento discreto solo si no hay ni vídeo detectado por bridge ni tráfico multimedia real
        delay(3_500L)
        val afterWait = latestBridgeStateRef.get()
        if (!didTriggerError &&
            !afterWait.hasVideo &&
            !afterWait.isPlaying &&
            !currentHasActiveMediaTraffic &&
            !directTouchPassthrough &&
            currentShouldAutoPlay
        ) {
            WebEmbedBridge.dispatchHumanTap(webView)
            sendBridgeCommand(WebEmbedBridge.Command.Sync)
        }
    }

    // Watchdog: solo conmuta si no hay <video> vía bridge NI tráfico real de segmentos/streams
    LaunchedEffect(embedUrl, loadGeneration, didTriggerError) {
        if (didTriggerError) return@LaunchedEffect
        delay(18_000L)
        val latest = latestBridgeStateRef.get()
        val recentMedia = (System.currentTimeMillis() - lastMediaActivityMsRef.get()) in 0L..16_000L &&
            observedMediaHitsRef.get() >= 2
        if (!didTriggerError && !latest.hasVideo && !currentHasActiveMediaTraffic && !recentMedia) {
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
            val latest = latestBridgeStateRef.get()
            val activePlayback = (latest.hasVideo && latest.isPlaying) ||
                (!latest.hasVideo && currentHasActiveMediaTraffic && currentShouldAutoPlay)
            if (isResumed && activePlayback) {
                currentOnActiveTick(1_000L, currentPlaybackSpeed)
                ticks++
                if (ticks % 5 == 0 && latest.hasVideo && latest.durationSec > 0f) {
                    currentOnPersistProgress(
                        (latest.currentTimeSec * 1000f).toLong(),
                        (latest.durationSec * 1000f).toLong(),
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
                        val latestState = latestBridgeStateRef.get()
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

    LaunchedEffect(embedUrl, refererBase, episodeNumber, renderRecoveryCount) {
        webView.stopLoading()
        activeEmbedUrlRef.set(embedUrl)
        loadGeneration++
        didTriggerError = false
        hasLoaded = false
        hasActiveMediaTraffic = false
        didAutoTap = false
        didInitialSeek = false
        primaryProxyVersion = 0
        lastReportedPosRef.set(-1L)
        observedMediaHitsRef.set(0)
        lastMediaActivityMsRef.set(0L)
        reportedStartedForLoadRef.set(false)
        lockedResumePositionMs = currentInitialPositionMs
        val resetState = WebVideoBridgeState()
        latestBridgeStateRef.set(resetState)
        bridgeState = resetState
        retiredProxies.addAll(replyProxies)
        replyProxies.clear()
        primaryVideoProxyRef.set(null)

        val safeEmbedUrl = UrlSecurity.validatePublicHttpsUrl(embedUrl)
        if (safeEmbedUrl == null) {
            didTriggerError = true
            currentOnEmbedFailed("URL de embed no permitida", 400)
            return@LaunchedEffect
        }

        // Re-register WebMessageListener + DocumentStartScript for the exact origin of the new embed
        // before loading the iframe document (fixes cross-origin server & audio switching).
        val newOrigins = EmbedNavigationPolicy.buildAllowedOriginRules(refererBase, safeEmbedUrl)
        registerBridgeForOrigins(webView, newOrigins)

        val escapedSrc = safeEmbedUrl
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        val embedOrigin = EmbedNavigationPolicy.safeOriginPatternFor(safeEmbedUrl)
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
            currentOnIsPlayingChanged(false)
            val latestState = latestBridgeStateRef.get()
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
            registeredOriginsRef.set(emptySet())
            listenerAttachedRef.set(false)
            runCatching {
                webView.onPause()
                webView.stopLoading()
                webView.webChromeClient = null
                webView.webViewClient = WebViewClient()
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
                    webView.loadUrl("about:blank")
                }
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
            isPlaying = bridgeState.isPlaying || (!bridgeState.hasVideo && hasActiveMediaTraffic),
            isBuffering = !hasLoaded || (!bridgeState.hasVideo && !hasActiveMediaTraffic),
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
                        if (!isDisposedRef.get() && webView.isAttachedToWindow && !latestBridgeStateRef.get().isPlaying) {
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

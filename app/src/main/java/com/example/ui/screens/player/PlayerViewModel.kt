package com.example.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.player.ServerPriority
import com.example.data.repository.AnimeRepository
import com.example.domain.model.AudioTrackType
import com.example.domain.model.CapturedStreamCandidate
import com.example.domain.model.EpisodeItem
import com.example.domain.model.EpisodeSources
import com.example.domain.model.PlayerPresentationMode
import com.example.domain.model.PreparedServerEntry
import com.example.domain.model.ResolvedPlayback
import com.example.domain.model.ServerHealthState
import com.example.domain.model.VideoSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class PlayerUiState(
    val episodeNumber: Int,
    val displayTitle: String = "",
    val displayPosterUrl: String = "",
    val displayCategoryId: Int = 1,
    val episodes: List<EpisodeItem> = emptyList(),
    val isLoadingSources: Boolean = true,
    val isProbingServers: Boolean = false,
    val sources: EpisodeSources? = null,
    val selectedAudio: AudioTrackType = AudioTrackType.SUB,
    val preparedServers: List<PreparedServerEntry> = emptyList(),
    val selectedSource: VideoSource? = null,
    val resolvedPlayback: ResolvedPlayback? = null,
    val presentationMode: PlayerPresentationMode = PlayerPresentationMode.IFRAME_WITH_HUD,
    val capturedNativeCandidate: CapturedStreamCandidate? = null,
    val useDirectIframeTouch: Boolean = false,
    val failoverNotice: String? = null,
    val savedPositionMs: Long = 0L,
    val shouldAutoPlayOnLoad: Boolean = true,
    val seekSeconds: Int = 10,
    val autoPlayNext: Boolean = true,
    val errorMessage: String? = null,
)

class PlayerViewModel(
    private val slug: String,
    initialEpisode: Int,
    previewTitle: String?,
    previewPosterUrl: String?,
    initialCategoryId: Int,
    val repository: AnimeRepository,
) : ViewModel() {

    @Volatile
    private var resolvedAnimeTitle: String = previewTitle?.trim().takeUnless { it.isNullOrEmpty() }
        ?: com.example.ui.navigation.PlayerRoute.humanizedSlugTitle(slug)

    @Volatile
    private var resolvedPosterUrl: String = previewPosterUrl?.trim().orEmpty()

    @Volatile
    private var resolvedCategoryId: Int = initialCategoryId.takeIf { it > 0 } ?: 1

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            episodeNumber = initialEpisode,
            displayTitle = resolvedAnimeTitle,
            displayPosterUrl = resolvedPosterUrl,
            displayCategoryId = resolvedCategoryId,
        ),
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val failedUrlsThisSession: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val probedCapturedUrlsThisSession: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val inMemoryEpisodePositions: ConcurrentHashMap<Int, Long> = ConcurrentHashMap()
    private val inMemoryEpisodeDurations: ConcurrentHashMap<Int, Long> = ConcurrentHashMap()
    private var preferredServerName: String = "HLS"
    private var prewarmedNextEpisode: Int? = null
    private var prewarmedAlternateAudioForEpisode: Int? = null
    private var embedActiveAccumulatedMs: Long = 0L
    private var activePlaybackAccumulatedMs: Long = 0L
    private var probeJob: Job? = null
    private var captureVerifyJob: Job? = null

    private val telemetryLock = Any()
    private var activeSessionId: Long? = null
    private var activeSessionStartMs: Long = 0L
    private var activeSessionWatchedMs: Long = 0L
    private var activeSessionSpeed: Float = 1.0f
    private var activeSessionEpisode: Int = initialEpisode
    private var lastTelemetryFlushMs: Long = 0L
    private var inFlightInsertToken: Long? = null
    private var nextInsertToken: Long = 0L

    init {
        loadEpisode(initialEpisode)
        loadEpisodesList()
    }

    private fun loadEpisodesList() {
        viewModelScope.launch {
            val detail = runCatching { repository.fetchAnimeDetail(slug) }.getOrNull()
            if (detail != null) {
                if (detail.title.isNotBlank()) resolvedAnimeTitle = detail.title
                if (detail.posterUrl.isNotBlank()) resolvedPosterUrl = detail.posterUrl
                if (detail.categoryId > 0) resolvedCategoryId = detail.categoryId
                _uiState.update {
                    it.copy(
                        displayTitle = resolvedAnimeTitle,
                        displayPosterUrl = resolvedPosterUrl,
                        displayCategoryId = resolvedCategoryId,
                        episodes = if (detail.episodes.isNotEmpty()) detail.episodes else it.episodes,
                    )
                }
            }
        }
    }

    fun loadEpisode(episodeNumber: Int, bypassCache: Boolean = false) {
        flushTelemetry(resetSegment = true)
        probeJob?.cancel()
        captureVerifyJob?.cancel()
        repository.cancelPendingVideoPreloads()
        repository.setActivePlaybackUrl(null)
        failedUrlsThisSession.clear()
        probedCapturedUrlsThisSession.clear()
        prewarmedNextEpisode = null
        prewarmedAlternateAudioForEpisode = null
        embedActiveAccumulatedMs = 0L
        activePlaybackAccumulatedMs = 0L
        synchronized(telemetryLock) {
            activeSessionEpisode = episodeNumber
        }

        probeJob = viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            preferredServerName = settings.preferredServer
            val dbSavedPos = repository.getSavedPositionMs(slug, episodeNumber)
            val memSavedPos = inMemoryEpisodePositions[episodeNumber] ?: 0L
            val savedPos = if (memSavedPos > 0L) memSavedPos else dbSavedPos
            if (savedPos > 0L) {
                inMemoryEpisodePositions[episodeNumber] = savedPos
            }

            if (!bypassCache) {
                val cachedSources = repository.getCachedEpisodeSources(slug, episodeNumber)
                if (cachedSources != null) {
                    val audio = resolvePreferredAudio(cachedSources, settings.preferredAudio)
                    val cachedPrepared = repository.getCachedPreparedServers(
                        slug = slug,
                        episodeNumber = episodeNumber,
                        audio = audio,
                        preferredServer = settings.preferredServer,
                    )
                    val instantPlayable = cachedPrepared?.let {
                        pickBestPlayable(it, settings.preferredServer, allowLastResortNow = true)
                    }
                    if (cachedPrepared != null && instantPlayable != null) {
                        repository.setActivePlaybackUrl(
                            (instantPlayable.playback as? ResolvedPlayback.DirectStream)?.streamUrl,
                        )
                        _uiState.update {
                            it.copy(
                                episodeNumber = episodeNumber,
                                isLoadingSources = false,
                                isProbingServers = false,
                                sources = cachedSources,
                                selectedAudio = audio,
                                preparedServers = cachedPrepared,
                                selectedSource = instantPlayable.source,
                                resolvedPlayback = instantPlayable.playback,
                                presentationMode = defaultModeFor(instantPlayable.playback),
                                capturedNativeCandidate = null,
                                useDirectIframeTouch = false,
                                failoverNotice = null,
                                savedPositionMs = savedPos,
                                shouldAutoPlayOnLoad = true,
                                seekSeconds = settings.seekSeconds,
                                autoPlayNext = settings.autoPlayNext,
                                errorMessage = null,
                            )
                        }
                        return@launch
                    }
                }
            }

            _uiState.update {
                it.copy(
                    episodeNumber = episodeNumber,
                    isLoadingSources = true,
                    isProbingServers = false,
                    preparedServers = emptyList(),
                    resolvedPlayback = null,
                    selectedSource = null,
                    presentationMode = PlayerPresentationMode.IFRAME_WITH_HUD,
                    capturedNativeCandidate = null,
                    useDirectIframeTouch = false,
                    failoverNotice = null,
                    savedPositionMs = savedPos,
                    shouldAutoPlayOnLoad = true,
                    seekSeconds = settings.seekSeconds,
                    autoPlayNext = settings.autoPlayNext,
                    errorMessage = null,
                )
            }

            try {
                val epSources = repository.fetchEpisodeSources(slug, episodeNumber, bypassCache = bypassCache)
                val audio = resolvePreferredAudio(epSources, settings.preferredAudio)
                val embeds = epSources.embedsFor(audio)
                if (embeds.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoadingSources = false,
                            sources = epSources,
                            selectedAudio = audio,
                            errorMessage = "No se encontraron servidores disponibles para este episodio.",
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        isLoadingSources = false,
                        isProbingServers = true,
                        sources = epSources,
                        selectedAudio = audio,
                    )
                }

                prepareAudioServers(
                    episodeNumber = episodeNumber,
                    audio = audio,
                    embeds = embeds,
                    bypassCache = bypassCache,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (err: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoadingSources = false,
                        isProbingServers = false,
                        errorMessage = err.message ?: "Error al extraer fuentes del episodio.",
                    )
                }
            }
        }
    }

    private fun resolvePreferredAudio(
        epSources: EpisodeSources,
        preferredAudio: AudioTrackType,
    ): AudioTrackType = when {
        epSources.embedsFor(preferredAudio).isNotEmpty() -> preferredAudio
        epSources.subEmbeds.isNotEmpty() -> AudioTrackType.SUB
        else -> AudioTrackType.DUB
    }

    fun selectAudio(audio: AudioTrackType, currentPositionMs: Long = 0L) {
        val state = _uiState.value
        if (state.selectedAudio == audio && (state.resolvedPlayback != null || state.isProbingServers)) return
        val epSources = state.sources ?: return
        val embeds = epSources.embedsFor(audio)
        if (embeds.isEmpty()) return
        probeJob?.cancel()
        captureVerifyJob?.cancel()
        repository.cancelPendingVideoPreloads()
        repository.setActivePlaybackUrl(null)
        failedUrlsThisSession.clear()
        probedCapturedUrlsThisSession.clear()
        embedActiveAccumulatedMs = 0L
        activePlaybackAccumulatedMs = 0L
        val preservedPos = resolvePreservedPosition(state.episodeNumber, currentPositionMs)

        val cachedPrepared = repository.getCachedPreparedServers(
            slug = slug,
            episodeNumber = state.episodeNumber,
            audio = audio,
            preferredServer = preferredServerName,
        )
        val instantPlayable = cachedPrepared?.let {
            pickBestPlayable(it, preferredServerName, allowLastResortNow = true)
        }
        if (cachedPrepared != null && instantPlayable != null) {
            repository.setActivePlaybackUrl(
                (instantPlayable.playback as? ResolvedPlayback.DirectStream)?.streamUrl,
            )
            _uiState.update {
                it.copy(
                    selectedAudio = audio,
                    isProbingServers = false,
                    preparedServers = cachedPrepared,
                    selectedSource = instantPlayable.source,
                    resolvedPlayback = instantPlayable.playback,
                    presentationMode = defaultModeFor(instantPlayable.playback),
                    capturedNativeCandidate = null,
                    useDirectIframeTouch = false,
                    savedPositionMs = preservedPos,
                    failoverNotice = null,
                    errorMessage = null,
                )
            }
            return
        }

        probeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedAudio = audio,
                    isProbingServers = true,
                    resolvedPlayback = null,
                    selectedSource = null,
                    presentationMode = PlayerPresentationMode.IFRAME_WITH_HUD,
                    capturedNativeCandidate = null,
                    useDirectIframeTouch = false,
                    savedPositionMs = preservedPos,
                    failoverNotice = null,
                    errorMessage = null,
                )
            }
            prepareAudioServers(
                episodeNumber = state.episodeNumber,
                audio = audio,
                embeds = embeds,
                bypassCache = false,
            )
        }
    }

    private suspend fun prepareAudioServers(
        episodeNumber: Int,
        audio: AudioTrackType,
        embeds: List<VideoSource>,
        bypassCache: Boolean,
        attemptedTracks: Set<AudioTrackType> = setOf(audio),
    ) {
        val finalList = repository.prepareServersParallel(
            slug = slug,
            episodeNumber = episodeNumber,
            audio = audio,
            sources = embeds,
            bypassCache = bypassCache,
        ) { progressive ->
            val bestPlayable = pickBestPlayable(
                entries = progressive,
                preferredServer = preferredServerName,
                allowLastResortNow = false,
            )

            _uiState.update { st ->
                if (st.resolvedPlayback == null && bestPlayable != null) {
                    repository.setActivePlaybackUrl(
                        (bestPlayable.playback as? ResolvedPlayback.DirectStream)?.streamUrl,
                    )
                    st.copy(
                        preparedServers = progressive,
                        selectedSource = bestPlayable.source,
                        resolvedPlayback = bestPlayable.playback,
                        presentationMode = defaultModeFor(bestPlayable.playback),
                    )
                } else {
                    st.copy(preparedServers = progressive)
                }
            }
        }

        val current = _uiState.value
        if (current.resolvedPlayback == null) {
            val best = pickBestPlayable(
                entries = finalList,
                preferredServer = preferredServerName,
                allowLastResortNow = true,
            ) ?: ServerPriority.sortPreparedEntries(
                entries = finalList.filter { it.playback != null && it.source.url !in failedUrlsThisSession },
                preferredServer = preferredServerName,
            ).firstOrNull()
            if (best != null) {
                repository.setActivePlaybackUrl(
                    (best.playback as? ResolvedPlayback.DirectStream)?.streamUrl,
                )
                _uiState.update {
                    it.copy(
                        isProbingServers = false,
                        preparedServers = finalList,
                        selectedSource = best.source,
                        resolvedPlayback = best.playback,
                        presentationMode = defaultModeFor(best.playback),
                        errorMessage = null,
                    )
                }
            } else {
                val altAudio = if (audio == AudioTrackType.SUB) AudioTrackType.DUB else AudioTrackType.SUB
                val altEmbeds = current.sources?.embedsFor(altAudio).orEmpty()
                if (altAudio !in attemptedTracks && altEmbeds.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            selectedAudio = altAudio,
                            failoverNotice = "Servidores ${audio.name} caídos; probando ${altAudio.name}…",
                        )
                    }
                    prepareAudioServers(
                        episodeNumber = episodeNumber,
                        audio = altAudio,
                        embeds = altEmbeds,
                        bypassCache = false,
                        attemptedTracks = attemptedTracks + altAudio,
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            isProbingServers = false,
                            preparedServers = finalList,
                            errorMessage = "No hay servidores disponibles para este episodio.",
                        )
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    isProbingServers = false,
                    preparedServers = finalList,
                )
            }
        }
    }

    private fun pickBestPlayable(
        entries: List<PreparedServerEntry>,
        preferredServer: String,
        allowLastResortNow: Boolean,
    ): PreparedServerEntry? {
        val candidates = entries.filter {
            it.isPlayable && it.source.url !in failedUrlsThisSession
        }
        if (candidates.isEmpty()) return null

        val primaryCandidates = candidates.filterNot { ServerPriority.isLastResortServer(it.source) }
        if (primaryCandidates.isNotEmpty()) {
            val bestPrimary = ServerPriority.sortPreparedEntries(primaryCandidates, preferredServer).first()
            val waitingHigherPrimary = !allowLastResortNow &&
                bestPrimary.healthState != ServerHealthState.READY &&
                ServerPriority.serverRank(bestPrimary.source) > 2 &&
                !bestPrimary.source.server.equals(preferredServer, ignoreCase = true) &&
                entries.any { entry ->
                    entry.healthState == ServerHealthState.PROBING &&
                        !ServerPriority.isLastResortServer(entry.source) &&
                        (entry.source.server.equals(preferredServer, ignoreCase = true) ||
                            ServerPriority.serverRank(entry.source) < ServerPriority.serverRank(bestPrimary.source))
                }
            return if (waitingHigherPrimary) null else bestPrimary
        }

        // UPNShare es siempre última opción: nunca se auto-selecciona mientras queden servidores primarios sondeando
        val primaryStillProbing = entries.any {
            !ServerPriority.isLastResortServer(it.source) && it.healthState == ServerHealthState.PROBING
        }
        if (!allowLastResortNow && primaryStillProbing) {
            return null
        }

        return ServerPriority.sortPreparedEntries(candidates, preferredServer).firstOrNull()
    }

    fun setPlaybackIntent(isPlaying: Boolean) {
        _uiState.update { it.copy(shouldAutoPlayOnLoad = isPlaying) }
    }

    fun selectPreparedServer(entry: PreparedServerEntry, currentPositionMs: Long = 0L) {
        val playback = entry.playback ?: return
        captureVerifyJob?.cancel()
        repository.cancelPendingVideoPreloads()
        failedUrlsThisSession.remove(entry.source.url)
        embedActiveAccumulatedMs = 0L
        activePlaybackAccumulatedMs = 0L
        repository.setActivePlaybackUrl(
            (playback as? ResolvedPlayback.DirectStream)?.streamUrl,
        )
        val preservedPos = resolvePreservedPosition(_uiState.value.episodeNumber, currentPositionMs)
        _uiState.update {
            it.copy(
                selectedSource = entry.source,
                resolvedPlayback = playback,
                presentationMode = defaultModeFor(playback),
                capturedNativeCandidate = null,
                useDirectIframeTouch = false,
                savedPositionMs = preservedPos,
                failoverNotice = null,
                errorMessage = null,
            )
        }
    }

    fun onPassiveStreamDetected(observed: WebEmbedStreamObserver.ObservedMediaRequest) {
        val state = _uiState.value
        val activeSource = state.selectedSource ?: return
        if (state.resolvedPlayback !is ResolvedPlayback.WebEmbed) return
        if (observed.streamUrl in failedUrlsThisSession) return
        if (!probedCapturedUrlsThisSession.add(observed.streamUrl)) return

        captureVerifyJob?.cancel()
        captureVerifyJob = viewModelScope.launch {
            val probe = repository.httpClient.probeUrl(
                url = observed.streamUrl,
                headers = observed.headers,
                useRangeHeader = true,
            )
            if (probe.isReachable) {
                val resolvedUrl = probe.finalUrl.ifBlank { observed.streamUrl }
                // No precargamos segmentos mientras el WebView reproduce activamente para evitar doble consumo
                val latest = _uiState.value
                if (latest.selectedSource?.url == activeSource.url &&
                    latest.resolvedPlayback is ResolvedPlayback.WebEmbed
                ) {
                    val candidate = CapturedStreamCandidate(
                        streamUrl = resolvedUrl,
                        isHls = observed.isHls,
                        headers = observed.headers,
                        source = activeSource,
                    )
                    _uiState.update { it.copy(capturedNativeCandidate = candidate) }
                }
            }
        }
    }

    fun switchToCapturedNative(currentPositionMs: Long) {
        val state = _uiState.value
        val candidate = state.capturedNativeCandidate ?: return
        repository.cancelPendingVideoPreloads()
        repository.setActivePlaybackUrl(candidate.streamUrl)
        val preservedPos = resolvePreservedPosition(state.episodeNumber, currentPositionMs)
        _uiState.update {
            it.copy(
                presentationMode = PlayerPresentationMode.NATIVE_WITH_HUD,
                savedPositionMs = preservedPos,
                useDirectIframeTouch = false,
            )
        }
    }

    fun returnToIframeMode(currentPositionMs: Long) {
        val state = _uiState.value
        if (state.resolvedPlayback !is ResolvedPlayback.WebEmbed) return
        repository.setActivePlaybackUrl(null)
        val preservedPos = resolvePreservedPosition(state.episodeNumber, currentPositionMs)
        _uiState.update {
            it.copy(
                presentationMode = PlayerPresentationMode.IFRAME_WITH_HUD,
                savedPositionMs = preservedPos,
            )
        }
    }

    fun toggleDirectIframeTouch() {
        _uiState.update { it.copy(useDirectIframeTouch = !it.useDirectIframeTouch) }
    }

    fun onActivePlaybackFailed(
        reason: String,
        statusCode: Int = 404,
        currentPositionMs: Long = 0L,
        expectedSourceUrl: String? = null,
    ) {
        val state = _uiState.value
        // Evita que un error o timeout tardío de un servidor anterior derribe al servidor recién elegido
        if (expectedSourceUrl != null && state.selectedSource?.url != expectedSourceUrl) {
            return
        }
        val preservedPos = resolvePreservedPosition(state.episodeNumber, currentPositionMs)
        val activeCandidate = state.capturedNativeCandidate
        if (state.presentationMode == PlayerPresentationMode.NATIVE_WITH_HUD &&
            state.resolvedPlayback is ResolvedPlayback.WebEmbed &&
            activeCandidate != null
        ) {
            failedUrlsThisSession.add(activeCandidate.streamUrl)
            repository.setActivePlaybackUrl(null)
            _uiState.update {
                it.copy(
                    presentationMode = PlayerPresentationMode.IFRAME_WITH_HUD,
                    capturedNativeCandidate = null,
                    savedPositionMs = preservedPos,
                    failoverNotice = "Flujo nativo expiró → continuando en Iframe",
                    errorMessage = null,
                )
            }
            return
        }

        // Si el iframe falló/timeout pero ya se había capturado un stream nativo válido, conmutar a Nativo primero
        if (state.presentationMode == PlayerPresentationMode.IFRAME_WITH_HUD &&
            state.resolvedPlayback is ResolvedPlayback.WebEmbed &&
            activeCandidate != null &&
            activeCandidate.streamUrl !in failedUrlsThisSession
        ) {
            repository.cancelPendingVideoPreloads()
            repository.setActivePlaybackUrl(activeCandidate.streamUrl)
            _uiState.update {
                it.copy(
                    presentationMode = PlayerPresentationMode.NATIVE_WITH_HUD,
                    savedPositionMs = preservedPos,
                    useDirectIframeTouch = false,
                    failoverNotice = "Iframe sin respuesta → cambiado a Reproductor Nativo",
                    errorMessage = null,
                )
            }
            return
        }

        val failed = state.selectedSource ?: return
        failedUrlsThisSession.add(failed.url)

        val invalidateInCache = statusCode == 404 || statusCode == 410
        val isSoftTimeout = statusCode == 408 && !invalidateInCache
        val updatedList = state.preparedServers.map { entry ->
            if (entry.source.url == failed.url) {
                if (isSoftTimeout) {
                    val keptState = if (entry.playback is ResolvedPlayback.DirectStream) {
                        ServerHealthState.READY
                    } else {
                        ServerHealthState.EMBED_READY
                    }
                    entry.copy(
                        healthState = if (entry.playback != null) keptState else ServerHealthState.UNHEALTHY,
                        statusCode = statusCode,
                        healthScore = (entry.healthScore * 0.6f).coerceAtLeast(0.15f),
                        diagnosticNote = "Lento / tiempo agotado ($reason)",
                    )
                } else {
                    entry.copy(
                        playback = null,
                        healthState = ServerHealthState.UNHEALTHY,
                        statusCode = statusCode,
                        healthScore = 0f,
                        diagnosticNote = reason,
                    )
                }
            } else {
                entry
            }
        }

        val nextHealthy = pickBestPlayable(
            entries = updatedList,
            preferredServer = preferredServerName,
            allowLastResortNow = true,
        )
        if (nextHealthy != null) {
            repository.cancelPendingVideoPreloads()
            repository.setActivePlaybackUrl(
                (nextHealthy.playback as? ResolvedPlayback.DirectStream)?.streamUrl,
            )
            embedActiveAccumulatedMs = 0L
            activePlaybackAccumulatedMs = 0L
            _uiState.update {
                it.copy(
                    preparedServers = updatedList,
                    selectedSource = nextHealthy.source,
                    resolvedPlayback = nextHealthy.playback,
                    presentationMode = defaultModeFor(nextHealthy.playback),
                    capturedNativeCandidate = null,
                    useDirectIframeTouch = false,
                    savedPositionMs = preservedPos,
                    failoverNotice = "${failed.server} falló → cambiado a ${nextHealthy.source.server}",
                    errorMessage = null,
                )
            }
        } else {
            repository.setActivePlaybackUrl(null)
            _uiState.update {
                it.copy(
                    preparedServers = updatedList,
                    resolvedPlayback = null,
                    capturedNativeCandidate = null,
                    savedPositionMs = preservedPos,
                    failoverNotice = null,
                    errorMessage = "Los servidores disponibles para este episodio fallaron ($reason).",
                )
            }
        }

        viewModelScope.launch {
            repository.reportServerFailure(
                slug = slug,
                episodeNumber = state.episodeNumber,
                audio = state.selectedAudio,
                source = failed,
                statusCode = statusCode,
                reason = reason,
                invalidatePlaybackInCache = invalidateInCache,
            )
        }
    }

    private fun defaultModeFor(playback: ResolvedPlayback?): PlayerPresentationMode =
        if (playback is ResolvedPlayback.DirectStream) {
            PlayerPresentationMode.NATIVE_WITH_HUD
        } else {
            PlayerPresentationMode.IFRAME_WITH_HUD
        }

    fun onPlaybackStarted(source: VideoSource) {
        viewModelScope.launch {
            repository.reportServerSuccess(source)
        }
    }

    private fun maybePrewarmAlternateAudio() {
        val state = _uiState.value
        val currentEp = state.episodeNumber
        val currentAudio = state.selectedAudio
        if (prewarmedAlternateAudioForEpisode == currentEp) return
        val altAudio = if (currentAudio == AudioTrackType.SUB) AudioTrackType.DUB else AudioTrackType.SUB
        if (state.sources?.embedsFor(altAudio)?.isNotEmpty() == true) {
            prewarmedAlternateAudioForEpisode = currentEp
            viewModelScope.launch {
                repository.prewarmAlternateAudioSilently(slug, currentEp, currentAudio)
            }
        }
    }

    fun dismissFailoverNotice() {
        _uiState.update { it.copy(failoverNotice = null) }
    }

    fun checkPrewarmNextEpisode(positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        val nextEp = _uiState.value.episodeNumber + 1
        if (prewarmedNextEpisode == nextEp) return
        if (positionMs >= (durationMs * 0.75f)) {
            triggerPrewarmNextEpisode(nextEp)
        }
    }

    fun onEmbedActiveTick(deltaMs: Long, playbackSpeed: Float = 1.0f) {
        onActivePlaybackTick(deltaMs, playbackSpeed)
        if (deltaMs in 1L..10_000L) {
            embedActiveAccumulatedMs += deltaMs
            if (embedActiveAccumulatedMs >= 180_000L) {
                val nextEp = _uiState.value.episodeNumber + 1
                if (prewarmedNextEpisode != nextEp) {
                    triggerPrewarmNextEpisode(nextEp)
                }
            }
        }
    }

    private fun triggerPrewarmNextEpisode(nextEp: Int) {
        prewarmedNextEpisode = nextEp
        val audio = _uiState.value.selectedAudio
        viewModelScope.launch {
            repository.prewarmNextEpisodeSilently(slug, nextEp, audio)
        }
    }

    fun onActivePlaybackTick(deltaMs: Long, playbackSpeed: Float) {
        if (deltaMs <= 0L || deltaMs > 10_000L) return
        activePlaybackAccumulatedMs += deltaMs
        if (activePlaybackAccumulatedMs >= 90_000L) {
            maybePrewarmAlternateAudio()
        }
        val currentEp = _uiState.value.episodeNumber
        val now = System.currentTimeMillis()
        var pendingFlushSnapshot: TelemetryFlushSnapshot? = null
        var periodicFlushSnapshot: TelemetryFlushSnapshot? = null

        synchronized(telemetryLock) {
            if (activeSessionEpisode != currentEp || (activeSessionWatchedMs > 0L && kotlin.math.abs(activeSessionSpeed - playbackSpeed) > 0.01f)) {
                pendingFlushSnapshot = captureTelemetrySnapshotLocked(now, resetAfter = true)
                activeSessionEpisode = currentEp
            }

            if (activeSessionStartMs == 0L) {
                activeSessionStartMs = now
                activeSessionSpeed = playbackSpeed
                lastTelemetryFlushMs = now
            }

            activeSessionWatchedMs += deltaMs
            activeSessionSpeed = playbackSpeed

            if (activeSessionWatchedMs >= 1_000L && (now - lastTelemetryFlushMs) >= 10_000L && inFlightInsertToken == null) {
                lastTelemetryFlushMs = now
                periodicFlushSnapshot = captureTelemetrySnapshotLocked(now, resetAfter = false)
            }
        }

        pendingFlushSnapshot?.let { dispatchTelemetrySnapshot(it) }
        periodicFlushSnapshot?.let { dispatchTelemetrySnapshot(it) }
    }

    fun flushTelemetry(resetSegment: Boolean = false) {
        val now = System.currentTimeMillis()
        val snapshot = synchronized(telemetryLock) {
            captureTelemetrySnapshotLocked(now, resetAfter = resetSegment)
        }
        snapshot?.let { dispatchTelemetrySnapshot(it) }
    }

    private data class TelemetryFlushSnapshot(
        val episode: Int,
        val sessionId: Long?,
        val startMs: Long,
        val endedAtMs: Long,
        val watchedMs: Long,
        val speed: Float,
        val resetAfter: Boolean,
        val insertToken: Long?,
    )

    private fun captureTelemetrySnapshotLocked(
        now: Long,
        resetAfter: Boolean,
    ): TelemetryFlushSnapshot? {
        val watchedMs = activeSessionWatchedMs
        val startMs = activeSessionStartMs
        val sessionId = activeSessionId
        val speed = activeSessionSpeed
        val ep = activeSessionEpisode

        if (watchedMs < 1_000L || startMs <= 0L) {
            if (resetAfter) {
                activeSessionId = null
                activeSessionStartMs = 0L
                activeSessionWatchedMs = 0L
                lastTelemetryFlushMs = 0L
                inFlightInsertToken = null
            }
            return null
        }

        lastTelemetryFlushMs = now
        val token = if (sessionId == null) {
            val generated = ++nextInsertToken
            if (!resetAfter) {
                inFlightInsertToken = generated
            }
            generated
        } else {
            null
        }
        if (resetAfter) {
            activeSessionId = null
            activeSessionStartMs = 0L
            activeSessionWatchedMs = 0L
            lastTelemetryFlushMs = 0L
            inFlightInsertToken = null
        }
        return TelemetryFlushSnapshot(
            episode = ep,
            sessionId = sessionId,
            startMs = startMs,
            endedAtMs = now,
            watchedMs = watchedMs,
            speed = speed,
            resetAfter = resetAfter,
            insertToken = token,
        )
    }

    private fun dispatchTelemetrySnapshot(snapshot: TelemetryFlushSnapshot) {
        repository.flushPlaybackSessionAsync(
            existingSessionId = snapshot.sessionId,
            slug = slug,
            animeTitle = resolvedAnimeTitle,
            posterUrl = resolvedPosterUrl,
            categoryId = resolvedCategoryId,
            episodeNumber = snapshot.episode,
            startedAtMs = snapshot.startMs,
            endedAtMs = snapshot.endedAtMs,
            watchedDurationMs = snapshot.watchedMs,
            playbackSpeed = snapshot.speed,
            syncToCloud = snapshot.resetAfter,
            onComplete = { insertedId ->
                synchronized(telemetryLock) {
                    if (snapshot.insertToken != null && inFlightInsertToken == snapshot.insertToken) {
                        inFlightInsertToken = null
                    }
                    if (!snapshot.resetAfter &&
                        insertedId != null &&
                        insertedId > 0L &&
                        activeSessionStartMs == snapshot.startMs
                    ) {
                        activeSessionId = insertedId
                    }
                }
            },
        )
    }

    private fun resolvePreservedPosition(episodeNumber: Int, reportedPositionMs: Long): Long {
        val memPos = inMemoryEpisodePositions[episodeNumber] ?: 0L
        val statePos = _uiState.value.savedPositionMs
        return when {
            reportedPositionMs > 3_000L -> reportedPositionMs
            memPos > 3_000L -> memPos
            statePos > 3_000L -> statePos
            else -> maxOf(reportedPositionMs, memPos, statePos).coerceAtLeast(0L)
        }
    }

    fun onLivePositionChanged(
        positionMs: Long,
        durationMs: Long = 0L,
        episodeNumber: Int = _uiState.value.episodeNumber,
    ) {
        if (durationMs > 0L) {
            inMemoryEpisodeDurations[episodeNumber] = durationMs
        }
        val safePos = positionMs.coerceAtLeast(0L)
        val prevMem = inMemoryEpisodePositions[episodeNumber]
            ?: if (_uiState.value.episodeNumber == episodeNumber) _uiState.value.savedPositionMs else 0L
        // Evita que un reporte inicial de 0ms antes de completar el seek borre la posición real
        if (safePos <= 2_000L && prevMem > 5_000L) {
            return
        }
        if (safePos > 0L) {
            inMemoryEpisodePositions[episodeNumber] = safePos
        }
    }

    fun onExplicitSeek(
        positionMs: Long,
        durationMs: Long = 0L,
        episodeNumber: Int = _uiState.value.episodeNumber,
    ) {
        val safePos = positionMs.coerceAtLeast(0L)
        val effectiveDur = if (durationMs > 0L) {
            inMemoryEpisodeDurations[episodeNumber] = durationMs
            durationMs
        } else {
            inMemoryEpisodeDurations[episodeNumber] ?: 0L
        }
        inMemoryEpisodePositions[episodeNumber] = safePos
        _uiState.update { st ->
            if (st.episodeNumber == episodeNumber) st.copy(savedPositionMs = safePos) else st
        }
        persistProgress(
            positionMs = safePos,
            durationMs = effectiveDur,
            allowResetToStart = true,
            episodeNumber = episodeNumber,
        )
    }

    fun persistProgress(
        positionMs: Long,
        durationMs: Long,
        allowResetToStart: Boolean = false,
        episodeNumber: Int = _uiState.value.episodeNumber,
    ) {
        val safePos = positionMs.coerceAtLeast(0L)
        if (!allowResetToStart) {
            if (safePos <= 0L) return
            val knownPos = inMemoryEpisodePositions[episodeNumber]
                ?: if (_uiState.value.episodeNumber == episodeNumber) _uiState.value.savedPositionMs else 0L
            // Protege contra sobrescribir una posición válida (>5s) con un arranque temprano (<=2s)
            if (safePos <= 2_000L && knownPos > 5_000L) return
        }
        val effectiveDur = if (durationMs > 0L) {
            inMemoryEpisodeDurations[episodeNumber] = durationMs
            durationMs
        } else {
            inMemoryEpisodeDurations[episodeNumber] ?: 0L
        }
        inMemoryEpisodePositions[episodeNumber] = safePos
        repository.saveWatchProgressAsync(
            slug = slug,
            animeTitle = resolvedAnimeTitle,
            posterUrl = resolvedPosterUrl,
            categoryId = resolvedCategoryId,
            episodeNumber = episodeNumber,
            positionMs = safePos,
            durationMs = effectiveDur,
        )
    }

    override fun onCleared() {
        repository.setPlaybackSessionActive(false)
        repository.setActivePlaybackUrl(null)
        repository.cancelPendingVideoPreloads()
        val ep = _uiState.value.episodeNumber
        val lastPos = inMemoryEpisodePositions[ep] ?: _uiState.value.savedPositionMs
        val lastDur = inMemoryEpisodeDurations[ep] ?: 0L
        if (lastPos > 1_000L) {
            persistProgress(lastPos, lastDur, episodeNumber = ep)
        }
        flushTelemetry(resetSegment = true)
        super.onCleared()
    }

    companion object {
        fun factory(
            slug: String,
            episodeNumber: Int,
            previewTitle: String?,
            previewPosterUrl: String?,
            initialCategoryId: Int,
            repository: AnimeRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlayerViewModel(
                    slug = slug,
                    initialEpisode = episodeNumber,
                    previewTitle = previewTitle,
                    previewPosterUrl = previewPosterUrl,
                    initialCategoryId = initialCategoryId,
                    repository = repository,
                ) as T
            }
        }
    }
}

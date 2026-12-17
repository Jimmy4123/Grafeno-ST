package com.example.data.remote.firebase

import com.example.core.concurrency.AppDispatchers
import com.example.data.local.KoriDao
import com.example.data.local.PlaybackSessionEntity
import com.example.data.local.SavedAnimeEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WatchHistoryEntity
import com.example.domain.model.MediaSourceType
import com.example.domain.model.ProfileArtworkCatalog
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.WatchStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface CloudSyncState {
    data object Idle : CloudSyncState
    data object Syncing : CloudSyncState
    data class Synced(val lastSyncedAtMs: Long, val syncedItemsCount: Int) : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

class FirestoreSyncCoordinator(
    private val firestoreRepo: FirestoreSyncRepository,
    private val dao: KoriDao,
    private val preferences: UserPreferencesRepository,
    private val auth: FirebaseAuth = Firebase.auth,
    private val communityRepo: CommunityProfileRepository? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + AppDispatchers.io)
    private val sessionMutex = Mutex()

    private val _syncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Idle)
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    private var activeUid: String? = null
    private var listenerJobs: List<Job> = emptyList()
    private var knownRemoteSavedSlugs: Set<String> = emptySet()
    private var knownRemoteHistoryKeys: Set<String> = emptySet()

    suspend fun startSession(user: FirebaseUser) {
        val uid = user.uid
        if (uid.isBlank()) return

        sessionMutex.withLock {
            if (activeUid == uid && listenerJobs.any { it.isActive }) {
                return
            }
            stopListenersLocked()
            activeUid = uid
            _syncState.value = CloudSyncState.Syncing

            try {
                val previousUid = preferences.getLastSyncedUid()
                val sameOrFirstAccount = previousUid == null || previousUid == uid
                if (!sameOrFirstAccount) {
                    dao.clearSavedAnime()
                    dao.clearWatchHistory()
                    dao.clearPlaybackSessions()
                }
                preferences.setLastSyncedUid(uid)

                performInitialMerge(user = user, pushLocalData = sameOrFirstAccount)
                attachRealtimeListenersLocked(uid)

                val savedCount = dao.observeSavedAnime().first().size
                _syncState.value = CloudSyncState.Synced(
                    lastSyncedAtMs = System.currentTimeMillis(),
                    syncedItemsCount = savedCount,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(
                    e.localizedMessage ?: "No se pudo sincronizar con la nube.",
                )
            }
        }
    }

    suspend fun syncNow() {
        val user = auth.currentUser ?: return
        sessionMutex.withLock {
            _syncState.value = CloudSyncState.Syncing
            try {
                performInitialMerge(user = user, pushLocalData = true)
                val savedCount = dao.observeSavedAnime().first().size
                _syncState.value = CloudSyncState.Synced(
                    lastSyncedAtMs = System.currentTimeMillis(),
                    syncedItemsCount = savedCount,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _syncState.value = CloudSyncState.Error(
                    e.localizedMessage ?: "Error al sincronizar.",
                )
            }
        }
    }

    suspend fun prepareForSignOut() {
        sessionMutex.withLock {
            stopListenersLocked()
            activeUid = null
            knownRemoteSavedSlugs = emptySet()
            knownRemoteHistoryKeys = emptySet()
            preferences.setLastSyncedUid(null)
            dao.clearSavedAnime()
            dao.clearWatchHistory()
            dao.clearPlaybackSessions()
            _syncState.value = CloudSyncState.Idle
        }
    }

    suspend fun stopSessionListeners() {
        sessionMutex.withLock {
            stopListenersLocked()
            activeUid = null
        }
    }

    private suspend fun stopListenersLocked() {
        listenerJobs.forEach { job ->
            runCatching { job.cancelAndJoin() }
        }
        listenerJobs = emptyList()
    }

    private suspend fun performInitialMerge(user: FirebaseUser, pushLocalData: Boolean) {
        val uid = user.uid

        // 1. User profile & preferences
        val remoteProfile = firestoreRepo.getUserProfile(uid).getOrThrow()
        val localSettings = preferences.settingsFlow.first()
        val localSettingsUpdatedAt = preferences.getSettingsUpdatedAtMs()
        if (remoteProfile == null) {
            firestoreRepo.upsertUserProfile(
                user = user,
                settings = localSettings,
                updatedAtMs = localSettingsUpdatedAt.coerceAtLeast(System.currentTimeMillis()),
            ).getOrThrow()
        } else if (remoteProfile.updatedAtMs > localSettingsUpdatedAt) {
            preferences.applyRemoteSettings(
                remote = remoteProfile.applyToSettings(localSettings),
                remoteUpdatedAtMs = remoteProfile.updatedAtMs,
            )
        } else if (pushLocalData && localSettingsUpdatedAt > remoteProfile.updatedAtMs) {
            firestoreRepo.upsertUserProfile(
                user = user,
                settings = localSettings,
                updatedAtMs = localSettingsUpdatedAt,
            ).getOrThrow()
        }

        // 2. Saved anime library
        val remoteSaved = firestoreRepo.getSavedAnimeList(uid).getOrThrow()
        val remoteSavedBySlug = remoteSaved.associateBy { it.slug }
        knownRemoteSavedSlugs = remoteSavedBySlug.keys
        val localSavedBySlug = dao.observeSavedAnime().first().associateBy { it.slug }

        remoteSaved.forEach { remote ->
            val local = localSavedBySlug[remote.slug]
            if (local == null || remote.updatedAtMs > local.updatedAt) {
                dao.upsertSavedAnime(remote.toRoomEntity())
            }
        }
        if (pushLocalData) {
            localSavedBySlug.values.forEach { local ->
                val remote = remoteSavedBySlug[local.slug]
                if (remote == null || local.updatedAt > remote.updatedAtMs) {
                    firestoreRepo.upsertSavedAnime(local)
                }
            }
        }

        // 3. Watch history
        val remoteHistory = firestoreRepo.getWatchHistoryList(uid).getOrThrow()
        val remoteHistoryByKey = remoteHistory.associateBy { it.entryKey }
        knownRemoteHistoryKeys = remoteHistoryByKey.keys
        val localHistoryByKey = dao.observeHistory().first().associateBy { it.key }

        remoteHistory.forEach { remote ->
            val local = localHistoryByKey[remote.entryKey]
            if (local == null || remote.watchedAtMs > local.watchedAt) {
                dao.upsertWatchHistory(remote.toRoomEntity())
            }
        }
        if (pushLocalData) {
            localHistoryByKey.values.forEach { local ->
                val remote = remoteHistoryByKey[local.key]
                if (remote == null || local.watchedAt > remote.watchedAtMs) {
                    firestoreRepo.upsertWatchHistory(local)
                }
            }
        }

        // 4. Playback sessions
        val remoteSessions = firestoreRepo.getPlaybackSessionsList(uid).getOrThrow()
        val localSessions = dao.observePlaybackSessions().first()
        val localBySignature = localSessions.associateBy {
            PlaybackSessionDoc.deterministicSessionKey(it.slug, it.episodeNumber, it.startedAtMs)
        }
        val remoteBySignature = remoteSessions.associateBy {
            PlaybackSessionDoc.deterministicSessionKey(it.slug, it.episodeNumber.toInt(), it.startedAtMs)
        }

        remoteSessions.forEach { remote ->
            val key = PlaybackSessionDoc.deterministicSessionKey(
                remote.slug,
                remote.episodeNumber.toInt(),
                remote.startedAtMs,
            )
            val local = localBySignature[key]
            if (local == null) {
                dao.insertPlaybackSession(remote.toRoomEntity())
            } else if (remote.watchedDurationMs > local.watchedDurationMs) {
                dao.updatePlaybackSession(
                    id = local.id,
                    endedAtMs = remote.endedAtMs,
                    watchedDurationMs = remote.watchedDurationMs,
                    playbackSpeed = remote.playbackSpeed.toFloat(),
                )
            }
        }
        if (pushLocalData) {
            localSessions.forEach { local ->
                val key = PlaybackSessionDoc.deterministicSessionKey(
                    local.slug,
                    local.episodeNumber,
                    local.startedAtMs,
                )
                val remote = remoteBySignature[key]
                if (remote == null || local.watchedDurationMs > remote.watchedDurationMs) {
                    firestoreRepo.upsertPlaybackSession(local)
                }
            }
        }

        // 5. Public community profile & public library mirror
        syncPublicProfileAndLibraryInternal(user)
    }

    private suspend fun syncPublicProfileAndLibraryInternal(user: FirebaseUser) {
        val repo = communityRepo ?: return
        runCatching {
            val saved = dao.observeSavedAnime().first()
            val historyCount = dao.observeHistory().first().size
            val watchingCount = saved.count { it.watchStatus == WatchStatus.WATCHING.name }
            val completedCount = saved.count { it.watchStatus == WatchStatus.COMPLETED.name }

            val existing = repo.getOwnPublicProfileOnce().getOrNull()
            val baseProfile = existing ?: run {
                val localDraft = preferences.localProfileFlow.first()
                val googlePhoto = user.photoUrl?.toString()?.takeIf { it.startsWith("https://") }
                localDraft.copy(
                    userId = user.uid,
                    username = localDraft.username.takeIf { it != "Explorador" }
                        ?: user.displayName?.takeIf { it.isNotBlank() }?.take(40)
                        ?: "Explorador",
                    avatarType = if (localDraft.avatarValue != ProfileArtworkCatalog.DEFAULT_AVATAR_ID) {
                        localDraft.avatarType
                    } else if (googlePhoto != null) {
                        MediaSourceType.HTTPS_URL
                    } else {
                        MediaSourceType.PRESET
                    },
                    avatarValue = if (localDraft.avatarValue != ProfileArtworkCatalog.DEFAULT_AVATAR_ID) {
                        localDraft.avatarValue
                    } else {
                        googlePhoto ?: ProfileArtworkCatalog.DEFAULT_AVATAR_ID
                    },
                )
            }

            val updatedProfile = baseProfile.copy(
                userId = user.uid,
                savedCount = saved.size,
                watchingCount = watchingCount,
                completedCount = completedCount,
                watchedEpisodesCount = historyCount,
                updatedAtMs = System.currentTimeMillis(),
            )
            val savedProfile = repo.upsertPublicProfile(updatedProfile).getOrNull() ?: updatedProfile
            preferences.saveLocalProfile(savedProfile)
            repo.syncFullPublicLibrary(
                savedAnime = saved,
                showPublicLibrary = savedProfile.showPublicLibrary,
                visibleStatuses = savedProfile.visibleStatuses,
            )
        }
    }

    private fun attachRealtimeListenersLocked(uid: String) {
        val profileJob = scope.launch {
            firestoreRepo.observeUserProfile(uid)
                .catch { error ->
                    unwrapFirestoreStreamError(error, "profile")
                }
                .collect { remoteProfile ->
                    if (remoteProfile != null) {
                        val localUpdated = preferences.getSettingsUpdatedAtMs()
                        if (remoteProfile.updatedAtMs > localUpdated) {
                            val current = preferences.settingsFlow.first()
                            preferences.applyRemoteSettings(
                                remote = remoteProfile.applyToSettings(current),
                                remoteUpdatedAtMs = remoteProfile.updatedAtMs,
                            )
                        }
                    }
                }
        }

        val savedJob = scope.launch {
            firestoreRepo.observeSavedAnime(uid)
                .catch { error ->
                    unwrapFirestoreStreamError(error, "saved_anime")
                }
                .collect { remoteList ->
                    val currentSlugs = remoteList.map { it.slug }.toSet()
                    val deletedSlugs = knownRemoteSavedSlugs - currentSlugs
                    deletedSlugs.forEach { slug ->
                        dao.deleteSavedAnime(slug)
                    }
                    knownRemoteSavedSlugs = currentSlugs

                    val localBySlug = dao.observeSavedAnime().first().associateBy { it.slug }
                    remoteList.forEach { remote ->
                        val local = localBySlug[remote.slug]
                        if (local == null || remote.updatedAtMs > local.updatedAt) {
                            dao.upsertSavedAnime(remote.toRoomEntity())
                        }
                    }
                    _syncState.value = CloudSyncState.Synced(
                        lastSyncedAtMs = System.currentTimeMillis(),
                        syncedItemsCount = remoteList.size,
                    )
                }
        }

        val historyJob = scope.launch {
            firestoreRepo.observeWatchHistory(uid)
                .catch { error ->
                    unwrapFirestoreStreamError(error, "watch_history")
                }
                .collect { remoteList ->
                    val currentKeys = remoteList.map { it.entryKey }.toSet()
                    val deletedKeys = knownRemoteHistoryKeys - currentKeys
                    deletedKeys.forEach { key ->
                        dao.deleteHistoryEntry(key)
                    }
                    knownRemoteHistoryKeys = currentKeys

                    val localByKey = dao.observeHistory().first().associateBy { it.key }
                    remoteList.forEach { remote ->
                        val local = localByKey[remote.entryKey]
                        if (local == null || remote.watchedAtMs > local.watchedAt) {
                            dao.upsertWatchHistory(remote.toRoomEntity())
                        }
                    }
                }
        }

        val sessionsJob = scope.launch {
            firestoreRepo.observePlaybackSessions(uid)
                .catch { error ->
                    unwrapFirestoreStreamError(error, "playback_sessions")
                }
                .collect { remoteList ->
                    val localByKey = dao.observePlaybackSessions().first().associateBy {
                        PlaybackSessionDoc.deterministicSessionKey(it.slug, it.episodeNumber, it.startedAtMs)
                    }
                    remoteList.forEach { remote ->
                        val key = PlaybackSessionDoc.deterministicSessionKey(
                            remote.slug,
                            remote.episodeNumber.toInt(),
                            remote.startedAtMs,
                        )
                        val local = localByKey[key]
                        if (local == null) {
                            dao.insertPlaybackSession(remote.toRoomEntity())
                        } else if (remote.watchedDurationMs > local.watchedDurationMs) {
                            dao.updatePlaybackSession(
                                id = local.id,
                                endedAtMs = remote.endedAtMs,
                                watchedDurationMs = remote.watchedDurationMs,
                                playbackSpeed = remote.playbackSpeed.toFloat(),
                            )
                        }
                    }
                }
        }

        listenerJobs = listOf(profileJob, savedJob, historyJob, sessionsJob)
    }

    private fun unwrapFirestoreStreamError(error: Throwable, streamName: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        _syncState.value = CloudSyncState.Error(
            rootError.localizedMessage ?: "Error en sincronización ($streamName)",
        )
    }

    fun pushSavedAnimeAsync(entity: SavedAnimeEntity) {
        val user = auth.currentUser ?: return
        scope.launch {
            firestoreRepo.upsertSavedAnime(entity)
            communityRepo?.let { repo ->
                val profile = repo.getOwnPublicProfileOnce().getOrNull()
                if (profile != null) {
                    repo.upsertPublicLibraryItemIfVisible(
                        entity = entity,
                        showPublicLibrary = profile.showPublicLibrary,
                        visibleStatuses = profile.visibleStatuses,
                    )
                    syncPublicProfileCountsOnly(user.uid, repo, profile)
                }
            }
        }
    }

    fun deleteSavedAnimeAsync(slug: String) {
        val user = auth.currentUser ?: return
        scope.launch {
            firestoreRepo.deleteSavedAnime(slug)
            communityRepo?.let { repo ->
                repo.deletePublicLibraryItem(slug)
                val profile = repo.getOwnPublicProfileOnce().getOrNull()
                if (profile != null) {
                    syncPublicProfileCountsOnly(user.uid, repo, profile)
                }
            }
        }
    }

    fun clearSavedAnimeAsync() {
        val user = auth.currentUser ?: return
        scope.launch {
            firestoreRepo.clearSavedAnime()
            communityRepo?.let { repo ->
                val profile = repo.getOwnPublicProfileOnce().getOrNull()
                if (profile != null) {
                    repo.syncFullPublicLibrary(
                        savedAnime = emptyList(),
                        showPublicLibrary = false,
                        visibleStatuses = profile.visibleStatuses,
                    )
                    syncPublicProfileCountsOnly(user.uid, repo, profile)
                }
            }
        }
    }

    private suspend fun syncPublicProfileCountsOnly(
        uid: String,
        repo: CommunityProfileRepository,
        profile: PublicUserProfile,
    ) {
        val saved = dao.observeSavedAnime().first()
        val historyCount = dao.observeHistory().first().size
        repo.upsertPublicProfile(
            profile.copy(
                userId = uid,
                savedCount = saved.size,
                watchingCount = saved.count { it.watchStatus == WatchStatus.WATCHING.name },
                completedCount = saved.count { it.watchStatus == WatchStatus.COMPLETED.name },
                watchedEpisodesCount = historyCount,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    fun pushWatchHistoryAsync(entity: WatchHistoryEntity) {
        if (auth.currentUser == null) return
        scope.launch {
            firestoreRepo.upsertWatchHistory(entity)
        }
    }

    fun deleteWatchHistoryAsync(entryKey: String) {
        if (auth.currentUser == null) return
        scope.launch {
            firestoreRepo.deleteWatchHistory(entryKey)
        }
    }

    fun clearWatchHistoryAsync() {
        if (auth.currentUser == null) return
        scope.launch {
            firestoreRepo.clearWatchHistoryAndSessions()
        }
    }

    fun pushPlaybackSessionAsync(entity: PlaybackSessionEntity) {
        if (auth.currentUser == null || entity.watchedDurationMs <= 0L) return
        scope.launch {
            firestoreRepo.upsertPlaybackSession(entity)
        }
    }

    fun pushSettingsAsync() {
        val user = auth.currentUser ?: return
        scope.launch {
            val settings = preferences.settingsFlow.first()
            val updatedAt = preferences.getSettingsUpdatedAtMs().coerceAtLeast(System.currentTimeMillis())
            firestoreRepo.upsertUserProfile(user, settings, updatedAt)
        }
    }
}

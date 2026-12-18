package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.concurrency.AppDispatchers
import com.example.data.local.PlaybackSessionEntity
import com.example.data.local.SavedAnimeEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.firebase.AdminControlRepository
import com.example.data.remote.firebase.CommunityLoadState
import com.example.data.remote.firebase.CommunityProfileRepository
import com.example.data.repository.AnimeRepository
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.BannerGradientConfig
import com.example.domain.model.GenreStatEntry
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.MediaSourceType
import com.example.domain.model.PinnedFavoriteAnime
import com.example.domain.model.PointsEconomySummary
import com.example.domain.model.ProfileArtworkCatalog
import com.example.domain.model.PublicLibraryItem
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StarterCosmeticsCatalog
import com.example.domain.model.StoreCatalogConfig
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.StoreWalletState
import com.example.domain.model.UserAdminGrant
import com.example.domain.model.UserBanRecord
import com.example.domain.model.WatchStats
import com.example.domain.model.WatchStatus
import com.example.domain.model.normalizeHexColor
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val animeRepository: AnimeRepository,
    private val preferences: UserPreferencesRepository,
    private val communityRepo: CommunityProfileRepository,
    private val adminRepo: AdminControlRepository,
    val currentUserId: String,
) : ViewModel() {

    val isGuest: Boolean get() = currentUserId == "guest" || currentUserId.isBlank()

    val isDeveloperAdmin: Boolean
        get() {
            val user = Firebase.auth.currentUser ?: return false
            return AdminAccessPolicy.isDeveloperAdmin(user.email, user.isEmailVerified)
        }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isStoreBusy = MutableStateFlow(false)
    val isStoreBusy: StateFlow<Boolean> = _isStoreBusy.asStateFlow()

    val ownSavedAnime: StateFlow<List<SavedAnimeEntity>> = animeRepository.savedAnimeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watchStats: StateFlow<WatchStats> = animeRepository.watchStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WatchStats())

    private val remoteOwnProfileFlow: Flow<CommunityLoadState<PublicUserProfile?>> =
        if (isGuest) {
            flowOf(CommunityLoadState.Success(null))
        } else {
            communityRepo.observePublicProfile(currentUserId)
        }

    private val remoteWalletFlow: Flow<CommunityLoadState<StoreWalletState?>> =
        if (isGuest) {
            flowOf(CommunityLoadState.Success(null))
        } else {
            communityRepo.observeStoreWallet(currentUserId)
        }

    val ownAdminGrant: StateFlow<UserAdminGrant?> =
        if (isGuest) {
            flowOf<UserAdminGrant?>(null)
        } else {
            adminRepo.observeOwnAdminGrant(currentUserId)
                .map { (it as? CommunityLoadState.Success)?.data }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val ownBanRecord: StateFlow<UserBanRecord?> =
        if (isGuest) {
            flowOf<UserBanRecord?>(null)
        } else {
            adminRepo.observeOwnBanRecord(currentUserId)
                .map { (it as? CommunityLoadState.Success)?.data }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val activeGlobalEvents: StateFlow<List<GlobalEventAnnouncement>> =
        adminRepo.observeGlobalEvents(limitCount = 30L)
            .map { state ->
                val list = (state as? CommunityLoadState.Success)?.data.orEmpty()
                list.filter { it.active }
                    .sortedWith(
                        compareByDescending<GlobalEventAnnouncement> { it.pinned }
                            .thenByDescending { it.updatedAtMs },
                    )
            }
            .flowOn(AppDispatchers.compute)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val catalogConfigFlow: StateFlow<StoreCatalogConfig> =
        adminRepo.observeStoreCatalogConfig()
            .map { (it as? CommunityLoadState.Success)?.data ?: StoreCatalogConfig() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoreCatalogConfig())

    private data class DerivedActivitySnapshot(
        val stats: WatchStats,
        val saved: List<SavedAnimeEntity>,
        val history: List<WatchHistoryEntity>,
        val sessions: List<PlaybackSessionEntity>,
        val genresMap: Map<String, List<String>>,
    )

    private val derivedActivityFlow: Flow<DerivedActivitySnapshot> = combine(
        animeRepository.watchStatsFlow,
        animeRepository.savedAnimeFlow,
        animeRepository.watchHistoryFlow,
        animeRepository.playbackSessionsFlow,
        preferences.savedGenresMapFlow,
    ) { stats, saved, history, sessions, genresMap ->
        DerivedActivitySnapshot(
            stats = stats,
            saved = saved,
            history = history,
            sessions = sessions,
            genresMap = genresMap,
        )
    }

    val ownProfile: StateFlow<PublicUserProfile> = combine(
        preferences.localProfileFlow,
        remoteOwnProfileFlow,
        derivedActivityFlow,
    ) { local, remoteState, snapshot ->
        val remote = (remoteState as? CommunityLoadState.Success)?.data
        val base = when {
            remote == null -> local
            local.updatedAtMs > remote.updatedAtMs -> local
            else -> remote
        }
        val cleanName = if (base.username == "Explorador" && !isGuest) {
            Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: base.username
        } else {
            base.username
        }
        val computedGenres = buildGenreStats(snapshot.saved, snapshot.genresMap)
            .ifEmpty { base.genreStats }
        val latestWatch = snapshot.history.maxByOrNull { it.watchedAt }
        val latestSaved = snapshot.saved.maxByOrNull { it.updatedAt }
        val recentTitle = when {
            latestWatch != null -> latestWatch.animeTitle
            latestSaved != null -> latestSaved.title
            else -> base.recentActivityTitle
        }
        val recentDetail = when {
            latestWatch != null -> "Visto episodio ${latestWatch.episodeNumber}"
            latestSaved != null -> "En ${WatchStatus.fromName(latestSaved.watchStatus).label}"
            else -> base.recentActivityDetail
        }
        val totalWatchMin = (snapshot.stats.totalWatchedMs / 60_000L).toInt()
            .coerceAtLeast(base.totalWatchMinutes)

        base.copy(
            userId = if (isGuest) "guest" else currentUserId,
            username = cleanName.ifBlank { "Explorador" },
            badges = base.badges.filter { it.isNotBlank() && !it.equals("Otaku", ignoreCase = true) }.take(4),
            genreStats = computedGenres,
            recentActivityTitle = recentTitle,
            recentActivityDetail = recentDetail,
            totalWatchMinutes = totalWatchMin,
            savedCount = snapshot.stats.savedTitlesCount,
            watchingCount = snapshot.stats.watchingCount,
            completedCount = snapshot.stats.completedTitlesCount,
            watchedEpisodesCount = snapshot.stats.watchedEpisodesCount,
        )
    }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PublicUserProfile())

    val walletState: StateFlow<StoreWalletState> = combine(
        preferences.localStoreWalletFlow,
        remoteWalletFlow,
        ownAdminGrant,
        catalogConfigFlow,
    ) { local, remoteState, grant, cfg ->
        val remote = (remoteState as? CommunityLoadState.Success)?.data
        val activeFreeStarters = StarterCosmeticsCatalog.storeStarterItems
            .filter { it.isFreeStarter && it.itemId !in cfg.deletedItemIds }
            .map { it.itemId }
            .toSet()
        val mergedOwned = (
            local.ownedItemIds +
                remote?.ownedItemIds.orEmpty() +
                grant?.giftedItemIds.orEmpty() +
                activeFreeStarters
            ).toSet()
        val maxSpent = maxOf(local.spentPoints, remote?.spentPoints ?: 0)
        StoreWalletState(
            ownedItemIds = mergedOwned,
            spentPoints = maxSpent,
            updatedAtMs = maxOf(local.updatedAtMs, remote?.updatedAtMs ?: 0L, grant?.updatedAtMs ?: 0L),
        )
    }
        .flowOn(AppDispatchers.compute)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            StoreWalletState(ownedItemIds = starterFreeIds()),
        )

    val economySummary: StateFlow<PointsEconomySummary> = combine(
        watchStats,
        walletState,
        ownAdminGrant,
    ) { stats, wallet, grant ->
        PointsEconomySummary.fromProfileStats(
            watchedEpisodesCount = stats.watchedEpisodesCount,
            completedCount = stats.completedTitlesCount,
            savedCount = stats.savedTitlesCount,
            bonusPoints = grant?.bonusPoints ?: 0,
            spentPoints = wallet.spentPoints,
        )
    }
        .flowOn(AppDispatchers.compute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PointsEconomySummary())

    val storeCatalog: StateFlow<List<StoreCosmeticItem>> = combine(
        communityRepo.observeStoreCosmetics(limitCount = 150L),
        catalogConfigFlow,
    ) { remoteState, cfg ->
        val deletedIds = cfg.deletedItemIds
        val remoteItems = (remoteState as? CommunityLoadState.Success)?.data.orEmpty()
            .filterNot { it.itemId in deletedIds }
        val remoteIds = remoteItems.map { it.itemId }.toSet()
        val starters = StarterCosmeticsCatalog.storeStarterItems
            .filterNot { it.itemId in remoteIds || it.itemId in deletedIds }
        (remoteItems + starters).filter { it.active }
    }
        .flowOn(AppDispatchers.compute)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            StarterCosmeticsCatalog.storeStarterItems,
        )

    val communityUsersState: StateFlow<CommunityLoadState<List<PublicUserProfile>>> =
        combine(
            communityRepo.observePublicProfiles(limitCount = 60L),
            _searchQuery,
        ) { loadState, query ->
            val trimmed = query.trim()
            when (loadState) {
                is CommunityLoadState.Loading -> CommunityLoadState.Loading
                is CommunityLoadState.Error -> loadState
                is CommunityLoadState.Success -> {
                    val filtered = if (trimmed.isEmpty()) {
                        loadState.data
                    } else {
                        loadState.data.filter { user ->
                            user.username.contains(trimmed, ignoreCase = true) ||
                                user.bio.contains(trimmed, ignoreCase = true) ||
                                user.currentStatus.contains(trimmed, ignoreCase = true) ||
                                user.badges.any { it.contains(trimmed, ignoreCase = true) }
                        }
                    }
                    CommunityLoadState.Success(filtered)
                }
            }
        }
            .flowOn(AppDispatchers.compute)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommunityLoadState.Loading)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun observePublicUser(userId: String): Flow<CommunityLoadState<PublicUserProfile?>> =
        communityRepo.observePublicProfile(userId)

    fun observePublicLibrary(userId: String): Flow<CommunityLoadState<List<PublicLibraryItem>>> =
        communityRepo.observePublicLibrary(userId)

    suspend fun clearSkippedAuthOnSignIn() {
        preferences.setAuthSkipped(false)
    }

    fun saveProfileEdit(
        username: String,
        bio: String,
        currentStatus: String,
        pinnedFavorites: List<PinnedFavoriteAnime>,
        showPublicLibrary: Boolean,
        visibleStatuses: List<WatchStatus>,
        badges: List<String>,
        onComplete: () -> Unit = {},
    ) {
        val cleanName = username.trim().ifBlank { "Explorador" }.take(32)
        val cleanBio = bio.trim().take(200)
        val cleanStatus = currentStatus.trim().take(100)
        val cleanPinned = pinnedFavorites.distinctBy { it.slug }.take(5)
        val cleanBadges = badges.map { it.trim().take(20) }
            .filter { it.isNotEmpty() && !it.equals("Otaku", ignoreCase = true) }
            .distinct()
            .take(4)
        val cleanStatuses = visibleStatuses.ifEmpty { WatchStatus.entries }

        viewModelScope.launch {
            _isSavingProfile.value = true
            val current = ownProfile.value
            val updated = current.copy(
                userId = if (isGuest) "guest" else currentUserId,
                username = cleanName,
                bio = cleanBio,
                currentStatus = cleanStatus,
                pinnedFavorites = cleanPinned,
                showPublicLibrary = showPublicLibrary,
                visibleStatuses = cleanStatuses,
                badges = cleanBadges,
                updatedAtMs = System.currentTimeMillis(),
            )
            preferences.saveLocalProfile(updated)
            if (!isGuest) {
                val res = communityRepo.upsertPublicProfile(updated)
                val savedList = animeRepository.savedAnimeFlow.first()
                communityRepo.syncFullPublicLibrary(
                    savedAnime = savedList,
                    showPublicLibrary = updated.showPublicLibrary,
                    visibleStatuses = updated.visibleStatuses,
                )
                _statusBanner.value = if (res.isSuccess) {
                    "Perfil público actualizado."
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar en la nube."
                }
            } else {
                _statusBanner.value = "Perfil guardado localmente. Conecta Google para hacerlo visible en Comunidad."
            }
            _isSavingProfile.value = false
            onComplete()
        }
    }

    fun isItemOwned(item: StoreCosmeticItem, wallet: StoreWalletState = walletState.value): Boolean =
        item.isFreeStarter || item.itemId in wallet.ownedItemIds

    fun isItemEquipped(item: StoreCosmeticItem, profile: PublicUserProfile = ownProfile.value): Boolean =
        when (item.category) {
            StoreCategory.AVATAR -> profile.avatarType == item.mediaType && profile.avatarValue == item.mediaValue
            StoreCategory.BANNER -> profile.bannerType == item.mediaType && profile.bannerValue == item.mediaValue
            StoreCategory.FRAME -> profile.activeFrame.shape == item.frameConfig.shape &&
                profile.activeFrame.strokeStyle == item.frameConfig.strokeStyle &&
                profile.activeFrame.ornament == item.frameConfig.ornament
            StoreCategory.EFFECT -> profile.activeEffect.effectType == item.effectConfig.effectType
            StoreCategory.ALL -> false
        }

    fun purchaseStoreItem(item: StoreCosmeticItem) {
        val currentWallet = walletState.value
        if (isItemOwned(item, currentWallet)) {
            equipStoreItem(item)
            return
        }
        val available = economySummary.value.availablePoints
        if (available < item.pricePoints) {
            val missing = item.pricePoints - available
            _statusBanner.value = "Te faltan $missing pts para desbloquear \"${item.title}\". Mira episodios o guarda títulos para ganar puntos."
            return
        }

        viewModelScope.launch {
            _isStoreBusy.value = true
            val nextWallet = currentWallet.copy(
                ownedItemIds = currentWallet.ownedItemIds + item.itemId,
                spentPoints = currentWallet.spentPoints + item.pricePoints.coerceAtLeast(0),
                updatedAtMs = System.currentTimeMillis(),
            )
            preferences.saveLocalStoreWallet(nextWallet)
            if (!isGuest) {
                val res = communityRepo.saveStoreWallet(nextWallet)
                if (res.isFailure) {
                    _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo sincronizar la compra."
                }
            }
            equipStoreItemInternal(item, customBannerMessage = "\"${item.title}\" desbloqueado y equipado.")
            _isStoreBusy.value = false
        }
    }

    fun equipStoreItem(item: StoreCosmeticItem) {
        if (!isItemOwned(item)) {
            _statusBanner.value = "Desbloquea \"${item.title}\" primero en el Catálogo."
            return
        }
        viewModelScope.launch {
            _isStoreBusy.value = true
            equipStoreItemInternal(item, customBannerMessage = "\"${item.title}\" equipado en tu perfil.")
            _isStoreBusy.value = false
        }
    }

    private suspend fun equipStoreItemInternal(
        item: StoreCosmeticItem,
        customBannerMessage: String,
    ) {
        val current = ownProfile.value
        val updated = when (item.category) {
            StoreCategory.AVATAR -> current.copy(
                avatarType = item.mediaType,
                avatarValue = item.mediaValue.ifBlank { ProfileArtworkCatalog.DEFAULT_AVATAR_ID },
            )
            StoreCategory.BANNER -> current.copy(
                bannerType = item.mediaType,
                bannerValue = item.mediaValue.ifBlank { ProfileArtworkCatalog.DEFAULT_BANNER_ID },
            )
            StoreCategory.FRAME -> current.copy(
                activeFrame = item.frameConfig.clamped(),
            )
            StoreCategory.EFFECT -> current.copy(
                activeEffect = item.effectConfig.clamped(),
            )
            StoreCategory.ALL -> current
        }.copy(
            userId = if (isGuest) "guest" else currentUserId,
            updatedAtMs = System.currentTimeMillis(),
        )

        preferences.saveLocalProfile(updated)
        if (!isGuest) {
            val res = communityRepo.upsertPublicProfile(updated)
            _statusBanner.value = if (res.isSuccess) customBannerMessage else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al sincronizar el artículo."
            }
        } else {
            _statusBanner.value = "$customBannerMessage (modo local)"
        }
    }

    fun saveCustomizationAdjustments(
        framePrimaryHex: String,
        frameSecondaryHex: String,
        effectAccentHex: String,
        effectIntensity: Float,
        effectSpeed: Float,
        bannerAlignX: Float,
        bannerAlignY: Float,
        frameScale: Float,
        bannerGradient: BannerGradientConfig,
    ) {
        viewModelScope.launch {
            _isStoreBusy.value = true
            val current = ownProfile.value
            val updatedFrame = current.activeFrame.copy(
                primaryColorHex = normalizeHexColor(framePrimaryHex, current.activeFrame.primaryColorHex),
                secondaryColorHex = normalizeHexColor(frameSecondaryHex, current.activeFrame.secondaryColorHex),
            ).clamped()
            val updatedEffect = current.activeEffect.copy(
                accentColorHex = normalizeHexColor(effectAccentHex, current.activeEffect.accentColorHex),
                secondaryColorHex = normalizeHexColor(frameSecondaryHex, current.activeEffect.secondaryColorHex),
                intensity = effectIntensity.coerceIn(0.1f, 1.0f),
                speedMultiplier = effectSpeed.coerceIn(0.25f, 3.0f),
            ).clamped()
            val updatedGradient = bannerGradient.clamped()

            val updated = current.copy(
                userId = if (isGuest) "guest" else currentUserId,
                bannerAlignX = bannerAlignX.coerceIn(-1f, 1f),
                bannerAlignY = bannerAlignY.coerceIn(-1f, 1f),
                frameScale = frameScale.coerceIn(0.85f, 1.15f),
                activeFrame = updatedFrame,
                activeEffect = updatedEffect,
                bannerGradient = updatedGradient,
                updatedAtMs = System.currentTimeMillis(),
            )
            preferences.saveLocalProfile(updated)
            if (!isGuest) {
                val res = communityRepo.upsertPublicProfile(updated)
                _statusBanner.value = if (res.isSuccess) {
                    "Ajustes visuales guardados globalmente."
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "No se pudo sincronizar los ajustes."
                }
            } else {
                _statusBanner.value = "Ajustes aplicados localmente."
            }
            _isStoreBusy.value = false
        }
    }

    private fun starterFreeIds(): Set<String> =
        StarterCosmeticsCatalog.storeStarterItems
            .filter { it.isFreeStarter }
            .map { it.itemId }
            .toSet()

    private fun buildGenreStats(
        saved: List<SavedAnimeEntity>,
        genresMap: Map<String, List<String>>,
    ): List<GenreStatEntry> {
        if (saved.isEmpty()) return emptyList()
        val counts = linkedMapOf<String, Int>()
        saved.forEach { entity ->
            val genres = genresMap[entity.slug].orEmpty()
            if (genres.isNotEmpty()) {
                genres.forEach { genre ->
                    val label = genre.trim()
                    if (label.isNotEmpty()) {
                        counts[label] = (counts[label] ?: 0) + 1
                    }
                }
            } else {
                val cat = entity.categoryName.trim().ifBlank { "TV Anime" }
                counts[cat] = (counts[cat] ?: 0) + 1
            }
        }
        val sorted = counts.entries.sortedByDescending { it.value }.take(5)
        val total = sorted.sumOf { it.value }.coerceAtLeast(1)
        return sorted.map { entry ->
            GenreStatEntry(
                genre = entry.key,
                count = entry.value,
                percentage = ((entry.value * 100f) / total).toInt().coerceIn(1, 100),
            )
        }
    }

    companion object {
        fun factory(
            animeRepository: AnimeRepository,
            preferences: UserPreferencesRepository,
            communityRepo: CommunityProfileRepository,
            adminRepo: AdminControlRepository,
            currentUserId: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProfileViewModel(
                    animeRepository = animeRepository,
                    preferences = preferences,
                    communityRepo = communityRepo,
                    adminRepo = adminRepo,
                    currentUserId = currentUserId,
                ) as T
            }
        }
    }
}

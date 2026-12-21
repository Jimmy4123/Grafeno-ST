package com.example.ui.screens.economy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.firebase.AdminControlRepository
import com.example.data.remote.firebase.CommunityLoadState
import com.example.data.remote.firebase.CommunityProfileRepository
import com.example.data.remote.firebase.economy.EconomyDocKeys
import com.example.data.remote.firebase.economy.EconomyEngagementRepository
import com.example.data.remote.firebase.economy.EconomyLedgerRepository
import com.example.data.remote.firebase.economy.EconomySocialRepository
import com.example.domain.model.EconomyConfig
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.economy.AuctionBidRecord
import com.example.domain.model.economy.AuctionListing
import com.example.domain.model.economy.ClubMembership
import com.example.domain.model.economy.CommunityClub
import com.example.domain.model.economy.CommunityPoll
import com.example.domain.model.economy.EconomyLeaderboardEntry
import com.example.domain.model.economy.EconomyLedgerEntry
import com.example.domain.model.economy.EconomySeason
import com.example.domain.model.economy.EconomyUserSettings
import com.example.domain.model.economy.EconomyWalletExt
import com.example.domain.model.economy.EvaluatedMission
import com.example.domain.model.economy.EventEntryRecord
import com.example.domain.model.economy.ExclusiveEvent
import com.example.domain.model.economy.GiftBadgeType
import com.example.domain.model.economy.GiftDailyLimitState
import com.example.domain.model.economy.LeaderboardCategory
import com.example.domain.model.economy.MissionClaimRecord
import com.example.domain.model.economy.MissionDefinition
import com.example.domain.model.economy.MissionEvaluator
import com.example.domain.model.economy.MissionProgressSnapshot
import com.example.domain.model.economy.PointGiftRecord
import com.example.domain.model.economy.PollVoteRecord
import com.example.domain.model.economy.StarterEconomyCatalog
import com.example.domain.model.economy.UnifiedEconomySnapshot
import com.example.ui.components.AppNotificationHub
import com.example.ui.components.NotificationSeverity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

@OptIn(ExperimentalCoroutinesApi::class)
class EconomyHubViewModel(
    private val ledgerRepo: EconomyLedgerRepository,
    private val engagementRepo: EconomyEngagementRepository,
    private val socialRepo: EconomySocialRepository,
    private val communityRepo: CommunityProfileRepository,
    private val adminRepo: AdminControlRepository,
    private val preferences: UserPreferencesRepository,
    private val notificationHub: AppNotificationHub,
    val currentUserId: String,
) : ViewModel() {

    val isSignedIn: Boolean = currentUserId.isNotBlank() && currentUserId != "guest"
    private val actionMutex = Mutex()

    private val _selectedRankCategory = MutableStateFlow(LeaderboardCategory.LIFETIME)
    val selectedRankCategory: StateFlow<LeaderboardCategory> = _selectedRankCategory.asStateFlow()

    private val _selectedAuctionId = MutableStateFlow("")
    val selectedAuctionId: StateFlow<String> = _selectedAuctionId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val economyConfig: StateFlow<EconomyConfig> = adminRepo.observeEconomyConfig()
        .map { state -> (state as? CommunityLoadState.Success)?.data ?: EconomyConfig() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EconomyConfig())

    val userSettings: StateFlow<EconomyUserSettings> = preferences.economyUserSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EconomyUserSettings())

    val walletExt: StateFlow<EconomyWalletExt> = ledgerRepo.observeWalletExt(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EconomyWalletExt(userId = currentUserId))

    val ledgerEntries: StateFlow<List<EconomyLedgerEntry>> = ledgerRepo.observeLedger(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rankings: StateFlow<List<EconomyLeaderboardEntry>> = _selectedRankCategory
        .flatMapLatest { cat -> ledgerRepo.observeLeaderboard(cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val seasons: StateFlow<List<EconomySeason>> = engagementRepo.observeSeasons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(StarterEconomyCatalog.starterSeason))

    val activeSeason: StateFlow<EconomySeason> = seasons
        .map { list -> list.firstOrNull { it.status.name == "ACTIVE" } ?: list.firstOrNull() ?: StarterEconomyCatalog.starterSeason }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StarterEconomyCatalog.starterSeason)

    private val rawMissions: StateFlow<List<MissionDefinition>> = engagementRepo.observeMissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StarterEconomyCatalog.starterMissions)

    private val missionClaims: StateFlow<List<MissionClaimRecord>> = engagementRepo.observeMissionClaims(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val polls: StateFlow<List<CommunityPoll>> = engagementRepo.observePolls()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StarterEconomyCatalog.starterPolls)

    val userVotes: StateFlow<Map<String, PollVoteRecord>> = engagementRepo.observeUserVotes(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val events: StateFlow<List<ExclusiveEvent>> = engagementRepo.observeEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StarterEconomyCatalog.starterEvents)

    val userEventEntries: StateFlow<Map<String, EventEntryRecord>> = engagementRepo.observeUserEventEntries(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val receivedGifts: StateFlow<List<PointGiftRecord>> = socialRepo.observeReceivedGifts(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sentGifts: StateFlow<List<PointGiftRecord>> = socialRepo.observeSentGifts(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyGiftLimit: StateFlow<GiftDailyLimitState?> = socialRepo.observeDailyLimit(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val clubs: StateFlow<List<CommunityClub>> = socialRepo.observeClubs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StarterEconomyCatalog.starterClubs)

    val userMemberships: StateFlow<Map<String, ClubMembership>> = socialRepo.observeUserMemberships(if (isSignedIn) currentUserId else "")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val auctions: StateFlow<List<AuctionListing>> = socialRepo.observeAuctions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedAuctionBids: StateFlow<List<AuctionBidRecord>> = _selectedAuctionId
        .flatMapLatest { id -> socialRepo.observeBidsForAuction(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val communityProfiles: StateFlow<List<PublicUserProfile>> = communityRepo.observePublicProfiles(limitCount = 120L)
        .map { state -> (state as? CommunityLoadState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectRankCategory(category: LeaderboardCategory) {
        _selectedRankCategory.value = category
    }

    fun selectAuctionForBids(auctionId: String) {
        _selectedAuctionId.value = if (_selectedAuctionId.value == auctionId) "" else auctionId
    }

    fun evaluateMissions(
        episodesWatched: Int,
        seriesCompleted: Int,
        collectionSize: Int,
        badgesEarned: Int,
    ): StateFlow<List<EvaluatedMission>> = combine(
        rawMissions,
        missionClaims,
        userEventEntries,
        sentGifts,
        userMemberships,
    ) { defs, claims, evtEntries, sent, memberships ->
        val dayKey = EconomyDocKeys.todayKeyUtc()
        val weekKey = EconomyDocKeys.weekKeyUtc()
        val claimedIds = claims.map { it.claimId }.toSet()
        val snapshot = MissionProgressSnapshot(
            episodesWatched = episodesWatched,
            seriesCompleted = seriesCompleted,
            collectionSize = collectionSize,
            eventsParticipated = evtEntries.size,
            badgesEarned = badgesEarned,
            giftsSent = sent.size,
            clubsJoined = memberships.size,
        )
        MissionEvaluator.evaluateAll(defs, snapshot, claimedIds, dayKey, weekKey)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun syncOwnLeaderboard(
        ownProfile: PublicUserProfile,
        snapshot: UnifiedEconomySnapshot,
        showBalancePublicly: Boolean,
    ) {
        if (!isSignedIn) return
        viewModelScope.launch {
            val rank = snapshot.rankProgress
            val entry = EconomyLeaderboardEntry(
                userId = currentUserId,
                displayName = ownProfile.username.ifBlank { "Explorador" },
                handle = ownProfile.handleLower.ifBlank { ownProfile.handle },
                avatarType = ownProfile.avatarType.name,
                avatarValue = ownProfile.avatarValue,
                rank = rank.rank,
                rankLabel = rank.fullLabel,
                lifetimeEarned = snapshot.lifetimeEarnedPoints,
                availableBalance = snapshot.availablePoints,
                publicBalanceSort = if (showBalancePublicly) snapshot.availablePoints else 0,
                showBalancePublicly = showBalancePublicly,
                prestigeScore = rank.prestigeScore,
                seasonId = snapshot.walletExt.seasonId,
                seasonPoints = snapshot.walletExt.seasonPoints,
                collectiblesCount = snapshot.collectiblesCount,
                giftedPointsTotal = snapshot.walletExt.giftsSentPoints,
                receivedGiftsCount = snapshot.walletExt.receivedGiftsCount,
                tradeVolumePoints = snapshot.walletExt.tradeVolumePoints,
                equippedTitle = snapshot.walletExt.equippedTitle,
                equippedNameColorHex = snapshot.walletExt.equippedNameColorHex,
                equippedCardStyleId = snapshot.walletExt.equippedCardStyleId,
                activeClubId = snapshot.walletExt.activeClubId,
                activeClubName = snapshot.walletExt.activeClubName,
                activeClubBadge = snapshot.walletExt.activeClubBadge,
            )
            ledgerRepo.syncLeaderboardEntry(entry)
        }
    }

    fun claimMission(
        evaluated: EvaluatedMission,
        snapshot: UnifiedEconomySnapshot,
    ) {
        if (!ensureSignedIn("iniciar sesión para reclamar misiones")) return
        runGuarded("Recompensa reclamada: +${evaluated.definition.rewardPoints} pts") {
            engagementRepo.claimMission(
                userId = currentUserId,
                mission = evaluated.definition,
                periodKey = evaluated.periodKey,
                currentAvailableBalance = snapshot.availablePoints,
                currentLifetimePoints = snapshot.lifetimeEarnedPoints,
            )
        }
    }

    fun votePoll(
        poll: CommunityPoll,
        optionId: String,
        votes: Int,
        snapshot: UnifiedEconomySnapshot,
    ) {
        if (!ensureSignedIn("iniciar sesión para votar")) return
        runGuarded("Voto registrado en \"${poll.title}\"") {
            engagementRepo.votePoll(
                userId = currentUserId,
                poll = poll,
                optionId = optionId,
                votesToAdd = votes,
                availableBalance = snapshot.availablePoints,
                seasonId = activeSeason.value.seasonId,
                expectedWalletExtNetDelta = snapshot.walletExt.netAvailableDelta,
            )
        }
    }

    fun joinEvent(
        event: ExclusiveEvent,
        ownProfile: PublicUserProfile,
        predictionNote: String,
        snapshot: UnifiedEconomySnapshot,
    ) {
        if (!ensureSignedIn("iniciar sesión para participar en eventos")) return
        runGuarded("Inscripción confirmada en \"${event.title}\"") {
            engagementRepo.joinEvent(
                userId = currentUserId,
                userName = ownProfile.username,
                userRank = snapshot.rankProgress.rank,
                event = event,
                predictionNote = predictionNote,
                availableBalance = snapshot.availablePoints,
                seasonId = activeSeason.value.seasonId,
                expectedWalletExtNetDelta = snapshot.walletExt.netAvailableDelta,
            )
        }
    }

    fun sendGift(
        ownProfile: PublicUserProfile,
        receiver: PublicUserProfile,
        amountPoints: Int,
        badgeType: GiftBadgeType,
        message: String,
        snapshot: UnifiedEconomySnapshot,
        isSanctioned: Boolean,
    ) {
        if (!ensureSignedIn("iniciar sesión para enviar regalos")) return
        runGuarded("Regalo enviado a ${receiver.displayIdentity}") {
            socialRepo.sendGift(
                senderId = currentUserId,
                senderName = ownProfile.username,
                senderHandle = ownProfile.handleLower.ifBlank { ownProfile.handle },
                receiverId = receiver.userId,
                receiverName = receiver.username,
                receiverHandle = receiver.handleLower.ifBlank { receiver.handle },
                amountPoints = amountPoints,
                badgeType = badgeType,
                message = message,
                senderAvailableBalance = snapshot.availablePoints,
                senderIsSanctioned = isSanctioned,
                policy = economyConfig.value.toGiftLimitPolicy(),
                seasonId = activeSeason.value.seasonId,
                expectedWalletExtNetDelta = snapshot.walletExt.netAvailableDelta,
            ).map { Unit }
        }
    }

    fun createClub(
        ownProfile: PublicUserProfile,
        name: String,
        description: String,
        badgeLabel: String,
        accentColorHex: String,
        snapshot: UnifiedEconomySnapshot,
    ) {
        if (!ensureSignedIn("iniciar sesión para crear clubes")) return
        val cost = economyConfig.value.clubCreateCost
        runGuarded("Club creado correctamente") {
            socialRepo.createClub(
                ownerId = currentUserId,
                ownerName = ownProfile.username,
                name = name,
                description = description,
                badgeLabel = badgeLabel,
                accentColorHex = accentColorHex,
                createCost = cost,
                availableBalance = snapshot.availablePoints,
                seasonId = activeSeason.value.seasonId,
                expectedWalletExtNetDelta = snapshot.walletExt.netAvailableDelta,
            ).map { Unit }
        }
    }

    fun joinClub(ownProfile: PublicUserProfile, club: CommunityClub) {
        if (!ensureSignedIn("iniciar sesión para unirte a un club")) return
        runGuarded("Te uniste a ${club.name}") {
            socialRepo.joinClub(currentUserId, ownProfile.username, club)
        }
    }

    fun leaveClub(club: CommunityClub) {
        if (!ensureSignedIn("iniciar sesión para gestionar clubes")) return
        runGuarded("Saliste de ${club.name}") {
            socialRepo.leaveClub(currentUserId, club)
        }
    }

    fun expandClub(club: CommunityClub, snapshot: UnifiedEconomySnapshot) {
        if (!ensureSignedIn("iniciar sesión para expandir un club")) return
        val cost = economyConfig.value.clubExpandSlotCost
        runGuarded("Se agregaron +15 espacios a ${club.name}") {
            socialRepo.expandClubSlots(
                ownerId = currentUserId,
                club = club,
                cost = cost,
                availableBalance = snapshot.availablePoints,
                seasonId = activeSeason.value.seasonId,
                expectedWalletExtNetDelta = snapshot.walletExt.netAvailableDelta,
            )
        }
    }

    fun placeBid(
        auction: AuctionListing,
        ownProfile: PublicUserProfile,
        bidAmount: Int,
        snapshot: UnifiedEconomySnapshot,
        isSanctioned: Boolean,
    ) {
        if (!ensureSignedIn("iniciar sesión para ofertar en subastas")) return
        runGuarded("Oferta registrada: $bidAmount pts") {
            socialRepo.placeBid(
                auctionId = auction.auctionId,
                bidderId = currentUserId,
                bidderName = ownProfile.username,
                bidAmount = bidAmount,
                availableBalance = snapshot.availablePoints,
                isSanctioned = isSanctioned,
                minIncrementPercent = economyConfig.value.auctionMinIncrementPercent,
                seasonId = activeSeason.value.seasonId,
                expectedWalletExtNetDelta = snapshot.walletExt.netAvailableDelta,
            )
        }
    }

    fun equipIdentityCosmetic(item: StoreCosmeticItem) {
        if (!ensureSignedIn("iniciar sesión para equipar cosméticos")) return
        val value = item.mediaValue.ifBlank { item.title }
        runGuarded("Equipado: ${item.title}") {
            when (item.category) {
                StoreCategory.TITLE -> ledgerRepo.updateEquippedFlair(currentUserId, equippedTitle = value).map { Unit }
                StoreCategory.NAME_COLOR -> ledgerRepo.updateEquippedFlair(currentUserId, equippedNameColorHex = value).map { Unit }
                StoreCategory.CARD_STYLE -> ledgerRepo.updateEquippedFlair(currentUserId, equippedCardStyleId = value).map { Unit }
                else -> Result.success(Unit)
            }
        }
    }

    fun clearTitle() {
        if (!isSignedIn) return
        runGuarded("Título desequipado") {
            ledgerRepo.updateEquippedFlair(currentUserId, equippedTitle = "").map { Unit }
        }
    }

    fun updateUserSettings(settings: EconomyUserSettings) {
        viewModelScope.launch {
            preferences.updateEconomyUserSettings(settings)
        }
    }

    private fun ensureSignedIn(actionText: String): Boolean {
        if (isSignedIn) return true
        viewModelScope.launch {
            notificationHub.post(
                message = "Necesitas $actionText.",
                severity = NotificationSeverity.WARNING,
                dedupKey = "econ_guest_guard",
            )
        }
        return false
    }

    private fun runGuarded(successMessage: String, block: suspend () -> Result<Unit>) {
        if (!actionMutex.tryLock()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    notificationHub.post(
                        message = successMessage,
                        severity = NotificationSeverity.SUCCESS,
                        dedupKey = "econ_ok_${successMessage.hashCode()}",
                    )
                }.onFailure { err ->
                    notificationHub.post(
                        message = err.message ?: "No se pudo completar la operación.",
                        severity = NotificationSeverity.ERROR,
                        dedupKey = "econ_err_${err.message.hashCode()}",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBusy.value = false
                actionMutex.unlock()
            }
        }
    }

    companion object {
        fun factory(
            ledgerRepo: EconomyLedgerRepository,
            engagementRepo: EconomyEngagementRepository,
            socialRepo: EconomySocialRepository,
            communityRepo: CommunityProfileRepository,
            adminRepo: AdminControlRepository,
            preferences: UserPreferencesRepository,
            notificationHub: AppNotificationHub,
            currentUserId: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = EconomyHubViewModel(
                ledgerRepo = ledgerRepo,
                engagementRepo = engagementRepo,
                socialRepo = socialRepo,
                communityRepo = communityRepo,
                adminRepo = adminRepo,
                preferences = preferences,
                notificationHub = notificationHub,
                currentUserId = currentUserId,
            ) as T
        }
    }
}

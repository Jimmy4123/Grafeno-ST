package com.example.ui.screens.economy

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PointsEconomySummary
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.economy.UnifiedEconomySnapshot
import com.example.ui.theme.LocalAppDesign

enum class EconomyTab(val label: String) {
    OVERVIEW("Resumen"),
    RANKINGS("Salón"),
    MISSIONS("Misiones"),
    GIFTS("Regalos"),
    COMMUNITY("Comunidad"),
    CLUBS("Clubes"),
    AUCTIONS("Subastas");

    companion object {
        fun fromKey(raw: String?): EconomyTab =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OVERVIEW
    }
}

@Composable
fun EconomyHubScreen(
    viewModel: EconomyHubViewModel,
    ownProfile: PublicUserProfile,
    baseEconomySummary: PointsEconomySummary,
    ownedItemsCount: Int,
    isSanctioned: Boolean,
    initialTabKey: String = "OVERVIEW",
    onOpenPublicProfile: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val design = LocalAppDesign.current
    var activeTab by remember(initialTabKey) { mutableStateOf(EconomyTab.fromKey(initialTabKey)) }

    val walletExt by viewModel.walletExt.collectAsStateWithLifecycle()
    val ledger by viewModel.ledgerEntries.collectAsStateWithLifecycle()
    val selectedRankCategory by viewModel.selectedRankCategory.collectAsStateWithLifecycle()
    val rankings by viewModel.rankings.collectAsStateWithLifecycle()
    val activeSeason by viewModel.activeSeason.collectAsStateWithLifecycle()
    val polls by viewModel.polls.collectAsStateWithLifecycle()
    val userVotes by viewModel.userVotes.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val userEventEntries by viewModel.userEventEntries.collectAsStateWithLifecycle()
    val receivedGifts by viewModel.receivedGifts.collectAsStateWithLifecycle()
    val sentGifts by viewModel.sentGifts.collectAsStateWithLifecycle()
    val dailyGiftLimit by viewModel.dailyGiftLimit.collectAsStateWithLifecycle()
    val clubs by viewModel.clubs.collectAsStateWithLifecycle()
    val memberships by viewModel.userMemberships.collectAsStateWithLifecycle()
    val auctions by viewModel.auctions.collectAsStateWithLifecycle()
    val selectedAuctionId by viewModel.selectedAuctionId.collectAsStateWithLifecycle()
    val selectedAuctionBids by viewModel.selectedAuctionBids.collectAsStateWithLifecycle()
    val communityProfiles by viewModel.communityProfiles.collectAsStateWithLifecycle()
    val economyConfig by viewModel.economyConfig.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val unifiedSnapshot = remember(baseEconomySummary, walletExt, ownedItemsCount, ownProfile.badges.size) {
        UnifiedEconomySnapshot(
            welcomeBonus = baseEconomySummary.welcomeBonus,
            baseAvailablePoints = baseEconomySummary.availablePoints,
            baseLifetimePoints = baseEconomySummary.totalEarned,
            walletExt = walletExt,
            collectiblesCount = ownedItemsCount,
            badgesCount = ownProfile.badges.size,
        )
    }

    val missionsFlow = remember(
        ownProfile.watchedEpisodesCount,
        ownProfile.completedCount,
        ownProfile.savedCount,
        ownedItemsCount,
    ) {
        viewModel.evaluateMissions(
            episodesWatched = ownProfile.watchedEpisodesCount,
            seriesCompleted = ownProfile.completedCount,
            collectionSize = ownProfile.savedCount,
            badgesEarned = (ownedItemsCount + ownProfile.badges.size),
        )
    }
    val evaluatedMissions by missionsFlow.collectAsStateWithLifecycle()

    LaunchedEffect(
        unifiedSnapshot.availablePoints,
        unifiedSnapshot.lifetimeEarnedPoints,
        walletExt.equippedTitle,
        walletExt.equippedNameColorHex,
        walletExt.activeClubId,
        userSettings.showBalancePublicly,
    ) {
        if (viewModel.isSignedIn) {
            viewModel.syncOwnLeaderboard(
                ownProfile = ownProfile,
                snapshot = unifiedSnapshot,
                showBalancePublicly = userSettings.showBalancePublicly,
            )
        }
    }

    val transitionMs = if (userSettings.reduceMotionOverride) 0 else 200

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("economy_hub_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = design.colors.textPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Economía y Prestigio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = design.colors.textPrimary,
                    )
                    Text(
                        text = if (viewModel.isSignedIn) {
                            "${unifiedSnapshot.rankProgress.fullLabel} · ${activeSeason.name}"
                        } else {
                            "Modo exploración · Conecta Google para participar"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = design.colors.textSecondary,
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(EconomyTab.entries, key = { it.name }) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("economy_tab_${tab.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = design.colors.primaryAccent.copy(alpha = 0.22f),
                            selectedLabelColor = design.colors.primaryAccent,
                        ),
                    )
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(transitionMs)) togetherWith fadeOut(tween(transitionMs))
                },
                label = "economy_hub_tab",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) { tab ->
                when (tab) {
                    EconomyTab.OVERVIEW -> EconomyOverviewTab(
                        snapshot = unifiedSnapshot,
                        activeSeason = activeSeason,
                        ledger = ledger,
                        showBalance = userSettings.showBalancePublicly,
                        claimableMissionsCount = evaluatedMissions.count { it.canClaim },
                        activeAuctionsCount = auctions.count { it.status.name == "ACTIVE" },
                        onNavigateTab = { activeTab = it },
                    )
                    EconomyTab.RANKINGS -> EconomyRankingsTab(
                        selectedCategory = selectedRankCategory,
                        entries = rankings,
                        currentUserId = viewModel.currentUserId,
                        onSelectCategory = viewModel::selectRankCategory,
                        onOpenProfile = onOpenPublicProfile,
                    )
                    EconomyTab.MISSIONS -> EconomyMissionsTab(
                        missions = evaluatedMissions,
                        isBusy = isBusy,
                        isSignedIn = viewModel.isSignedIn,
                        onClaim = { viewModel.claimMission(it, unifiedSnapshot) },
                    )
                    EconomyTab.GIFTS -> EconomyGiftsTab(
                        currentUserId = viewModel.currentUserId,
                        isSignedIn = viewModel.isSignedIn,
                        availableBalance = unifiedSnapshot.availablePoints,
                        policy = economyConfig.toGiftLimitPolicy(),
                        dailyLimit = dailyGiftLimit,
                        communityProfiles = communityProfiles,
                        receivedGifts = receivedGifts,
                        sentGifts = sentGifts,
                        isBusy = isBusy,
                        onSendGift = { receiver, amount, badge, message ->
                            viewModel.sendGift(
                                ownProfile = ownProfile,
                                receiver = receiver,
                                amountPoints = amount,
                                badgeType = badge,
                                message = message,
                                snapshot = unifiedSnapshot,
                                isSanctioned = isSanctioned,
                            )
                        },
                    )
                    EconomyTab.COMMUNITY -> EconomyCommunityTab(
                        polls = polls,
                        userVotes = userVotes,
                        events = events,
                        userEventEntries = userEventEntries,
                        userRank = unifiedSnapshot.rankProgress.rank,
                        isSignedIn = viewModel.isSignedIn,
                        isBusy = isBusy,
                        onVote = { poll, optionId, votes ->
                            viewModel.votePoll(poll, optionId, votes, unifiedSnapshot)
                        },
                        onJoinEvent = { event, note ->
                            viewModel.joinEvent(event, ownProfile, note, unifiedSnapshot)
                        },
                    )
                    EconomyTab.CLUBS -> EconomyClubsTab(
                        clubs = clubs,
                        memberships = memberships,
                        currentUserId = viewModel.currentUserId,
                        createCost = economyConfig.clubCreateCost,
                        expandCost = economyConfig.clubExpandSlotCost,
                        isSignedIn = viewModel.isSignedIn,
                        isBusy = isBusy,
                        onCreateClub = { name, desc, badge, hex ->
                            viewModel.createClub(ownProfile, name, desc, badge, hex, unifiedSnapshot)
                        },
                        onJoinClub = { viewModel.joinClub(ownProfile, it) },
                        onLeaveClub = { viewModel.leaveClub(it) },
                        onExpandClub = { viewModel.expandClub(it, unifiedSnapshot) },
                    )
                    EconomyTab.AUCTIONS -> EconomyAuctionsTab(
                        auctions = auctions,
                        selectedAuctionBids = selectedAuctionBids,
                        selectedAuctionId = selectedAuctionId,
                        currentUserId = viewModel.currentUserId,
                        availableBalance = unifiedSnapshot.availablePoints,
                        minIncrementPercent = economyConfig.auctionMinIncrementPercent,
                        isSignedIn = viewModel.isSignedIn,
                        isBusy = isBusy,
                        onToggleBids = viewModel::selectAuctionForBids,
                        onPlaceBid = { auction, amount ->
                            viewModel.placeBid(
                                auction = auction,
                                ownProfile = ownProfile,
                                bidAmount = amount,
                                snapshot = unifiedSnapshot,
                                isSanctioned = isSanctioned,
                            )
                        },
                    )
                }
            }
        }
    }
}

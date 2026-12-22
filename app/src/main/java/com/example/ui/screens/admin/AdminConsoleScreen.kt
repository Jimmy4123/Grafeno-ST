package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCosmeticItem
import com.example.ui.theme.FrostedBackdropOverlay
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

private enum class AdminConsoleTab(
    val label: String,
    val icon: ImageVector,
) {
    REPORTS("Reportes", Icons.Rounded.Flag),
    CATALOG("Catálogo", Icons.Rounded.Storefront),
    EVENTS("Eventos", Icons.Rounded.Campaign),
    GIFTS("Regalos", Icons.Rounded.CardGiftcard),
    MODERATION("Cuentas", Icons.Rounded.Block),
    ECONOMY("Economía", Icons.Rounded.Savings),
    ROLES("Roles", Icons.Rounded.Security),
    CUSTOMIZE("Personalizar", Icons.Rounded.AutoAwesome),
    AUDIT("Auditoría", Icons.Rounded.History),
}

@Composable
fun AdminConsoleScreen(
    viewModel: AdminConsoleViewModel,
    ownProfile: PublicUserProfile,
    onBack: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val adminAccess by viewModel.adminAccess.collectAsStateWithLifecycle()

    if (!adminAccess.hasAnyAccess) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = KoriPalette.ErrorRed, modifier = Modifier.size(40.dp))
                    Text("Acceso restringido", style = MaterialTheme.typography.titleLarge, color = KoriPalette.TextPrimary)
                    Text(
                        text = "Este panel solo está disponible para el Super Admin o cuentas con rol delegado activo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriPalette.TextSecondary,
                    )
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = presetTheme.primaryAccent, contentColor = presetTheme.onPrimaryAccent),
                    ) {
                        Text("Volver")
                    }
                }
            }
        }
        return
    }

    val availableTabs = remember(adminAccess) {
        buildList {
            if (adminAccess.canManageReports) add(AdminConsoleTab.REPORTS)
            if (adminAccess.canManageCatalog) add(AdminConsoleTab.CATALOG)
            if (adminAccess.canManageEvents) add(AdminConsoleTab.EVENTS)
            if (adminAccess.canGrantRewards) add(AdminConsoleTab.GIFTS)
            if (adminAccess.canModerateUsers) add(AdminConsoleTab.MODERATION)
            if (adminAccess.canManageEconomy) add(AdminConsoleTab.ECONOMY)
            if (adminAccess.canManageRoles) add(AdminConsoleTab.ROLES)
            if (adminAccess.canCustomizeIdentity) add(AdminConsoleTab.CUSTOMIZE)
            if (adminAccess.canViewAuditLogs) add(AdminConsoleTab.AUDIT)
        }
    }

    val catalogItems by viewModel.adminCatalogItems.collectAsStateWithLifecycle()
    val deletedStarters by viewModel.deletedStarterItems.collectAsStateWithLifecycle()
    val allEvents by viewModel.allEvents.collectAsStateWithLifecycle()
    val communityUsers by viewModel.communityUsers.collectAsStateWithLifecycle()
    val allGrants by viewModel.allGrants.collectAsStateWithLifecycle()
    val allBans by viewModel.allBans.collectAsStateWithLifecycle()
    val economyConfig by viewModel.economyConfig.collectAsStateWithLifecycle()
    val economyInflationMetrics by viewModel.economyInflationMetrics.collectAsStateWithLifecycle()
    val flaggedGifts by viewModel.flaggedGifts.collectAsStateWithLifecycle()
    val economyAdjustments by viewModel.economyAdjustments.collectAsStateWithLifecycle()
    val economySeasons by viewModel.economySeasons.collectAsStateWithLifecycle()
    val economyMissions by viewModel.economyMissions.collectAsStateWithLifecycle()
    val economyPolls by viewModel.economyPolls.collectAsStateWithLifecycle()
    val economyEvents by viewModel.economyEvents.collectAsStateWithLifecycle()
    val economyClubs by viewModel.economyClubs.collectAsStateWithLifecycle()
    val economyAuctions by viewModel.economyAuctions.collectAsStateWithLifecycle()
    val allAdminRoles by viewModel.allAdminRoles.collectAsStateWithLifecycle()
    val roleTemplates by viewModel.roleTemplates.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val securityAlerts by viewModel.securityAlerts.collectAsStateWithLifecycle()
    val moderationReports by viewModel.moderationReports.collectAsStateWithLifecycle()
    val userWarnings by viewModel.userWarnings.collectAsStateWithLifecycle()
    val redeemCodes by viewModel.redeemCodes.collectAsStateWithLifecycle()
    val recentRedemptions by viewModel.recentRedemptions.collectAsStateWithLifecycle()
    val breakdowns by viewModel.selectedUserBreakdowns.collectAsStateWithLifecycle()
    val openReportsCount by viewModel.openReportsCount.collectAsStateWithLifecycle()
    val unackedAlertsCount by viewModel.unackedAlertsCount.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val identitySyncStatus by viewModel.identitySyncStatus.collectAsStateWithLifecycle()

    var selectedTab by remember(availableTabs) {
        mutableStateOf(availableTabs.firstOrNull() ?: AdminConsoleTab.CATALOG)
    }
    LaunchedEffect(availableTabs) {
        if (selectedTab !in availableTabs && availableTabs.isNotEmpty()) {
            selectedTab = availableTabs.first()
        }
    }

    var showCatalogEditor by remember { mutableStateOf(false) }
    var editingStoreItem by remember { mutableStateOf<StoreCosmeticItem?>(null) }
    var editingEvent by remember { mutableStateOf<GlobalEventAnnouncement?>(null) }
    var reportsFilter by remember { mutableStateOf(AdminReportsFilterState()) }
    var giftsSubTab by remember { mutableStateOf(GiftsSubTab.GIFTS) }
    var economySubTab by remember { mutableStateOf(AdminEconomySubTab.PARAMS) }
    var pendingGiftUid by remember { mutableStateOf("") }
    var pendingInspectUid by remember { mutableStateOf("") }

    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val supportsRealtimeBlur = com.example.ui.theme.rememberSupportsRealtimeBlur()
    val backdropLayer = if (supportsRealtimeBlur) rememberGraphicsLayer() else null
    var rootOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var backOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var kpiOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var logoOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var bottomPillOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }

    val glassTint = presetTheme.glassSurfaceElevated.copy(alpha = if (supportsRealtimeBlur) 0.46f else 0.86f)
    val glassBorderBrush = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.24f), presetTheme.glassBorder.copy(alpha = 0.55f)),
    )

    AnimatedContent(
        targetState = showCatalogEditor,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally { it / 6 } + fadeIn(tween(220))) togetherWith fadeOut(tween(160))
            } else {
                fadeIn(tween(200)) togetherWith (slideOutHorizontally { it / 6 } + fadeOut(tween(160)))
            }
        },
        label = "admin_editor_mode_transition",
    ) { isEditorOpen ->
        if (isEditorOpen) {
            AdminCosmeticEditorScreen(
                initialItem = editingStoreItem,
                ownProfile = ownProfile,
                busy = busy,
                onSave = { item ->
                    viewModel.saveStoreItem(item) {
                        showCatalogEditor = false
                        editingStoreItem = null
                    }
                },
                onBack = {
                    showCatalogEditor = false
                    editingStoreItem = null
                },
            )
            return@AnimatedContent
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootOriginInWindow = it.positionInWindow() },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (backdropLayer != null) {
                            Modifier.drawWithContent {
                                backdropLayer.record { this@drawWithContent.drawContent() }
                                drawLayer(backdropLayer)
                            }
                        } else Modifier,
                    ),
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "admin_section_transition",
                ) { activeTab ->
                    val tabListState = rememberLazyListState()
                    LazyColumn(
                        state = tabListState,
                        modifier = Modifier.fillMaxSize().testTag("admin_console_list_${activeTab.name.lowercase()}"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = statusBarTopPadding + 74.dp,
                            bottom = navBarBottomPadding + 94.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "admin_section_banner_${activeTab.name}") {
                            AdminSectionIdentityHeader(tab = activeTab)
                        }

                        when (activeTab) {
                            AdminConsoleTab.REPORTS -> {
                                adminReportsTabItems(
                                    reports = moderationReports,
                                    busy = busy,
                                    filterState = reportsFilter,
                                    onFilterChange = { reportsFilter = it },
                                    onUpdateStatus = viewModel::updateReportStatus,
                                    onDeleteComment = viewModel::deleteReportedComment,
                                    onDeleteReport = viewModel::deleteReport,
                                    onInspectAccount = { uid ->
                                        pendingInspectUid = uid
                                        if (AdminConsoleTab.MODERATION in availableTabs) {
                                            selectedTab = AdminConsoleTab.MODERATION
                                        }
                                    },
                                )
                            }

                            AdminConsoleTab.CATALOG -> {
                                adminCatalogTabItems(
                                    catalogItems = catalogItems,
                                    deletedStarters = deletedStarters,
                                    ownProfile = ownProfile,
                                    busy = busy,
                                    onOpenCreate = { editingStoreItem = null; showCatalogEditor = true },
                                    onEditItem = { item -> editingStoreItem = item; showCatalogEditor = true },
                                    onToggleActive = viewModel::toggleItemActive,
                                    onDeleteAnyItem = viewModel::deleteAnyStoreItem,
                                    onRestoreStarter = viewModel::restoreStarterItem,
                                    onRestoreAllStarters = viewModel::restoreAllStarters,
                                    onPublishBatch = viewModel::publishBatchStoreDrop,
                                )
                            }

                            AdminConsoleTab.EVENTS -> {
                                adminEventsTabItems(
                                    events = allEvents,
                                    busy = busy,
                                    editingEvent = editingEvent,
                                    onEditEvent = { editingEvent = it },
                                    onSaveEvent = { evt ->
                                        viewModel.saveGlobalEvent(evt) { editingEvent = null }
                                    },
                                    onPublishCollection = viewModel::publishEventCollection,
                                    onToggleActive = viewModel::toggleEventActive,
                                    onTogglePinned = viewModel::toggleEventPinned,
                                    onDeleteEvent = viewModel::deleteGlobalEvent,
                                )
                            }

                            AdminConsoleTab.GIFTS -> {
                                adminGiftsTabItems(
                                    users = communityUsers,
                                    catalogItems = catalogItems,
                                    grantsByUser = allGrants,
                                    staffRoles = allAdminRoles,
                                    breakdowns = breakdowns,
                                    redeemCodes = redeemCodes,
                                    recentRedemptions = recentRedemptions,
                                    activeSubTab = giftsSubTab,
                                    onSubTabChange = { giftsSubTab = it },
                                    initialTargetUid = pendingGiftUid,
                                    delegatedGiftCap = economyConfig.delegatedMaxSingleGift,
                                    isSuperAdmin = adminAccess.isSuperAdmin,
                                    busy = busy,
                                    onRequestBreakdown = viewModel::loadAccountPointsBreakdown,
                                    onGiftUser = { targetUid, pointsDelta, resetBonusPoints, addItemIds, note ->
                                        viewModel.giftUserCoinsAndItems(
                                            targetUserId = targetUid,
                                            pointsDelta = pointsDelta,
                                            resetBonusPoints = resetBonusPoints,
                                            addItemIds = addItemIds,
                                            note = note,
                                        )
                                    },
                                    onRevokeGiftedItem = viewModel::revokeGiftedItem,
                                    onGiftTargets = { delta, itemIds, note, overrideUids ->
                                        viewModel.giftAllCommunityUsers(
                                            pointsDelta = delta,
                                            addItemIds = itemIds,
                                            note = note,
                                            targetUidsOverride = overrideUids,
                                        )
                                    },
                                    onSaveCode = viewModel::saveRedeemCode,
                                    onToggleCodeActive = viewModel::toggleRedeemCodeActive,
                                    onDeleteCode = viewModel::deleteRedeemCode,
                                )
                            }

                            AdminConsoleTab.MODERATION -> {
                                adminModerationTabItems(
                                    users = communityUsers,
                                    bansByUser = allBans,
                                    grantsByUser = allGrants,
                                    staffRoles = allAdminRoles,
                                    reports = moderationReports,
                                    warnings = userWarnings,
                                    breakdowns = breakdowns,
                                    adminAccess = adminAccess,
                                    currentUserId = ownProfile.userId,
                                    initialInspectUid = pendingInspectUid,
                                    busy = busy,
                                    onRequestBreakdown = viewModel::loadAccountPointsBreakdown,
                                    onAddWarningOrNote = viewModel::addUserWarningOrNote,
                                    onToggleWarningActive = viewModel::toggleWarningActive,
                                    onQuickGiftUser = { uid ->
                                        pendingGiftUid = uid
                                        giftsSubTab = GiftsSubTab.GIFTS
                                        if (AdminConsoleTab.GIFTS in availableTabs) {
                                            selectedTab = AdminConsoleTab.GIFTS
                                        }
                                    },
                                    onSetBanStatus = { uid, username, banned, reason, duration, sanctionLevel, blockApp, blockComments, hidePublic, blockPoints, blockStore, penaltyDelta, purgeProfile ->
                                        viewModel.setUserBanStatus(
                                            targetUserId = uid,
                                            username = username,
                                            banned = banned,
                                            reason = reason,
                                            duration = duration,
                                            sanctionLevel = sanctionLevel,
                                            blockAppAccess = blockApp,
                                            blockComments = blockComments,
                                            hidePublicProfile = hidePublic,
                                            blockPointEarning = blockPoints,
                                            blockStoreAccess = blockStore,
                                            penaltyPointsDelta = penaltyDelta,
                                            purgePublicProfile = purgeProfile,
                                        )
                                    },
                                    onForceRenameHandle = viewModel::forceRenameUserHandle,
                                )
                            }

                            AdminConsoleTab.ECONOMY -> {
                                adminEconomyTabItems(
                                    economyConfig = economyConfig,
                                    busy = busy,
                                    selectedSubTab = economySubTab,
                                    onSelectSubTab = { economySubTab = it },
                                    inflationMetrics = economyInflationMetrics,
                                    flaggedGifts = flaggedGifts,
                                    adjustments = economyAdjustments,
                                    users = communityUsers,
                                    canAdjust = adminAccess.canManageEconomy || adminAccess.canGrantRewards || adminAccess.isSuperAdmin,
                                    seasons = economySeasons,
                                    missions = economyMissions,
                                    polls = economyPolls,
                                    events = economyEvents,
                                    clubs = economyClubs,
                                    auctions = economyAuctions,
                                    onSaveEconomy = viewModel::saveEconomyConfig,
                                    onSubmitAdjustment = viewModel::applyManualEconomyAdjustment,
                                    onSaveSeason = viewModel::saveEconomySeason,
                                    onSaveMission = viewModel::saveEconomyMission,
                                    onDeleteMission = viewModel::deleteEconomyMission,
                                    onSavePoll = viewModel::saveEconomyPoll,
                                    onDeletePoll = viewModel::deleteEconomyPoll,
                                    onSaveEvent = viewModel::saveEconomyEvent,
                                    onDeleteEvent = viewModel::deleteEconomyEvent,
                                    onDeleteClub = viewModel::deleteClubAsAdmin,
                                    onSaveAuction = viewModel::saveEconomyAuction,
                                    onSetAuctionStatus = viewModel::setAuctionStatus,
                                )
                            }

                            AdminConsoleTab.ROLES -> {
                                adminRolesTabItems(
                                    roles = allAdminRoles,
                                    templates = roleTemplates,
                                    users = communityUsers,
                                    busy = busy,
                                    onUpsertRole = viewModel::upsertAdminRole,
                                    onRevokeRole = viewModel::revokeAdminRole,
                                    onSaveTemplate = viewModel::saveRoleTemplate,
                                    onDeleteTemplate = viewModel::deleteRoleTemplate,
                                )
                            }

                            AdminConsoleTab.CUSTOMIZE -> {
                                adminCustomizationTabItems(
                                    ownProfile = ownProfile,
                                    users = communityUsers,
                                    isSuperAdmin = adminAccess.isSuperAdmin,
                                    busy = busy,
                                    identitySyncStatus = identitySyncStatus,
                                    onSaveIdentity = viewModel::saveAdminIdentityStyle,
                                )
                            }

                            AdminConsoleTab.AUDIT -> {
                                adminAuditTabItems(
                                    logs = auditLogs,
                                    alerts = securityAlerts,
                                    busy = busy,
                                    onAcknowledgeAlert = viewModel::acknowledgeSecurityAlert,
                                )
                            }
                        }

                        item { Spacer(Modifier.size(8.dp)) }
                    }
                }
            }

            if (busy) {
                LinearProgressIndicator(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().height(2.5.dp),
                    color = KoriPalette.BadgeAmber,
                    trackColor = Color.Transparent,
                )
            }

            // Top Floating Blurred Overlay
            Box(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).onGloballyPositioned { backOriginInWindow = it.positionInWindow() }.clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        FrostedBackdropOverlay(backdropLayer, { rootOriginInWindow }, { backOriginInWindow }, glassTint, glassBorderBrush)
                        IconButton(onClick = onBack, modifier = Modifier.fillMaxSize().testTag("admin_console_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = KoriPalette.TextPrimary, modifier = Modifier.size(20.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .onGloballyPositioned { kpiOriginInWindow = it.positionInWindow() }
                            .clip(CircleShape)
                            .testTag("admin_kpi_pill"),
                        contentAlignment = Alignment.Center,
                    ) {
                        FrostedBackdropOverlay(backdropLayer, { rootOriginInWindow }, { kpiOriginInWindow }, glassTint, glassBorderBrush)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CompactAdminStatItem("Reportes", "$openReportsCount", if (openReportsCount > 0) KoriPalette.ErrorRed else presetTheme.primaryAccent, Modifier.weight(1f))
                            StatPillDivider()
                            CompactAdminStatItem("Alertas", "$unackedAlertsCount", if (unackedAlertsCount > 0) KoriPalette.BadgeAmber else KoriPalette.BadgeEmerald, Modifier.weight(1f))
                            StatPillDivider()
                            CompactAdminStatItem("Tienda", "${catalogItems.size}", presetTheme.primaryAccent, Modifier.weight(1f))
                            StatPillDivider()
                            CompactAdminStatItem("Baneos", "${allBans.values.count { it.isActiveAt() }}", KoriPalette.ErrorRed, Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier.size(48.dp).onGloballyPositioned { logoOriginInWindow = it.positionInWindow() }.clip(CircleShape).testTag("admin_console_logo"),
                        contentAlignment = Alignment.Center,
                    ) {
                        FrostedBackdropOverlay(
                            backdropLayer = backdropLayer,
                            rootOriginInWindow = { rootOriginInWindow },
                            targetOriginInWindow = { logoOriginInWindow },
                            tintColor = glassTint,
                            borderBrush = Brush.verticalGradient(listOf(KoriPalette.BadgeAmber.copy(alpha = 0.72f), KoriPalette.BadgeAmber.copy(alpha = 0.30f))),
                            extraOverlay = Brush.radialGradient(listOf(KoriPalette.BadgeAmber.copy(alpha = 0.22f), Color.Transparent)),
                        )
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = stringResource(R.string.admin_store_title), tint = KoriPalette.BadgeAmber, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Bottom Floating Blurred Navigation Pill
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .onGloballyPositioned { bottomPillOriginInWindow = it.positionInWindow() }
                        .clip(CircleShape)
                        .testTag("admin_bottom_nav_pill"),
                    contentAlignment = Alignment.Center,
                ) {
                    FrostedBackdropOverlay(backdropLayer, { rootOriginInWindow }, { bottomPillOriginInWindow }, glassTint, glassBorderBrush, shape = CircleShape)

                    val useEqualWeights = availableTabs.size <= 4
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (useEqualWeights) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        availableTabs.forEach { tab ->
                            val active = selectedTab == tab
                            val tabBg by animateColorAsState(
                                targetValue = if (active) KoriPalette.BadgeAmber.copy(alpha = 0.94f) else Color.Transparent,
                                animationSpec = tween(durationMillis = 190),
                                label = "admin_tab_bg",
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary.copy(alpha = 0.78f),
                                animationSpec = tween(durationMillis = 190),
                                label = "admin_tab_fg",
                            )
                            val badgeCount = when (tab) {
                                AdminConsoleTab.REPORTS -> openReportsCount
                                AdminConsoleTab.AUDIT -> unackedAlertsCount
                                else -> 0
                            }

                            Box(
                                modifier = Modifier
                                    .then(if (useEqualWeights) Modifier.weight(1f) else Modifier.widthIn(min = 70.dp))
                                    .heightIn(min = 50.dp)
                                    .clip(CircleShape)
                                    .background(tabBg)
                                    .then(
                                        if (active) Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape) else Modifier,
                                    )
                                    .clickable { selectedTab = tab }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("admin_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Box {
                                        Icon(tab.icon, contentDescription = tab.label, tint = contentColor, modifier = Modifier.size(17.dp))
                                        if (badgeCount > 0 && !active) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(KoriPalette.ErrorRed),
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSectionIdentityHeader(tab: AdminConsoleTab) {
    val presetTheme = LocalArcticTheme.current
    val subtitle = when (tab) {
        AdminConsoleTab.REPORTS -> "Bandeja unificada de comentarios, perfiles, enlaces y soporte."
        AdminConsoleTab.CATALOG -> "Publica, importa y calibra artículos de perfil y comentarios."
        AdminConsoleTab.EVENTS -> "Anuncios programados, audiencias, prioridad y botón CTA."
        AdminConsoleTab.GIFTS -> "Saldos reales, envíos segmentados, paquetes y códigos de canje."
        AdminConsoleTab.MODERATION -> "Expedientes completos, advertencias, notas internas y suspensiones."
        AdminConsoleTab.ECONOMY -> "Reglas globales, multiplicador, límites y simulador."
        AdminConsoleTab.ROLES -> "Plantillas reutilizables, delegación granular y matriz de acceso."
        AdminConsoleTab.CUSTOMIZE -> "Emblemas, animaciones, estilos de nombre, marcos y sellos exclusivos."
        AdminConsoleTab.AUDIT -> "Alertas de seguridad y registro cronológico filtrable."
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(presetTheme.primaryAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tab.icon, contentDescription = null, tint = presetTheme.primaryAccent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(tab.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = KoriPalette.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = KoriPalette.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CompactAdminStatItem(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 14.sp), fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1, softWrap = false)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp), color = KoriPalette.TextSecondary, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatPillDivider() {
    Box(modifier = Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.12f)))
}

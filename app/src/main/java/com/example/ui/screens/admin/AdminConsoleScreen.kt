package com.example.ui.screens.admin

import android.os.Build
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
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(24.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = KoriPalette.ErrorRed,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = "Acceso restringido",
                        style = MaterialTheme.typography.titleLarge,
                        color = KoriPalette.TextPrimary,
                    )
                    Text(
                        text = "Este panel solo está disponible para el Super Admin o cuentas con rol delegado activo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriPalette.TextSecondary,
                    )
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = presetTheme.primaryAccent,
                            contentColor = presetTheme.onPrimaryAccent,
                        ),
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
            if (adminAccess.canManageCatalog) add(AdminConsoleTab.CATALOG)
            if (adminAccess.canManageEvents) add(AdminConsoleTab.EVENTS)
            if (adminAccess.canGrantRewards) add(AdminConsoleTab.GIFTS)
            if (adminAccess.canModerateUsers) add(AdminConsoleTab.MODERATION)
            if (adminAccess.canManageEconomy) add(AdminConsoleTab.ECONOMY)
            if (adminAccess.canManageRoles) add(AdminConsoleTab.ROLES)
            if (adminAccess.canCustomizeIdentity) add(AdminConsoleTab.CUSTOMIZE)
            if (adminAccess.hasAnyAccess) add(AdminConsoleTab.AUDIT)
        }
    }

    val catalogItems by viewModel.adminCatalogItems.collectAsStateWithLifecycle()
    val deletedStarters by viewModel.deletedStarterItems.collectAsStateWithLifecycle()
    val allEvents by viewModel.allEvents.collectAsStateWithLifecycle()
    val communityUsers by viewModel.communityUsers.collectAsStateWithLifecycle()
    val allGrants by viewModel.allGrants.collectAsStateWithLifecycle()
    val allBans by viewModel.allBans.collectAsStateWithLifecycle()
    val economyConfig by viewModel.economyConfig.collectAsStateWithLifecycle()
    val allAdminRoles by viewModel.allAdminRoles.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    var selectedTab by remember(availableTabs) {
        mutableStateOf(availableTabs.firstOrNull() ?: AdminConsoleTab.AUDIT)
    }
    LaunchedEffect(availableTabs) {
        if (selectedTab !in availableTabs && availableTabs.isNotEmpty()) {
            selectedTab = availableTabs.first()
        }
    }

    var showCatalogEditor by remember { mutableStateOf(false) }
    var editingStoreItem by remember { mutableStateOf<StoreCosmeticItem?>(null) }
    var editingEvent by remember { mutableStateOf<GlobalEventAnnouncement?>(null) }

    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val supportsRealtimeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdropLayer = if (supportsRealtimeBlur) rememberGraphicsLayer() else null
    var rootOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var backOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var kpiOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var logoOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var bottomPillOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }

    val glassTint = presetTheme.glassSurfaceElevated.copy(
        alpha = if (supportsRealtimeBlur) 0.46f else 0.86f,
    )
    val glassBorderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            presetTheme.glassBorder.copy(alpha = 0.55f),
        ),
    )

    AnimatedContent(
        targetState = showCatalogEditor,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally { it / 6 } + fadeIn(tween(220))) togetherWith
                    fadeOut(tween(160))
            } else {
                fadeIn(tween(200)) togetherWith
                    (slideOutHorizontally { it / 6 } + fadeOut(tween(160)))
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
            // Scrollable per-section content fills the screen underneath top & bottom floating pills
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (backdropLayer != null) {
                            Modifier.drawWithContent {
                                backdropLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(backdropLayer)
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "admin_section_transition",
                ) { activeTab ->
                    val tabListState = rememberLazyListState()
                    LazyColumn(
                        state = tabListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("admin_console_list_${activeTab.name.lowercase()}"),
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
                            AdminConsoleTab.CATALOG -> {
                                adminCatalogTabItems(
                                    catalogItems = catalogItems,
                                    deletedStarters = deletedStarters,
                                    ownProfile = ownProfile,
                                    busy = busy,
                                    onOpenCreate = {
                                        editingStoreItem = null
                                        showCatalogEditor = true
                                    },
                                    onEditItem = { item ->
                                        editingStoreItem = item
                                        showCatalogEditor = true
                                    },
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
                                        viewModel.saveGlobalEvent(evt) {
                                            editingEvent = null
                                        }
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
                                    busy = busy,
                                    onGiftUser = { targetUid, pointsDelta, resetBonusPoints, addItemIds, note ->
                                        viewModel.giftUserCoinsAndItems(
                                            targetUserId = targetUid,
                                            pointsDelta = pointsDelta,
                                            resetBonusPoints = resetBonusPoints,
                                            addItemIds = addItemIds,
                                            note = note,
                                        )
                                    },
                                    onGiftAllUsers = viewModel::giftAllCommunityUsers,
                                )
                            }

                            AdminConsoleTab.MODERATION -> {
                                adminModerationTabItems(
                                    users = communityUsers,
                                    bansByUser = allBans,
                                    busy = busy,
                                    onSetBanStatus = viewModel::setUserBanStatus,
                                    onForceRenameHandle = viewModel::forceRenameUserHandle,
                                )
                            }

                            AdminConsoleTab.ECONOMY -> {
                                adminEconomyTabItems(
                                    economyConfig = economyConfig,
                                    busy = busy,
                                    onSaveEconomy = viewModel::saveEconomyConfig,
                                )
                            }

                            AdminConsoleTab.ROLES -> {
                                adminRolesTabItems(
                                    roles = allAdminRoles,
                                    users = communityUsers,
                                    busy = busy,
                                    onUpsertRole = viewModel::upsertAdminRole,
                                    onRevokeRole = viewModel::revokeAdminRole,
                                )
                            }

                            AdminConsoleTab.CUSTOMIZE -> {
                                adminCustomizationTabItems(
                                    ownProfile = ownProfile,
                                    users = communityUsers,
                                    isSuperAdmin = adminAccess.isSuperAdmin,
                                    busy = busy,
                                    onSaveIdentity = viewModel::saveAdminIdentityStyle,
                                )
                            }

                            AdminConsoleTab.AUDIT -> {
                                adminAuditTabItems(logs = auditLogs)
                            }
                        }

                        item { Spacer(Modifier.size(8.dp)) }
                    }
                }
            }

        // Slim top progress indicator overlaid without shifting floating controls
        if (busy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(2.5.dp),
                color = KoriPalette.BadgeAmber,
                trackColor = Color.Transparent,
            )
        }

        // Top Floating Blurred Overlay: Circular Back + Compressed KPI Pill + Admin Logo
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Semi-transparent blurred circular Exit button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .onGloballyPositioned { backOriginInWindow = it.positionInWindow() }
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    FrostedBackdropOverlay(
                        backdropLayer = backdropLayer,
                        rootOriginInWindow = rootOriginInWindow,
                        targetOriginInWindow = backOriginInWindow,
                        tintColor = glassTint,
                        borderBrush = glassBorderBrush,
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("admin_console_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = KoriPalette.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Center: Compressed Floating Blurred KPI Pill
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .onGloballyPositioned { kpiOriginInWindow = it.positionInWindow() }
                        .clip(CircleShape)
                        .testTag("admin_kpi_pill"),
                    contentAlignment = Alignment.Center,
                ) {
                    FrostedBackdropOverlay(
                        backdropLayer = backdropLayer,
                        rootOriginInWindow = rootOriginInWindow,
                        targetOriginInWindow = kpiOriginInWindow,
                        tintColor = glassTint,
                        borderBrush = glassBorderBrush,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompactAdminStatItem(
                            label = "Tienda",
                            value = "${catalogItems.size}",
                            accent = presetTheme.primaryAccent,
                            modifier = Modifier.weight(1f),
                        )
                        StatPillDivider()
                        CompactAdminStatItem(
                            label = "Eventos",
                            value = "${allEvents.count { it.active }}",
                            accent = KoriPalette.BadgeEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        StatPillDivider()
                        CompactAdminStatItem(
                            label = "Regalos",
                            value = "${allGrants.values.count { it.bonusPoints > 0 || it.giftedItemIds.isNotEmpty() }}",
                            accent = KoriPalette.BadgeAmber,
                            modifier = Modifier.weight(1f),
                        )
                        StatPillDivider()
                        CompactAdminStatItem(
                            label = "Baneos",
                            value = "${allBans.values.count { it.isActiveAt() }}",
                            accent = KoriPalette.ErrorRed,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Right: Admin Logo emblem (replaces text header)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .onGloballyPositioned { logoOriginInWindow = it.positionInWindow() }
                        .clip(CircleShape)
                        .testTag("admin_console_logo"),
                    contentAlignment = Alignment.Center,
                ) {
                    FrostedBackdropOverlay(
                        backdropLayer = backdropLayer,
                        rootOriginInWindow = rootOriginInWindow,
                        targetOriginInWindow = logoOriginInWindow,
                        tintColor = glassTint,
                        borderBrush = Brush.verticalGradient(
                            colors = listOf(
                                KoriPalette.BadgeAmber.copy(alpha = 0.72f),
                                KoriPalette.BadgeAmber.copy(alpha = 0.30f),
                            ),
                        ),
                        extraOverlay = Brush.radialGradient(
                            colors = listOf(
                                KoriPalette.BadgeAmber.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                        ),
                    )
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = stringResource(R.string.admin_store_title),
                        tint = KoriPalette.BadgeAmber,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Bottom Floating Blurred Navigation Pill
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .onGloballyPositioned { bottomPillOriginInWindow = it.positionInWindow() }
                    .clip(CircleShape)
                    .testTag("admin_bottom_nav_pill"),
                contentAlignment = Alignment.Center,
            ) {
                FrostedBackdropOverlay(
                    backdropLayer = backdropLayer,
                    rootOriginInWindow = rootOriginInWindow,
                    targetOriginInWindow = bottomPillOriginInWindow,
                    tintColor = glassTint,
                    borderBrush = glassBorderBrush,
                    shape = CircleShape,
                )

                val useEqualWeights = availableTabs.size <= 4
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (useEqualWeights) {
                                Modifier
                            } else {
                                Modifier.horizontalScroll(rememberScrollState())
                            },
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    availableTabs.forEach { tab ->
                        val active = selectedTab == tab
                        val tabBg by animateColorAsState(
                            targetValue = if (active) {
                                KoriPalette.BadgeAmber.copy(alpha = 0.94f)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(durationMillis = 190),
                            label = "admin_tab_bg",
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (active) {
                                presetTheme.onPrimaryAccent
                            } else {
                                KoriPalette.TextPrimary.copy(alpha = 0.78f)
                            },
                            animationSpec = tween(durationMillis = 190),
                            label = "admin_tab_fg",
                        )

                        Box(
                            modifier = Modifier
                                .then(
                                    if (useEqualWeights) {
                                        Modifier.weight(1f)
                                    } else {
                                        Modifier.widthIn(min = 68.dp)
                                    },
                                )
                                .heightIn(min = 50.dp)
                                .clip(CircleShape)
                                .background(tabBg)
                                .then(
                                    if (active) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("admin_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = tab.label,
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
        AdminConsoleTab.CATALOG -> "Publica, importa y calibra artículos de perfil y comentarios."
        AdminConsoleTab.EVENTS -> "Anuncios globales fijados y lanzamientos activos."
        AdminConsoleTab.GIFTS -> "Entrega de puntos y cosméticos a usuarios o comunidad."
        AdminConsoleTab.MODERATION -> "Suspensiones temporales, permanentes y limpieza de alias."
        AdminConsoleTab.ECONOMY -> "Reglas globales de recompensas y límites diarios."
        AdminConsoleTab.ROLES -> "Delegación granular de permisos administrativos."
        AdminConsoleTab.CUSTOMIZE -> "Emblemas, animaciones, estilos de nombre, marcos y sellos exclusivos."
        AdminConsoleTab.AUDIT -> "Registro cronológico de acciones administrativas."
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(presetTheme.primaryAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = presetTheme.primaryAccent,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KoriPalette.TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                lineHeight = 14.sp,
            ),
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
            ),
            color = KoriPalette.TextSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatPillDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(20.dp)
            .background(Color.White.copy(alpha = 0.12f)),
    )
}

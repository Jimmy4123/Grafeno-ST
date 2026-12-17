package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AdminAccessPolicy
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCosmeticItem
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
}

@Composable
fun AdminConsoleScreen(
    viewModel: AdminConsoleViewModel,
    ownProfile: PublicUserProfile,
    onBack: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current

    if (!viewModel.isDeveloperAdmin) {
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
                        text = "Este panel solo está disponible para la cuenta de administrador verificada.",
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

    val catalogItems by viewModel.adminCatalogItems.collectAsStateWithLifecycle()
    val deletedStarters by viewModel.deletedStarterItems.collectAsStateWithLifecycle()
    val allEvents by viewModel.allEvents.collectAsStateWithLifecycle()
    val communityUsers by viewModel.communityUsers.collectAsStateWithLifecycle()
    val allGrants by viewModel.allGrants.collectAsStateWithLifecycle()
    val allBans by viewModel.allBans.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(AdminConsoleTab.CATALOG) }
    var showCatalogEditor by remember { mutableStateOf(false) }
    var editingStoreItem by remember { mutableStateOf<StoreCosmeticItem?>(null) }
    var editingEvent by remember { mutableStateOf<GlobalEventAnnouncement?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Dedicated Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = presetTheme.glassSurfaceElevated,
                border = BorderStroke(1.dp, presetTheme.glassBorder),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_console_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                        tint = KoriPalette.TextPrimary,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = KoriPalette.BadgeAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.admin_store_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = AdminAccessPolicy.DEVELOPER_ADMIN_EMAIL,
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.BadgeAmber,
                )
            }
        }

        if (busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = KoriPalette.BadgeAmber,
                trackColor = presetTheme.glassSurface,
            )
        }

        // KPI Overview Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdminStatChip(
                label = "Tienda",
                value = "${catalogItems.size}",
                accent = presetTheme.primaryAccent,
                modifier = Modifier.weight(1f),
            )
            AdminStatChip(
                label = "Eventos",
                value = "${allEvents.count { it.active }}",
                accent = KoriPalette.BadgeEmerald,
                modifier = Modifier.weight(1f),
            )
            AdminStatChip(
                label = "Regalos",
                value = "${allGrants.values.count { it.bonusPoints > 0 || it.giftedItemIds.isNotEmpty() }}",
                accent = KoriPalette.BadgeAmber,
                modifier = Modifier.weight(1f),
            )
            AdminStatChip(
                label = "Baneos",
                value = "${allBans.values.count { it.banned }}",
                accent = KoriPalette.ErrorRed,
                modifier = Modifier.weight(1f),
            )
        }

        // 4 Dedicated Admin Tabs
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = presetTheme.glassSurfaceElevated.copy(alpha = 0.88f),
            contentPadding = PaddingValues(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AdminConsoleTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) KoriPalette.BadgeAmber else presetTheme.glassSurface.copy(alpha = 0f))
                            .clickable { selectedTab = tab }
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
                                tint = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        feedbackMessage?.let { msg ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                containerColor = presetTheme.infoBannerBg,
                borderColor = KoriPalette.BadgeAmber.copy(alpha = 0.5f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                onClick = viewModel::dismissFeedback,
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextPrimary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("admin_console_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedTab) {
                AdminConsoleTab.CATALOG -> {
                    adminCatalogTabItems(
                        catalogItems = catalogItems,
                        deletedStarters = deletedStarters,
                        ownProfile = ownProfile,
                        busy = busy,
                        editingItem = editingStoreItem,
                        showEditor = showCatalogEditor,
                        onOpenCreate = {
                            editingStoreItem = null
                            showCatalogEditor = true
                        },
                        onEditItem = { item ->
                            editingStoreItem = item
                            showCatalogEditor = true
                        },
                        onCloseEditor = {
                            showCatalogEditor = false
                            editingStoreItem = null
                        },
                        onSaveItem = { item ->
                            viewModel.saveStoreItem(item) {
                                showCatalogEditor = false
                                editingStoreItem = null
                            }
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
                        onPublishBurst = viewModel::publishSpamEventsBurst,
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
                        onGiftUser = viewModel::giftUserCoinsAndItems,
                        onGiftAllUsers = viewModel::giftAllCommunityUsers,
                    )
                }

                AdminConsoleTab.MODERATION -> {
                    adminModerationTabItems(
                        users = communityUsers,
                        bansByUser = allBans,
                        busy = busy,
                        onSetBanStatus = viewModel::setUserBanStatus,
                    )
                }
            }

            item { Spacer(Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun AdminStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = presetTheme.glassSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

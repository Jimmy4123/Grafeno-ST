package com.example.ui.screens.profile

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.network.UrlSecurity
import com.example.data.local.SavedAnimeEntity
import com.example.data.remote.firebase.CommunityLoadState
import com.example.domain.model.PublicUserProfile
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreCosmeticItem
import com.example.domain.model.WatchStatus
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.GlobalEventsBannerStrip
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.ProfileBannerAudioPlayer
import com.example.ui.components.ProfileBannerBackdrop
import com.example.ui.components.ProfileGenreTasteSection
import com.example.ui.components.ProfileHeroShowcaseCard
import com.example.ui.components.ProfilePinnedShowcaseSection
import com.example.ui.components.ProfileRecentActivityCard
import com.example.ui.components.ProfileStatsSection
import com.example.ui.theme.FrostedBackdropOverlay
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.launch

private enum class ProfileHubTab(val labelRes: Int) {
    MY_PROFILE(R.string.profile_tab_me),
    STORE(R.string.profile_tab_store),
    INVENTORY(R.string.profile_tab_inventory),
    COMMUNITY(R.string.profile_tab_community),
}

@Composable
fun ProfileHubScreen(
    viewModel: ProfileViewModel,
    onOpenAdminConsole: () -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenAnime: (String) -> Unit,
    onOpenStats: () -> Unit = {},
    contentBottomPadding: Dp,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val ownProfile by viewModel.ownProfile.collectAsStateWithLifecycle()
    val ownSavedAnime by viewModel.ownSavedAnime.collectAsStateWithLifecycle()
    val communityUsersState by viewModel.communityUsersState.collectAsStateWithLifecycle()
    val storeCatalog by viewModel.storeCatalog.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val economySummary by viewModel.economySummary.collectAsStateWithLifecycle()
    val economyConfig by viewModel.economyConfig.collectAsStateWithLifecycle()
    val adminAccess by viewModel.adminAccess.collectAsStateWithLifecycle()
    val activeGlobalEvents by viewModel.activeGlobalEvents.collectAsStateWithLifecycle()
    val ownAdminGrant by viewModel.ownAdminGrant.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val isStoreBusy by viewModel.isStoreBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedStoreCategory by remember { mutableStateOf(StoreCategory.ALL) }
    var selectedLibraryStatus by remember { mutableStateOf<WatchStatus?>(null) }

    var showEditSheet by remember { mutableStateOf(false) }
    var pendingPurchaseItem by remember { mutableStateOf<StoreCosmeticItem?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isBannerAudioMuted by remember { mutableStateOf(false) }

    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val supportsRealtimeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdropLayer = if (supportsRealtimeBlur) rememberGraphicsLayer() else null
    var rootOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var pillOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var adminOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var pointsOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }

    val glassTint = presetTheme.glassSurfaceElevated.copy(
        alpha = if (supportsRealtimeBlur) 0.44f else 0.80f,
    )
    val glassBorderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            presetTheme.glassBorder.copy(alpha = 0.55f),
        ),
    )

    val profileListState = rememberLazyListState()
    val storeListState = rememberLazyListState()
    val inventoryListState = rememberLazyListState()
    val communityListState = rememberLazyListState()

    val activeHubTab = ProfileHubTab.entries[selectedTab]
    ProfileBannerAudioPlayer(
        audioConfig = ownProfile.bannerAudio,
        enabled = activeHubTab == ProfileHubTab.MY_PROFILE && !showEditSheet && pendingPurchaseItem == null,
        muted = isBannerAudioMuted,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOriginInWindow = it.positionInWindow() },
    ) {
        // Scrollable content fills the entire screen so items glide underneath the floating top bar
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
                targetState = ProfileHubTab.entries[selectedTab],
                transitionSpec = {
                    fadeIn(animationSpec = tween(durationMillis = 190))
                        .togetherWith(fadeOut(animationSpec = tween(durationMillis = 140)))
                },
                label = "profile_hub_tab_transition",
            ) { activeTab ->
                val listState = when (activeTab) {
                    ProfileHubTab.MY_PROFILE -> profileListState
                    ProfileHubTab.STORE -> storeListState
                    ProfileHubTab.INVENTORY -> inventoryListState
                    ProfileHubTab.COMMUNITY -> communityListState
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("profile_hub_list"),
                    contentPadding = if (activeTab == ProfileHubTab.MY_PROFILE) {
                        PaddingValues(
                            top = 0.dp,
                            bottom = contentBottomPadding + 20.dp,
                        )
                    } else {
                        PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = statusBarTopPadding + 74.dp,
                            bottom = contentBottomPadding + 20.dp,
                        )
                    },
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (activeTab) {
                        ProfileHubTab.MY_PROFILE -> {
                            // 1. Unified Edge-to-Edge Hero Showcase (banner flows behind top bar)
                            item(key = "own_hero") {
                                ProfileHeroShowcaseCard(
                                    profile = ownProfile,
                                    isOwnProfile = true,
                                    isGuest = viewModel.isGuest,
                                    onEditClick = { showEditSheet = true },
                                    onOpenStoreClick = {
                                        selectedTab = ProfileHubTab.INVENTORY.ordinal
                                    },
                                    onConnectGoogleClick = {
                                        authError = null
                                        isSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                scope.launch {
                                                    viewModel.clearSkippedAuthOnSignIn()
                                                    isSigningIn = false
                                                }
                                            },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                authError = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = { isSigningIn = false },
                                        )
                                    },
                                    isConnectingGoogle = isSigningIn,
                                    authError = authError,
                                    isAudioMuted = isBannerAudioMuted,
                                    onToggleAudioMute = { isBannerAudioMuted = !isBannerAudioMuted },
                                    isKnownAdmin = adminAccess.hasAnyAccess,
                                    topInsetPadding = statusBarTopPadding + 74.dp,
                                )
                            }

                            if (activeGlobalEvents.isNotEmpty()) {
                                item(key = "own_global_events") {
                                    GlobalEventsBannerStrip(
                                        events = activeGlobalEvents,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }

                            // 2. Estadísticas (4 compact metric tiles)
                            item(key = "own_stats") {
                                ProfileStatsSection(
                                    profile = ownProfile,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }

                            // 3. Vitrina Pública (Top Favoritos Fijados)
                            item(key = "own_pinned") {
                                ProfilePinnedShowcaseSection(
                                    pinnedFavorites = ownProfile.pinnedFavorites,
                                    isOwnProfile = true,
                                    onOpenAnime = onOpenAnime,
                                    onEditFavorites = { showEditSheet = true },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }

                            // 4. Estado Actual & Actividad Reciente
                            item(key = "own_activity") {
                                ProfileRecentActivityCard(
                                    profile = ownProfile,
                                    onClick = onOpenStats,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }

                            // 5. Gráfica de Géneros Favoritos (solo si ya hay datos)
                            if (ownProfile.genreStats.isNotEmpty()) {
                                item(key = "own_genre_chart") {
                                    ProfileGenreTasteSection(
                                        genreStats = ownProfile.genreStats,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }

                            // 6. Public Library Preview
                            item(key = "own_library_header") {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.public_library_section),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KoriPalette.TextPrimary,
                                        )
                                        Text(
                                            text = if (ownProfile.showPublicLibrary) "Visible" else "Privada",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ownProfile.showPublicLibrary) KoriPalette.BadgeEmerald else KoriPalette.TextMuted,
                                        )
                                    }

                                    if (ownProfile.showPublicLibrary && ownSavedAnime.isNotEmpty()) {
                                        val visibleAllowed = remember(ownProfile.visibleStatuses) {
                                            ownProfile.visibleStatuses.map { it.name }.toSet()
                                        }
                                        val visibleList = remember(ownSavedAnime, visibleAllowed) {
                                            ownSavedAnime.filter { it.watchStatus in visibleAllowed }
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item {
                                                OwnLibraryChip(
                                                    label = "Todo (${visibleList.size})",
                                                    selected = selectedLibraryStatus == null,
                                                    onClick = { selectedLibraryStatus = null },
                                                )
                                            }
                                            items(ownProfile.visibleStatuses) { st ->
                                                val count = visibleList.count { it.watchStatus == st.name }
                                                OwnLibraryChip(
                                                    label = "${st.label} ($count)",
                                                    selected = selectedLibraryStatus == st,
                                                    onClick = { selectedLibraryStatus = st },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!ownProfile.showPublicLibrary) {
                                item(key = "own_library_private") {
                                    GlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        contentPadding = PaddingValues(16.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = KoriPalette.TextSecondary)
                                            Text(
                                                text = "Tu biblioteca está oculta para otros usuarios. Puedes activarla desde Editar perfil.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KoriPalette.TextSecondary,
                                            )
                                        }
                                    }
                                }
                            } else if (ownSavedAnime.isEmpty()) {
                                item(key = "own_library_empty") {
                                    GlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        contentPadding = PaddingValues(18.dp),
                                    ) {
                                        Text(
                                            text = "Agrega series a Mi Lista para mostrarlas en tu vitrina pública.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KoriPalette.TextSecondary,
                                        )
                                    }
                                }
                            } else {
                                val visibleAllowed = ownProfile.visibleStatuses.map { it.name }.toSet()
                                val filteredSaved = ownSavedAnime
                                    .filter { it.watchStatus in visibleAllowed }
                                    .filter { selectedLibraryStatus == null || it.watchStatus == selectedLibraryStatus?.name }
                                item(key = "own_library_row") {
                                    if (filteredSaved.isEmpty()) {
                                        GlassCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            contentPadding = PaddingValues(16.dp),
                                        ) {
                                            Text(
                                                text = "Sin títulos en esta categoría.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KoriPalette.TextSecondary,
                                            )
                                        }
                                    } else {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            items(filteredSaved.take(18), key = { it.slug }) { anime ->
                                                CompactSavedAnimeCard(
                                                    anime = anime,
                                                    onClick = { onOpenAnime(anime.slug) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                ProfileHubTab.STORE -> {
                    if (activeGlobalEvents.isNotEmpty()) {
                        item(key = "store_global_events") {
                            GlobalEventsBannerStrip(events = activeGlobalEvents)
                        }
                    }
                    val grant = ownAdminGrant
                    if (grant != null && (grant.bonusPoints > 0 || grant.giftedItemIds.isNotEmpty())) {
                        item(key = "store_admin_gift_banner") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("store_admin_gift_banner"),
                                shape = RoundedCornerShape(18.dp),
                                borderColor = KoriPalette.BadgeAmber.copy(alpha = 0.5f),
                                contentPadding = PaddingValues(12.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "Regalo recibido en tu cuenta",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.BadgeAmber,
                                    )
                                    Text(
                                        text = buildString {
                                            if (grant.bonusPoints > 0) append("+${grant.bonusPoints} pts bonus")
                                            if (grant.bonusPoints > 0 && grant.giftedItemIds.isNotEmpty()) append(" • ")
                                            if (grant.giftedItemIds.isNotEmpty()) append("${grant.giftedItemIds.size} cosméticos desbloqueados")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriPalette.TextPrimary,
                                    )
                                    if (grant.lastGiftNote.isNotBlank()) {
                                        Text(
                                            text = grant.lastGiftNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoriPalette.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    storeCatalogHubItems(
                        ownProfile = ownProfile,
                        catalog = storeCatalog,
                        economy = economySummary,
                        economyConfig = economyConfig,
                        selectedCategory = selectedStoreCategory,
                        onSelectCategory = { selectedStoreCategory = it },
                        isStoreBusy = isStoreBusy,
                        onPurchaseOrEquip = { item ->
                            val owned = viewModel.isItemOwned(item, walletState)
                            val canAfford = economySummary.availablePoints >= item.pricePoints
                            if (!owned && item.pricePoints > 0 && canAfford) {
                                pendingPurchaseItem = item
                            } else {
                                viewModel.purchaseStoreItem(item)
                            }
                        },
                        onUnequipCategory = viewModel::unequipStoreCategory,
                        isItemOwned = { item -> viewModel.isItemOwned(item, walletState) },
                        isItemEquipped = { item -> viewModel.isItemEquipped(item, ownProfile) },
                    )
                }

                ProfileHubTab.INVENTORY -> {
                    inventoryHubItems(
                        ownProfile = ownProfile,
                        catalog = storeCatalog,
                        isStoreBusy = isStoreBusy,
                        onEquipOwned = viewModel::equipStoreItem,
                        onUnequipCategory = viewModel::unequipStoreCategory,
                        onApplyAdjustments = viewModel::saveCustomizationAdjustments,
                        onImportAvatarMedia = { type, value, label, placement ->
                            viewModel.selectOrImportAvatar(type, value, label, placement)
                        },
                        onImportBannerMedia = { type, value, label, placement ->
                            viewModel.selectOrImportBanner(type, value, label, placement)
                        },
                        onImportFrameMedia = { type, value, label, placement ->
                            viewModel.importCustomFrameMedia(type, value, label, placement)
                        },
                        onUpdateBannerAudio = viewModel::updateBannerAudio,
                        isItemOwned = { item -> viewModel.isItemOwned(item, walletState) },
                        isItemEquipped = { item -> viewModel.isItemEquipped(item, ownProfile) },
                    )
                }

                ProfileHubTab.COMMUNITY -> {
                    item(key = "community_search") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("Buscar por nombre, @usuario, estado o insignias…") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = presetTheme.primaryAccent,
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_search_input"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = presetTheme.primaryAccent,
                                unfocusedBorderColor = presetTheme.glassBorder,
                                focusedTextColor = KoriPalette.TextPrimary,
                                unfocusedTextColor = KoriPalette.TextPrimary,
                                focusedContainerColor = presetTheme.glassSurface,
                                unfocusedContainerColor = presetTheme.glassSurface,
                            ),
                        )
                    }

                    item(key = "community_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Directorio de Comunidad",
                                style = MaterialTheme.typography.titleMedium,
                                color = KoriPalette.TextPrimary,
                            )
                            Text(
                                text = "Toca para ver perfil completo",
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextSecondary,
                            )
                        }
                    }

                    when (val st = communityUsersState) {
                        is CommunityLoadState.Loading -> {
                            item(key = "community_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = presetTheme.primaryAccent)
                                }
                            }
                        }

                        is CommunityLoadState.Error -> {
                            item(key = "community_error") {
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(18.dp),
                                ) {
                                    Text(
                                        text = st.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KoriPalette.ErrorRed,
                                    )
                                }
                            }
                        }

                        is CommunityLoadState.Success -> {
                            if (st.data.isEmpty()) {
                                item(key = "community_empty") {
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(20.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonSearch,
                                                contentDescription = null,
                                                tint = presetTheme.primaryAccent,
                                            )
                                            Text(
                                                text = "Aún no hay perfiles públicos que coincidan con tu búsqueda.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = KoriPalette.TextSecondary,
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(st.data, key = { it.userId }) { user ->
                                    CommunityUserCard(
                                        user = user,
                                        onClick = { onOpenPublicProfile(user.userId) },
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

        // Floating Translucent Blurred Top Bar Overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .onGloballyPositioned { pillOriginInWindow = it.positionInWindow() }
                        .clip(CircleShape),
                ) {
                    FrostedBackdropOverlay(
                        backdropLayer = backdropLayer,
                        rootOriginInWindow = rootOriginInWindow,
                        targetOriginInWindow = pillOriginInWindow,
                        tintColor = glassTint,
                        borderBrush = glassBorderBrush,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileHubTab.entries.forEachIndexed { idx, tab ->
                            val active = selectedTab == idx
                            val pillBg by animateColorAsState(
                                targetValue = if (active) {
                                    presetTheme.primaryAccent.copy(alpha = 0.88f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 200),
                                label = "profile_tab_bg",
                            )
                            val labelColor by animateColorAsState(
                                targetValue = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary.copy(alpha = 0.85f),
                                animationSpec = tween(durationMillis = 200),
                                label = "profile_tab_text",
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .clickable { selectedTab = idx }
                                    .padding(horizontal = 11.dp)
                                    .testTag("profile_hub_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = labelColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (adminAccess.hasAnyAccess) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .onGloballyPositioned { adminOriginInWindow = it.positionInWindow() }
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        FrostedBackdropOverlay(
                            backdropLayer = backdropLayer,
                            rootOriginInWindow = rootOriginInWindow,
                            targetOriginInWindow = adminOriginInWindow,
                            tintColor = glassTint,
                            borderBrush = Brush.verticalGradient(
                                colors = listOf(
                                    KoriPalette.BadgeAmber.copy(alpha = 0.72f),
                                    KoriPalette.BadgeAmber.copy(alpha = 0.35f),
                                ),
                            ),
                        )
                        IconButton(
                            onClick = onOpenAdminConsole,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("header_admin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = stringResource(R.string.admin_console_title),
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Circular Points Badge on the far right -> jumps to Tienda
                val pointsValue by animateIntAsState(
                    targetValue = economySummary.availablePoints,
                    animationSpec = tween(durationMillis = 400),
                    label = "header_points_value",
                )
                val pointsFontSize = when {
                    pointsValue >= 10_000 -> 10.sp
                    pointsValue >= 1_000 -> 12.sp
                    else -> 14.sp
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .onGloballyPositioned { pointsOriginInWindow = it.positionInWindow() }
                        .clip(CircleShape)
                        .clickable {
                            selectedTab = ProfileHubTab.STORE.ordinal
                        }
                        .testTag("header_points_pill"),
                    contentAlignment = Alignment.Center,
                ) {
                    FrostedBackdropOverlay(
                        backdropLayer = backdropLayer,
                        rootOriginInWindow = rootOriginInWindow,
                        targetOriginInWindow = pointsOriginInWindow,
                        tintColor = glassTint,
                        borderBrush = Brush.verticalGradient(
                            colors = listOf(
                                KoriPalette.BadgeAmber.copy(alpha = 0.75f),
                                KoriPalette.BadgeAmber.copy(alpha = 0.40f),
                            ),
                        ),
                        borderWidth = 1.5.dp,
                        extraOverlay = Brush.radialGradient(
                            colors = listOf(
                                KoriPalette.BadgeAmber.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                        ),
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "$pointsValue",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = pointsFontSize,
                                lineHeight = pointsFontSize,
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = KoriPalette.TextPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = "pts",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = KoriPalette.BadgeAmber,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
        }
    }

    pendingPurchaseItem?.let { itemToConfirm ->
        StorePurchaseConfirmationDialog(
            item = itemToConfirm,
            availablePoints = economySummary.availablePoints,
            busy = isStoreBusy,
            onConfirm = {
                pendingPurchaseItem = null
                viewModel.purchaseStoreItem(itemToConfirm)
            },
            onDismiss = { pendingPurchaseItem = null },
        )
    }

    if (showEditSheet) {
        ProfileEditSheet(
            profile = ownProfile,
            savedAnime = ownSavedAnime,
            isSaving = isSavingProfile,
            viewModel = viewModel,
            onDismiss = { showEditSheet = false },
        )
    }
}
}

@Composable
private fun OwnLibraryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) presetTheme.primaryAccent else presetTheme.glassSurface,
        border = BorderStroke(1.dp, presetTheme.glassBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
            )
        }
    }
}

@Composable
private fun CompactSavedAnimeCard(
    anime: SavedAnimeEntity,
    onClick: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val safeUrl = remember(anime.posterUrl) { UrlSecurity.validatePublicHttpsUrl(anime.posterUrl) }
    val statusLabel = remember(anime.watchStatus) { WatchStatus.fromName(anime.watchStatus).label }

    GlassCard(
        modifier = Modifier
            .width(124.dp)
            .testTag("own_library_preview_${anime.slug}"),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.74f)
                    .background(presetTheme.glassSurfaceElevated),
            ) {
                if (safeUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(safeUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = anime.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = presetTheme.glassSurfaceElevated.copy(alpha = 0.88f),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = presetTheme.primaryAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = anime.title,
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityUserCard(
    user: PublicUserProfile,
    onClick: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val placement = user.effectiveProfilePlacement
    val cleanBadges = remember(user.badges) {
        user.badges.filter { it.isNotBlank() && !it.equals("Otaku", ignoreCase = true) }.take(3)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_user_${user.userId}"),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                ProfileBannerBackdrop(
                    bannerType = user.bannerType,
                    bannerValue = user.bannerValue,
                    effectConfig = user.activeEffect,
                    bannerAlignX = placement.bannerAlignX,
                    bannerAlignY = placement.bannerAlignY,
                    bannerZoom = placement.bannerZoom,
                    animate = false,
                    playVideo = false,
                    modifier = Modifier.fillMaxSize(),
                )
                if (user.currentStatus.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = presetTheme.bgBottom.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, presetTheme.glassBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(KoriPalette.BadgeEmerald),
                            )
                            Text(
                                text = user.currentStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModularFramedAvatar(
                    avatarType = user.avatarType,
                    avatarValue = user.avatarValue,
                    username = user.username,
                    frameConfig = user.activeFrame,
                    size = 64.dp,
                    frameScale = placement.profileScale,
                    frameOffsetX = placement.profileOffsetX,
                    frameOffsetY = placement.profileOffsetY,
                    frameMediaType = user.frameMediaType,
                    frameMediaValue = user.frameMediaValue,
                    animate = false,
                )
                val userIdentity = remember(user) {
                    com.example.domain.model.AdminIdentityCatalog.resolveEffective(user)
                }
                val handleColor = remember(userIdentity.handleAccentHex, presetTheme.primaryAccent) {
                    if (userIdentity.handleAccentHex.isNotBlank()) {
                        com.example.ui.components.parseIdentityHex(userIdentity.handleAccentHex, presetTheme.primaryAccent)
                    } else {
                        presetTheme.primaryAccent
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    com.example.ui.components.VerifiedIdentityName(
                        text = user.username,
                        profile = user,
                        styleOverride = userIdentity,
                        textStyle = MaterialTheme.typography.titleMedium,
                        defaultColor = KoriPalette.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        badgeSize = 16.dp,
                        animateBadge = false,
                        showPresenceDot = true,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (user.formattedHandle.isNotBlank()) {
                            Text(
                                text = user.formattedHandle,
                                style = MaterialTheme.typography.labelMedium,
                                color = handleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (userIdentity.staffTitle.isNotBlank()) {
                            com.example.ui.components.AdminStaffTitleChip(style = userIdentity)
                        }
                    }
                    if (user.bio.isNotBlank()) {
                        Text(
                            text = user.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriPalette.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (cleanBadges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            cleanBadges.forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = presetTheme.activePillBg,
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = presetTheme.primaryAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${user.savedCount} títulos • ${user.completedCount} completados • ${user.watchedEpisodesCount} eps",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.TextMuted,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Abrir perfil",
                    tint = KoriPalette.TextMuted,
                )
            }
        }
    }
}


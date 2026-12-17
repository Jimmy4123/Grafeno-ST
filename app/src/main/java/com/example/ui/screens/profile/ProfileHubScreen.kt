package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.example.domain.model.WatchStatus
import com.example.ui.auth.GoogleGradientContinueButton
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.GlobalEventsBannerStrip
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.components.ProfileBannerBackdrop
import com.example.ui.components.ProfileHeroShowcaseCard
import com.example.ui.components.ProfilePinnedShowcaseSection
import com.example.ui.components.ProfileRecentActivityCard
import com.example.ui.components.ProfileTasteAndStatsSection
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.launch

private enum class ProfileHubTab(val labelRes: Int) {
    MY_PROFILE(R.string.profile_tab_me),
    STORE(R.string.profile_tab_store),
    COMMUNITY(R.string.profile_tab_community),
}

@Composable
fun ProfileHubScreen(
    viewModel: ProfileViewModel,
    onOpenSettings: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenAnime: (String) -> Unit,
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
    val activeGlobalEvents by viewModel.activeGlobalEvents.collectAsStateWithLifecycle()
    val ownAdminGrant by viewModel.ownAdminGrant.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val isStoreBusy by viewModel.isStoreBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var storeSubTab by remember { mutableStateOf(StoreSubTab.CATALOG) }
    var selectedStoreCategory by remember { mutableStateOf(StoreCategory.ALL) }
    var selectedLibraryStatus by remember { mutableStateOf<WatchStatus?>(null) }

    var showEditSheet by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // Top Header: Title + Points Pill + optional Admin button + Settings button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.nav_profile),
                    style = MaterialTheme.typography.headlineSmall,
                    color = KoriPalette.TextPrimary,
                )
                Text(
                    text = if (viewModel.isGuest) {
                        "Perfil local • Comunidad disponible"
                    } else {
                        "Perfil público sincronizado"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                )
            }

            // Points Pill Shortcut -> jumps to Tienda
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        selectedTab = ProfileHubTab.STORE.ordinal
                        storeSubTab = StoreSubTab.CATALOG
                    }
                    .testTag("header_points_pill"),
                shape = RoundedCornerShape(16.dp),
                color = presetTheme.glassSurfaceElevated,
                border = BorderStroke(1.dp, KoriPalette.BadgeAmber.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stars,
                        contentDescription = "Puntos disponibles",
                        tint = KoriPalette.BadgeAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${economySummary.availablePoints} pts",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = KoriPalette.TextPrimary,
                    )
                }
            }

            if (viewModel.isDeveloperAdmin) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = presetTheme.glassSurfaceElevated,
                    border = BorderStroke(1.dp, KoriPalette.BadgeAmber.copy(alpha = 0.55f)),
                ) {
                    IconButton(
                        onClick = onOpenAdminConsole,
                        modifier = Modifier.testTag("header_admin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = stringResource(R.string.admin_console_title),
                            tint = KoriPalette.BadgeAmber,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = presetTheme.glassSurfaceElevated,
                border = BorderStroke(1.dp, presetTheme.glassBorder),
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = presetTheme.primaryAccent,
                    )
                }
            }
        }

        // 3 Top Navigation Tabs: Mi Perfil | Tienda | Comunidad
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = presetTheme.glassSurfaceElevated.copy(alpha = 0.85f),
            contentPadding = PaddingValues(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ProfileHubTab.entries.forEachIndexed { idx, tab ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) presetTheme.primaryAccent else presetTheme.glassSurface.copy(alpha = 0f))
                            .clickable { selectedTab = idx }
                            .testTag("profile_hub_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) presetTheme.onPrimaryAccent else KoriPalette.TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        statusBanner?.let { banner ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                containerColor = presetTheme.infoBannerBg,
                borderColor = presetTheme.primaryAccent.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = viewModel::dismissBanner,
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.TextPrimary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile_hub_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentBottomPadding + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (ProfileHubTab.entries[selectedTab]) {
                ProfileHubTab.MY_PROFILE -> {
                    // 1. Unified Hero Showcase (exact public appearance)
                    item(key = "own_hero") {
                        ProfileHeroShowcaseCard(
                            profile = ownProfile,
                            isOwnProfile = true,
                            isGuest = viewModel.isGuest,
                            onEditClick = { showEditSheet = true },
                            onOpenStoreClick = {
                                selectedTab = ProfileHubTab.STORE.ordinal
                                storeSubTab = StoreSubTab.INVENTORY
                            },
                        )
                    }

                    if (activeGlobalEvents.isNotEmpty()) {
                        item(key = "own_global_events") {
                            GlobalEventsBannerStrip(events = activeGlobalEvents)
                        }
                    }

                    // Guest Google Sign-In Upsell Card
                    if (viewModel.isGuest) {
                        item(key = "guest_connect") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_guest_connect_card"),
                                shape = RoundedCornerShape(22.dp),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Publica tu perfil y biblioteca en Comunidad",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KoriPalette.TextPrimary,
                                    )
                                    Text(
                                        text = "Personaliza tu avatar, banner y vitrina localmente. Inicia sesión con Google para aparecer en Comunidad y sincronizar tu inventario.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriPalette.TextSecondary,
                                    )
                                    authError?.let { err ->
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoriPalette.ErrorRed,
                                        )
                                    }
                                    GoogleGradientContinueButton(
                                        busy = isSigningIn,
                                        label = if (isSigningIn) {
                                            stringResource(R.string.auth_signing_in)
                                        } else {
                                            stringResource(R.string.auth_sign_in_google)
                                        },
                                        onClick = {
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
                                        modifier = Modifier.testTag("profile_connect_google_button"),
                                    )
                                }
                            }
                        }
                    }

                    // 2. Estado Actual & Actividad Reciente
                    item(key = "own_activity") {
                        ProfileRecentActivityCard(profile = ownProfile)
                    }

                    // 3. Vitrina Pública (Top Favoritos Fijados)
                    item(key = "own_pinned") {
                        ProfilePinnedShowcaseSection(
                            pinnedFavorites = ownProfile.pinnedFavorites,
                            isOwnProfile = true,
                            onOpenAnime = onOpenAnime,
                            onEditFavorites = { showEditSheet = true },
                        )
                    }

                    // 4. Estadísticas y Gráfica de Géneros Favoritos
                    item(key = "own_stats_genres") {
                        ProfileTasteAndStatsSection(profile = ownProfile)
                    }

                    // 5. Public Library Preview
                    item(key = "own_library_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                modifier = Modifier.fillMaxWidth(),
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
                                modifier = Modifier.fillMaxWidth(),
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
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(16.dp),
                                ) {
                                    Text(
                                        text = "Sin títulos en esta categoría.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriPalette.TextSecondary,
                                    )
                                }
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    storeHubItems(
                        ownProfile = ownProfile,
                        catalog = storeCatalog,
                        wallet = walletState,
                        economy = economySummary,
                        selectedSubTab = storeSubTab,
                        onSelectSubTab = { storeSubTab = it },
                        selectedCategory = selectedStoreCategory,
                        onSelectCategory = { selectedStoreCategory = it },
                        isStoreBusy = isStoreBusy,
                        onPurchaseOrEquip = viewModel::purchaseStoreItem,
                        onEquipOwned = viewModel::equipStoreItem,
                        onApplyAdjustments = viewModel::saveCustomizationAdjustments,
                        isItemOwned = { item -> viewModel.isItemOwned(item, walletState) },
                        isItemEquipped = { item -> viewModel.isItemEquipped(item, ownProfile) },
                    )
                }

                ProfileHubTab.COMMUNITY -> {
                    item(key = "community_search") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = { Text("Buscar usuarios, estado o insignias…") },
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
                    bannerAlignX = user.bannerAlignX,
                    bannerAlignY = user.bannerAlignY,
                    animate = false,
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
                    frameScale = user.frameScale,
                    animate = false,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = user.username,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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

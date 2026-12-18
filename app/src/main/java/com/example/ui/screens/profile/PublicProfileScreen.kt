package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.network.UrlSecurity
import com.example.data.remote.firebase.CommunityLoadState
import com.example.domain.model.PublicLibraryItem
import com.example.domain.model.WatchStatus
import com.example.ui.components.ProfileBannerAudioPlayer
import com.example.ui.components.ProfileGenreTasteSection
import com.example.ui.components.ProfileHeroShowcaseCard
import com.example.ui.components.ProfilePinnedShowcaseSection
import com.example.ui.components.ProfileRecentActivityCard
import com.example.ui.components.ProfileStatsSection
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

@Composable
fun PublicProfileScreen(
    userId: String,
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onOpenAnime: (String) -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val profileFlow = remember(userId) { viewModel.observePublicUser(userId) }
    val libraryFlow = remember(userId) { viewModel.observePublicLibrary(userId) }
    val profileState by profileFlow.collectAsStateWithLifecycle(initialValue = CommunityLoadState.Loading)
    val libraryState by libraryFlow.collectAsStateWithLifecycle(initialValue = CommunityLoadState.Loading)
    var selectedStatus by remember { mutableStateOf<WatchStatus?>(null) }
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        when (val st = profileState) {
            is CommunityLoadState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = presetTheme.primaryAccent)
                }
            }

            is CommunityLoadState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassCard(contentPadding = PaddingValues(20.dp)) {
                        Text(
                            text = st.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KoriPalette.ErrorRed,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            is CommunityLoadState.Success -> {
                val user = st.data
                if (user == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassCard(contentPadding = PaddingValues(20.dp)) {
                            Text(
                                text = "Este perfil público aún no está disponible.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KoriPalette.TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    var isBannerAudioMuted by remember(userId) { mutableStateOf(false) }
                    ProfileBannerAudioPlayer(
                        audioConfig = user.bannerAudio,
                        enabled = true,
                        muted = isBannerAudioMuted,
                    )

                    val rawItems = (libraryState as? CommunityLoadState.Success)?.data.orEmpty()
                    val filteredItems = remember(rawItems, selectedStatus) {
                        if (selectedStatus == null) rawItems
                        else rawItems.filter { it.watchStatus == selectedStatus }
                    }
                    val libraryRows = remember(filteredItems) { filteredItems.chunked(2) }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("public_profile_grid"),
                        contentPadding = PaddingValues(top = 0.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // 1. Edge-to-Edge Hero Showcase
                        item(key = "public_hero") {
                            ProfileHeroShowcaseCard(
                                profile = user,
                                isOwnProfile = false,
                                isAudioMuted = isBannerAudioMuted,
                                onToggleAudioMute = { isBannerAudioMuted = !isBannerAudioMuted },
                                topInsetPadding = statusBarTopPadding + 64.dp,
                            )
                        }

                        // 2. Stats Row
                        item(key = "public_stats") {
                            ProfileStatsSection(
                                profile = user,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        // 3. Pinned Top Favorites
                        item(key = "public_pinned") {
                            ProfilePinnedShowcaseSection(
                                pinnedFavorites = user.pinnedFavorites,
                                isOwnProfile = false,
                                onOpenAnime = onOpenAnime,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        // 4. Status & Recent Activity
                        item(key = "public_activity") {
                            ProfileRecentActivityCard(
                                profile = user,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        // 5. Genre Taste Chart
                        if (user.genreStats.isNotEmpty()) {
                            item(key = "public_genre_chart") {
                                ProfileGenreTasteSection(
                                    genreStats = user.genreStats,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }

                        // 6. Public Library Section Header + Filter Chips
                        item(key = "public_library_header") {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.public_library_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KoriPalette.TextPrimary,
                                )
                                if (user.showPublicLibrary) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            StatusFilterChip(
                                                label = "Todo (${rawItems.size})",
                                                selected = selectedStatus == null,
                                                onClick = { selectedStatus = null },
                                            )
                                        }
                                        items(user.visibleStatuses) { status ->
                                            val count = rawItems.count { it.watchStatus == status }
                                            StatusFilterChip(
                                                label = "${status.label} ($count)",
                                                selected = selectedStatus == status,
                                                onClick = { selectedStatus = status },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!user.showPublicLibrary) {
                            item(key = "public_library_private") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    contentPadding = PaddingValues(20.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = KoriPalette.TextSecondary,
                                        )
                                        Text(
                                            text = "Este usuario mantiene su biblioteca en privado.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KoriPalette.TextSecondary,
                                        )
                                    }
                                }
                            }
                        } else if (libraryState is CommunityLoadState.Loading && rawItems.isEmpty()) {
                            item(key = "public_library_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = presetTheme.primaryAccent)
                                }
                            }
                        } else if (filteredItems.isEmpty()) {
                            item(key = "public_library_empty") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    contentPadding = PaddingValues(20.dp),
                                ) {
                                    Text(
                                        text = "No hay títulos públicos en esta categoría.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KoriPalette.TextSecondary,
                                    )
                                }
                            }
                        } else {
                            items(
                                items = libraryRows,
                                key = { row -> "public_row_${row.joinToString("_") { it.slug }}" },
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        PublicLibraryAnimeCard(
                                            item = item,
                                            onClick = { onOpenAnime(item.slug) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Translucent Top Back Bar
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = CircleShape,
            color = presetTheme.glassSurfaceElevated.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, presetTheme.glassBorder),
        ) {
            Row(
                modifier = Modifier.padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("public_profile_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                        tint = presetTheme.primaryAccent,
                    )
                }
                val headerProfile = (profileState as? CommunityLoadState.Success)?.data
                Column {
                    Text(
                        text = headerProfile?.username ?: stringResource(R.string.public_profile_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (headerProfile != null && headerProfile.formattedHandle.isNotBlank()) {
                        Text(
                            text = headerProfile.formattedHandle,
                            style = MaterialTheme.typography.labelSmall,
                            color = presetTheme.primaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusFilterChip(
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) presetTheme.onPrimaryAccent else KoriPalette.TextPrimary,
            )
        }
    }
}

@Composable
private fun PublicLibraryAnimeCard(
    item: PublicLibraryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val safePoster = remember(item.posterUrl) { UrlSecurity.validatePublicHttpsUrl(item.posterUrl) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("public_anime_${item.slug}"),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(presetTheme.glassSurfaceElevated),
            ) {
                if (safePoster != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(safePoster)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = KoriPalette.TextMuted,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                            ),
                        ),
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = presetTheme.glassSurfaceElevated.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = item.watchStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = presetTheme.primaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                item.score?.let { sc ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = String.format("%.1f", sc),
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextPrimary,
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(item.categoryName)
                        if (item.lastWatchedEpisode > 0) {
                            append(" • Ep. ${item.lastWatchedEpisode}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

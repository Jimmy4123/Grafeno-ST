package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import com.example.ui.components.ProfileHeroShowcaseCard
import com.example.ui.components.ProfilePinnedShowcaseSection
import com.example.ui.components.ProfileRecentActivityCard
import com.example.ui.components.ProfileTasteAndStatsSection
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            Text(
                text = (profileState as? CommunityLoadState.Success)?.data?.username
                    ?: stringResource(R.string.public_profile_title),
                style = MaterialTheme.typography.titleLarge,
                color = KoriPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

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
                    val rawItems = (libraryState as? CommunityLoadState.Success)?.data.orEmpty()
                    val filteredItems = remember(rawItems, selectedStatus) {
                        if (selectedStatus == null) rawItems
                        else rawItems.filter { it.watchStatus == selectedStatus }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 144.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("public_profile_grid"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // 1. Unified Hero Showcase
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProfileHeroShowcaseCard(
                                profile = user,
                                isOwnProfile = false,
                            )
                        }

                        // 2. Status & Recent Activity
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProfileRecentActivityCard(profile = user)
                        }

                        // 3. Pinned Top Favorites
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProfilePinnedShowcaseSection(
                                pinnedFavorites = user.pinnedFavorites,
                                isOwnProfile = false,
                                onOpenAnime = onOpenAnime,
                            )
                        }

                        // 4. Stats & Genre Taste Chart
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProfileTasteAndStatsSection(profile = user)
                        }

                        // 5. Public Library Section Header + Filter Chips
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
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
                            item(span = { GridItemSpan(maxLineSpan) }) {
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
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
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
                            items(filteredItems, key = { it.slug }) { item ->
                                PublicLibraryAnimeCard(
                                    item = item,
                                    onClick = { onOpenAnime(item.slug) },
                                )
                            }
                        }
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
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val safePoster = remember(item.posterUrl) { UrlSecurity.validatePublicHttpsUrl(item.posterUrl) }

    GlassCard(
        modifier = Modifier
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

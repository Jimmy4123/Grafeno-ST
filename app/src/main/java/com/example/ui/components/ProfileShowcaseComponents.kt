package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.network.UrlSecurity
import com.example.domain.model.GenreStatEntry
import com.example.domain.model.PinnedFavoriteAnime
import com.example.domain.model.PublicUserProfile
import com.example.ui.screens.stats.StatPillCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

private val ChartPaletteColors = listOf(
    KoriPalette.BadgeCyan,
    KoriPalette.BadgePurple,
    KoriPalette.BadgeTeal,
    KoriPalette.BadgeAmber,
    KoriPalette.BadgeBlue,
    KoriPalette.BadgeEmerald,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileHeroShowcaseCard(
    profile: PublicUserProfile,
    isOwnProfile: Boolean,
    isGuest: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    onOpenStoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    val primaryColor = parseHexColorOrFallback(profile.activeFrame.primaryColorHex, presetTheme.primaryAccent)
    val cleanBadges = remember(profile.badges) {
        profile.badges.filter { it.isNotBlank() && !it.equals("Otaku", ignoreCase = true) }.take(4)
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isOwnProfile) "own_profile_hero_card" else "public_profile_hero_card"),
        shape = RoundedCornerShape(28.dp),
        borderColor = primaryColor.copy(alpha = 0.35f),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Full-bleed Editorial Banner Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp),
            ) {
                ProfileBannerBackdrop(
                    bannerType = profile.bannerType,
                    bannerValue = profile.bannerValue,
                    effectConfig = profile.activeEffect,
                    bannerAlignX = profile.bannerAlignX,
                    bannerAlignY = profile.bannerAlignY,
                    modifier = Modifier.fillMaxSize(),
                )

                // Top status pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = presetTheme.glassSurfaceElevated.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, presetTheme.glassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = when {
                                isOwnProfile && isGuest -> KoriPalette.BadgeAmber
                                profile.showPublicLibrary -> KoriPalette.BadgeEmerald
                                else -> KoriPalette.TextSecondary
                            },
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = when {
                                isOwnProfile && isGuest -> "Perfil local"
                                profile.showPublicLibrary -> "Perfil público"
                                else -> "Lista privada"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriPalette.TextPrimary,
                        )
                    }
                }

                // Bottom-anchored avatar + identity callout
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    ModularFramedAvatar(
                        avatarType = profile.avatarType,
                        avatarValue = profile.avatarValue,
                        username = profile.username,
                        frameConfig = profile.activeFrame,
                        size = 92.dp,
                        frameScale = profile.frameScale,
                        onClick = if (isOwnProfile) onEditClick else null,
                        contentDescriptionText = if (isOwnProfile) "Editar perfil" else "Avatar de ${profile.username}",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = KoriPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (profile.currentStatus.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = presetTheme.bgBottom.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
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
                                        text = profile.currentStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Editorial Profile Details Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (profile.bio.isNotBlank() || isOwnProfile) {
                    Text(
                        text = profile.bio.ifBlank {
                            "Personaliza tu biografía, estado, vitrina de favoritos y estilo visual."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (profile.bio.isNotBlank()) KoriPalette.TextPrimary else KoriPalette.TextSecondary,
                    )
                }

                // Badge collection
                if (cleanBadges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        cleanBadges.forEachIndexed { idx, badge ->
                            val chipTint = ChartPaletteColors[idx % ChartPaletteColors.size]
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = chipTint.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, chipTint.copy(alpha = 0.36f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = chipTint,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KoriPalette.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                if (isOwnProfile && (onEditClick != null || onOpenStoreClick != null)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onEditClick != null) {
                            OutlinedButton(
                                onClick = onEditClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("edit_profile_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, presetTheme.glassBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = KoriPalette.TextPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Editar perfil",
                                    color = KoriPalette.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (onOpenStoreClick != null) {
                            Button(
                                onClick = onOpenStoreClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("open_store_from_profile_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = presetTheme.primaryAccent,
                                    contentColor = presetTheme.onPrimaryAccent,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Tienda y Estilo",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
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

@Composable
fun ProfileRecentActivityCard(
    profile: PublicUserProfile,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    val hasActivity = profile.recentActivityTitle.isNotBlank() || profile.currentStatus.isNotBlank()
    val watchHoursText = remember(profile.totalWatchMinutes) {
        val h = profile.totalWatchMinutes / 60
        val m = profile.totalWatchMinutes % 60
        when {
            h > 0 -> "${h}h ${m}m"
            else -> "${m}m"
        }
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_activity_card"),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TintedIconBadgeCompact(
                        icon = Icons.Rounded.History,
                        tint = presetTheme.primaryAccent,
                    )
                    Text(
                        text = "Estado y Actividad",
                        style = MaterialTheme.typography.titleMedium,
                        color = KoriPalette.TextPrimary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = presetTheme.activePillBg,
                ) {
                    Text(
                        text = "$watchHoursText vistos",
                        style = MaterialTheme.typography.labelSmall,
                        color = presetTheme.primaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (!hasActivity) {
                Text(
                    text = "Sin actividad reciente registrada todavía.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.TextSecondary,
                )
            } else {
                if (profile.recentActivityTitle.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(presetTheme.glassSurfaceElevated.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            tint = presetTheme.primaryAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = profile.recentActivityTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = KoriPalette.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (profile.recentActivityDetail.isNotBlank()) {
                                Text(
                                    text = profile.recentActivityDetail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else if (profile.currentStatus.isNotBlank()) {
                    Text(
                        text = profile.currentStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriPalette.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
fun ProfilePinnedShowcaseSection(
    pinnedFavorites: List<PinnedFavoriteAnime>,
    isOwnProfile: Boolean,
    onOpenAnime: (String) -> Unit,
    onEditFavorites: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_pinned_showcase"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = KoriPalette.BadgeAmber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Vitrina de Favoritos",
                    style = MaterialTheme.typography.titleMedium,
                    color = KoriPalette.TextPrimary,
                )
            }
            if (isOwnProfile && onEditFavorites != null) {
                Text(
                    text = if (pinnedFavorites.isEmpty()) "Fijar top" else "Editar top (${pinnedFavorites.size}/5)",
                    style = MaterialTheme.typography.labelMedium,
                    color = presetTheme.primaryAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEditFavorites)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("edit_pinned_favorites_link"),
                )
            }
        }

        if (pinnedFavorites.isEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(16.dp),
                onClick = if (isOwnProfile) onEditFavorites else null,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = KoriPalette.BadgeAmber,
                    )
                    Text(
                        text = if (isOwnProfile) {
                            "Fija hasta 5 series de tu lista para lucir tu Top personal en la vitrina pública."
                        } else {
                            "Este usuario aún no ha fijado favoritos en su vitrina."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextSecondary,
                    )
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(pinnedFavorites, key = { _, item -> item.slug }) { index, fav ->
                    PinnedFavoriteCard(
                        rank = index + 1,
                        favorite = fav,
                        onClick = { onOpenAnime(fav.slug) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedFavoriteCard(
    rank: Int,
    favorite: PinnedFavoriteAnime,
    onClick: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val safeUrl = remember(favorite.posterUrl) { UrlSecurity.validatePublicHttpsUrl(favorite.posterUrl) }
    val rankColor = when (rank) {
        1 -> KoriPalette.BadgeAmber
        2 -> presetTheme.primaryAccent
        3 -> KoriPalette.BadgePurple
        else -> KoriPalette.TextSecondary
    }

    GlassCard(
        modifier = Modifier
            .width(128.dp)
            .testTag("pinned_favorite_${favorite.slug}"),
        shape = RoundedCornerShape(18.dp),
        borderColor = if (rank == 1) rankColor.copy(alpha = 0.55f) else presetTheme.glassBorder,
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(presetTheme.glassSurfaceElevated),
            ) {
                if (safeUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(safeUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = favorite.title,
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
                            .size(28.dp),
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
                        .padding(7.dp),
                    shape = RoundedCornerShape(9.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, rankColor.copy(alpha = 0.75f)),
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = rankColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                favorite.score?.let { sc ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp),
                        shape = RoundedCornerShape(9.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(11.dp),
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
                modifier = Modifier.padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = favorite.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KoriPalette.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = favorite.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ProfileTasteAndStatsSection(
    profile: PublicUserProfile,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    val watchHoursText = remember(profile.totalWatchMinutes) {
        val h = profile.totalWatchMinutes / 60
        val m = profile.totalWatchMinutes % 60
        if (h > 0) "${h}h" else "${m}m"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Estadísticas y Géneros",
            style = MaterialTheme.typography.titleMedium,
            color = KoriPalette.TextPrimary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatPillCard(
                label = "Episodios",
                value = "${profile.watchedEpisodesCount}",
                modifier = Modifier.weight(1f),
            )
            StatPillCard(
                label = "Completados",
                value = "${profile.completedCount}",
                modifier = Modifier.weight(1f),
            )
            StatPillCard(
                label = "En lista",
                value = "${profile.savedCount}",
                modifier = Modifier.weight(1f),
            )
            StatPillCard(
                label = "Tiempo",
                value = watchHoursText,
                modifier = Modifier.weight(1f),
            )
        }

        GenreDistributionChartCard(
            genreStats = profile.genreStats,
            accentColor = presetTheme.primaryAccent,
        )
    }
}

@Composable
private fun GenreDistributionChartCard(
    genreStats: List<GenreStatEntry>,
    accentColor: Color,
) {
    val presetTheme = LocalArcticTheme.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_genre_chart_card"),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Afinidad por género",
                style = MaterialTheme.typography.titleSmall,
                color = KoriPalette.TextPrimary,
            )
            if (genreStats.isEmpty()) {
                Text(
                    text = "Agrega títulos a tu lista para generar tu gráfica pública de géneros.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.TextSecondary,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Donut chart
                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val total = genreStats.sumOf { it.count }.coerceAtLeast(1).toFloat()
                            val strokeW = 14.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            var startAngle = -90f
                            genreStats.forEachIndexed { idx, entry ->
                                val sweep = (entry.count / total) * 360f
                                val gap = if (genreStats.size > 1) 4f else 0f
                                drawArc(
                                    color = ChartPaletteColors[idx % ChartPaletteColors.size],
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - gap).coerceAtLeast(4f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${genreStats.first().percentage}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                            )
                            Text(
                                text = genreStats.first().genre,
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Horizontal progress bars
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        genreStats.take(5).forEachIndexed { idx, entry ->
                            val barColor = ChartPaletteColors[idx % ChartPaletteColors.size]
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = entry.genre,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${entry.percentage}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = barColor,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(presetTheme.glassSurfaceElevated),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((entry.percentage / 100f).coerceIn(0.06f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(barColor),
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
private fun TintedIconBadgeCompact(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(6.dp)
                .size(16.dp),
        )
    }
}

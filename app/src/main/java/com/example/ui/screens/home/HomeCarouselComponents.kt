package com.example.ui.screens.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.example.data.local.SavedAnimeEntity
import com.example.domain.model.AnimeSummary
import com.example.domain.model.WatchStatus
import com.example.ui.theme.GlassCard
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

@Composable
fun HeroSpotlightPager(
    items: List<AnimeSummary>,
    savedBySlug: Map<String, SavedAnimeEntity>,
    continueBySlug: Map<String, ContinueWatchingItem>,
    onPlayAnime: (AnimeSummary, ContinueWatchingItem?) -> Unit,
    onOpenAnime: (String) -> Unit,
    onToggleSave: (AnimeSummary) -> Unit,
    topSafePadding: Dp = 84.dp,
) {
    if (items.isEmpty()) return
    val preset = LocalArcticTheme.current
    val pagerState = rememberPagerState(pageCount = { items.size })

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(0.dp),
            pageSpacing = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_hero_pager"),
        ) { pageIdx ->
            val anime = items[pageIdx]
            val saved = savedBySlug[anime.slug] != null
            val continueItem = continueBySlug[anime.slug]

            HeroSpotlightCard(
                anime = anime,
                isSaved = saved,
                continueItem = continueItem,
                topSafePadding = topSafePadding,
                onPlay = { onPlayAnime(anime, continueItem) },
                onOpenDetail = { onOpenAnime(anime.slug) },
                onToggleSave = { onToggleSave(anime) },
            )
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.indices.forEach { idx ->
                    val selected = pagerState.currentPage == idx
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 22.dp else 6.dp,
                        animationSpec = spring(),
                        label = "hero_dot_width",
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(
                                if (selected) preset.primaryAccent
                                else KoriPalette.TextMuted.copy(alpha = 0.45f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCard(
    anime: AnimeSummary,
    isSaved: Boolean,
    continueItem: ContinueWatchingItem?,
    topSafePadding: Dp,
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val preset = LocalArcticTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(topSafePadding + 332.dp)
            .clickable(onClick = onOpenDetail)
            .testTag("hero_card_${anime.slug}"),
    ) {
        // Masked cover image: fades smoothly via alpha (DstIn) into the underlying backdrop with zero hard edge
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black,
                                0.52f to Color.Black,
                                0.76f to Color.Black.copy(alpha = 0.52f),
                                0.92f to Color.Black.copy(alpha = 0.12f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            AsyncPosterImage(
                model = anime.posterUrl,
                contentDescription = anime.title,
                fallbackTitle = anime.title,
                fallbackCategory = anime.categoryName,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.25f),
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Soft contrast scrim adapting to active luminance mode (fades to Transparent at bottom)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (preset.isDark) {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to preset.bgTop.copy(alpha = 0.58f),
                                0.22f to Color.Transparent,
                                0.44f to Color.Transparent,
                                0.68f to Color(0x7A05101A),
                                0.86f to Color(0x4D05101A),
                                1.0f to Color.Transparent,
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to preset.bgTop.copy(alpha = 0.56f),
                                0.22f to Color.Transparent,
                                0.40f to Color.Transparent,
                                0.58f to preset.bgMid.copy(alpha = 0.66f),
                                0.76f to preset.bgMid.copy(alpha = 0.90f),
                                0.94f to preset.bgMid.copy(alpha = 0.95f),
                                1.0f to Color.Transparent,
                            ),
                        )
                    },
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topSafePadding + 12.dp,
                    bottom = 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = KoriPalette.MediaOverlaySurface,
                    border = BorderStroke(1.dp, KoriPalette.MediaOverlayBorder),
                ) {
                    Text(
                        text = buildString {
                            append(anime.categoryName.uppercase())
                            if (!anime.status.isNullOrBlank()) {
                                append(" • ${anime.status}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = preset.primaryAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                if (anime.score != null && anime.score > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = KoriPalette.MediaOverlaySurface,
                        border = BorderStroke(1.dp, KoriPalette.MediaOverlayBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = KoriPalette.BadgeAmber,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = String.format("%.1f", anime.score),
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Text(
                text = anime.title,
                style = MaterialTheme.typography.headlineMedium,
                color = KoriPalette.TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (anime.synopsis.isNotBlank()) {
                Text(
                    text = anime.synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hero_play_${anime.slug}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = preset.primaryAccent,
                        contentColor = preset.onPrimaryAccent,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (continueItem != null) {
                            "Continuar Ep. ${continueItem.targetEpisodeNumber}"
                        } else {
                            "Reproducir"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onOpenDetail,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hero_info_${anime.slug}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KoriPalette.MediaOverlaySurface,
                        contentColor = KoriPalette.TextPrimary,
                    ),
                    border = BorderStroke(1.dp, KoriPalette.MediaOverlayBorder),
                ) {
                    Text(
                        text = "Ficha",
                        color = KoriPalette.TextPrimary,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSaved) preset.activePillBg else KoriPalette.MediaOverlaySurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSaved) preset.primaryAccent.copy(alpha = 0.7f) else KoriPalette.MediaOverlayBorder,
                    ),
                ) {
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("hero_save_${anime.slug}"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = if (isSaved) "Quitar de Mi lista" else "Añadir a Mi lista",
                            tint = if (isSaved) preset.primaryAccent else KoriPalette.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeroSpotlightSkeleton(
    topSafePadding: Dp = 84.dp,
) {
    val preset = LocalArcticTheme.current
    val alphaState = rememberSkeletonAlpha()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(topSafePadding + 332.dp)
            .graphicsLayer { alpha = alphaState.value }
            .background(
                Brush.verticalGradient(
                    0.0f to preset.glassSurface,
                    0.72f to preset.glassSurface.copy(alpha = 0.55f),
                    1.0f to Color.Transparent,
                ),
            ),
    )
}

@Composable
fun ContinueWatchingCarouselSection(
    items: List<ContinueWatchingItem>,
    onResume: (ContinueWatchingItem) -> Unit,
    onOpenAnime: (String) -> Unit,
) {
    if (items.isEmpty()) return
    val preset = LocalArcticTheme.current
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continue_watching_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Seguir viendo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KoriPalette.TextPrimary,
            )
            Text(
                text = "${items.size} activos",
                style = MaterialTheme.typography.labelMedium,
                color = KoriPalette.AccentText,
            )
        }

        LazyRow(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { "cw_${it.slug}" }) { item ->
                ContinueWatching16x9Card(
                    item = item,
                    onClick = { onResume(item) },
                    onOpenDetail = { onOpenAnime(item.slug) },
                )
            }
        }
    }
}

@Composable
private fun ContinueWatching16x9Card(
    item: ContinueWatchingItem,
    onClick: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val preset = LocalArcticTheme.current
    val design = com.example.ui.theme.LocalAppDesign.current
    Column(
        modifier = Modifier
            .width(246.dp)
            .clip(design.shapes.cardCompact)
            .clickable(onClick = onClick)
            .testTag("continue_${item.slug}_${item.targetEpisodeNumber}"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            shape = design.shapes.cardCompact,
            color = preset.glassSurface,
            border = BorderStroke(design.elevation.borderWidth, preset.glassBorder),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncPosterImage(
                    model = item.posterUrl,
                    contentDescription = item.animeTitle,
                    fallbackTitle = item.animeTitle,
                    fallbackCategory = "Ep. ${item.targetEpisodeNumber}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (preset.isDark) {
                                    listOf(
                                        Color(0x3305101A),
                                        Color.Transparent,
                                        Color(0xCC05101A),
                                    )
                                } else {
                                    listOf(
                                        Color(0x1405101A),
                                        Color.Transparent,
                                        Color(0x3805101A),
                                    )
                                },
                            ),
                        ),
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = design.shapes.badge,
                    color = KoriPalette.MediaOverlaySurface,
                    border = BorderStroke(
                        if (design.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) 1.5.dp else 1.dp,
                        KoriPalette.MediaOverlayBorder,
                    ),
                ) {
                    Text(
                        text = if (item.isNextEpisode) {
                            "Sig. Ep. ${item.targetEpisodeNumber}"
                        } else {
                            "Ep. ${item.targetEpisodeNumber}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriPalette.AccentText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(42.dp),
                    shape = if (design.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) {
                        design.shapes.badge
                    } else {
                        CircleShape
                    },
                    color = KoriPalette.MediaOverlaySurface,
                    border = BorderStroke(
                        if (design.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) 2.dp else 1.dp,
                        KoriPalette.MediaOverlayBorder,
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Reanudar",
                            tint = KoriPalette.TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                if (item.progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.White.copy(alpha = 0.35f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.progressFraction)
                                .height(4.dp)
                                .background(preset.primaryAccent),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.animeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = KoriPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onOpenDetail,
                modifier = Modifier.testTag("continue_info_${item.slug}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "Ver ficha de ${item.animeTitle}",
                    tint = KoriPalette.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun GenreCarouselSection(
    lane: HomeLaneState,
    savedBySlug: Map<String, SavedAnimeEntity>,
    onOpenAnime: (String) -> Unit,
    onSeeAll: (HomeLaneId) -> Unit,
    onRetry: (HomeLaneId) -> Unit,
) {
    val preset = LocalArcticTheme.current
    val listState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lane_${lane.id.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lane.id.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KoriPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lane.id.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSeeAll(lane.id) }
                    .testTag("lane_see_all_${lane.id.name.lowercase()}")
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Ver todo",
                    style = MaterialTheme.typography.labelMedium,
                    color = KoriPalette.AccentText,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Ver todo ${lane.id.title}",
                    tint = KoriPalette.AccentText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        when (lane.status) {
            LaneLoadStatus.IDLE, LaneLoadStatus.LOADING -> {
                LaneSkeletonRow()
            }
            LaneLoadStatus.ERROR -> {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = lane.errorMessage ?: "Sin respuesta al cargar ${lane.id.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriPalette.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRetry(lane.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reintentar ${lane.id.title}",
                                tint = preset.primaryAccent,
                            )
                        }
                    }
                }
            }
            LaneLoadStatus.READY -> {
                if (lane.items.isEmpty()) {
                    Text(
                        text = "Sin títulos disponibles por el momento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriPalette.TextMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                } else {
                    LazyRow(
                        state = listState,
                        flingBehavior = flingBehavior,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(lane.items, key = { "${lane.id.name}_${it.slug}" }) { anime ->
                            MinimalPosterCard(
                                anime = anime,
                                watchStatus = savedBySlug[anime.slug]?.let { WatchStatus.fromName(it.watchStatus) },
                                onClick = { onOpenAnime(anime.slug) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaneSkeletonRow() {
    val preset = LocalArcticTheme.current
    val design = com.example.ui.theme.LocalAppDesign.current
    val alphaState = rememberSkeletonAlpha()
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false,
    ) {
        items(4) {
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .aspectRatio(0.68f)
                    .clip(design.shapes.cardCompact)
                    .graphicsLayer { alpha = alphaState.value }
                    .background(preset.glassSurface),
            )
        }
    }
}

@Composable
private fun rememberSkeletonAlpha(): androidx.compose.runtime.State<Float> {
    if (com.example.ui.theme.LocalAppDesign.current.reducedMotion) {
        return remember { androidx.compose.runtime.mutableFloatStateOf(0.52f) }
    }
    return rememberInfiniteTransition(label = "skeleton_pulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )
}

@Composable
fun MinimalPosterCard(
    anime: AnimeSummary,
    watchStatus: WatchStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(132.dp),
) {
    val preset = LocalArcticTheme.current
    val design = com.example.ui.theme.LocalAppDesign.current
    Surface(
        modifier = modifier
            .aspectRatio(0.68f)
            .clip(design.shapes.cardCompact)
            .clickable(onClick = onClick)
            .testTag("anime_card_${anime.slug}"),
        shape = design.shapes.cardCompact,
        color = preset.glassSurface,
        border = BorderStroke(
            if (design.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) design.elevation.borderWidth else 1.dp,
            if (design.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) design.colors.border else preset.glassBorder.copy(alpha = 0.55f),
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncPosterImage(
                model = anime.posterUrl,
                contentDescription = anime.title,
                fallbackTitle = anime.title,
                fallbackCategory = anime.categoryName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = if (preset.isDark) 0.15f else 0.06f),
                                0.50f to Color.Transparent,
                                0.76f to Color(0x8805101A),
                                1.0f to Color(0xEB05101A),
                            ),
                        ),
                    ),
            )

            if (watchStatus != null || (anime.score != null && anime.score > 0.0)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (watchStatus != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = KoriPalette.MediaOverlaySurface,
                            border = BorderStroke(0.8.dp, KoriPalette.MediaOverlayBorder),
                        ) {
                            Text(
                                text = watchStatus.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = KoriPalette.BadgeEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (anime.score != null && anime.score > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = KoriPalette.MediaOverlaySurface,
                            border = BorderStroke(0.8.dp, KoriPalette.MediaOverlayBorder),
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
                                    text = String.format("%.1f", anime.score),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = KoriPalette.TextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = anime.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(9.dp),
            )
        }
    }
}

@Composable
fun AsyncPosterImage(
    model: String?,
    contentDescription: String?,
    fallbackTitle: String,
    fallbackCategory: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    secondaryModel: String? = null,
) {
    val context = LocalContext.current
    var useSecondary by remember(model, secondaryModel) { mutableStateOf(false) }
    var showFallback by remember(model, secondaryModel) { mutableStateOf(true) }
    val activeUrl = when {
        !useSecondary && !model.isNullOrBlank() -> model
        !secondaryModel.isNullOrBlank() -> secondaryModel
        else -> null
    }
    val request = remember(activeUrl, context) {
        activeUrl?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(160)
                .build()
        }
    }

    Box(modifier = modifier) {
        if (showFallback || request == null) {
            PosterFallbackArtwork(
                title = fallbackTitle,
                category = fallbackCategory,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = alignment,
                modifier = Modifier.fillMaxSize(),
                onState = { state ->
                    when (state) {
                        is AsyncImagePainter.State.Success -> showFallback = false
                        is AsyncImagePainter.State.Error -> {
                            if (!useSecondary && !secondaryModel.isNullOrBlank() && secondaryModel != model) {
                                useSecondary = true
                                showFallback = true
                            } else {
                                showFallback = true
                            }
                        }
                        else -> Unit
                    }
                },
            )
        }
    }
}

@Composable
fun PosterFallbackArtwork(
    title: String,
    category: String,
    modifier: Modifier = Modifier,
) {
    val preset = LocalArcticTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(preset.activePillBg, preset.bgBottom),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = preset.primaryAccent.copy(alpha = 0.7f),
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = category,
                style = MaterialTheme.typography.labelSmall,
                color = KoriPalette.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

package com.example.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.FrostedBackdropOverlay
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalBackdropCapture

enum class TopLevelTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    HOME(HomeRoute, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    SEARCH(SearchRoute, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    COLLECTION(CollectionRoute, R.string.nav_collection, Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks, "nav_collection"),
    STATS(StatsRoute, R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    PROFILE(ProfileRoute, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingBottomDock(
    selectedTab: TopLevelTab,
    onSelectTab: (TopLevelTab) -> Unit,
    onLongPressProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAppDesign.current
    val backdropCapture = LocalBackdropCapture.current
    val haptic = LocalHapticFeedback.current
    val settingsActionLabel = stringResource(R.string.nav_settings)
    var dockOrigin by remember { mutableStateOf(Offset.Unspecified) }

    val dockShape = tokens.shapes.dock
    val itemShape = tokens.shapes.dockItem
    val borderBrush = remember(
        tokens.style,
        tokens.isDark,
        tokens.colors.floatingGlassBorderTop,
        tokens.colors.floatingGlassBorderBottom,
        tokens.colors.primaryAccent,
        tokens.colors.secondaryAccent,
        tokens.colors.specularTop,
        tokens.colors.specularBottom,
        tokens.colors.border,
    ) {
        when (tokens.style) {
            AppVisualStyle.GLASSMORPHISM -> Brush.linearGradient(
                colors = listOf(
                    tokens.colors.floatingGlassBorderTop,
                    tokens.colors.floatingGlassBorderBottom,
                ),
            )
            AppVisualStyle.HOLOGRAPHIC -> com.example.ui.theme.buildIridescentBorderBrush(
                primary = tokens.colors.primaryAccent,
                secondary = tokens.colors.secondaryAccent,
                specular = tokens.colors.specularTop,
                isDark = tokens.isDark,
                emphasized = false,
            )
            AppVisualStyle.OBSIDIAN -> com.example.ui.theme.buildMetallicBorderBrush(
                specular = tokens.colors.specularTop,
                border = tokens.colors.border,
                bottom = tokens.colors.specularBottom,
                accent = tokens.colors.primaryAccent,
                isDark = tokens.isDark,
                emphasized = false,
            )
            AppVisualStyle.NEOBRUTALISM, AppVisualStyle.MATERIAL_3 -> Brush.linearGradient(
                colors = listOf(tokens.colors.border, tokens.colors.border),
            )
        }
    }
    val extraOverlayBrush = remember(tokens.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.10f else 0.36f),
                Color.Transparent,
            ),
        )
    }
    val activeItemBorderBrush = remember(
        tokens.style,
        tokens.isDark,
        tokens.colors.activePillBorder,
        tokens.colors.primaryAccent,
        tokens.colors.secondaryAccent,
        tokens.colors.specularTop,
        tokens.colors.specularBottom,
        tokens.colors.border,
    ) {
        when (tokens.style) {
            AppVisualStyle.GLASSMORPHISM -> Brush.linearGradient(
                colors = listOf(
                    tokens.colors.activePillBorder,
                    tokens.colors.primaryAccent.copy(alpha = 0.22f),
                ),
            )
            AppVisualStyle.HOLOGRAPHIC -> com.example.ui.theme.buildIridescentBorderBrush(
                primary = tokens.colors.primaryAccent,
                secondary = tokens.colors.secondaryAccent,
                specular = tokens.colors.specularTop,
                isDark = tokens.isDark,
                emphasized = true,
            )
            AppVisualStyle.OBSIDIAN -> com.example.ui.theme.buildMetallicBorderBrush(
                specular = tokens.colors.specularTop,
                border = tokens.colors.borderStrong,
                bottom = tokens.colors.specularBottom,
                accent = tokens.colors.primaryAccent,
                isDark = tokens.isDark,
                emphasized = true,
            )
            AppVisualStyle.NEOBRUTALISM -> Brush.linearGradient(
                colors = listOf(tokens.colors.border, tokens.colors.border),
            )
            AppVisualStyle.MATERIAL_3 -> Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.Transparent),
            )
        }
    }

    val shadowMod = remember(
        tokens.style,
        tokens.colors.shadowColor,
        tokens.elevation.dockShadowElevation,
        dockShape,
    ) {
        when (tokens.style) {
            AppVisualStyle.NEOBRUTALISM -> Modifier
                .padding(end = 4.dp, bottom = 4.dp)
                .drawBehind {
                    drawRoundRect(
                        color = tokens.colors.shadowColor,
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }
            else -> Modifier.shadow(
                elevation = tokens.elevation.dockShadowElevation,
                shape = dockShape,
                ambientColor = tokens.colors.shadowColor,
                spotColor = tokens.colors.shadowColor,
                clip = false,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .then(shadowMod)
                .onGloballyPositioned { coords ->
                    if (tokens.elevation.useOpticalBlur) {
                        val pos = coords.positionInWindow()
                        if (dockOrigin != pos) dockOrigin = pos
                    }
                }
                .clip(dockShape),
        ) {
            if (tokens.style == AppVisualStyle.GLASSMORPHISM) {
                FrostedBackdropOverlay(
                    backdropLayer = backdropCapture?.layer,
                    rootOriginInWindow = backdropCapture?.rootOriginInWindow ?: Offset.Unspecified,
                    targetOriginInWindow = dockOrigin,
                    tintColor = tokens.colors.floatingGlassTint,
                    borderBrush = borderBrush,
                    borderWidth = 1.dp,
                    shape = dockShape,
                    extraOverlay = extraOverlayBrush,
                )
            } else if (tokens.style == AppVisualStyle.HOLOGRAPHIC) {
                val holoSheen = com.example.ui.theme.rememberHolographicSheenBrush(subtle = true)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(tokens.colors.floatingGlassTint, dockShape)
                        .background(holoSheen, dockShape)
                        .border(
                            width = tokens.elevation.borderWidth,
                            brush = borderBrush,
                            shape = dockShape,
                        ),
                )
            } else if (tokens.style == AppVisualStyle.OBSIDIAN) {
                val obsidianSheen = com.example.ui.theme.rememberObsidianSurfaceSheenBrush(elevated = true)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(tokens.colors.floatingGlassTint, dockShape)
                        .background(obsidianSheen, dockShape)
                        .border(
                            width = tokens.elevation.borderWidth,
                            brush = borderBrush,
                            shape = dockShape,
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(tokens.colors.floatingGlassTint, dockShape)
                        .border(
                            width = tokens.elevation.borderWidth,
                            brush = borderBrush,
                            shape = dockShape,
                        ),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopLevelTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val targetTint = when {
                        isSelected && tokens.style == AppVisualStyle.NEOBRUTALISM -> tokens.colors.onPrimaryAccent
                        isSelected -> tokens.colors.onActivePill
                        else -> tokens.colors.textSecondary
                    }
                    val tint by animateColorAsState(
                        targetValue = targetTint,
                        animationSpec = tokens.motion.colorEffectSpec,
                        label = "dock_tint",
                    )
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !tokens.reducedMotion) tokens.motion.pressScale else 1f,
                        animationSpec = tokens.motion.spatialFastSpec,
                        label = "dock_scale",
                    )
                    val neoShift by animateDpAsState(
                        targetValue = if (isPressed && tokens.style == AppVisualStyle.NEOBRUTALISM && !tokens.reducedMotion) 2.dp else 0.dp,
                        animationSpec = tokens.motion.spatialDefaultDpSpec,
                        label = "dock_neo_shift",
                    )
                    val label = stringResource(tab.labelRes)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .offset(x = neoShift, y = neoShift)
                            .clip(itemShape)
                            .then(
                                if (isSelected) {
                                    val selectedBg = if (tokens.style == AppVisualStyle.NEOBRUTALISM) {
                                        tokens.colors.primaryAccent
                                    } else {
                                        tokens.colors.activePillBg
                                    }
                                    Modifier
                                        .background(selectedBg, itemShape)
                                        .border(
                                            width = if (tokens.style == AppVisualStyle.NEOBRUTALISM) 2.dp else 1.dp,
                                            brush = activeItemBorderBrush,
                                            shape = itemShape,
                                        )
                                } else {
                                    Modifier
                                },
                            )
                            .then(
                                if (tab == TopLevelTab.PROFILE) {
                                    Modifier.combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = if (tokens.motion.useRipple) ripple() else null,
                                        onClick = { onSelectTab(tab) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onLongPressProfile()
                                        },
                                        onLongClickLabel = settingsActionLabel,
                                    )
                                } else {
                                    Modifier.clickable(
                                        interactionSource = interactionSource,
                                        indication = if (tokens.motion.useRipple) ripple() else null,
                                        onClick = { onSelectTab(tab) },
                                    )
                                },
                            )
                            .testTag(tab.tag)
                            .padding(horizontal = 2.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = tint,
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

package com.example.ui.screens.player.comments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.media.BannerMediaCache
import com.example.domain.model.CommentSortMode
import com.example.domain.model.MediaSourceType
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.CommentBannerVideoPool
import com.example.ui.theme.ArcticBackdrop
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun EpisodeCommentsSection(
    slug: String,
    episodeNumber: Int,
    viewModel: EpisodeCommentsViewModel,
    onOpenPublicProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val presetTheme = LocalArcticTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    val supportsRealtimeBlur = com.example.ui.theme.rememberSupportsRealtimeBlur()
    val backdropLayer = if (supportsRealtimeBlur) rememberGraphicsLayer() else null
    var commentsAreaOriginInWindow by remember { mutableStateOf(Offset.Unspecified) }
    val composerClearance = when {
        state.showEmojiPanel -> 272.dp
        state.replyTarget != null || state.editingComment != null -> 134.dp
        else -> 80.dp
    }

    val commentsListState = rememberLazyListState()
    val isScrolling by remember { derivedStateOf { commentsListState.isScrollInProgress } }
    val deviceProfile = com.example.core.device.rememberDevicePerformanceProfile()
    val isLowRam = remember(context) { com.example.core.device.DevicePerformance.isLowRamDevice(context) }
    val reduceMotion = com.example.ui.theme.LocalAppDesign.current.reducedMotion
    val isMainVideoPlaying = com.example.ui.screens.player.LocalMainPlaybackActive.current
    val maxVideoSlots = remember(deviceProfile, isLowRam, reduceMotion, isMainVideoPlaying) {
        when {
            isMainVideoPlaying || reduceMotion || isLowRam -> 0
            else -> deviceProfile.commentVideoPoolMaxPlayers.coerceAtLeast(1)
        }
    }
    var settledActiveVideoIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val animateCommentGifs = remember(isScrolling, reduceMotion, isLowRam, isMainVideoPlaying) {
        !isMainVideoPlaying && CommentBannerPlaybackPolicy.shouldAnimateGif(
            isScrolling = isScrolling,
            reduceMotion = reduceMotion,
            isLowRamDevice = isLowRam,
        )
    }

    // Release pooled comment decoders as soon as user leaves comments or switches episode.
    DisposableEffect(slug, episodeNumber) {
        onDispose {
            settledActiveVideoIds = emptySet()
            CommentBannerVideoPool.releaseAll()
        }
    }

    LaunchedEffect(isMainVideoPlaying) {
        if (isMainVideoPlaying) {
            settledActiveVideoIds = emptySet()
            CommentBannerVideoPool.releaseAll()
            BannerMediaCache.cancelPendingPrefetches()
        }
    }

    // Viewport-gated selection: freeze while flinging, pick closest to center once settled.
    LaunchedEffect(commentsListState, state.visibleThreads, state.profilesByUserId, state.expandedReplyParentIds, maxVideoSlots, isMainVideoPlaying) {
        snapshotFlow {
            val layoutInfo = commentsListState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val isMoving = commentsListState.isScrollInProgress
            val visibleItems = layoutInfo.visibleItemsInfo
            Triple(isMoving, viewportCenter, visibleItems)
        }
            .distinctUntilChanged { a, b ->
                a.first == b.first &&
                    a.second == b.second &&
                    a.third.map { it.key to it.offset } == b.third.map { it.key to it.offset }
            }
            .collectLatest { (isMoving, viewportCenter, visibleItems) ->
                if (isMoving || maxVideoSlots <= 0 || isMainVideoPlaying) {
                    settledActiveVideoIds = emptySet()
                    return@collectLatest
                }
                delay(CommentBannerPlaybackPolicy.DEFAULT_SCROLL_SETTLE_DELAY_MS)
                val threadsByRootId = state.visibleThreads.associateBy { it.root.commentId }
                val candidates = buildList {
                    visibleItems.forEach { info ->
                        val rootId = info.key as? String ?: return@forEach
                        val thread = threadsByRootId[rootId] ?: return@forEach
                        val itemCenter = info.offset + (info.size / 2)
                        val distance = itemCenter - viewportCenter
                        val rootProfile = state.profilesByUserId[thread.root.authorId]
                        if (rootProfile != null && rootProfile.isVideoCommentBanner) {
                            add(
                                CommentVideoCandidate(
                                    commentId = thread.root.commentId,
                                    mediaKey = BannerMediaCache.canonicalCacheKey(rootProfile.commentBannerValue),
                                    distanceFromCenterPx = distance,
                                ),
                            )
                        }
                        if (rootId in state.expandedReplyParentIds) {
                            thread.replies.forEach { reply ->
                                val replyProfile = state.profilesByUserId[reply.authorId]
                                if (replyProfile != null && replyProfile.isVideoCommentBanner) {
                                    add(
                                        CommentVideoCandidate(
                                            commentId = reply.commentId,
                                            mediaKey = BannerMediaCache.canonicalCacheKey(replyProfile.commentBannerValue),
                                            distanceFromCenterPx = distance + 48,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
                val selected = CommentBannerPlaybackPolicy.selectActiveCommentVideoSlots(
                    candidates = candidates,
                    maxSlots = maxVideoSlots,
                    isScrolling = false,
                    reduceMotion = reduceMotion,
                )
                settledActiveVideoIds = selected
                // Prefetch only the single primary active HTTPS video banner (never while main anime plays).
                val primaryId = selected.firstOrNull()
                if (primaryId != null && !isMainVideoPlaying) {
                    val primaryAuthorId = state.allComments.firstOrNull { it.commentId == primaryId }?.authorId
                    val primaryProfile = primaryAuthorId?.let { state.profilesByUserId[it] }
                    if (primaryProfile != null &&
                        primaryProfile.commentBannerType == MediaSourceType.HTTPS_URL &&
                        primaryProfile.isVideoCommentBanner
                    ) {
                        BannerMediaCache.prefetchBannerAsync(
                            context = context,
                            rawUrl = primaryProfile.commentBannerValue,
                            isHighPriority = false,
                        )
                    }
                }
            }
    }

    // Key live listener off current (slug, episodeNumber) from player state
    LaunchedEffect(slug, episodeNumber) {
        viewModel.bindEpisode(slug = slug, episodeNumber = episodeNumber)
    }

    val design = LocalAppDesign.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(design.colors.bgMid)
            .imePadding()
            .testTag("player_comments_slot"),
    ) {
            // Section header: Title + count + sort chips + rules button
            CommentsHeaderBar(
                totalCount = state.totalVisibleCount,
                sortMode = state.sortMode,
                onSelectSort = viewModel::setSortMode,
                onOpenRules = viewModel::openRulesDialog,
            )

            HorizontalDivider(color = KoriPalette.DividerSubtle)

            if (state.isBanned) {
                Surface(
                    color = KoriPalette.ErrorRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, KoriPalette.ErrorRed.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = KoriPalette.ErrorRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val restriction = state.commentRestriction
                            Text(
                                text = "Comentarios restringidos en tu cuenta (${restriction?.effectiveSanctionLevel?.label ?: "Sanción"}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriPalette.TextPrimary,
                            )
                            val detail = remember(restriction?.reason, restriction?.expiresAtMs) {
                                buildString {
                                    if (!restriction?.reason.isNullOrBlank()) append("Motivo: ${restriction?.reason}")
                                    val exp = restriction?.expiresAtMs ?: 0L
                                    if (exp > 0L) {
                                        if (isNotEmpty()) append(" • ")
                                        val fmt = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
                                        append("Hasta ${fmt.format(java.util.Date(exp))}")
                                    }
                                }
                            }
                            if (detail.isNotBlank()) {
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriPalette.TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Scrollable comments area extends beneath the semi-transparent blurred composer pill
            ArcticBackdrop(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { commentsAreaOriginInWindow = it.positionInWindow() },
            ) {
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
                    when {
                        state.isLoading -> {
                            CommentsLoadingSkeleton(modifier = Modifier.fillMaxSize())
                        }
                        state.errorMessage != null -> {
                            CommentsErrorState(
                                message = state.errorMessage.orEmpty(),
                                onRetry = viewModel::retry,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = composerClearance),
                            )
                        }
                        state.visibleThreads.isEmpty() -> {
                            CommentsEmptyState(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = composerClearance),
                            )
                        }
                        else -> {
                            LazyColumn(
                                state = commentsListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("comments_lazy_list"),
                                contentPadding = PaddingValues(
                                    start = 10.dp,
                                    end = 10.dp,
                                    top = 8.dp,
                                    bottom = composerClearance,
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(
                                    items = state.visibleThreads,
                                    key = { it.root.commentId },
                                ) { thread ->
                                    CommentThreadCard(
                                        thread = thread,
                                        profilesByUserId = state.profilesByUserId,
                                        economyStatsByUserId = state.economyStatsByUserId,
                                        likedCommentIds = state.likedCommentIds,
                                        revealedSpoilerIds = state.revealedSpoilerIds,
                                        isRepliesExpanded = thread.root.commentId in state.expandedReplyParentIds,
                                        currentUserId = state.currentUserId,
                                        canModerate = state.canModerate,
                                        isCurrentUserAdmin = state.isCurrentUserAdmin,
                                        activeVideoCommentIds = settledActiveVideoIds,
                                        animateCommentGifs = animateCommentGifs,
                                        onAuthorClick = onOpenPublicProfile,
                                        onToggleLike = viewModel::toggleLike,
                                        onReply = viewModel::startReply,
                                        onToggleRevealSpoiler = viewModel::toggleRevealSpoiler,
                                        onToggleExpandReplies = viewModel::toggleExpandReplies,
                                        onEdit = viewModel::startEdit,
                                        onDelete = viewModel::requestDelete,
                                        onReport = viewModel::openReportSheet,
                                    )
                                }

                                if (state.hasMoreRoots) {
                                    item(key = "load_more_comments") {
                                        OutlinedButton(
                                            onClick = viewModel::loadMoreRoots,
                                            border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("comments_load_more_button"),
                                        ) {
                                            Text(
                                                text = "Cargar más comentarios",
                                                color = presetTheme.primaryAccent,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CommentComposerBar(
                    draftText = state.draftText,
                    isSpoiler = state.isSpoiler,
                    isGuest = state.isGuest,
                    isBanned = state.isBanned,
                    isSubmitting = state.isSubmitting,
                    cooldownSecondsRemaining = state.cooldownSecondsRemaining,
                    inputError = state.inputError,
                    replyTarget = state.replyTarget,
                    editingComment = state.editingComment,
                    showEmojiPanel = state.showEmojiPanel,
                    currentUserProfile = state.currentUserProfile,
                    onDraftChanged = viewModel::onDraftChanged,
                    onToggleSpoiler = viewModel::toggleSpoilerDraft,
                    onToggleEmojiPanel = viewModel::toggleEmojiPanel,
                    onCloseEmojiPanel = viewModel::closeEmojiPanel,
                    onCancelContext = viewModel::cancelComposerContext,
                    onSubmit = viewModel::submitComment,
                    onGuestTap = viewModel::requestComposerFocusAsGuest,
                    backdropLayer = backdropLayer,
                    backdropOriginInWindow = commentsAreaOriginInWindow,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
    }

    if (state.showRulesDialog) {
        CommentRulesDialog(onDismiss = viewModel::dismissRulesDialog)
    }

    state.pendingDeleteTarget?.let { target ->
        CommentDeleteConfirmDialog(
            comment = target,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDeleteDialog,
        )
    }

    if (state.reportTarget != null) {
        CommentReportSheet(
            isSubmitting = state.isSubmittingReport,
            onSubmit = viewModel::submitReport,
            onDismiss = viewModel::dismissReportSheet,
        )
    }

    if (state.showGuestAuthDialog) {
        CommentGuestAuthDialog(
            isSigningIn = isSigningIn,
            errorMessage = signInError,
            onSignInClick = {
                if (isSigningIn) return@CommentGuestAuthDialog
                isSigningIn = true
                signInError = null
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = {
                        isSigningIn = false
                        viewModel.dismissGuestAuthDialog()
                    },
                    onAuthCancelled = {
                        isSigningIn = false
                        signInError = context.getString(R.string.auth_error_cancelled)
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        signInError = msg
                    },
                )
            },
            onDismiss = {
                signInError = null
                viewModel.dismissGuestAuthDialog()
            },
        )
    }
}

@Composable
private fun CommentsHeaderBar(
    totalCount: Int,
    sortMode: CommentSortMode,
    onSelectSort: (CommentSortMode) -> Unit,
    onOpenRules: () -> Unit,
) {
    val presetTheme = LocalArcticTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Comentarios",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = KoriPalette.TextPrimary,
        )
        Text(
            text = totalCount.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = KoriPalette.TextSecondary,
        )

        Spacer(modifier = Modifier.weight(1f))

        val design = LocalAppDesign.current
        CommentSortMode.entries.forEach { mode ->
            val selected = mode == sortMode
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(design.shapes.chip)
                    .background(if (selected) presetTheme.activePillBg else Color.Transparent)
                    .then(
                        if (selected && design.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) {
                            Modifier.border(1.5.dp, design.colors.border, design.shapes.chip)
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelectSort(mode) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("comments_sort_${mode.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) KoriPalette.OnActivePill else KoriPalette.TextSecondary,
                )
            }
        }

        IconButton(
            onClick = onOpenRules,
            modifier = Modifier.testTag("comments_rules_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Normas de comentarios",
                tint = KoriPalette.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CommentsLoadingSkeleton(modifier: Modifier = Modifier) {
    val presetTheme = LocalArcticTheme.current
    val design = LocalAppDesign.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(3) {
            Surface(
                shape = design.shapes.cardCompact,
                color = presetTheme.glassSurface.copy(alpha = 0.65f),
                border = BorderStroke(design.elevation.borderWidth, presetTheme.glassBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(presetTheme.glassSurfaceElevated.copy(alpha = 0.55f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(presetTheme.glassSurfaceElevated.copy(alpha = 0.42f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(presetTheme.glassSurfaceElevated.copy(alpha = 0.32f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentsEmptyState(modifier: Modifier = Modifier) {
    val presetTheme = LocalArcticTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Forum,
            contentDescription = null,
            tint = KoriPalette.AccentText.copy(alpha = 0.85f),
            modifier = Modifier.size(38.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Aún no hay comentarios en este episodio",
            style = MaterialTheme.typography.titleSmall,
            color = KoriPalette.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Sé el primero en compartir tu opinión. Recuerda marcar los spoilers.",
            style = MaterialTheme.typography.bodySmall,
            color = KoriPalette.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CommentsErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = KoriPalette.ErrorRed,
            modifier = Modifier.size(34.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = KoriPalette.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = presetTheme.primaryAccent,
                contentColor = presetTheme.onPrimaryAccent,
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("comments_retry_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Reintentar")
        }
    }
}

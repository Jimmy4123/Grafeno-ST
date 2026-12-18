package com.example.ui.screens.player.comments

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CommentThread
import com.example.domain.model.CommentTimeFormatter
import com.example.domain.model.EpisodeComment
import com.example.domain.model.PublicUserProfile
import com.example.ui.components.GlobalCommentIdentityHeader
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

@Composable
fun CommentThreadCard(
    thread: CommentThread,
    profilesByUserId: Map<String, PublicUserProfile>,
    likedCommentIds: Set<String>,
    revealedSpoilerIds: Set<String>,
    isRepliesExpanded: Boolean,
    currentUserId: String,
    canModerate: Boolean,
    onAuthorClick: (String) -> Unit,
    onToggleLike: (EpisodeComment) -> Unit,
    onReply: (EpisodeComment) -> Unit,
    onToggleRevealSpoiler: (String) -> Unit,
    onToggleExpandReplies: (String) -> Unit,
    onEdit: (EpisodeComment) -> Unit,
    onDelete: (EpisodeComment) -> Unit,
    onReport: (EpisodeComment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    val root = thread.root

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("comment_thread_${root.commentId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SingleCommentBlock(
            comment = root,
            profile = profilesByUserId[root.authorId],
            isLiked = root.commentId in likedCommentIds,
            isSpoilerRevealed = root.commentId in revealedSpoilerIds,
            currentUserId = currentUserId,
            canModerate = canModerate,
            isReply = false,
            onAuthorClick = onAuthorClick,
            onToggleLike = { onToggleLike(root) },
            onReply = { onReply(root) },
            onToggleRevealSpoiler = { onToggleRevealSpoiler(root.commentId) },
            onEdit = { onEdit(root) },
            onDelete = { onDelete(root) },
            onReport = { onReport(root) },
        )

        if (thread.replies.isNotEmpty()) {
            val count = thread.replies.size
            Row(
                modifier = Modifier
                    .padding(start = 18.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleExpandReplies(root.commentId) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("comment_toggle_replies_${root.commentId}"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isRepliesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isRepliesExpanded) "Ocultar respuestas" else "Ver respuestas",
                    tint = presetTheme.primaryAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isRepliesExpanded) {
                        "Ocultar respuestas ($count)"
                    } else if (count == 1) {
                        "Ver 1 respuesta"
                    } else {
                        "Ver $count respuestas"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = presetTheme.primaryAccent,
                )
            }

            if (isRepliesExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    thread.replies.forEach { reply ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .width(2.dp)
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(presetTheme.primaryAccent.copy(alpha = 0.28f)),
                            )
                            SingleCommentBlock(
                                comment = reply,
                                profile = profilesByUserId[reply.authorId],
                                isLiked = reply.commentId in likedCommentIds,
                                isSpoilerRevealed = reply.commentId in revealedSpoilerIds,
                                currentUserId = currentUserId,
                                canModerate = canModerate,
                                isReply = true,
                                onAuthorClick = onAuthorClick,
                                onToggleLike = { onToggleLike(reply) },
                                onReply = { onReply(root) },
                                onToggleRevealSpoiler = { onToggleRevealSpoiler(reply.commentId) },
                                onEdit = { onEdit(reply) },
                                onDelete = { onDelete(reply) },
                                onReport = { onReport(reply) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleCommentBlock(
    comment: EpisodeComment,
    profile: PublicUserProfile?,
    isLiked: Boolean,
    isSpoilerRevealed: Boolean,
    currentUserId: String,
    canModerate: Boolean,
    isReply: Boolean,
    onAuthorClick: (String) -> Unit,
    onToggleLike: () -> Unit,
    onReply: () -> Unit,
    onToggleRevealSpoiler: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    var showMenu by remember { mutableStateOf(false) }

    val isOwner = currentUserId.isNotBlank() && currentUserId != "guest" && comment.authorId == currentUserId
    val canDelete = isOwner || canModerate

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = presetTheme.glassSurface.copy(alpha = if (isReply) 0.56f else 0.72f),
        border = BorderStroke(1.dp, presetTheme.glassBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("comment_card_${comment.commentId}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (comment.deleted) {
                Text(
                    text = "Comentario eliminado",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = KoriPalette.TextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                )
            } else {
                val effectiveProfile = remember(profile, comment.authorId, comment.authorNameSnapshot, comment.authorHandleSnapshot) {
                    profile ?: PublicUserProfile(
                        userId = comment.authorId,
                        username = comment.authorNameSnapshot.ifBlank { "Usuario" },
                        handle = comment.authorHandleSnapshot,
                        badges = emptyList(),
                    )
                }
                val timeLabel = remember(comment.createdAtMs, comment.edited) {
                    val base = CommentTimeFormatter.formatRelative(comment.createdAtMs)
                    if (comment.edited) "$base · Editado" else base
                }

                // Reuses the global identity header (banner, frame, effect, avatar, badge) with ZERO banner audio
                GlobalCommentIdentityHeader(
                    profile = effectiveProfile,
                    subtitle = timeLabel,
                    animate = false,
                    onAuthorClick = { onAuthorClick(comment.authorId) },
                    modifier = Modifier.testTag("comment_author_${comment.commentId}"),
                )

                // Plain-text rendering only (never HTML or WebView)
                AnimatedContent(
                    targetState = comment.spoiler && !isSpoilerRevealed,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "spoiler_transition",
                ) { masked ->
                    if (masked) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = KoriPalette.BadgeAmber.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, KoriPalette.BadgeAmber.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onToggleRevealSpoiler)
                                .testTag("comment_spoiler_mask_${comment.commentId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = "Spoiler oculto",
                                    tint = KoriPalette.BadgeAmber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Spoiler · Tocar para revelar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KoriPalette.BadgeAmber,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = comment.body,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 20.sp,
                            ),
                            color = KoriPalette.TextPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                        )
                    }
                }

                // Action row with 48dp accessible touch targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleLike)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("comment_like_${comment.commentId}"),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Quitar me gusta" else "Me gusta",
                            tint = if (isLiked) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = comment.likesCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLiked) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                            fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Normal,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onReply)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("comment_reply_${comment.commentId}"),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = "Responder",
                            tint = KoriPalette.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Responder",
                            style = MaterialTheme.typography.labelMedium,
                            color = KoriPalette.TextSecondary,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("comment_menu_${comment.commentId}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opciones del comentario",
                                tint = KoriPalette.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = presetTheme.glassSurfaceElevated,
                        ) {
                            if (isOwner) {
                                DropdownMenuItem(
                                    text = { Text("Editar", color = KoriPalette.TextPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = presetTheme.primaryAccent,
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onEdit()
                                    },
                                )
                            }
                            if (canDelete) {
                                DropdownMenuItem(
                                    text = { Text("Eliminar", color = KoriPalette.ErrorRed) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = KoriPalette.ErrorRed,
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onDelete()
                                    },
                                )
                            }
                            if (!isOwner) {
                                DropdownMenuItem(
                                    text = { Text("Reportar", color = KoriPalette.TextPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Flag,
                                            contentDescription = null,
                                            tint = KoriPalette.BadgeAmber,
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onReport()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens.player.comments

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CommentSanitizer
import com.example.domain.model.EpisodeComment
import com.example.domain.model.PublicUserProfile
import com.example.ui.components.ModularFramedAvatar
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme

@Composable
fun CommentComposerBar(
    draftText: String,
    isSpoiler: Boolean,
    isGuest: Boolean,
    isBanned: Boolean,
    isSubmitting: Boolean,
    cooldownSecondsRemaining: Int,
    inputError: String?,
    replyTarget: EpisodeComment?,
    editingComment: EpisodeComment?,
    showEmojiPanel: Boolean,
    currentUserProfile: PublicUserProfile?,
    onDraftChanged: (String) -> Unit,
    onToggleSpoiler: () -> Unit,
    onToggleEmojiPanel: () -> Unit,
    onCloseEmojiPanel: () -> Unit,
    onCancelContext: () -> Unit,
    onSubmit: () -> Unit,
    onGuestTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetTheme = LocalArcticTheme.current
    var isFocused by remember { mutableStateOf(false) }
    var textFieldValue by remember { mutableStateOf(TextFieldValue(draftText, TextRange(draftText.length))) }

    // Keep TextFieldValue synced with external state updates (edit mode preload, send clear)
    LaunchedEffect(draftText) {
        if (textFieldValue.text != draftText) {
            val safePos = textFieldValue.selection.end.coerceIn(0, draftText.length)
            textFieldValue = TextFieldValue(
                text = draftText,
                selection = if (draftText.isEmpty()) TextRange.Zero else TextRange(safePos),
            )
        }
    }

    val borderColor = when {
        inputError != null -> KoriPalette.ErrorRed.copy(alpha = 0.72f)
        isSpoiler -> KoriPalette.BadgeAmber.copy(alpha = 0.72f)
        isFocused -> presetTheme.primaryAccent.copy(alpha = 0.75f)
        else -> presetTheme.glassBorder
    }

    val canSend = !isGuest &&
        !isBanned &&
        !isSubmitting &&
        draftText.isNotBlank() &&
        inputError == null &&
        (editingComment != null || cooldownSecondsRemaining == 0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Integrated emoji picker above floating pill
        AnimatedVisibility(
            visible = showEmojiPanel && !isGuest && !isBanned,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            CommentEmojiPanel(
                onSelectEmoji = { emoji ->
                    val current = textFieldValue
                    val start = current.selection.min.coerceIn(0, current.text.length)
                    val end = current.selection.max.coerceIn(start, current.text.length)
                    val nextRaw = buildString {
                        append(current.text.substring(0, start))
                        append(emoji)
                        append(current.text.substring(end))
                    }
                    val cleaned = CommentSanitizer.normalizeForInput(nextRaw)
                    val newCursor = (start + emoji.length).coerceIn(0, cleaned.length)
                    textFieldValue = TextFieldValue(cleaned, TextRange(newCursor))
                    onDraftChanged(cleaned)
                },
                onClose = onCloseEmojiPanel,
            )
        }

        // Context chip: Reply or Edit
        AnimatedVisibility(
            visible = replyTarget != null || editingComment != null,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        ) {
            val label = when {
                editingComment != null -> "Editando comentario"
                replyTarget != null -> {
                    val handle = replyTarget.authorHandleSnapshot.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: replyTarget.authorNameSnapshot
                    "Respondiendo a $handle"
                }
                else -> ""
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = presetTheme.glassSurfaceElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = presetTheme.primaryAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onCancelContext,
                        modifier = Modifier.testTag("comment_context_cancel"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancelar acción",
                            tint = KoriPalette.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Validation error or near-limit character counter
        if (inputError != null || draftText.length >= 420) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = inputError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.ErrorRed,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (draftText.length >= 420) {
                    Text(
                        text = "${draftText.length}/${CommentSanitizer.MAX_COMMENT_LENGTH}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (draftText.length >= 480) KoriPalette.BadgeAmber else KoriPalette.TextSecondary,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        // Floating pill input container
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = presetTheme.glassSurfaceElevated.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("comment_composer_pill"),
        ) {
            if (isGuest) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(onClick = onGuestTap)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = presetTheme.primaryAccent,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "Inicia sesión para escribir un comentario…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = presetTheme.activePillBg,
                        border = BorderStroke(1.dp, presetTheme.primaryAccent.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = "Acceder",
                            style = MaterialTheme.typography.labelMedium,
                            color = presetTheme.primaryAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // User mini avatar
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp, bottom = 7.dp, end = 2.dp)
                            .size(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (currentUserProfile != null) {
                            ModularFramedAvatar(
                                avatarType = currentUserProfile.avatarType,
                                avatarValue = currentUserProfile.avatarValue,
                                username = currentUserProfile.username,
                                frameConfig = currentUserProfile.activeFrame,
                                size = 32.dp,
                                frameScale = 1.0f,
                                frameMediaType = currentUserProfile.frameMediaType,
                                frameMediaValue = currentUserProfile.frameMediaValue,
                                animate = false,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Tu avatar",
                                tint = presetTheme.primaryAccent,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    // Emoji button (48dp touch target)
                    IconButton(
                        onClick = onToggleEmojiPanel,
                        enabled = !isBanned,
                        modifier = Modifier.testTag("comment_emoji_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mood,
                            contentDescription = "Abrir selector de emojis",
                            tint = if (showEmojiPanel) presetTheme.primaryAccent else KoriPalette.TextSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Multiline plain-text field
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (textFieldValue.text.isEmpty()) {
                            Text(
                                text = when {
                                    isBanned -> "Cuenta suspendida"
                                    editingComment != null -> "Editar comentario…"
                                    replyTarget != null -> "Escribe una respuesta…"
                                    else -> "Escribe un comentario…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = KoriPalette.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = { next ->
                                val cleaned = CommentSanitizer.normalizeForInput(next.text)
                                val cursor = next.selection.end.coerceIn(0, cleaned.length)
                                textFieldValue = TextFieldValue(
                                    text = cleaned,
                                    selection = TextRange(cursor),
                                )
                                onDraftChanged(cleaned)
                            },
                            enabled = !isBanned && !isSubmitting,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = KoriPalette.TextPrimary,
                            ),
                            cursorBrush = SolidColor(presetTheme.primaryAccent),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    isFocused = focusState.isFocused
                                    if (focusState.isFocused && showEmojiPanel) {
                                        onCloseEmojiPanel()
                                    }
                                }
                                .testTag("comment_text_input"),
                        )
                    }

                    // Spoiler toggle (48dp touch target)
                    IconButton(
                        onClick = onToggleSpoiler,
                        enabled = !isBanned,
                        modifier = Modifier.testTag("comment_spoiler_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = if (isSpoiler) "Quitar aviso de spoiler" else "Marcar como spoiler",
                            tint = if (isSpoiler) KoriPalette.BadgeAmber else KoriPalette.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Circular send button (48dp touch target with 38dp inner circle)
                    IconButton(
                        onClick = onSubmit,
                        enabled = canSend,
                        modifier = Modifier.testTag("comment_send_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        canSend -> presetTheme.primaryAccent
                                        else -> presetTheme.glassSurface
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isSubmitting -> {
                                    CircularProgressIndicator(
                                        color = presetTheme.onPrimaryAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                editingComment == null && cooldownSecondsRemaining > 0 -> {
                                    Text(
                                        text = "${cooldownSecondsRemaining}s",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KoriPalette.TextSecondary,
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Enviar comentario",
                                        tint = if (canSend) presetTheme.onPrimaryAccent else KoriPalette.TextMuted,
                                        modifier = Modifier.size(18.dp),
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

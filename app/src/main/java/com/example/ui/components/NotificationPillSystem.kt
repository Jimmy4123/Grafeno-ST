package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

enum class NotificationSeverity {
    SUCCESS,
    INFO,
    WARNING,
    ERROR,
}

data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val title: String? = null,
    val severity: NotificationSeverity = NotificationSeverity.INFO,
    val durationMs: Long = defaultDurationFor(severity),
    val dedupKey: String = "${severity.name}:$message",
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    companion object {
        fun defaultDurationFor(severity: NotificationSeverity): Long = when (severity) {
            NotificationSeverity.SUCCESS -> 3_000L
            NotificationSeverity.INFO -> 3_000L
            NotificationSeverity.WARNING -> 4_200L
            NotificationSeverity.ERROR -> 5_000L
        }
    }
}

class AppNotificationHub {
    private val queueMutex = Mutex()
    private val pendingQueue = ArrayDeque<AppNotification>()
    private val _currentNotification = MutableStateFlow<AppNotification?>(null)
    val currentNotification: StateFlow<AppNotification?> = _currentNotification.asStateFlow()

    suspend fun post(
        message: String,
        severity: NotificationSeverity = NotificationSeverity.INFO,
        title: String? = null,
        durationMs: Long = AppNotification.defaultDurationFor(severity),
        dedupKey: String? = null,
    ) {
        val cleanMessage = message.trim()
        if (cleanMessage.isEmpty()) return
        val item = AppNotification(
            message = cleanMessage,
            title = title?.trim()?.takeIf { it.isNotEmpty() },
            severity = severity,
            durationMs = durationMs.coerceIn(1_800L, 8_000L),
            dedupKey = dedupKey?.trim()?.takeIf { it.isNotEmpty() } ?: "${severity.name}:$cleanMessage",
        )
        queueMutex.withLock {
            val active = _currentNotification.value
            if (active != null && active.dedupKey == item.dedupKey) {
                // Refresh timer instead of stacking identical pills
                _currentNotification.value = item
                return
            }
            if (active == null) {
                _currentNotification.value = item
            } else {
                pendingQueue.removeAll { it.dedupKey == item.dedupKey }
                if (pendingQueue.size >= 4) {
                    pendingQueue.removeFirst()
                }
                pendingQueue.addLast(item)
            }
        }
    }

    suspend fun dismissCurrent(notificationId: String? = null) {
        queueMutex.withLock {
            val current = _currentNotification.value ?: return
            if (notificationId != null && current.id != notificationId) return
            _currentNotification.value = pendingQueue.removeFirstOrNull()
        }
    }

    suspend fun clearAll() {
        queueMutex.withLock {
            pendingQueue.clear()
            _currentNotification.value = null
        }
    }
}

@Composable
fun NotificationPillOverlay(
    hub: AppNotificationHub,
    modifier: Modifier = Modifier,
) {
    val activeNotification by hub.currentNotification.collectAsStateWithLifecycle()

    LaunchedEffect(activeNotification?.id) {
        val current = activeNotification ?: return@LaunchedEffect
        delay(current.durationMs)
        hub.dismissCurrent(current.id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = activeNotification != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
        ) {
            AnimatedContent(
                targetState = activeNotification,
                transitionSpec = {
                    (slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(tween(180)))
                        .togetherWith(slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(tween(140)))
                },
                label = "notification_pill_content",
            ) { item ->
                if (item != null) {
                    NotificationPillCard(
                        notification = item,
                        onDismiss = { hub.dismissCurrent(item.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationPillCard(
    notification: AppNotification,
    onDismiss: suspend () -> Unit,
) {
    val tokens = com.example.ui.theme.LocalAppDesign.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val progress = remember(notification.id) { Animatable(1f) }

    LaunchedEffect(notification.id) {
        progress.snapTo(1f)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = notification.durationMs.toInt(),
                easing = LinearEasing,
            ),
        )
    }

    val (accentColor, icon) = when (notification.severity) {
        NotificationSeverity.SUCCESS -> tokens.colors.badgeEmerald to Icons.Rounded.CheckCircle
        NotificationSeverity.INFO -> tokens.colors.primaryAccent to Icons.Rounded.Info
        NotificationSeverity.WARNING -> tokens.colors.badgeAmber to Icons.Rounded.WarningAmber
        NotificationSeverity.ERROR -> tokens.colors.errorRed to Icons.Rounded.ErrorOutline
    }

    val pillShape = tokens.shapes.notification
    val borderColor = when (tokens.style) {
        com.example.ui.theme.AppVisualStyle.NEOBRUTALISM -> tokens.colors.border
        else -> accentColor.copy(alpha = 0.55f)
    }

    val shadowMod = if (tokens.elevation.useHardShadow) {
        Modifier
            .padding(end = 4.dp, bottom = 4.dp)
            .drawBehind {
                drawRoundRect(
                    color = tokens.colors.shadowColor,
                    topLeft = androidx.compose.ui.geometry.Offset(4.dp.toPx(), 4.dp.toPx()),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
    } else {
        Modifier
    }

    Box(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().then(shadowMod)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(notification.id) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -14f) {
                            scope.launch { onDismiss() }
                        }
                    }
                }
                .clip(pillShape)
                .clickable { scope.launch { onDismiss() } }
                .testTag("floating_notification_pill"),
            shape = pillShape,
            color = tokens.colors.surfaceElevated.copy(alpha = if (tokens.style == com.example.ui.theme.AppVisualStyle.GLASSMORPHISM) 0.90f else 1f),
            border = BorderStroke(
                width = tokens.elevation.borderWidth,
                color = borderColor,
            ),
            shadowElevation = if (tokens.elevation.useHardShadow) 0.dp else 12.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = if (tokens.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) tokens.shapes.badge else CircleShape,
                        color = accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(
                            width = if (tokens.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) 2.dp else 1.dp,
                            color = if (tokens.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) tokens.colors.border else accentColor.copy(alpha = 0.35f),
                        ),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        if (!notification.title.isNullOrBlank()) {
                            Text(
                                text = notification.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = notification.message,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = tokens.colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = { scope.launch { onDismiss() } },
                        modifier = Modifier.testTag("dismiss_notification_pill"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar notificación",
                            tint = tokens.colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (tokens.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) 4.dp else 2.5.dp)
                        .background(tokens.colors.dividerSubtle.copy(alpha = if (tokens.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) 0.25f else 0.4f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .height(if (tokens.style == com.example.ui.theme.AppVisualStyle.NEOBRUTALISM) 4.dp else 2.5.dp)
                            .background(accentColor),
                    )
                }
            }
        }
    }
}

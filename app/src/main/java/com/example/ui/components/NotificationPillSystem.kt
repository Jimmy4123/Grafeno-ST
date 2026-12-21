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
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.FrostedBackdropOverlay
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalBackdropCapture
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
    val tokens = LocalAppDesign.current
    val activeNotification by hub.currentNotification.collectAsStateWithLifecycle()

    LaunchedEffect(activeNotification?.id) {
        val current = activeNotification ?: return@LaunchedEffect
        delay(current.durationMs)
        hub.dismissCurrent(current.id)
    }

    val enterTransition = if (tokens.reducedMotion) {
        fadeIn(tween(tokens.motion.overlayDurationMs))
    } else {
        slideInVertically(
            animationSpec = tween(tokens.motion.overlayDurationMs),
            initialOffsetY = { -it },
        ) + fadeIn(tween(tokens.motion.overlayDurationMs))
    }
    val exitTransition = if (tokens.reducedMotion) {
        fadeOut(tween(tokens.motion.overlayDurationMs))
    } else {
        slideOutVertically(
            animationSpec = tween(tokens.motion.overlayDurationMs),
            targetOffsetY = { -it },
        ) + fadeOut(tween(tokens.motion.overlayDurationMs))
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
            enter = enterTransition,
            exit = exitTransition,
        ) {
            AnimatedContent(
                targetState = activeNotification,
                transitionSpec = {
                    if (tokens.reducedMotion) {
                        fadeIn(tween(110)).togetherWith(fadeOut(tween(90)))
                    } else {
                        (slideInVertically(initialOffsetY = { -it / 2 }) + fadeIn(tween(180)))
                            .togetherWith(slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(tween(140)))
                    }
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
    val tokens = LocalAppDesign.current
    val c = tokens.colors
    val backdropCapture = LocalBackdropCapture.current
    val scope = rememberCoroutineScope()
    val progress = remember(notification.id) { Animatable(1f) }
    var cardOrigin by remember { mutableStateOf(Offset.Unspecified) }

    LaunchedEffect(notification.id, tokens.reducedMotion) {
        progress.snapTo(1f)
        if (!tokens.reducedMotion) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = notification.durationMs.toInt(),
                    easing = LinearEasing,
                ),
            )
        }
    }

    val (accentColor, icon) = when (notification.severity) {
        NotificationSeverity.SUCCESS -> c.badgeEmerald to Icons.Rounded.CheckCircle
        NotificationSeverity.INFO -> c.accentText to Icons.Rounded.Info
        NotificationSeverity.WARNING -> c.badgeAmber to Icons.Rounded.WarningAmber
        NotificationSeverity.ERROR -> c.errorRed to Icons.Rounded.ErrorOutline
    }

    val pillShape = tokens.shapes.notification
    val isGlass = tokens.style == AppVisualStyle.GLASSMORPHISM
    val isNeo = tokens.style == AppVisualStyle.NEOBRUTALISM
    val isHolo = tokens.style == AppVisualStyle.HOLOGRAPHIC
    val isObsidian = tokens.style == AppVisualStyle.OBSIDIAN

    val borderBrush = remember(tokens.style, tokens.isDark, accentColor, c.border, c.specularTop, c.specularBottom, c.secondaryAccent) {
        when (tokens.style) {
            AppVisualStyle.NEOBRUTALISM -> Brush.linearGradient(listOf(c.border, c.border))
            AppVisualStyle.GLASSMORPHISM -> Brush.linearGradient(
                listOf(
                    c.specularTop.copy(alpha = if (tokens.isDark) 0.65f else 0.96f),
                    accentColor.copy(alpha = 0.58f),
                ),
            )
            AppVisualStyle.MATERIAL_3 -> Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.42f), accentColor.copy(alpha = 0.42f)),
            )
            AppVisualStyle.HOLOGRAPHIC -> com.example.ui.theme.buildIridescentBorderBrush(
                primary = accentColor,
                secondary = c.secondaryAccent,
                specular = c.specularTop,
                isDark = tokens.isDark,
                emphasized = true,
            )
            AppVisualStyle.OBSIDIAN -> com.example.ui.theme.buildMetallicBorderBrush(
                specular = c.specularTop,
                border = c.border,
                bottom = c.specularBottom,
                accent = accentColor,
                isDark = tokens.isDark,
                emphasized = true,
            )
        }
    }

    val containerTint = when (tokens.style) {
        AppVisualStyle.GLASSMORPHISM -> c.surfaceElevated.copy(alpha = if (backdropCapture?.layer != null) 0.68f else 0.92f)
        AppVisualStyle.NEOBRUTALISM -> c.surface
        AppVisualStyle.MATERIAL_3 -> c.surfaceContainerHigh
        AppVisualStyle.HOLOGRAPHIC -> c.surfaceContainerHigh.copy(alpha = if (tokens.isDark) 0.95f else 0.97f)
        AppVisualStyle.OBSIDIAN -> c.surfaceContainerHigh
    }

    val shadowMod = when (tokens.style) {
        AppVisualStyle.NEOBRUTALISM -> Modifier
            .padding(end = 4.dp, bottom = 4.dp)
            .drawBehind {
                val off = 4.dp.toPx()
                val r = 6.dp.toPx()
                drawRoundRect(
                    color = c.shadowColor,
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(r, r),
                )
            }
        AppVisualStyle.GLASSMORPHISM -> Modifier.shadow(
            elevation = 14.dp,
            shape = pillShape,
            ambientColor = c.shadowColor,
            spotColor = c.shadowColor,
            clip = false,
        )
        AppVisualStyle.MATERIAL_3 -> Modifier.shadow(
            elevation = 6.dp,
            shape = pillShape,
            ambientColor = c.shadowColor,
            spotColor = c.shadowColor,
            clip = false,
        )
        AppVisualStyle.HOLOGRAPHIC -> Modifier.shadow(
            elevation = 12.dp,
            shape = pillShape,
            ambientColor = accentColor.copy(alpha = 0.30f),
            spotColor = c.secondaryAccent.copy(alpha = 0.24f),
            clip = false,
        )
        AppVisualStyle.OBSIDIAN -> Modifier.shadow(
            elevation = 8.dp,
            shape = pillShape,
            ambientColor = c.shadowColor,
            spotColor = c.shadowColor,
            clip = false,
        )
    }

    Box(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .then(shadowMod)
            .onGloballyPositioned { coords ->
                if (isGlass) {
                    val pos = coords.positionInWindow()
                    if (cardOrigin != pos) cardOrigin = pos
                }
            }
            .clip(pillShape)
            .pointerInput(notification.id) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -14f) {
                        scope.launch { onDismiss() }
                    }
                }
            }
            .clickable { scope.launch { onDismiss() } }
            .testTag("floating_notification_pill"),
    ) {
        if (isGlass) {
            FrostedBackdropOverlay(
                backdropLayer = backdropCapture?.layer,
                rootOriginInWindow = backdropCapture?.rootOriginInWindow ?: Offset.Unspecified,
                targetOriginInWindow = cardOrigin,
                tintColor = containerTint,
                borderBrush = borderBrush,
                borderWidth = 1.dp,
                shape = pillShape,
                extraOverlay = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (tokens.isDark) 0.14f else 0.42f),
                        Color.Transparent,
                    ),
                ),
            )
        } else if (isHolo) {
            val holoSheen = com.example.ui.theme.rememberHolographicSheenBrush(subtle = false)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(containerTint, pillShape)
                    .background(holoSheen, pillShape)
                    .border(tokens.elevation.borderWidth, borderBrush, pillShape),
            )
        } else if (isObsidian) {
            val obsidianSheen = com.example.ui.theme.rememberObsidianSurfaceSheenBrush(elevated = true)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(containerTint, pillShape)
                    .background(obsidianSheen, pillShape)
                    .border(tokens.elevation.borderWidth, borderBrush, pillShape),
            )
        } else {
            Surface(
                modifier = Modifier.matchParentSize(),
                shape = pillShape,
                color = containerTint,
                border = BorderStroke(tokens.elevation.borderWidth, borderBrush),
                content = {},
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = if (isNeo || isHolo || isObsidian) tokens.shapes.badge else CircleShape,
                    color = accentColor.copy(alpha = if (isNeo) 0.22f else if (isObsidian) 0.14f else 0.16f),
                    border = BorderStroke(
                        width = if (isNeo) 2.dp else 1.dp,
                        color = if (isNeo) c.border else accentColor.copy(alpha = if (isHolo) 0.65f else if (isObsidian) 0.48f else 0.38f),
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
                        fontWeight = if (isNeo) FontWeight.Bold else FontWeight.Medium,
                        color = c.textPrimary,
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
                        tint = c.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (!tokens.reducedMotion) {
                val barHeight = if (isNeo) 4.dp else 2.5.dp
                val barBrush = remember(isHolo, accentColor, c.secondaryAccent) {
                    if (isHolo) {
                        Brush.horizontalGradient(listOf(accentColor, c.secondaryAccent))
                    } else {
                        Brush.horizontalGradient(listOf(accentColor, accentColor))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .background(c.dividerSubtle.copy(alpha = if (isNeo) 0.25f else 0.4f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .height(barHeight)
                            .background(barBrush),
                    )
                }
            }
        }
    }
}

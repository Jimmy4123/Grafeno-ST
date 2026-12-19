package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.concurrency.AppDispatchers
import com.example.core.media.ProfileMediaFormatUtils
import com.example.core.network.UrlSecurity
import com.example.domain.model.BannerGradientConfig
import com.example.domain.model.BannerGradientStyle
import com.example.domain.model.FrameOrnament
import com.example.domain.model.FrameShape
import com.example.domain.model.FrameStrokeStyle
import com.example.domain.model.MediaSourceType
import com.example.domain.model.ModularEffectConfig
import com.example.domain.model.ModularFrameConfig
import com.example.domain.model.ProfileArtworkCatalog
import com.example.domain.model.ProfileEffectType
import com.example.domain.model.PublicUserProfile
import com.example.ui.theme.KoriPalette
import com.example.ui.theme.LocalArcticTheme
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private object DataUriBitmapCache {
    private const val MAX_ENTRIES = 24
    private val map = object : LinkedHashMap<String, ImageBitmap>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    @Synchronized
    fun get(key: String): ImageBitmap? = map[key]

    @Synchronized
    fun put(key: String, value: ImageBitmap) {
        map[key] = value
    }
}

@Composable
fun rememberDecodedDataUriBitmap(dataUri: String): ImageBitmap? {
    val cached = remember(dataUri) { DataUriBitmapCache.get(dataUri) }
    val state by produceState<ImageBitmap?>(initialValue = cached, key1 = dataUri) {
        if (value != null || !dataUri.startsWith("data:image/", ignoreCase = true)) return@produceState
        val decoded = withContext(AppDispatchers.io) {
            runCatching {
                val base64Part = dataUri.substringAfter("base64,", "")
                if (base64Part.isBlank()) return@runCatching null
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) {
            DataUriBitmapCache.put(dataUri, decoded)
            value = decoded
        }
    }
    return state
}

private object DataUriBytesCache {
    private const val MAX_ENTRIES = 16
    private val map = object : LinkedHashMap<String, ByteArray>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    @Synchronized
    fun get(key: String): ByteArray? = map[key]

    @Synchronized
    fun put(key: String, value: ByteArray) {
        map[key] = value
    }
}

@Composable
fun rememberDecodedDataUriBytes(dataUri: String): ByteArray? {
    val cached = remember(dataUri) { DataUriBytesCache.get(dataUri) }
    val state by produceState<ByteArray?>(initialValue = cached, key1 = dataUri) {
        if (value != null || !dataUri.startsWith("data:image/", ignoreCase = true)) return@produceState
        val decoded = withContext(AppDispatchers.io) {
            runCatching {
                val base64Part = dataUri.substringAfter("base64,", "")
                if (base64Part.isBlank()) return@runCatching null
                Base64.decode(base64Part, Base64.DEFAULT)
            }.getOrNull()
        }
        if (decoded != null) {
            DataUriBytesCache.put(dataUri, decoded)
            value = decoded
        }
    }
    return state
}

fun parseHexColorOrFallback(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrElse { fallback }
}

fun frameShapeFor(shape: FrameShape, sizeDp: Dp): Shape = when (shape) {
    FrameShape.CIRCLE -> CircleShape
    FrameShape.SQUIRCLE -> RoundedCornerShape(sizeDp * 0.27f)
    FrameShape.HEXAGON -> regularPolygonShape(sides = 6, rotationDeg = -90f)
    FrameShape.OCTAGON -> regularPolygonShape(sides = 8, rotationDeg = -22.5f)
}

private fun regularPolygonShape(sides: Int, rotationDeg: Float): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = min(size.width, size.height) / 2f
    val startRad = Math.toRadians(rotationDeg.toDouble())
    val stepRad = (2.0 * PI) / sides
    for (i in 0 until sides) {
        val angle = startRad + (i * stepRad)
        val x = (cx + radius * cos(angle)).toFloat()
        val y = (cy + radius * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
fun ProfileAvatarImage(
    avatarType: MediaSourceType,
    avatarValue: String,
    username: String,
    modifier: Modifier = Modifier,
    sizeHintDp: Dp = 72.dp,
) {
    val presetTheme = LocalArcticTheme.current
    val fallbackPreset = remember(avatarValue) { ProfileArtworkCatalog.findAvatar(avatarValue) }
    val gradStart = parseHexColorOrFallback(fallbackPreset.gradientStartHex, presetTheme.bgTop)
    val gradEnd = parseHexColorOrFallback(fallbackPreset.gradientEndHex, presetTheme.primaryAccent)
    val initialText = remember(username, avatarType, fallbackPreset) {
        if (avatarType == MediaSourceType.PRESET && fallbackPreset.drawableRes == null) {
            fallbackPreset.glyphTag
        } else {
            username.trim().firstOrNull()?.uppercase() ?: "G"
        }
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(colors = listOf(gradStart, gradEnd)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        // Fallback monogram underneath remote/decoded layers
        Text(
            text = initialText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = (sizeHintDp.value * 0.34f).coerceIn(13f, 34f).sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = KoriPalette.TextPrimary,
        )

        when (avatarType) {
            MediaSourceType.PRESET -> {
                val resId = fallbackPreset.drawableRes
                if (resId != null) {
                    val context = LocalContext.current
                    val request = remember(resId, context) {
                        ImageRequest.Builder(context)
                            .data(resId)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            MediaSourceType.DATA_URI -> {
                if (ProfileMediaFormatUtils.isPotentiallyAnimatedImageValue(avatarValue)) {
                    val bytes = rememberDecodedDataUriBytes(avatarValue)
                    if (bytes != null) {
                        val context = LocalContext.current
                        val request = remember(bytes, context) {
                            ImageRequest.Builder(context)
                                .data(bytes)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = request,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    val bitmap = rememberDecodedDataUriBitmap(avatarValue)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            MediaSourceType.HTTPS_URL -> {
                val safeUrl = remember(avatarValue) { UrlSecurity.validatePublicHttpsUrl(avatarValue) }
                if (safeUrl != null) {
                    val context = LocalContext.current
                    val request = remember(safeUrl, context) {
                        ImageRequest.Builder(context)
                            .data(safeUrl)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
fun ModularFramedAvatar(
    avatarType: MediaSourceType,
    avatarValue: String,
    username: String,
    frameConfig: ModularFrameConfig,
    size: Dp = 76.dp,
    frameScale: Float = 1.0f,
    frameOffsetX: Float = 0f,
    frameOffsetY: Float = 0f,
    frameMediaType: MediaSourceType = MediaSourceType.PRESET,
    frameMediaValue: String = "",
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentDescriptionText: String? = null,
) {
    val presetTheme = LocalArcticTheme.current
    val cfg = remember(frameConfig) { frameConfig.clamped() }
    val c1 = parseHexColorOrFallback(cfg.primaryColorHex, presetTheme.primaryAccent)
    val c2 = parseHexColorOrFallback(cfg.secondaryColorHex, KoriPalette.BadgePurple)
    val c3 = parseHexColorOrFallback(cfg.tertiaryColorHex, KoriPalette.BadgeTeal)

    val isNoFrame = ModularFrameConfig.isNoFrame(frameMediaType, frameMediaValue)
    val hasCustomFrameMedia = frameMediaType != MediaSourceType.PRESET && frameMediaValue.isNotBlank()

    val phaseState: State<Float> = if (animate && !hasCustomFrameMedia && !isNoFrame) {
        val transition = rememberInfiniteTransition(label = "avatar_frame_anim")
        val durationMs = (3200f / cfg.speedMultiplier).toInt().coerceIn(850, 9000)
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "frame_phase",
        )
    } else {
        remember { mutableFloatStateOf(0.25f) }
    }

    val clampedScale = frameScale.coerceIn(
        com.example.domain.model.CosmeticPlacementBounds.MIN_FRAME_SCALE,
        com.example.domain.model.CosmeticPlacementBounds.MAX_FRAME_SCALE,
    )
    val safeOffsetX = frameOffsetX.coerceIn(
        -com.example.domain.model.CosmeticPlacementBounds.MAX_FRAME_OFFSET,
        com.example.domain.model.CosmeticPlacementBounds.MAX_FRAME_OFFSET,
    )
    val safeOffsetY = frameOffsetY.coerceIn(
        -com.example.domain.model.CosmeticPlacementBounds.MAX_FRAME_OFFSET,
        com.example.domain.model.CosmeticPlacementBounds.MAX_FRAME_OFFSET,
    )
    val baseSize = size.coerceAtLeast(32.dp)
    val paddingForFrame = when {
        isNoFrame -> 0.dp
        hasCustomFrameMedia -> (baseSize * 0.08f).coerceIn(2.dp, 8.dp)
        else -> (cfg.strokeWidthDp + if (cfg.doubleRing) 4f else 2f).dp
    }
    val innerSize = (baseSize - (paddingForFrame * 2)).coerceAtLeast(22.dp)
    val innerShape = remember(cfg.shape, innerSize, isNoFrame, hasCustomFrameMedia) {
        if (isNoFrame || hasCustomFrameMedia) {
            CircleShape
        } else {
            frameShapeFor(cfg.shape, innerSize)
        }
    }

    val clickModifier = if (onClick != null) {
        Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    val semanticMod = if (!contentDescriptionText.isNullOrBlank()) {
        Modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        Modifier
    }

    val frameLayerModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            scaleX = clampedScale
            scaleY = clampedScale
            translationX = safeOffsetX * this.size.width
            translationY = safeOffsetY * this.size.height
        }

    Box(
        modifier = modifier
            .then(clickModifier)
            .then(semanticMod)
            .size(baseSize),
        contentAlignment = Alignment.Center,
    ) {
        ProfileAvatarImage(
            avatarType = avatarType,
            avatarValue = avatarValue,
            username = username,
            sizeHintDp = innerSize,
            modifier = Modifier
                .size(innerSize)
                .clip(innerShape),
        )

        if (isNoFrame) {
            // Explicitly unequipped: render clean avatar with no border, glow, or image overlay.
        } else if (hasCustomFrameMedia) {
            when (frameMediaType) {
                MediaSourceType.DATA_URI -> {
                    if (ProfileMediaFormatUtils.isPotentiallyAnimatedImageValue(frameMediaValue)) {
                        val bytes = rememberDecodedDataUriBytes(frameMediaValue)
                        if (bytes != null) {
                            val context = LocalContext.current
                            val request = remember(bytes, context) {
                                ImageRequest.Builder(context)
                                    .data(bytes)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = request,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = frameLayerModifier,
                            )
                        }
                    } else {
                        val bitmap = rememberDecodedDataUriBitmap(frameMediaValue)
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = frameLayerModifier,
                            )
                        }
                    }
                }

                MediaSourceType.HTTPS_URL -> {
                    val safeUrl = remember(frameMediaValue) { UrlSecurity.validatePublicHttpsUrl(frameMediaValue) }
                    if (safeUrl != null) {
                        val context = LocalContext.current
                        val request = remember(safeUrl, context) {
                            ImageRequest.Builder(context)
                                .data(safeUrl)
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(
                            model = request,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = frameLayerModifier,
                        )
                    }
                }

                MediaSourceType.PRESET -> Unit
            }
        } else {
            Canvas(modifier = frameLayerModifier) {
                val phase = phaseState.value
                val strokePx = cfg.strokeWidthDp.dp.toPx()
                val inset = strokePx / 2f + 2.dp.toPx()
                val glowStrength = (cfg.glowRadiusDp / 24f).coerceIn(0f, 1f)
                val pulseWave = 0.55f + 0.45f * sin(phase * 2.0 * PI).toFloat()

                // Outer ambient glow ring
                if (glowStrength > 0.04f) {
                    val glowStroke = strokePx * (1.8f + glowStrength * 2.2f)
                    val glowColor = if (cfg.strokeStyle == FrameStrokeStyle.NEON_PULSE) {
                        c1.copy(alpha = 0.14f + 0.24f * glowStrength * pulseWave)
                    } else {
                        c1.copy(alpha = 0.22f * glowStrength)
                    }
                    drawFrameGeometry(
                        shape = cfg.shape,
                        inset = inset,
                        brush = Brush.sweepGradient(listOf(glowColor, c2.copy(alpha = glowColor.alpha), glowColor)),
                        strokeWidth = glowStroke,
                    )
                }

                // Primary border stroke
                val primaryBrush = when (cfg.strokeStyle) {
                    FrameStrokeStyle.SOLID -> Brush.linearGradient(listOf(c1, c1))
                    FrameStrokeStyle.ROTATING_GRADIENT -> Brush.sweepGradient(
                        colors = listOf(c1, c2, c3, c1),
                    )
                    FrameStrokeStyle.NEON_PULSE -> {
                        val alpha = 0.65f + 0.35f * pulseWave
                        Brush.linearGradient(listOf(c1.copy(alpha = alpha), c2.copy(alpha = alpha)))
                    }
                    FrameStrokeStyle.DOUBLE_PRISM -> Brush.sweepGradient(
                        colors = listOf(c1, c3, c2, c1),
                    )
                }

                val rotationDeg = when (cfg.strokeStyle) {
                    FrameStrokeStyle.ROTATING_GRADIENT -> phase * 360f
                    FrameStrokeStyle.DOUBLE_PRISM -> -phase * 360f
                    else -> 0f
                }

                rotate(degrees = rotationDeg, pivot = center) {
                    drawFrameGeometry(
                        shape = cfg.shape,
                        inset = inset,
                        brush = primaryBrush,
                        strokeWidth = strokePx,
                    )
                }

                // Optional inner/outer double ring
                if (cfg.doubleRing || cfg.strokeStyle == FrameStrokeStyle.DOUBLE_PRISM) {
                    val secondInset = inset + strokePx * 0.95f + 1.5.dp.toPx()
                    drawFrameGeometry(
                        shape = cfg.shape,
                        inset = secondInset,
                        brush = Brush.linearGradient(listOf(c2.copy(alpha = 0.78f), c3.copy(alpha = 0.78f))),
                        strokeWidth = (strokePx * 0.42f).coerceAtLeast(1.2.dp.toPx()),
                    )
                }

                // Modular ornaments
                drawFrameOrnament(
                    ornament = cfg.ornament,
                    phase = phase,
                    c1 = c1,
                    c2 = c2,
                    c3 = c3,
                    inset = inset,
                )
            }
        }
    }
}

private fun DrawScope.drawFrameGeometry(
    shape: FrameShape,
    inset: Float,
    brush: Brush,
    strokeWidth: Float,
) {
    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val availW = (size.width - inset * 2f).coerceAtLeast(4f)
    val availH = (size.height - inset * 2f).coerceAtLeast(4f)
    when (shape) {
        FrameShape.CIRCLE -> {
            drawCircle(
                brush = brush,
                radius = min(availW, availH) / 2f,
                center = center,
                style = style,
            )
        }

        FrameShape.SQUIRCLE -> {
            val radius = min(availW, availH) * 0.27f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(inset, inset),
                size = Size(availW, availH),
                cornerRadius = CornerRadius(radius, radius),
                style = style,
            )
        }

        FrameShape.HEXAGON -> {
            val path = buildPolygonPath(
                cx = center.x,
                cy = center.y,
                radius = min(availW, availH) / 2f,
                sides = 6,
                rotationDeg = -90f,
            )
            drawPath(path = path, brush = brush, style = style)
        }

        FrameShape.OCTAGON -> {
            val path = buildPolygonPath(
                cx = center.x,
                cy = center.y,
                radius = min(availW, availH) / 2f,
                sides = 8,
                rotationDeg = -22.5f,
            )
            drawPath(path = path, brush = brush, style = style)
        }
    }
}

private fun buildPolygonPath(
    cx: Float,
    cy: Float,
    radius: Float,
    sides: Int,
    rotationDeg: Float,
): Path {
    val path = Path()
    val startRad = Math.toRadians(rotationDeg.toDouble())
    val step = (2.0 * PI) / sides
    for (i in 0 until sides) {
        val angle = startRad + (i * step)
        val x = (cx + radius * cos(angle)).toFloat()
        val y = (cy + radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawFrameOrnament(
    ornament: FrameOrnament,
    phase: Float,
    c1: Color,
    c2: Color,
    c3: Color,
    inset: Float,
) {
    val radius = (min(size.width, size.height) / 2f) - inset * 0.45f
    val dotR = (size.minDimension * 0.036f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
    when (ornament) {
        FrameOrnament.NONE -> Unit

        FrameOrnament.CARDINAL_DOTS -> {
            val angles = listOf(0.0, 90.0, 180.0, 270.0)
            angles.forEachIndexed { idx, deg ->
                val rad = Math.toRadians(deg)
                val pos = Offset(
                    x = (center.x + radius * cos(rad)).toFloat(),
                    y = (center.y + radius * sin(rad)).toFloat(),
                )
                val color = if (idx % 2 == 0) c1 else c2
                drawCircle(color = color.copy(alpha = 0.32f), radius = dotR * 1.9f, center = pos)
                drawCircle(color = color, radius = dotR, center = pos)
            }
        }

        FrameOrnament.CORNER_SPARKS -> {
            val sparkAngles = listOf(45.0, 135.0, 225.0, 315.0)
            val pulse = 0.7f + 0.3f * sin(phase * 2.0 * PI).toFloat()
            sparkAngles.forEachIndexed { idx, deg ->
                val rad = Math.toRadians(deg)
                val cx = (center.x + radius * cos(rad)).toFloat()
                val cy = (center.y + radius * sin(rad)).toFloat()
                val arm = dotR * 2.1f * pulse
                val color = if (idx % 2 == 0) c1 else c3
                drawLine(color, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }

        FrameOrnament.ORBIT_GEMS -> {
            val baseAngle = phase * 360.0
            listOf(0.0 to c1, 120.0 to c2, 240.0 to c3).forEach { (offsetDeg, color) ->
                val rad = Math.toRadians(baseAngle + offsetDeg)
                val pos = Offset(
                    x = (center.x + radius * cos(rad)).toFloat(),
                    y = (center.y + radius * sin(rad)).toFloat(),
                )
                drawCircle(color = color.copy(alpha = 0.35f), radius = dotR * 2.1f, center = pos)
                drawCircle(color = Color.White, radius = dotR * 0.65f, center = pos)
                drawCircle(color = color, radius = dotR, center = pos, style = Stroke(width = 1.2.dp.toPx()))
            }
        }

        FrameOrnament.CYBER_BRACKETS -> {
            val bracketLen = size.minDimension * 0.14f
            val stroke = 2.2.dp.toPx()
            val edge = inset * 0.45f
            val right = size.width - edge
            val bottom = size.height - edge
            // Top-left
            drawLine(c1, Offset(edge, edge + bracketLen), Offset(edge, edge), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(c1, Offset(edge, edge), Offset(edge + bracketLen, edge), strokeWidth = stroke, cap = StrokeCap.Round)
            // Top-right
            drawLine(c2, Offset(right - bracketLen, edge), Offset(right, edge), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(c2, Offset(right, edge), Offset(right, edge + bracketLen), strokeWidth = stroke, cap = StrokeCap.Round)
            // Bottom-left
            drawLine(c2, Offset(edge, bottom - bracketLen), Offset(edge, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(c2, Offset(edge, bottom), Offset(edge + bracketLen, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
            // Bottom-right
            drawLine(c1, Offset(right - bracketLen, bottom), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(c1, Offset(right, bottom - bracketLen), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

private data class ParticleSeed(
    val xFraction: Float,
    val yOffset: Float,
    val radiusFactor: Float,
    val speedFactor: Float,
)

private val DeterministicParticleSeeds = listOf(
    ParticleSeed(0.08f, 0.15f, 1.0f, 0.9f),
    ParticleSeed(0.18f, 0.62f, 0.7f, 1.2f),
    ParticleSeed(0.27f, 0.34f, 1.15f, 0.8f),
    ParticleSeed(0.36f, 0.81f, 0.85f, 1.1f),
    ParticleSeed(0.45f, 0.24f, 1.25f, 0.95f),
    ParticleSeed(0.55f, 0.55f, 0.75f, 1.3f),
    ParticleSeed(0.64f, 0.12f, 1.05f, 0.85f),
    ParticleSeed(0.73f, 0.72f, 0.9f, 1.15f),
    ParticleSeed(0.84f, 0.41f, 1.2f, 0.92f),
    ParticleSeed(0.92f, 0.88f, 0.8f, 1.05f),
)

@Composable
fun ProfileBannerBackdrop(
    bannerType: MediaSourceType,
    bannerValue: String,
    effectConfig: ModularEffectConfig,
    modifier: Modifier = Modifier,
    bannerAlignX: Float = 0f,
    bannerAlignY: Float = 0f,
    bannerZoom: Float = 1.0f,
    animate: Boolean = true,
    drawBottomScrim: Boolean = true,
    seamlessEdgeFade: Boolean = false,
    playVideo: Boolean = true,
    videoMuted: Boolean = true,
    videoVolume: Float = 0.8f,
) {
    val presetTheme = LocalArcticTheme.current
    val bannerPreset = remember(bannerValue) { ProfileArtworkCatalog.findBanner(bannerValue) }
    val gradStart = parseHexColorOrFallback(bannerPreset.gradientStartHex, presetTheme.bgTop)
    val gradMid = parseHexColorOrFallback(bannerPreset.gradientMidHex, presetTheme.bgMid)
    val gradEnd = parseHexColorOrFallback(bannerPreset.gradientEndHex, presetTheme.bgBottom)
    val cfg = remember(effectConfig) { effectConfig.clamped() }
    val accent = parseHexColorOrFallback(cfg.accentColorHex, presetTheme.primaryAccent)
    val secondary = parseHexColorOrFallback(cfg.secondaryColorHex, KoriPalette.BadgePurple)
    val focalAlignment = remember(bannerAlignX, bannerAlignY) {
        BiasAlignment(
            horizontalBias = bannerAlignX.coerceIn(-1f, 1f),
            verticalBias = bannerAlignY.coerceIn(-1f, 1f),
        )
    }
    val safeZoom = bannerZoom.coerceIn(
        com.example.domain.model.CosmeticPlacementBounds.MIN_BANNER_ZOOM,
        com.example.domain.model.CosmeticPlacementBounds.MAX_BANNER_ZOOM,
    )

    val phaseState: State<Float> = if (animate && cfg.effectType != ProfileEffectType.NONE) {
        val transition = rememberInfiniteTransition(label = "profile_effect_anim")
        val durationMs = (4200f / cfg.speedMultiplier).toInt().coerceIn(1100, 12000)
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "effect_phase",
        )
    } else {
        remember { mutableFloatStateOf(0.35f) }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .then(
                if (seamlessEdgeFade) {
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Black,
                                        0.58f to Color.Black,
                                        0.84f to Color.Black.copy(alpha = 0.42f),
                                        1.0f to Color.Transparent,
                                    ),
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                } else {
                    Modifier
                },
            )
            .background(
                Brush.linearGradient(colors = listOf(gradStart, gradMid, gradEnd)),
            ),
    ) {
        val mediaZoomModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = safeZoom
                scaleY = safeZoom
            }

        val isVideoBanner = (bannerType == MediaSourceType.DATA_URI && ProfileMediaFormatUtils.isVideoDataUri(bannerValue)) ||
            (bannerType == MediaSourceType.HTTPS_URL && ProfileMediaFormatUtils.isVideoUrl(bannerValue))

        when {
            isVideoBanner -> {
                val context = LocalContext.current
                val poster by rememberVideoBannerPoster(context, bannerValue)
                if (poster != null) {
                    Image(
                        bitmap = poster!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = focalAlignment,
                        modifier = mediaZoomModifier,
                    )
                }
                if (playVideo) {
                    ProfileBannerVideoSurface(
                        mediaValue = bannerValue,
                        enabled = true,
                        muted = videoMuted,
                        volume = videoVolume,
                        alignX = bannerAlignX,
                        alignY = bannerAlignY,
                        zoom = safeZoom,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            bannerType == MediaSourceType.PRESET -> {
                val resId = bannerPreset.drawableRes
                if (resId != null) {
                    val context = LocalContext.current
                    val request = remember(resId, context) {
                        ImageRequest.Builder(context)
                            .data(resId)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = focalAlignment,
                        modifier = mediaZoomModifier,
                    )
                }
            }

            bannerType == MediaSourceType.DATA_URI -> {
                if (ProfileMediaFormatUtils.isPotentiallyAnimatedImageValue(bannerValue)) {
                    val bytes = rememberDecodedDataUriBytes(bannerValue)
                    if (bytes != null) {
                        val context = LocalContext.current
                        val request = remember(bytes, context) {
                            ImageRequest.Builder(context)
                                .data(bytes)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = request,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = focalAlignment,
                            modifier = mediaZoomModifier,
                        )
                    }
                } else {
                    val bitmap = rememberDecodedDataUriBitmap(bannerValue)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = focalAlignment,
                            modifier = mediaZoomModifier,
                        )
                    }
                }
            }

            bannerType == MediaSourceType.HTTPS_URL -> {
                val safeUrl = remember(bannerValue) { UrlSecurity.validatePublicHttpsUrl(bannerValue) }
                if (safeUrl != null) {
                    val context = LocalContext.current
                    val request = remember(safeUrl, context) {
                        ImageRequest.Builder(context)
                            .data(safeUrl)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = focalAlignment,
                        modifier = mediaZoomModifier,
                    )
                }
            }
        }

        if (drawBottomScrim) {
            // Readability scrim over banner artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to presetTheme.bgTop.copy(alpha = 0.22f),
                                0.55f to presetTheme.bgMid.copy(alpha = 0.45f),
                                1.0f to presetTheme.bgBottom.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )
        }

        if (cfg.effectType != ProfileEffectType.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val phase = phaseState.value
                val alphaFactor = (0.24f + cfg.intensity * 0.56f).coerceIn(0.15f, 0.85f)
                when (cfg.effectType) {
                    ProfileEffectType.NONE -> Unit

                    ProfileEffectType.ORBIT_HALO -> {
                        val cx = size.width * (0.25f + 0.5f * (0.5f + 0.5f * cos(phase * 2.0 * PI)).toFloat())
                        val cy = size.height * 0.45f
                        val radius = size.minDimension * 0.58f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = alphaFactor * 0.48f),
                                    secondary.copy(alpha = alphaFactor * 0.2f),
                                    Color.Transparent,
                                ),
                                center = Offset(cx, cy),
                                radius = radius,
                            ),
                            radius = radius,
                            center = Offset(cx, cy),
                        )
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(accent.copy(alpha = alphaFactor * 0.45f), Color.Transparent, secondary.copy(alpha = alphaFactor * 0.45f))),
                            radius = size.minDimension * 0.46f,
                            center = Offset(size.width * 0.78f, size.height * 0.34f),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }

                    ProfileEffectType.PULSE_AURA -> {
                        val pulse = 0.5f + 0.5f * sin(phase * 2.0 * PI).toFloat()
                        val r1 = size.maxDimension * (0.28f + 0.22f * pulse)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = alphaFactor * 0.42f),
                                    secondary.copy(alpha = alphaFactor * 0.16f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.65f),
                                radius = r1,
                            ),
                            radius = r1,
                            center = Offset(size.width * 0.5f, size.height * 0.65f),
                        )
                    }

                    ProfileEffectType.CYBER_SCAN -> {
                        val scanY = size.height * phase
                        val bandHeight = (size.height * 0.18f).coerceAtLeast(16.dp.toPx())
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    accent.copy(alpha = alphaFactor * 0.55f),
                                    secondary.copy(alpha = alphaFactor * 0.22f),
                                    Color.Transparent,
                                ),
                                startY = scanY - bandHeight / 2f,
                                endY = scanY + bandHeight / 2f,
                            ),
                            topLeft = Offset(0f, scanY - bandHeight / 2f),
                            size = Size(size.width, bandHeight),
                        )
                        drawLine(
                            color = accent.copy(alpha = alphaFactor * 0.75f),
                            start = Offset(0f, scanY),
                            end = Offset(size.width, scanY),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                    }

                    ProfileEffectType.RISING_PARTICLES -> {
                        DeterministicParticleSeeds.forEachIndexed { idx, seed ->
                            val yNorm = 1f - ((phase * seed.speedFactor + seed.yOffset) % 1f)
                            val xPx = size.width * seed.xFraction + sin((yNorm * 4.0 * PI) + idx).toFloat() * 6.dp.toPx()
                            val yPx = size.height * yNorm
                            val r = (2.8.dp.toPx() * seed.radiusFactor) * (0.7f + cfg.intensity * 0.5f)
                            val color = if (idx % 2 == 0) accent else secondary
                            drawCircle(
                                color = color.copy(alpha = alphaFactor * 0.35f),
                                radius = r * 2.1f,
                                center = Offset(xPx, yPx),
                            )
                            drawCircle(
                                color = color.copy(alpha = alphaFactor * 0.9f),
                                radius = r,
                                center = Offset(xPx, yPx),
                            )
                        }
                    }

                    ProfileEffectType.PRISM_WAVE -> {
                        val shiftX = size.width * (phase - 0.5f) * 1.4f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    accent.copy(alpha = alphaFactor * 0.38f),
                                    secondary.copy(alpha = alphaFactor * 0.32f),
                                    Color.Transparent,
                                ),
                                start = Offset(shiftX, 0f),
                                end = Offset(shiftX + size.width * 0.75f, size.height),
                            ),
                        )
                    }
                }
            }
        }
    }
}

private data class BloodDripSeed(
    val xFraction: Float,
    val lengthFactor: Float,
    val widthFactor: Float,
    val hasDroplet: Boolean,
    val phaseOffset: Float,
)

private val DeterministicBloodDrips = listOf(
    BloodDripSeed(0.04f, 0.46f, 0.85f, false, 0.1f),
    BloodDripSeed(0.11f, 0.92f, 1.15f, true, 0.35f),
    BloodDripSeed(0.18f, 0.54f, 0.78f, false, 0.62f),
    BloodDripSeed(0.25f, 1.12f, 1.22f, true, 0.18f),
    BloodDripSeed(0.32f, 0.64f, 0.90f, false, 0.80f),
    BloodDripSeed(0.39f, 0.42f, 0.75f, false, 0.44f),
    BloodDripSeed(0.46f, 0.98f, 1.10f, true, 0.71f),
    BloodDripSeed(0.54f, 0.58f, 0.88f, false, 0.25f),
    BloodDripSeed(0.61f, 0.84f, 1.05f, false, 0.53f),
    BloodDripSeed(0.68f, 1.18f, 1.25f, true, 0.88f),
    BloodDripSeed(0.76f, 0.50f, 0.82f, false, 0.14f),
    BloodDripSeed(0.83f, 0.90f, 1.08f, true, 0.67f),
    BloodDripSeed(0.90f, 0.62f, 0.92f, false, 0.41f),
    BloodDripSeed(0.96f, 0.44f, 0.80f, false, 0.93f),
)

@Composable
fun ProfileBannerGradientOverlay(
    config: BannerGradientConfig,
    modifier: Modifier = Modifier,
    transitionYFraction: Float = 0.54f,
    animate: Boolean = true,
) {
    val presetTheme = LocalArcticTheme.current
    val safe = remember(config) { config.clamped() }
    val topColor = parseHexColorOrFallback(safe.topColorHex, presetTheme.bgTop)
    val midColor = parseHexColorOrFallback(safe.midColorHex, presetTheme.bgMid)
    val bottomColor = parseHexColorOrFallback(safe.bottomColorHex, presetTheme.bgBottom)
    val accentColor = parseHexColorOrFallback(safe.accentColorHex, presetTheme.primaryAccent)

    val phaseState: State<Float> = if (animate && safe.animated) {
        val transition = rememberInfiniteTransition(label = "banner_gradient_anim")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "gradient_phase",
        )
    } else {
        remember { mutableFloatStateOf(0.28f) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val intensity = safe.intensity
        val coverage = safe.coverage
        val scale = safe.patternScale
        val phase = phaseState.value
        val anchor = transitionYFraction.coerceIn(0.24f, 0.78f)

        // Base multi-stop seamless gradient blending banner -> bio -> transparent background
        val topAlpha = (0.28f * intensity).coerceIn(0.04f, 0.58f)
        val seamStop = (anchor * (1.06f - 0.36f * coverage)).coerceIn(0.14f, 0.72f)
        val peakStop = (anchor + 0.05f).coerceIn(seamStop + 0.06f, 0.78f)
        val fadeStop = (peakStop + 0.16f * coverage).coerceIn(peakStop + 0.05f, 0.93f)

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to topColor.copy(alpha = topAlpha),
                    seamStop to midColor.copy(alpha = (0.64f * intensity).coerceIn(0.12f, 0.90f)),
                    peakStop to bottomColor.copy(alpha = (0.94f * intensity).coerceIn(0.22f, 0.98f)),
                    fadeStop to bottomColor.copy(alpha = (0.66f * intensity).coerceIn(0.12f, 0.84f)),
                    1.0f to Color.Transparent,
                ),
            ),
        )

        when (safe.style) {
            BannerGradientStyle.SOFT_FADE -> {
                val glowCy = h * anchor
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = (0.16f * intensity).coerceIn(0f, 0.28f)),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.28f, glowCy),
                        radius = (w * 0.75f * scale).coerceAtLeast(48f),
                    ),
                )
            }

            BannerGradientStyle.BLOOD_DRIPS -> {
                val crestY = h * (anchor - 0.08f * coverage).coerceIn(0.14f, 0.65f)
                val maxDripReach = h * (0.20f + 0.18f * coverage) * (0.68f + 0.32f * scale)
                val dripCount = (10 + (scale * 4f).toInt()).coerceIn(8, DeterministicBloodDrips.size)
                val drips = DeterministicBloodDrips.take(dripCount)
                val stepW = w / drips.size.toFloat()

                // Soft viscous bleed band behind drips
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.22f * intensity),
                            midColor.copy(alpha = 0.42f * intensity),
                            Color.Transparent,
                        ),
                        startY = (crestY - h * 0.12f).coerceAtLeast(0f),
                        endY = (crestY + maxDripReach * 0.9f).coerceAtMost(h * 0.95f),
                    ),
                )

                val dripPath = Path().apply {
                    moveTo(0f, (crestY - h * 0.06f).coerceAtLeast(0f))
                    lineTo(0f, crestY)
                    drips.forEachIndexed { idx, seed ->
                        val cx = (idx + 0.5f) * stepW
                        val pulse = if (safe.animated) {
                            1f + 0.08f * sin((phase * 2.0 * PI) + seed.phaseOffset * 6.28).toFloat()
                        } else {
                            1f
                        }
                        val dripBottom = (crestY + maxDripReach * seed.lengthFactor * pulse)
                            .coerceAtMost(h * 0.94f)
                        val neckHalf = (stepW * 0.26f * seed.widthFactor).coerceIn(4.dp.toPx(), stepW * 0.46f)
                        val startX = (cx - neckHalf).coerceAtLeast(idx * stepW)
                        val endX = (cx + neckHalf).coerceAtMost((idx + 1) * stepW)
                        val valleyY = crestY + (4.dp.toPx() * (idx % 2))

                        lineTo(startX, valleyY)
                        cubicTo(
                            startX + neckHalf * 0.12f,
                            crestY + (dripBottom - crestY) * 0.55f,
                            cx - neckHalf * 0.85f,
                            dripBottom,
                            cx,
                            dripBottom,
                        )
                        cubicTo(
                            cx + neckHalf * 0.85f,
                            dripBottom,
                            endX - neckHalf * 0.12f,
                            crestY + (dripBottom - crestY) * 0.55f,
                            endX,
                            valleyY,
                        )
                    }
                    lineTo(w, crestY)
                    lineTo(w, (crestY - h * 0.06f).coerceAtLeast(0f))
                    close()
                }

                drawPath(
                    path = dripPath,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to midColor.copy(alpha = (0.35f * intensity).coerceIn(0f, 0.7f)),
                            0.42f to accentColor.copy(alpha = (0.86f * intensity).coerceIn(0f, 0.95f)),
                            0.85f to accentColor.copy(alpha = (0.68f * intensity).coerceIn(0f, 0.85f)),
                            1.0f to bottomColor.copy(alpha = (0.12f * intensity).coerceIn(0f, 0.35f)),
                        ),
                        startY = (crestY - h * 0.06f).coerceAtLeast(0f),
                        endY = (crestY + maxDripReach).coerceAtMost(h * 0.96f),
                    ),
                )

                // Glossy droplets & falling beads
                drips.forEachIndexed { idx, seed ->
                    val cx = (idx + 0.5f) * stepW
                    val pulse = if (safe.animated) {
                        1f + 0.08f * sin((phase * 2.0 * PI) + seed.phaseOffset * 6.28).toFloat()
                    } else {
                        1f
                    }
                    val tipY = (crestY + maxDripReach * seed.lengthFactor * pulse).coerceAtMost(h * 0.93f)
                    val tipRadius = (stepW * 0.16f * seed.widthFactor).coerceIn(3.dp.toPx(), 10.dp.toPx())
                    // Specular gloss on bulb
                    drawCircle(
                        color = Color.White.copy(alpha = (0.28f * intensity).coerceIn(0f, 0.45f)),
                        radius = tipRadius * 0.42f,
                        center = Offset(cx - tipRadius * 0.25f, tipY - tipRadius * 0.45f),
                    )
                    if (seed.hasDroplet) {
                        val dropFall = if (safe.animated) ((phase + seed.phaseOffset) % 1f) else 0.4f
                        val dropY = (tipY + (8.dp.toPx() + 18.dp.toPx() * dropFall)).coerceAtMost(h * 0.95f)
                        val dropAlpha = ((1f - dropFall * 0.65f) * intensity * 0.85f).coerceIn(0f, 0.9f)
                        val dropR = (tipRadius * 0.58f).coerceAtLeast(2.2.dp.toPx())
                        drawCircle(
                            color = accentColor.copy(alpha = dropAlpha),
                            radius = dropR,
                            center = Offset(cx, dropY),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = dropAlpha * 0.4f),
                            radius = dropR * 0.35f,
                            center = Offset(cx - dropR * 0.25f, dropY - dropR * 0.25f),
                        )
                    }
                }
            }

            BannerGradientStyle.CYBERPUNK_GRID -> {
                val horizonY = h * anchor
                val gridBottomY = (horizonY + h * (0.24f + 0.18f * coverage)).coerceAtMost(h * 0.95f)
                val gridHeight = (gridBottomY - horizonY).coerceAtLeast(24f)

                // Perspective neon grid fading cleanly downward
                val colCount = (10 + (scale * 6f).toInt()).coerceIn(8, 22)
                for (i in 0..colCount) {
                    val t = i.toFloat() / colCount.toFloat()
                    val topX = w * (0.12f + 0.76f * t)
                    val bottomX = w * (-0.35f + 1.70f * t)
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.55f * intensity),
                                midColor.copy(alpha = 0.25f * intensity),
                                Color.Transparent,
                            ),
                            startY = horizonY,
                            endY = gridBottomY,
                        ),
                        start = Offset(topX, horizonY),
                        end = Offset(bottomX, gridBottomY),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Horizontal perspective scan lines
                val rowCount = (4 + (scale * 3f).toInt()).coerceIn(3, 9)
                for (r in 1..rowCount) {
                    val frac = r.toFloat() / rowCount.toFloat()
                    val eased = frac * frac
                    val y = horizonY + gridHeight * eased
                    val lineAlpha = ((1f - frac * 0.85f) * 0.52f * intensity).coerceIn(0f, 0.75f)
                    drawLine(
                        color = accentColor.copy(alpha = lineAlpha),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Laser horizon glow + core line
                val bandH = 26.dp.toPx() * scale.coerceIn(0.7f, 1.4f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.42f * intensity),
                            Color.Transparent,
                        ),
                        startY = horizonY - bandH / 2f,
                        endY = horizonY + bandH / 2f,
                    ),
                    topLeft = Offset(0f, horizonY - bandH / 2f),
                    size = Size(w, bandH),
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.92f * intensity),
                            Color.White.copy(alpha = 0.75f * intensity),
                            accentColor.copy(alpha = 0.92f * intensity),
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 1.8.dp.toPx(),
                )
                if (safe.animated) {
                    val pulseX = w * phase
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f * intensity),
                                accentColor.copy(alpha = 0.45f * intensity),
                                Color.Transparent,
                            ),
                            center = Offset(pulseX, horizonY),
                            radius = 22.dp.toPx(),
                        ),
                        radius = 22.dp.toPx(),
                        center = Offset(pulseX, horizonY),
                    )
                }
            }

            BannerGradientStyle.AURORA_WAVE -> {
                val baseLineY = h * anchor
                val waveSpan = h * (0.10f + 0.08f * coverage)
                val shift = if (safe.animated) phase * 2f * PI.toFloat() else 1.2f
                val segments = 24
                for (layer in 0..1) {
                    val layerColor = if (layer == 0) accentColor else midColor
                    val layerAlpha = if (layer == 0) 0.46f * intensity else 0.34f * intensity
                    val offsetFactor = if (layer == 0) 0f else 1.6f
                    val ribbonPath = Path().apply {
                        moveTo(0f, h * 0.94f)
                        for (s in 0..segments) {
                            val t = s.toFloat() / segments.toFloat()
                            val x = w * t
                            val wave = sin(t * 2.5f * PI.toFloat() * scale + shift + offsetFactor)
                            val y = baseLineY + wave * waveSpan * 0.45f - (layer * 8.dp.toPx())
                            lineTo(x, y)
                        }
                        lineTo(w, h * 0.94f)
                        close()
                    }
                    drawPath(
                        path = ribbonPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                layerColor.copy(alpha = layerAlpha),
                                bottomColor.copy(alpha = 0.25f * intensity),
                                Color.Transparent,
                            ),
                            startY = baseLineY - waveSpan,
                            endY = (baseLineY + h * 0.36f).coerceAtMost(h * 0.96f),
                        ),
                    )
                }
            }

            BannerGradientStyle.INK_SPLASH -> {
                val splashCenterY = h * anchor
                val inkBand = Path().apply {
                    moveTo(0f, splashCenterY)
                    val lobes = (6 + (scale * 3f).toInt()).coerceIn(5, 12)
                    val segW = w / lobes.toFloat()
                    for (i in 0 until lobes) {
                        val x1 = i * segW + segW * 0.35f
                        val x2 = i * segW + segW * 0.72f
                        val xEnd = (i + 1) * segW
                        val arch = ((if (i % 2 == 0) -1f else 1f) * 18.dp.toPx() * scale)
                        cubicTo(
                            x1, splashCenterY + arch,
                            x2, splashCenterY - arch * 0.7f,
                            xEnd, splashCenterY + (arch * 0.25f),
                        )
                    }
                    lineTo(w, (splashCenterY + h * 0.32f).coerceAtMost(h * 0.94f))
                    lineTo(0f, (splashCenterY + h * 0.32f).coerceAtMost(h * 0.94f))
                    close()
                }
                drawPath(
                    path = inkBand,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.44f * intensity),
                            midColor.copy(alpha = 0.32f * intensity),
                            Color.Transparent,
                        ),
                        startY = splashCenterY - 24.dp.toPx(),
                        endY = (splashCenterY + h * 0.34f).coerceAtMost(h * 0.95f),
                    ),
                )
                DeterministicBloodDrips.take(10).forEachIndexed { idx, seed ->
                    val drift = if (safe.animated) sin((phase * 2.0 * PI) + idx).toFloat() * 4.dp.toPx() else 0f
                    val sx = w * seed.xFraction
                    val sy = (splashCenterY + ((idx % 3) - 1) * 16.dp.toPx() * scale + drift).coerceIn(h * 0.15f, h * 0.88f)
                    val sr = (4.dp.toPx() + (idx % 4) * 2.4.dp.toPx()) * scale * 0.78f
                    drawCircle(
                        color = (if (idx % 2 == 0) accentColor else midColor).copy(alpha = 0.55f * intensity),
                        radius = sr,
                        center = Offset(sx, sy),
                    )
                }
            }

            BannerGradientStyle.RADIAL_HALO -> {
                val pulse = if (safe.animated) (0.90f + 0.12f * sin(phase * 2.0 * PI).toFloat()) else 1f
                val r1 = (w * 0.62f * scale * (0.7f + 0.3f * coverage)) * pulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.44f * intensity),
                            midColor.copy(alpha = 0.22f * intensity),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.22f, h * anchor),
                        radius = r1.coerceAtLeast(32f),
                    ),
                    radius = r1.coerceAtLeast(32f),
                    center = Offset(w * 0.22f, h * anchor),
                )
                val r2 = (w * 0.48f * scale) * (2f - pulse)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            midColor.copy(alpha = 0.34f * intensity),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.84f, h * (anchor * 0.72f)),
                        radius = r2.coerceAtLeast(24f),
                    ),
                    radius = r2.coerceAtLeast(24f),
                    center = Offset(w * 0.84f, h * (anchor * 0.72f)),
                )
            }
        }
    }
}

/**
 * Compact global identity header designed to render a user's equipped banner,
 * effect, frame, username, and primary badge across anime comments and social feeds.
 */
@Composable
fun GlobalCommentIdentityHeader(
    profile: PublicUserProfile,
    subtitle: String = "Hace un momento",
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    showBorder: Boolean = true,
    compactCommentMode: Boolean = false,
    isKnownAdmin: Boolean = false,
    identityOverride: com.example.domain.model.AdminIdentityStyle? = null,
    onAuthorClick: (() -> Unit)? = null,
) {
    val presetTheme = LocalArcticTheme.current
    val identity = remember(profile, identityOverride, isKnownAdmin) {
        identityOverride ?: com.example.domain.model.AdminIdentityCatalog.resolveEffective(profile, isKnownAdmin)
    }
    val primaryColor = remember(identity.commentHeaderAccentHex, profile.activeFrame.primaryColorHex, presetTheme.primaryAccent) {
        if (identity.commentHeaderAccentHex.isNotBlank()) {
            parseIdentityHex(identity.commentHeaderAccentHex, presetTheme.primaryAccent)
        } else {
            parseHexColorOrFallback(profile.activeFrame.primaryColorHex, presetTheme.primaryAccent)
        }
    }
    val veilTint = remember(identity.bannerVeilHex, identity.bannerVeilAlpha) {
        if (identity.bannerVeilHex.isNotBlank() && identity.bannerVeilAlpha > 0.01f) {
            parseIdentityHex(identity.bannerVeilHex, Color.Transparent).copy(alpha = identity.bannerVeilAlpha)
        } else {
            Color.Transparent
        }
    }
    val placement = remember(profile.placementConfig, profile.frameScale, profile.bannerAlignX, profile.bannerAlignY) {
        profile.effectiveProfilePlacement
    }
    val handleText = remember(profile.formattedHandle, profile.username) {
        profile.formattedHandle.ifBlank { profile.username }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (showBorder) {
                    Modifier.border(0.75.dp, primaryColor.copy(alpha = 0.24f), shape)
                } else {
                    Modifier
                },
            )
            .then(
                if (onAuthorClick != null) {
                    Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onAuthorClick)
                } else {
                    Modifier
                },
            ),
    ) {
        ProfileBannerBackdrop(
            bannerType = profile.bannerType,
            bannerValue = profile.bannerValue,
            effectConfig = profile.activeEffect,
            bannerAlignX = placement.commentBannerAlignX,
            bannerAlignY = placement.commentBannerAlignY,
            bannerZoom = placement.commentBannerZoom,
            animate = animate,
            playVideo = false,
            videoMuted = true,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to presetTheme.bgBottom.copy(alpha = 0.88f),
                            0.55f to presetTheme.bgMid.copy(alpha = 0.74f),
                            1.0f to presetTheme.bgTop.copy(alpha = 0.58f),
                        ),
                    ),
                ),
        )
        if (veilTint != Color.Transparent) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(veilTint),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compactCommentMode) 8.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModularFramedAvatar(
                avatarType = profile.avatarType,
                avatarValue = profile.avatarValue,
                username = profile.username,
                frameConfig = profile.activeFrame,
                size = 32.dp,
                frameScale = placement.commentScale,
                frameOffsetX = placement.commentOffsetX,
                frameOffsetY = placement.commentOffsetY,
                frameMediaType = profile.frameMediaType,
                frameMediaValue = profile.frameMediaValue,
                animate = animate,
            )
            if (compactCommentMode) {
                VerifiedIdentityName(
                    text = handleText,
                    profile = profile,
                    styleOverride = identity,
                    isKnownAdmin = isKnownAdmin,
                    textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                    defaultColor = KoriPalette.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    badgeSize = 14.dp,
                    animateBadge = animate,
                    showPresenceDot = false,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    VerifiedIdentityName(
                        text = profile.username,
                        profile = profile,
                        styleOverride = identity,
                        isKnownAdmin = isKnownAdmin,
                        textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        defaultColor = KoriPalette.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        badgeSize = 14.dp,
                        animateBadge = animate,
                    )
                    val metaLine = remember(profile.formattedHandle, subtitle) {
                        if (profile.formattedHandle.isNotBlank() && subtitle.isNotBlank()) {
                            "${profile.formattedHandle} · $subtitle"
                        } else {
                            profile.formattedHandle.ifBlank { subtitle }
                        }
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = KoriPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

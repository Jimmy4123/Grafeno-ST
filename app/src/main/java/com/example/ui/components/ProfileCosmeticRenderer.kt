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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.core.network.UrlSecurity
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

    val phaseState: State<Float> = if (animate) {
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

    val clampedScale = frameScale.coerceIn(0.85f, 1.15f)
    val scaledOuterSize = (size * clampedScale).coerceAtLeast(32.dp)
    val paddingForFrame = (cfg.strokeWidthDp + if (cfg.doubleRing) 4f else 2f).dp
    val innerSize = (scaledOuterSize - (paddingForFrame * 2)).coerceAtLeast(24.dp)
    val innerShape = remember(cfg.shape, innerSize) { frameShapeFor(cfg.shape, innerSize) }

    val clickModifier = if (onClick != null) {
        Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(frameShapeFor(cfg.shape, scaledOuterSize))
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    val semanticMod = if (!contentDescriptionText.isNullOrBlank()) {
        Modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(clickModifier)
            .then(semanticMod)
            .size(scaledOuterSize),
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

        Canvas(modifier = Modifier.fillMaxSize()) {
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
    animate: Boolean = true,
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
        modifier = modifier.background(
            Brush.linearGradient(colors = listOf(gradStart, gradMid, gradEnd)),
        ),
    ) {
        when (bannerType) {
            MediaSourceType.PRESET -> {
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
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            MediaSourceType.DATA_URI -> {
                val bitmap = rememberDecodedDataUriBitmap(bannerValue)
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = focalAlignment,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            MediaSourceType.HTTPS_URL -> {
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
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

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
    onAuthorClick: (() -> Unit)? = null,
) {
    val presetTheme = LocalArcticTheme.current
    val primaryColor = parseHexColorOrFallback(profile.activeFrame.primaryColorHex, presetTheme.primaryAccent)
    val badgeText = profile.badges.firstOrNull { !it.equals("Otaku", ignoreCase = true) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, primaryColor.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .then(
                if (onAuthorClick != null) {
                    Modifier
                        .heightIn(min = 52.dp)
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
            bannerAlignX = profile.bannerAlignX,
            bannerAlignY = profile.bannerAlignY,
            animate = animate,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to presetTheme.bgBottom.copy(alpha = 0.86f),
                            0.55f to presetTheme.bgMid.copy(alpha = 0.72f),
                            1.0f to presetTheme.bgTop.copy(alpha = 0.56f),
                        ),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModularFramedAvatar(
                avatarType = profile.avatarType,
                avatarValue = profile.avatarValue,
                username = profile.username,
                frameConfig = profile.activeFrame,
                size = 44.dp,
                frameScale = profile.frameScale,
                animate = animate,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KoriPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primaryColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = KoriPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

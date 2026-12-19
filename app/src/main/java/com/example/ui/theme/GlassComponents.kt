package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Root atmospheric backdrop adapting to the active style:
 * - Glassmorphism: deep/pearled multi-stop gradient with soft ambient radial orbs
 *   to give translucent glass real depth and color to refract.
 * - Neobrutalism: clean flat editorial surface with crisp graphic contrast.
 * - Material Design 3: refined neutral tonal wash.
 */
@Composable
fun ArcticBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalAppDesign.current
    val c = tokens.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(c.bgTop, c.bgMid, c.bgBottom),
                    ),
                )
                if (tokens.elevation.useAmbientMesh) {
                    val orb1Alpha = if (tokens.isDark) 0.36f else 0.48f
                    val orb2Alpha = if (tokens.isDark) 0.25f else 0.34f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.ambientGlowPrimary.copy(alpha = orb1Alpha),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.16f, size.height * 0.14f),
                            radius = size.minDimension * 0.85f,
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.14f),
                        radius = size.minDimension * 0.85f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.ambientGlowSecondary.copy(alpha = orb2Alpha),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.38f),
                            radius = size.minDimension * 0.78f,
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.38f),
                        radius = size.minDimension * 0.78f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.ambientGlowPrimary.copy(alpha = orb1Alpha * 0.62f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.50f, size.height * 0.90f),
                            radius = size.minDimension * 0.75f,
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.90f),
                        radius = size.minDimension * 0.75f,
                    )
                }
            },
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    StyledCard(
        modifier = modifier,
        shape = shape,
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content,
    )
}

@Composable
fun TintedIconBadge(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    cornerRadius: Dp = 12.dp,
) {
    val tokens = LocalAppDesign.current
    val resolvedShape = when (tokens.style) {
        AppVisualStyle.NEOBRUTALISM -> tokens.shapes.badge
        AppVisualStyle.GLASSMORPHISM -> RoundedCornerShape(cornerRadius + 2.dp)
        AppVisualStyle.MATERIAL_3 -> RoundedCornerShape(cornerRadius)
    }
    val bg = when (tokens.style) {
        AppVisualStyle.NEOBRUTALISM -> tint.copy(alpha = if (tokens.isDark) 0.28f else 0.22f)
        AppVisualStyle.GLASSMORPHISM -> tint.copy(alpha = if (tokens.isDark) 0.18f else 0.14f)
        AppVisualStyle.MATERIAL_3 -> tint.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)
    }
    val borderColor = when (tokens.style) {
        AppVisualStyle.NEOBRUTALISM -> tokens.colors.border
        AppVisualStyle.GLASSMORPHISM -> tint.copy(alpha = if (tokens.isDark) 0.36f else 0.28f)
        AppVisualStyle.MATERIAL_3 -> Color.Transparent
    }
    val borderWidth = when (tokens.style) {
        AppVisualStyle.NEOBRUTALISM -> 2.dp
        AppVisualStyle.GLASSMORPHISM -> 1.dp
        AppVisualStyle.MATERIAL_3 -> 0.dp
    }

    val shadowMod = if (tokens.style == AppVisualStyle.NEOBRUTALISM) {
        Modifier.drawBehind {
            drawRoundRect(
                color = tokens.colors.shadowColor,
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = this.size,
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(shadowMod)
            .clip(resolvedShape)
            .background(bg, resolvedShape)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, resolvedShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun BoxScope.FrostedBackdropOverlay(
    backdropLayer: GraphicsLayer?,
    rootOriginInWindow: Offset,
    targetOriginInWindow: Offset,
    tintColor: Color,
    borderBrush: Brush,
    borderWidth: Dp = 1.dp,
    shape: Shape = CircleShape,
    extraOverlay: Brush? = null,
) {
    val tokens = LocalAppDesign.current
    val resolvedShape = adaptShapeForStyle(shape)
    val shouldBlur = tokens.elevation.useOpticalBlur &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        backdropLayer != null &&
        rootOriginInWindow.isSpecified &&
        targetOriginInWindow.isSpecified

    if (shouldBlur) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(
                    radius = tokens.elevation.opticalBlurRadius,
                    edgeTreatment = BlurredEdgeTreatment.Rectangle,
                )
                .drawBehind {
                    val dx = targetOriginInWindow.x - rootOriginInWindow.x
                    val dy = targetOriginInWindow.y - rootOriginInWindow.y
                    translate(left = -dx, top = -dy) {
                        drawLayer(backdropLayer!!)
                    }
                },
        )
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(tintColor, resolvedShape)
            .then(if (extraOverlay != null) Modifier.background(extraOverlay, resolvedShape) else Modifier)
            .border(
                width = if (tokens.style == AppVisualStyle.NEOBRUTALISM) tokens.elevation.borderWidth else borderWidth,
                brush = borderBrush,
                shape = resolvedShape,
            ),
    )
}

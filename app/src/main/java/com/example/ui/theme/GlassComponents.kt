package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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

@Composable
fun ArcticBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val preset = LocalArcticTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(preset.bgTop, preset.bgMid, preset.bgBottom),
                    ),
                )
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
    val preset = LocalArcticTheme.current
    val resolvedBg = containerColor ?: preset.glassSurface
    val resolvedBorder = borderColor ?: preset.glassBorder
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = resolvedBg,
        border = BorderStroke(1.dp, resolvedBorder),
    ) {
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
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
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(tint.copy(alpha = 0.16f))
            .border(1.dp, tint.copy(alpha = 0.22f), RoundedCornerShape(cornerRadius)),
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
    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        backdropLayer != null &&
        rootOriginInWindow.isSpecified &&
        targetOriginInWindow.isSpecified
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(radius = 20.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                .drawBehind {
                    val dx = targetOriginInWindow.x - rootOriginInWindow.x
                    val dy = targetOriginInWindow.y - rootOriginInWindow.y
                    translate(left = -dx, top = -dy) {
                        drawLayer(backdropLayer)
                    }
                },
        )
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(tintColor)
            .then(if (extraOverlay != null) Modifier.background(extraOverlay) else Modifier)
            .border(width = borderWidth, brush = borderBrush, shape = shape),
    )
}

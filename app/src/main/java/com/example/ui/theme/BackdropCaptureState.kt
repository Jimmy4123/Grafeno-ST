package com.example.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext

/**
 * Shared single-layer backdrop capture state for real-time optical blur
 * on API 31+ without allocating offscreen Bitmaps per frame.
 *
 * IMPORTANT: Only attach [backdropSource] to content layers BEHIND overlays
 * (e.g., background + NavHost), never around the overlay reading it, to avoid
 * recursive RenderNode drawing loops.
 */
@Stable
class BackdropCaptureState(
    val layer: GraphicsLayer?,
) {
    var rootOriginInWindow by mutableStateOf(Offset.Unspecified)
        internal set
}

val LocalBackdropCapture = staticCompositionLocalOf<BackdropCaptureState?> { null }

@Composable
fun rememberSupportsRealtimeBlur(enabled: Boolean = LocalAppDesign.current.elevation.useOpticalBlur): Boolean {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val context = LocalContext.current
    val isLowRam = remember(context) {
        com.example.core.device.DevicePerformance.isLowRamDevice(context)
    }
    if (isLowRam) return false
    val reducedMotion = com.example.core.device.rememberPrefersReducedMotion()
    return !reducedMotion
}

@Composable
fun rememberBackdropCaptureState(enabled: Boolean): BackdropCaptureState? {
    if (!rememberSupportsRealtimeBlur(enabled)) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { BackdropCaptureState(layer) }
}

fun Modifier.backdropSource(captureState: BackdropCaptureState?): Modifier {
    val layer = captureState?.layer ?: return this
    return this
        .onGloballyPositioned { coords ->
            val pos = coords.positionInWindow()
            if (captureState.rootOriginInWindow != pos) {
                captureState.rootOriginInWindow = pos
            }
        }
        .drawWithContent {
            layer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(layer)
        }
}

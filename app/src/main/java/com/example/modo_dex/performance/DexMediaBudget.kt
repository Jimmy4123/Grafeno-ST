package com.example.modo_dex.performance

import android.content.Context
import android.graphics.Bitmap
import coil.request.ImageRequest
import coil.size.Precision

/**
 * Applies deterministic Coil bitmap size and memory-format constraints for TV/DeX cards
 * so large posters never trigger OOMs on 1–2 GB RAM televisions.
 */
object DexMediaBudget {
    fun buildImageRequest(
        context: Context,
        url: String?,
        targetWidthPx: Int,
        targetHeightPx: Int,
        budget: DexPerformanceBudget,
    ): ImageRequest {
        return ImageRequest.Builder(context)
            .data(url)
            .size(targetWidthPx.coerceAtLeast(64), targetHeightPx.coerceAtLeast(64))
            .precision(Precision.INEXACT)
            .allowRgb565(budget.coilAllowRgb565)
            .bitmapConfig(if (budget.coilAllowRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
            .crossfade(budget.coilCrossfadeMs)
            .build()
    }
}

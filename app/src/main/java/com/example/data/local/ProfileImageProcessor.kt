package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.core.concurrency.AppDispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ProfileImageKind(
    val targetWidth: Int,
    val targetHeight: Int,
    val maxDataUriChars: Int,
) {
    AVATAR(targetWidth = 224, targetHeight = 224, maxDataUriChars = 140_000),
    BANNER(targetWidth = 640, targetHeight = 320, maxDataUriChars = 180_000),
}

object ProfileImageProcessor {

    suspend fun encodePickerUriToDataUri(
        context: Context,
        uri: Uri,
        kind: ProfileImageKind,
    ): Result<String> = withContext(AppDispatchers.io) {
        runCatching {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: error("No se pudo abrir la imagen seleccionada.")

            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) error("Formato de imagen inválido.")

            val sampleSize = computeInSampleSize(
                srcWidth = srcW,
                srcHeight = srcH,
                reqWidth = kind.targetWidth * 2,
                reqHeight = kind.targetHeight * 2,
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("No se pudo decodificar la imagen seleccionada.")

            val cropped = centerCropAndScale(decoded, kind.targetWidth, kind.targetHeight)
            if (cropped !== decoded) decoded.recycle()

            val qualities = listOf(84, 72, 60, 48)
            var resultDataUri: String? = null
            try {
                for (q in qualities) {
                    val out = ByteArrayOutputStream()
                    cropped.compress(Bitmap.CompressFormat.JPEG, q, out)
                    val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    val candidate = "data:image/jpeg;base64,$encoded"
                    if (candidate.length <= kind.maxDataUriChars) {
                        resultDataUri = candidate
                        break
                    }
                }
            } finally {
                cropped.recycle()
            }

            resultDataUri ?: error("La imagen excede el tamaño máximo permitido tras comprimir.")
        }
    }

    private fun computeInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfH = srcHeight / 2
            val halfW = srcWidth / 2
            while ((halfH / inSampleSize) >= reqHeight && (halfW / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun centerCropAndScale(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
    ): Bitmap {
        val targetRatio = targetW.toFloat() / targetH.toFloat()
        val srcRatio = source.width.toFloat() / source.height.toFloat()

        val cropW: Int
        val cropH: Int
        val cropX: Int
        val cropY: Int
        if (srcRatio > targetRatio) {
            cropH = source.height
            cropW = min(source.width, (cropH * targetRatio).roundToInt().coerceAtLeast(1))
            cropX = max(0, (source.width - cropW) / 2)
            cropY = 0
        } else {
            cropW = source.width
            cropH = min(source.height, (cropW / targetRatio).roundToInt().coerceAtLeast(1))
            cropX = 0
            cropY = max(0, (source.height - cropH) / 2)
        }

        val cropped = Bitmap.createBitmap(source, cropX, cropY, cropW, cropH)
        val scaled = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }
}

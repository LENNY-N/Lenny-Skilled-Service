package org.lenny.project.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max

actual suspend fun compressImageIfNeeded(
    bytes: ByteArray,
    fileName: String,
    mimeType: String,
    maxBytes: Int
): CompressedImage = withContext(Dispatchers.IO) {
    require(bytes.isNotEmpty()) { "Image is empty" }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

    val longestOriginal = max(bounds.outWidth, bounds.outHeight)
    val canSkipCompression = bytes.size <= maxBytes &&
        mimeType in setOf("image/jpeg", "image/png") &&
        (longestOriginal <= DEFAULT_MAX_IMAGE_DIMENSION)
    if (canSkipCompression) {
        return@withContext CompressedImage(bytes = bytes, fileName = fileName, mimeType = mimeType)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        throw IllegalArgumentException("Unable to decode image")
    }

    val decodeOptions = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim = 2048)
    }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
        ?: throw IllegalArgumentException("Unable to decode image")

    val orientation = try {
        ExifInterface(ByteArrayInputStream(bytes))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    try {
        val baos = ByteArrayOutputStream()
        for (maxDim in listOf(1600f, 1200f, 800f, 600f)) {
            val scaled = createOrientedScaledBitmap(decoded, orientation, maxDim)
            try {
                var quality = 85
                while (quality >= 45) {
                    baos.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    if (baos.size() <= maxBytes) {
                        return@withContext CompressedImage(
                            bytes = baos.toByteArray(),
                            fileName = replaceExtensionWithJpg(fileName),
                            mimeType = "image/jpeg"
                        )
                    }
                    quality -= 10
                }
            } finally {
                if (scaled !== decoded) scaled.recycle()
            }
        }
        throw IllegalArgumentException("Unable to compress image below $maxBytes bytes")
    } finally {
        decoded.recycle()
    }
}

private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var inSampleSize = 1
    var longest = max(width, height)
    while (longest / 2 >= maxDim) {
        inSampleSize *= 2
        longest /= 2
    }
    return inSampleSize
}

private fun createOrientedScaledBitmap(
    source: Bitmap,
    orientation: Int,
    maxDim: Float
): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
    }

    val longest = max(source.width, source.height).toFloat()
    if (longest > maxDim) {
        val ratio = maxDim / longest
        matrix.postScale(ratio, ratio)
    }

    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

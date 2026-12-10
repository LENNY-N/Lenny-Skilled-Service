package org.lenny.project.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy
import kotlin.math.max

@OptIn(ExperimentalForeignApi::class)
actual suspend fun compressImageIfNeeded(
    bytes: ByteArray,
    fileName: String,
    mimeType: String,
    maxBytes: Int
): CompressedImage = withContext(Dispatchers.IO) {
    require(bytes.isNotEmpty()) { "Image is empty" }

    val nsData = bytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
    }
    val image = UIImage(data = nsData)
        ?: throw IllegalArgumentException("Unable to decode image")

    var width = 0.0
    var height = 0.0
    image.size.useContents {
        width = this.width
        height = this.height
    }
    val longestOriginal = max(width, height)
    if (
        bytes.size <= maxBytes &&
        longestOriginal <= DEFAULT_MAX_IMAGE_DIMENSION &&
        mimeType in setOf("image/jpeg", "image/png")
    ) {
        return@withContext CompressedImage(bytes = bytes, fileName = fileName, mimeType = mimeType)
    }

    for (maxDim in listOf(1600.0, 1200.0, 800.0, 600.0)) {
        val scaled = scaleIosImageIfNeeded(image, maxDim = maxDim)
        var quality = 0.85
        while (quality >= 0.45) {
            val jpegData = UIImageJPEGRepresentation(scaled, quality)
            if (jpegData != null && jpegData.length.toInt() <= maxBytes) {
                val outBytes = ByteArray(jpegData.length.toInt())
                if (outBytes.isNotEmpty()) {
                    outBytes.usePinned { pinned ->
                        memcpy(pinned.addressOf(0), jpegData.bytes, jpegData.length)
                    }
                }
                return@withContext CompressedImage(
                    bytes = outBytes,
                    fileName = replaceExtensionWithJpg(fileName),
                    mimeType = "image/jpeg"
                )
            }
            quality -= 0.1
        }
    }

    throw IllegalArgumentException("Unable to compress image below $maxBytes bytes")
}

@OptIn(ExperimentalForeignApi::class)
private fun scaleIosImageIfNeeded(image: UIImage, maxDim: Double): UIImage {
    var width = 0.0
    var height = 0.0
    image.size.useContents {
        width = this.width
        height = this.height
    }
    val longest = max(width, height)
    if (longest <= 0.0) return image
    val ratio = if (longest > maxDim) maxDim / longest else 1.0
    val newWidth = width * ratio
    val newHeight = height * ratio
    val newSize = CGSizeMake(newWidth, newHeight)
    UIGraphicsBeginImageContextWithOptions(newSize, false, 1.0)
    image.drawInRect(CGRectMake(0.0, 0.0, newWidth, newHeight))
    val scaled = UIGraphicsGetImageFromCurrentImageContext()
    UIGraphicsEndImageContext()
    return scaled ?: image
}

package org.lenny.project.utils

data class CompressedImage(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CompressedImage) return false
        return bytes.contentEquals(other.bytes) &&
            fileName == other.fileName &&
            mimeType == other.mimeType
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        return result
    }
}

const val DEFAULT_MAX_IMAGE_BYTES = 1024 * 1024
const val DEFAULT_MAX_IMAGE_DIMENSION = 1600

expect suspend fun compressImageIfNeeded(
    bytes: ByteArray,
    fileName: String,
    mimeType: String,
    maxBytes: Int = DEFAULT_MAX_IMAGE_BYTES
): CompressedImage

internal fun replaceExtensionWithJpg(fileName: String): String {
    val trimmed = fileName.trim().ifBlank { "photo" }
    val dotIndex = trimmed.lastIndexOf('.')
    val base = if (dotIndex > 0) trimmed.substring(0, dotIndex) else trimmed
    return "$base.jpg"
}

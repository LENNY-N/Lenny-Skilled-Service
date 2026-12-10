package org.lenny.project.utils

const val DEFAULT_MAX_PDF_BYTES = 5 * 1024 * 1024

private val BLOCKED_PDF_MARKERS = listOf(
    "/EmbeddedFile",
    "/EmbeddedFiles",
    "/JavaScript",
    "/JS",
    "/OpenAction",
    "/AA",
    "/Launch"
)

/**
 * Checks whether raw PDF bytes contain active-content or embedded-file markers
 * that the backend's Apache PDFBox validator rejects.
 */
internal fun pdfContainsBlockedActiveContent(bytes: ByteArray): Boolean {
    if (bytes.size < 5) return false
    // PDF dictionary keys are ASCII; ISO-8859-1 / byte-wise ASCII scan avoids UTF-8 replacement issues.
    return BLOCKED_PDF_MARKERS.any { marker -> containsAscii(bytes, marker) }
}

private fun containsAscii(haystack: ByteArray, needle: String): Boolean {
    val needleLen = needle.length
    if (needleLen == 0 || haystack.size < needleLen) return false
    val first = needle[0].code.toByte()
    val limit = haystack.size - needleLen
    var i = 0
    while (i <= limit) {
        if (haystack[i] == first) {
            var matched = true
            for (j in 1 until needleLen) {
                if (haystack[i + j] != needle[j].code.toByte()) {
                    matched = false
                    break
                }
            }
            if (matched) {
                // Ensure the marker is a PDF name token (not a prefix of a longer name like /JSFoo)
                val nextIndex = i + needleLen
                if (nextIndex >= haystack.size || !isPdfNameChar(haystack[nextIndex])) {
                    return true
                }
            }
        }
        i++
    }
    return false
}

private fun isPdfNameChar(b: Byte): Boolean {
    val c = b.toInt() and 0xFF
    return (c in 'A'.code..'Z'.code) || (c in 'a'.code..'z'.code) || (c in '0'.code..'9'.code)
}

/**
 * Returns [bytes] unchanged when the PDF has no blocked active-content markers.
 * Otherwise, re-exports the PDF pages into a clean, attachment-free PDF under [maxBytes].
 * Throws [IllegalArgumentException] if the PDF is corrupted, password-protected, or exceeds [maxBytes].
 */
expect suspend fun sanitizePdfIfNeeded(
    bytes: ByteArray,
    maxBytes: Int = DEFAULT_MAX_PDF_BYTES
): ByteArray

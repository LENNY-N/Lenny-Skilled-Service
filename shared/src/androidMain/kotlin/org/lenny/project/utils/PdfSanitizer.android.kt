package org.lenny.project.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

actual suspend fun sanitizePdfIfNeeded(
    bytes: ByteArray,
    maxBytes: Int
): ByteArray = withContext(Dispatchers.IO) {
    require(bytes.isNotEmpty()) { "PDF is empty" }
    if (!pdfContainsBlockedActiveContent(bytes)) {
        require(bytes.size <= maxBytes) { "PDF exceeds $maxBytes bytes" }
        return@withContext bytes
    }

    val tempFile = File.createTempFile("lenny-pdf-sanitize-", ".pdf")
    try {
        tempFile.writeBytes(bytes)
        val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            val renderer = try {
                PdfRenderer(pfd)
            } catch (e: SecurityException) {
                throw IllegalArgumentException("Password-protected PDF is not supported", e)
            } catch (e: Exception) {
                throw IllegalArgumentException("Unable to open PDF", e)
            }

            renderer.use { pdfRenderer ->
                val pageCount = pdfRenderer.pageCount
                if (pageCount <= 0) {
                    throw IllegalArgumentException("PDF has no pages")
                }

                // Try progressively lower render scales until the re-exported PDF fits within maxBytes.
                for (scale in listOf(2.0f, 1.5f, 1.0f, 0.75f)) {
                    val outBytes = renderCleanPdf(pdfRenderer, pageCount, scale)
                    if (outBytes.size in 1..maxBytes) {
                        return@withContext outBytes
                    }
                }
                throw IllegalArgumentException("Unable to sanitize PDF below $maxBytes bytes")
            }
        } finally {
            pfd.close()
        }
    } finally {
        runCatching { tempFile.delete() }
    }
}

private fun renderCleanPdf(
    renderer: PdfRenderer,
    pageCount: Int,
    scale: Float
): ByteArray {
    val pdfDocument = PdfDocument()
    try {
        for (pageIndex in 0 until pageCount) {
            renderer.openPage(pageIndex).use { page ->
                val pageWidth = max(1, page.width)
                val pageHeight = max(1, page.height)
                val bitmapWidth = max(1, (pageWidth * scale).roundToInt())
                val bitmapHeight = max(1, (pageHeight * scale).roundToInt())

                val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
                try {
                    Canvas(bitmap).drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                    val outPage = pdfDocument.startPage(pageInfo)
                    val destRect = android.graphics.Rect(0, 0, pageWidth, pageHeight)
                    outPage.canvas.drawColor(Color.WHITE)
                    outPage.canvas.drawBitmap(bitmap, null, destRect, null)
                    pdfDocument.finishPage(outPage)
                } finally {
                    bitmap.recycle()
                }
            }
        }
        val baos = ByteArrayOutputStream()
        pdfDocument.writeTo(baos)
        return baos.toByteArray()
    } finally {
        pdfDocument.close()
    }
}

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.lenny.project.utils

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreGraphics.CGContextDrawPDFPage
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextRestoreGState
import platform.CoreGraphics.CGContextSaveGState
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGDataProviderCreateWithCFData
import platform.CoreGraphics.CGDataProviderRelease
import platform.CoreGraphics.CGPDFDocumentCreateWithProvider
import platform.CoreGraphics.CGPDFDocumentGetNumberOfPages
import platform.CoreGraphics.CGPDFDocumentGetPage
import platform.CoreGraphics.CGPDFDocumentIsEncrypted
import platform.CoreGraphics.CGPDFDocumentRelease
import platform.CoreGraphics.CGPDFPageGetBoxRect
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGPDFMediaBox
import platform.Foundation.NSMutableData
import platform.UIKit.UIGraphicsBeginPDFContextToData
import platform.UIKit.UIGraphicsBeginPDFPageWithInfo
import platform.UIKit.UIGraphicsEndPDFContext
import platform.UIKit.UIGraphicsGetCurrentContext
import platform.posix.memcpy

actual suspend fun sanitizePdfIfNeeded(
    bytes: ByteArray,
    maxBytes: Int
): ByteArray = withContext(Dispatchers.IO) {
    require(bytes.isNotEmpty()) { "PDF is empty" }
    if (!pdfContainsBlockedActiveContent(bytes)) {
        require(bytes.size <= maxBytes) { "PDF exceeds $maxBytes bytes" }
        return@withContext bytes
    }

    val cfData = bytes.usePinned { pinned ->
        CFDataCreate(kCFAllocatorDefault, pinned.addressOf(0).reinterpret(), bytes.size.toLong())
    } ?: throw IllegalArgumentException("Unable to read PDF bytes")

    val provider = CGDataProviderCreateWithCFData(cfData)
        ?: run {
            CFRelease(cfData)
            throw IllegalArgumentException("Unable to create PDF data provider")
        }

    val document = CGPDFDocumentCreateWithProvider(provider)
    CGDataProviderRelease(provider)
    CFRelease(cfData)

    if (document == null) {
        throw IllegalArgumentException("Unable to open PDF")
    }

    try {
        if (CGPDFDocumentIsEncrypted(document)) {
            throw IllegalArgumentException("Password-protected PDF is not supported")
        }
        val pageCount = CGPDFDocumentGetNumberOfPages(document).toInt()
        if (pageCount <= 0) {
            throw IllegalArgumentException("PDF has no pages")
        }

        val outputData = NSMutableData()
        UIGraphicsBeginPDFContextToData(outputData, CGRectMake(0.0, 0.0, 612.0, 792.0), null)
        try {
            for (pageIndex in 1..pageCount) {
                val page = CGPDFDocumentGetPage(document, pageIndex.toULong()) ?: continue
                var pageWidth = 612.0
                var pageHeight = 792.0
                CGPDFPageGetBoxRect(page, kCGPDFMediaBox).useContents {
                    if (size.width > 0.0) pageWidth = size.width
                    if (size.height > 0.0) pageHeight = size.height
                }
                val bounds = CGRectMake(0.0, 0.0, pageWidth, pageHeight)
                UIGraphicsBeginPDFPageWithInfo(bounds, null)
                val ctx = UIGraphicsGetCurrentContext() ?: continue
                CGContextSaveGState(ctx)
                CGContextSetRGBFillColor(ctx, 1.0, 1.0, 1.0, 1.0)
                CGContextFillRect(ctx, bounds)
                // Flip from UIKit top-left origin to PDF bottom-left origin.
                CGContextTranslateCTM(ctx, 0.0, pageHeight)
                CGContextScaleCTM(ctx, 1.0, -1.0)
                CGContextDrawPDFPage(ctx, page)
                CGContextRestoreGState(ctx)
            }
        } finally {
            UIGraphicsEndPDFContext()
        }

        val length = outputData.length.toInt()
        if (length !in 1..maxBytes) {
            throw IllegalArgumentException("Unable to sanitize PDF below $maxBytes bytes")
        }
        ByteArray(length).apply {
            usePinned { pinned ->
                memcpy(pinned.addressOf(0), outputData.bytes, outputData.length)
            }
        }
    } finally {
        CGPDFDocumentRelease(document)
    }
}

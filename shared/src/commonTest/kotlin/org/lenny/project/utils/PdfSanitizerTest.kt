package org.lenny.project.utils

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PdfSanitizerTest {

    @Test
    fun detectsBlockedActiveContentAndEmbeddedFileMarkers() {
        assertTrue(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /Type /EmbeddedFile >>\n%%EOF".encodeToByteArray()))
        assertTrue(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /Names << /EmbeddedFiles 3 0 R >> >>\n%%EOF".encodeToByteArray()))
        assertTrue(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /OpenAction 4 0 R >>\n%%EOF".encodeToByteArray()))
        assertTrue(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /S /JavaScript /JS (alert) >>\n%%EOF".encodeToByteArray()))
        assertTrue(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /S /Launch >>\n%%EOF".encodeToByteArray()))
        assertTrue(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /AA << >> >>\n%%EOF".encodeToByteArray()))
    }

    @Test
    fun ignoresCleanPdfAndPartialNameMatches() {
        assertFalse(pdfContainsBlockedActiveContent("%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\n%%EOF".encodeToByteArray()))
        assertFalse(pdfContainsBlockedActiveContent("%PDF-1.4\n<< /JSObject 1 /AAFont 2 >>\n%%EOF".encodeToByteArray()))
    }

    @Test
    fun cleanPdfPassesThroughUnchanged() = runTest {
        val cleanPdf = "%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\n%%EOF".encodeToByteArray()
        val result = sanitizePdfIfNeeded(cleanPdf)
        assertContentEquals(cleanPdf, result)
    }
}

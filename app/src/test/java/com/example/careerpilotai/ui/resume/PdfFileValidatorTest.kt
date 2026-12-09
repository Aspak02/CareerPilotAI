package com.example.careerpilotai.ui.resume

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PdfFileValidatorTest {

    @Test
    fun validateBytes_validPdfHeader_returnsNull() {
        val bytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".toByteArray(Charsets.US_ASCII)
        assertNull(PdfFileValidator.validateBytes("resume.pdf", bytes))
    }

    @Test
    fun validateBytes_invalidSignatureExtensionAndSize_returnsExpectedErrors() {
        assertEquals(
            PdfFileValidator.Error.EMPTY_FILE,
            PdfFileValidator.validateBytes("resume.pdf", ByteArray(0))
        )
        assertEquals(
            PdfFileValidator.Error.INVALID_EXTENSION,
            PdfFileValidator.validateBytes("resume.docx", "%PDF-1.4".toByteArray())
        )
        assertEquals(
            PdfFileValidator.Error.INVALID_SIGNATURE,
            PdfFileValidator.validateBytes("fake.pdf", "PK\u0003\u0004".toByteArray())
        )
        assertEquals(
            PdfFileValidator.Error.TOO_LARGE,
            PdfFileValidator.validateBytes("big.pdf", ByteArray(2048), maxBytes = 1024)
        )
    }
}


package com.example.careerpilotai.ui.resume

object PdfFileValidator {

    const val MAX_PDF_BYTES: Int = 5 * 1024 * 1024

    enum class Error {
        EMPTY_FILE,
        TOO_LARGE,
        INVALID_EXTENSION,
        INVALID_SIGNATURE
    }

    fun validateBytes(
        filename: String,
        bytes: ByteArray,
        maxBytes: Int = MAX_PDF_BYTES
    ): Error? {
        if (bytes.isEmpty()) return Error.EMPTY_FILE
        if (bytes.size > maxBytes) return Error.TOO_LARGE
        if (!filename.trim().lowercase().endsWith(".pdf")) return Error.INVALID_EXTENSION
        if (bytes.size < 5) return Error.INVALID_SIGNATURE
        val header = String(bytes, 0, 5, Charsets.US_ASCII)
        if (header != "%PDF-") return Error.INVALID_SIGNATURE
        return null
    }
}


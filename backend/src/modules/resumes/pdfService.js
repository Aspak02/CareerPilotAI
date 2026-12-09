import path from 'node:path';
import { FormatError, InvalidPDFException, PasswordException, PDFParse } from 'pdf-parse';
import { ApiError } from '../../utils/apiError.js';

const ALLOWED_MIME_TYPES = new Set(['application/pdf', 'application/x-pdf']);
const MIN_TEXT_CHARS = 40;
export const MAX_EXTRACTED_RESUME_CHARS = 15_000;

export function validatePdfUpload({ originalname, mimetype, buffer, maxBytes }) {
  if (!buffer || buffer.length === 0) {
    throw ApiError.badRequest('Uploaded PDF file is empty.', { file: 'File is empty.' });
  }

  if (buffer.length > maxBytes) {
    const maxMb = Math.round(maxBytes / (1024 * 1024));
    throw new ApiError(
      413,
      'FILE_TOO_LARGE',
      `Resume PDF exceeds maximum size of ${maxMb} MB.`
    );
  }

  const ext = path.extname(String(originalname || '')).toLowerCase();
  if (ext !== '.pdf') {
    throw ApiError.badRequest('Only .pdf files are supported.', {
      file: 'File extension must be .pdf.'
    });
  }

  if (!ALLOWED_MIME_TYPES.has(String(mimetype || '').toLowerCase())) {
    throw ApiError.badRequest('File MIME type must be application/pdf.', {
      file: 'Invalid file MIME type.'
    });
  }

  const header = buffer.subarray(0, 5).toString('ascii');
  if (header !== '%PDF-') {
    throw ApiError.badRequest('File signature is not a valid PDF document.', {
      file: 'Invalid PDF file signature.'
    });
  }
}

export async function extractResumeTextFromPdf(buffer) {
  const parser = new PDFParse({ data: buffer });
  try {
    const result = await parser.getText();
    const rawText = String(result?.text ?? '').trim();
    const compactLength = rawText.replace(/\s+/g, '').length;

    if (compactLength < MIN_TEXT_CHARS) {
      throw new ApiError(
        422,
        'SCANNED_OR_EMPTY_PDF',
        'No readable text could be extracted from this PDF. Scanned or image-only PDFs require OCR, which is not yet supported.'
      );
    }

    return rawText.slice(0, MAX_EXTRACTED_RESUME_CHARS);
  } catch (err) {
    if (err instanceof ApiError) {
      throw err;
    }
    if (err instanceof PasswordException) {
      throw new ApiError(
        422,
        'PASSWORD_PROTECTED_PDF',
        'Password-protected PDFs cannot be analyzed. Please upload an unlocked PDF.'
      );
    }
    if (err instanceof InvalidPDFException || err instanceof FormatError) {
      throw new ApiError(
        400,
        'INVALID_PDF',
        'The uploaded file is corrupted or not a valid PDF.'
      );
    }
    throw new ApiError(
      422,
      'PDF_EXTRACTION_FAILED',
      'Unable to read text from this PDF file.'
    );
  } finally {
    await parser.destroy().catch(() => {});
  }
}


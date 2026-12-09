import path from 'node:path';
import { ApiError } from '../../utils/apiError.js';
import { sendSuccess } from '../../utils/response.js';
import { generateValidatedJson } from '../ai/geminiClient.js';
import { extractResumeTextFromPdf, validatePdfUpload } from './pdfService.js';
import {
  buildResumePrompt,
  computeGuidelineScore,
  RESUME_SYSTEM_INSTRUCTION,
  resumeAnalysisOutputSchema
} from './resumes.schemas.js';

export function createResumesController({
  resumesRepository,
  resumeStorage,
  geminiService,
  maxResumeFileSizeBytes,
  extractText = extractResumeTextFromPdf
}) {
  return {
    async uploadResume(req, res) {
      const file = req.file;
      if (!file) {
        throw ApiError.badRequest('Resume PDF file is required.', {
          file: 'Attach a PDF file under multipart field "file".'
        });
      }

      const safeFilename = path.basename(file.originalname || 'resume.pdf').slice(0, 180);
      validatePdfUpload({
        originalname: safeFilename,
        mimetype: file.mimetype,
        buffer: file.buffer,
        maxBytes: maxResumeFileSizeBytes
      });

      // Validate PDF extractability upfront so corrupt/password/scanned PDFs fail fast
      await extractText(file.buffer);

      const storageKey = await resumeStorage.savePdf(file.buffer);
      try {
        const resume = await resumesRepository.createResume({
          firebaseUid: req.auth.uid,
          email: req.auth.email,
          displayName: req.auth.name,
          originalFilename: safeFilename,
          storageKey,
          mimeType: 'application/pdf',
          fileSizeBytes: file.buffer.length
        });
        return sendSuccess(res, { resume }, 201);
      } catch (err) {
        await resumeStorage.deletePdf(storageKey).catch(() => {});
        throw err;
      }
    },

    async listMine(req, res) {
      const items = await resumesRepository.listMine({ firebaseUid: req.auth.uid });
      return sendSuccess(res, { items });
    },

    async analyzeResume(req, res) {
      const owned = await resumesRepository.findOwnedResumeWithStorageKey({
        firebaseUid: req.auth.uid,
        resumeId: req.params.id
      });
      if (!owned) {
        throw ApiError.notFound('Resume not found.');
      }

      const pdfBuffer = await resumeStorage.readPdf(owned.storageKey);
      const resumeText = await extractText(pdfBuffer);
      const targetRole = req.body?.targetRole ?? null;

      const validatedFeedback = await generateValidatedJson({
        generateText: ({ systemInstruction, userContent }) =>
          geminiService.generateText({ systemInstruction, userContent }),
        systemInstruction: RESUME_SYSTEM_INSTRUCTION,
        userContent: buildResumePrompt({ resumeText, targetRole }),
        schema: resumeAnalysisOutputSchema,
        maxRetries: 1
      });

      const score = computeGuidelineScore(validatedFeedback.rubricBreakdown);
      const analysis = await resumesRepository.saveAnalysis({
        resumeId: owned.id,
        score,
        resultJson: validatedFeedback
      });

      return sendSuccess(res, { analysis });
    },

    async getAnalysis(req, res) {
      const analysis = await resumesRepository.getLatestAnalysis({
        firebaseUid: req.auth.uid,
        resumeId: req.params.id
      });
      if (!analysis) {
        throw ApiError.notFound('Resume analysis not found.');
      }
      return sendSuccess(res, { analysis });
    },

    async deleteResume(req, res) {
      const storageKey = await resumesRepository.deleteOwnedResume({
        firebaseUid: req.auth.uid,
        resumeId: req.params.id
      });
      if (!storageKey) {
        throw ApiError.notFound('Resume not found.');
      }
      await resumeStorage.deletePdf(storageKey);
      return sendSuccess(res, { deleted: true });
    }
  };
}


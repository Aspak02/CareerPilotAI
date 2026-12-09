import { Router } from 'express';
import multer from 'multer';
import { validate } from '../../middleware/validate.js';
import { ApiError } from '../../utils/apiError.js';
import { createResumesController } from './resumes.controller.js';
import { analyzeResumeBodySchema, resumeIdParamSchema } from './resumes.schemas.js';

export function createResumesRouter({
  requireAuth,
  aiRateLimiter,
  resumesRepository,
  resumeStorage,
  geminiService,
  maxResumeFileSizeBytes = 5 * 1024 * 1024,
  extractText
}) {
  const router = Router();
  const controller = createResumesController({
    resumesRepository,
    resumeStorage,
    geminiService,
    maxResumeFileSizeBytes,
    extractText
  });

  const upload = multer({
    storage: multer.memoryStorage(),
    limits: { fileSize: maxResumeFileSizeBytes, files: 1 }
  });

  function handleUploadMiddleware(req, res, next) {
    upload.single('file')(req, res, (err) => {
      if (!err) return next();
      if (err instanceof multer.MulterError && err.code === 'LIMIT_FILE_SIZE') {
        const maxMb = Math.round(maxResumeFileSizeBytes / (1024 * 1024));
        return next(
          new ApiError(413, 'FILE_TOO_LARGE', `Resume PDF exceeds maximum size of ${maxMb} MB.`)
        );
      }
      return next(ApiError.badRequest(err.message || 'Invalid file upload.'));
    });
  }

  router.use(requireAuth);
  router.get('/', controller.listMine);
  router.post('/', handleUploadMiddleware, controller.uploadResume);
  router.post(
    '/:id/analyze',
    aiRateLimiter,
    validate(resumeIdParamSchema, 'params'),
    validate(analyzeResumeBodySchema),
    controller.analyzeResume
  );
  router.get('/:id/analysis', validate(resumeIdParamSchema, 'params'), controller.getAnalysis);
  router.delete('/:id', validate(resumeIdParamSchema, 'params'), controller.deleteResume);

  return router;
}


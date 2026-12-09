import { Router } from 'express';
import { validate } from '../../middleware/validate.js';
import { createInterviewsController } from './interviews.controller.js';
import {
  createInterviewSchema,
  interviewIdParamSchema,
  submitAnswerSchema
} from './interviews.schemas.js';

export function createInterviewsRouter({
  requireAuth,
  aiRateLimiter,
  interviewsRepository,
  geminiService
}) {
  const router = Router();
  const controller = createInterviewsController({ interviewsRepository, geminiService });

  router.use(requireAuth);
  router.get('/', controller.listMine);
  router.post('/', validate(createInterviewSchema), controller.createSession);
  router.post(
    '/:id/answers',
    validate(interviewIdParamSchema, 'params'),
    validate(submitAnswerSchema),
    controller.submitAnswer
  );
  router.post(
    '/:id/evaluate',
    aiRateLimiter,
    validate(interviewIdParamSchema, 'params'),
    controller.evaluateSession
  );

  return router;
}


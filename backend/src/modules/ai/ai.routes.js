import { Router } from 'express';
import { validate } from '../../middleware/validate.js';
import { createAiController } from './ai.controller.js';
import { chatRequestSchema } from './ai.schemas.js';

export function createAiRouter({ requireAuth, aiRateLimiter, geminiService }) {
  const router = Router();
  const controller = createAiController({ geminiService });

  router.use(requireAuth);
  router.post('/chat', aiRateLimiter, validate(chatRequestSchema), controller.chat);

  return router;
}


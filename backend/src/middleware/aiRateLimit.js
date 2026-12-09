import rateLimit, { ipKeyGenerator } from 'express-rate-limit';
import { sendError } from '../utils/response.js';

export function createAiRateLimiter({
  windowMs = 60_000,
  maxRequests = 15
} = {}) {
  return rateLimit({
    windowMs,
    limit: maxRequests,
    standardHeaders: 'draft-8',
    legacyHeaders: false,
    keyGenerator: (req) => (req.auth?.uid ? `uid:${req.auth.uid}` : ipKeyGenerator(req.ip)),
    handler: (_req, res) =>
      sendError(res, {
        statusCode: 429,
        code: 'AI_RATE_LIMIT_EXCEEDED',
        message: 'Too many AI requests. Please wait a minute before trying again.'
      })
  });
}


import cors from 'cors';
import express from 'express';
import rateLimit from 'express-rate-limit';
import helmet from 'helmet';
import { env } from './config/env.js';
import { createAiRateLimiter } from './middleware/aiRateLimit.js';
import { createErrorHandler, notFoundHandler } from './middleware/errorHandler.js';
import { createOptionalAuth, createRequireAuth } from './middleware/requireAuth.js';
import { requestIdMiddleware } from './middleware/requestId.js';
import { createAiRouter } from './modules/ai/ai.routes.js';
import { createApplicationsRouter } from './modules/applications/applications.routes.js';
import { createHealthRouter } from './modules/health/health.routes.js';
import { createInterviewsRouter } from './modules/interviews/interviews.routes.js';
import { createJobsRouter } from './modules/jobs/jobs.routes.js';
import { createResumesRouter } from './modules/resumes/resumes.routes.js';
import { createUsersRouter } from './modules/users/users.routes.js';
import { ApiError } from './utils/apiError.js';

export function createApp({
  envConfig = env,
  checkDatabase = async () => 'not_configured',
  verifyIdToken = async () => {
    throw new ApiError(
      503,
      'AUTH_NOT_CONFIGURED',
      'Firebase Admin verification is not configured on this server.'
    );
  },
  usersRepository = null,
  jobsRepository = null,
  applicationsRepository = null,
  resumesRepository = null,
  resumeStorage = null,
  interviewsRepository = null,
  geminiService = null,
  extractPdfText = undefined,
  registerRoutes = null
} = {}) {
  const app = express();

  app.use(requestIdMiddleware);
  app.use(helmet());
  app.use(
    cors({
      origin: envConfig.corsAllowedOrigins.length > 0 ? envConfig.corsAllowedOrigins : false
    })
  );
  app.use(express.json({ limit: '100kb' }));

  app.use(
    rateLimit({
      windowMs: envConfig.rateLimitWindowMs,
      limit: envConfig.rateLimitMaxRequests,
      standardHeaders: 'draft-8',
      legacyHeaders: false
    })
  );

  const requireAuth = createRequireAuth({ verifyIdToken });
  const optionalAuth = createOptionalAuth({ verifyIdToken });
  const aiRateLimiter = createAiRateLimiter({
    windowMs: envConfig.rateLimitWindowMs,
    maxRequests: envConfig.aiRateLimitMaxRequests
  });

  app.use(envConfig.apiBasePath, createHealthRouter({ checkDatabase }));

  if (usersRepository) {
    app.use(`${envConfig.apiBasePath}/users`, createUsersRouter({ requireAuth, usersRepository }));
  }
  if (jobsRepository) {
    app.use(
      `${envConfig.apiBasePath}/jobs`,
      createJobsRouter({ requireAuth, optionalAuth, jobsRepository })
    );
  }
  if (applicationsRepository) {
    app.use(
      `${envConfig.apiBasePath}/applications`,
      createApplicationsRouter({ requireAuth, applicationsRepository })
    );
  }
  if (resumesRepository && resumeStorage && geminiService) {
    app.use(
      `${envConfig.apiBasePath}/resumes`,
      createResumesRouter({
        requireAuth,
        aiRateLimiter,
        resumesRepository,
        resumeStorage,
        geminiService,
        maxResumeFileSizeBytes: envConfig.maxResumeFileSizeBytes,
        extractText: extractPdfText
      })
    );
  }

  if (geminiService) {
    app.use(
      `${envConfig.apiBasePath}/ai`,
      createAiRouter({ requireAuth, aiRateLimiter, geminiService })
    );
  }
  if (interviewsRepository) {
    app.use(
      `${envConfig.apiBasePath}/interviews`,
      createInterviewsRouter({ requireAuth, aiRateLimiter, interviewsRepository, geminiService })
    );
  }

  if (typeof registerRoutes === 'function') {
    registerRoutes(app, envConfig.apiBasePath, { requireAuth, optionalAuth, aiRateLimiter });
  }

  app.use(notFoundHandler);
  app.use(createErrorHandler({ isProduction: envConfig.nodeEnv === 'production' }));

  return app;
}

import cors from 'cors';
import express from 'express';
import rateLimit from 'express-rate-limit';
import helmet from 'helmet';
import { env } from './config/env.js';
import { createErrorHandler, notFoundHandler } from './middleware/errorHandler.js';
import { createOptionalAuth, createRequireAuth } from './middleware/requireAuth.js';
import { requestIdMiddleware } from './middleware/requestId.js';
import { createApplicationsRouter } from './modules/applications/applications.routes.js';
import { createHealthRouter } from './modules/health/health.routes.js';
import { createJobsRouter } from './modules/jobs/jobs.routes.js';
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

  if (typeof registerRoutes === 'function') {
    registerRoutes(app, envConfig.apiBasePath, { requireAuth, optionalAuth });
  }

  app.use(notFoundHandler);
  app.use(createErrorHandler({ isProduction: envConfig.nodeEnv === 'production' }));

  return app;
}

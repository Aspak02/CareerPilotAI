import cors from 'cors';
import express from 'express';
import rateLimit from 'express-rate-limit';
import helmet from 'helmet';
import { env } from './config/env.js';
import { createErrorHandler, notFoundHandler } from './middleware/errorHandler.js';
import { requestIdMiddleware } from './middleware/requestId.js';
import { createHealthRouter } from './modules/health/health.routes.js';

export function createApp({
  envConfig = env,
  checkDatabase = async () => 'not_configured',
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

  app.use(envConfig.apiBasePath, createHealthRouter({ checkDatabase }));

  if (typeof registerRoutes === 'function') {
    registerRoutes(app, envConfig.apiBasePath);
  }

  app.use(notFoundHandler);
  app.use(createErrorHandler({ isProduction: envConfig.nodeEnv === 'production' }));

  return app;
}

import 'dotenv/config';
import { z } from 'zod';

const envSchema = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().int().min(1).max(65535).default(4000),
  API_BASE_PATH: z.string().startsWith('/').default('/api/v1'),
  DATABASE_URL: z.string().trim().optional().default(''),
  FIREBASE_PROJECT_ID: z.string().trim().optional().default(''),
  GOOGLE_APPLICATION_CREDENTIALS: z.string().trim().optional().default(''),
  GEMINI_API_KEY: z.string().trim().optional().default(''),
  GEMINI_MODEL: z.string().trim().optional().default('gemini-2.5-flash'),
  RESUME_STORAGE_PATH: z.string().trim().optional().default('./private-uploads'),
  MAX_RESUME_FILE_SIZE_MB: z.coerce.number().int().min(1).max(20).default(5),
  AI_TIMEOUT_MS: z.coerce.number().int().min(5000).max(60000).default(25000),
  AI_RATE_LIMIT_MAX_REQUESTS: z.coerce.number().int().min(1).max(200).default(15),
  CORS_ALLOWED_ORIGINS: z.string().optional().default(''),
  RATE_LIMIT_WINDOW_MS: z.coerce.number().int().positive().default(60_000),
  RATE_LIMIT_MAX_REQUESTS: z.coerce.number().int().positive().default(60)
});

export function loadEnv(rawEnv = process.env) {
  const parsed = envSchema.safeParse(rawEnv);
  if (!parsed.success) {
    const details = parsed.error.issues
      .map((issue) => `${issue.path.join('.')}: ${issue.message}`)
      .join('; ');
    throw new Error(`Invalid backend environment configuration: ${details}`);
  }

  const data = parsed.data;
  const corsOrigins = data.CORS_ALLOWED_ORIGINS
    .split(',')
    .map((origin) => origin.trim())
    .filter(Boolean);

  return {
    nodeEnv: data.NODE_ENV,
    port: data.PORT,
    apiBasePath: data.API_BASE_PATH,
    databaseUrl: data.DATABASE_URL,
    firebaseProjectId: data.FIREBASE_PROJECT_ID,
    googleApplicationCredentials: data.GOOGLE_APPLICATION_CREDENTIALS,
    geminiApiKey: data.GEMINI_API_KEY,
    geminiModel: data.GEMINI_MODEL,
    resumeStoragePath: data.RESUME_STORAGE_PATH,
    maxResumeFileSizeBytes: data.MAX_RESUME_FILE_SIZE_MB * 1024 * 1024,
    aiTimeoutMs: data.AI_TIMEOUT_MS,
    aiRateLimitMaxRequests: data.AI_RATE_LIMIT_MAX_REQUESTS,
    corsAllowedOrigins: corsOrigins,
    rateLimitWindowMs: data.RATE_LIMIT_WINDOW_MS,
    rateLimitMaxRequests: data.RATE_LIMIT_MAX_REQUESTS
  };
}

export const env = loadEnv();


import { z } from 'zod';

export const listJobsQuerySchema = z.object({
  q: z.string().trim().max(100).optional().default(''),
  jobType: z.enum(['Internship', 'Full-time']).optional(),
  remote: z
    .enum(['true', 'false'])
    .optional()
    .transform((v) => (v === undefined ? undefined : v === 'true')),
  page: z.coerce.number().int().min(1).max(100).default(1),
  limit: z.coerce.number().int().min(1).max(50).default(20)
});

export const jobIdParamSchema = z.object({
  jobId: z.string().uuid('Invalid job ID format.')
});


import { z } from 'zod';

export const APPLICATION_STATUSES = [
  'SAVED',
  'APPLIED',
  'ASSESSMENT',
  'INTERVIEW',
  'OFFER',
  'REJECTED',
  'WITHDRAWN'
];

const optionalHttpUrl = z
  .string()
  .trim()
  .max(500)
  .refine(
    (val) => {
      try {
        const u = new URL(val);
        return u.protocol === 'http:' || u.protocol === 'https:';
      } catch {
        return false;
      }
    },
    { message: 'Source URL must be a valid http or https URL.' }
  )
  .nullable()
  .optional();

const optionalIsoDate = z
  .string()
  .trim()
  .regex(/^\d{4}-\d{2}-\d{2}$/, 'Applied date must be in YYYY-MM-DD format.')
  .nullable()
  .optional();

export const createApplicationSchema = z.object({
  jobId: z.string().uuid('Invalid job ID.').nullable().optional(),
  companyName: z.string().trim().min(1, 'Company name is required.').max(120),
  roleTitle: z.string().trim().min(1, 'Role title is required.').max(120),
  sourceUrl: optionalHttpUrl,
  status: z.enum(APPLICATION_STATUSES),
  appliedAt: optionalIsoDate,
  reminderAt: z.string().datetime({ offset: true }).nullable().optional(),
  notes: z.string().trim().max(2000).nullable().optional()
});

export const updateApplicationSchema = z
  .object({
    companyName: z.string().trim().min(1, 'Company name cannot be blank.').max(120).optional(),
    roleTitle: z.string().trim().min(1, 'Role title cannot be blank.').max(120).optional(),
    sourceUrl: optionalHttpUrl,
    status: z.enum(APPLICATION_STATUSES).optional(),
    appliedAt: optionalIsoDate,
    reminderAt: z.string().datetime({ offset: true }).nullable().optional(),
    notes: z.string().trim().max(2000).nullable().optional()
  })
  .refine((data) => Object.keys(data).length > 0, {
    message: 'At least one field must be provided for update.'
  });

export const listApplicationsQuerySchema = z.object({
  status: z.enum(APPLICATION_STATUSES).optional()
});

export const applicationIdParamSchema = z.object({
  id: z.string().uuid('Invalid application ID format.')
});


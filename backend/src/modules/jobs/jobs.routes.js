import { Router } from 'express';
import { validate } from '../../middleware/validate.js';
import { createJobsController } from './jobs.controller.js';
import { jobIdParamSchema, listJobsQuerySchema } from './jobs.schemas.js';

export function createJobsRouter({ requireAuth, optionalAuth, jobsRepository }) {
  const router = Router();
  const controller = createJobsController({ jobsRepository });

  router.get('/', optionalAuth, validate(listJobsQuerySchema, 'query'), controller.listJobs);
  router.get('/saved', requireAuth, controller.listSavedJobs);
  router.get('/:jobId', optionalAuth, validate(jobIdParamSchema, 'params'), controller.getJobById);
  router.post('/:jobId/save', requireAuth, validate(jobIdParamSchema, 'params'), controller.saveJob);
  router.delete('/:jobId/save', requireAuth, validate(jobIdParamSchema, 'params'), controller.unsaveJob);

  return router;
}


import { Router } from 'express';
import { validate } from '../../middleware/validate.js';
import { createApplicationsController } from './applications.controller.js';
import {
  applicationIdParamSchema,
  createApplicationSchema,
  listApplicationsQuerySchema,
  updateApplicationSchema
} from './applications.schemas.js';

export function createApplicationsRouter({ requireAuth, applicationsRepository }) {
  const router = Router();
  const controller = createApplicationsController({ applicationsRepository });

  router.use(requireAuth);
  router.get('/', validate(listApplicationsQuerySchema, 'query'), controller.listMine);
  router.post('/', validate(createApplicationSchema), controller.create);
  router.patch(
    '/:id',
    validate(applicationIdParamSchema, 'params'),
    validate(updateApplicationSchema),
    controller.updateMine
  );
  router.delete('/:id', validate(applicationIdParamSchema, 'params'), controller.deleteMine);

  return router;
}


import { Router } from 'express';
import { validate } from '../../middleware/validate.js';
import { createUsersController } from './users.controller.js';
import { updateProfileSchema } from './users.schemas.js';

export function createUsersRouter({ requireAuth, usersRepository }) {
  const router = Router();
  const controller = createUsersController({ usersRepository });

  router.use(requireAuth);
  router.get('/me', controller.getMe);
  router.put('/me', validate(updateProfileSchema), controller.updateMe);
  router.delete('/me', controller.deleteMe);

  return router;
}


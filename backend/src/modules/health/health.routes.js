import { Router } from 'express';
import { createHealthController } from './health.controller.js';

export function createHealthRouter({ checkDatabase }) {
  const router = Router();
  router.get('/health', createHealthController({ checkDatabase }));
  return router;
}


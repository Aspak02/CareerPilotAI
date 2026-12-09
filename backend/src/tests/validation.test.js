import assert from 'node:assert/strict';
import test from 'node:test';
import request from 'supertest';
import { z } from 'zod';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';
import { validate } from '../middleware/validate.js';

test('validate middleware returns 400 VALIDATION_ERROR with field errors', async () => {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const schema = z.object({
    companyName: z.string().min(2, 'Company name is required'),
    status: z.enum(['SAVED', 'APPLIED'])
  });

  const app = createApp({
    envConfig,
    registerRoutes: (expressApp, basePath) => {
      expressApp.post(`${basePath}/test-validate`, validate(schema), (req, res) => {
        res.json({ success: true, data: req.body });
      });
    }
  });

  const invalidRes = await request(app)
    .post('/api/v1/test-validate')
    .send({ companyName: '', status: 'INVALID' });

  assert.equal(invalidRes.status, 400);
  assert.equal(invalidRes.body.success, false);
  assert.equal(invalidRes.body.error.code, 'VALIDATION_ERROR');
  assert.ok(invalidRes.body.error.fields.companyName);
  assert.ok(invalidRes.body.error.fields.status);
  assert.ok(invalidRes.body.meta.requestId);
});

test('production error handler hides internal error details', async () => {
  const envConfig = loadEnv({ NODE_ENV: 'production', API_BASE_PATH: '/api/v1' });
  const app = createApp({
    envConfig,
    registerRoutes: (expressApp, basePath) => {
      expressApp.get(`${basePath}/boom`, async () => {
        throw new Error('secret database password detail');
      });
    }
  });

  const res = await request(app).get('/api/v1/boom');

  assert.equal(res.status, 500);
  assert.equal(res.body.success, false);
  assert.equal(res.body.error.code, 'INTERNAL_ERROR');
  assert.equal(res.body.error.message, 'An unexpected error occurred.');
});

test('loadEnv rejects invalid PORT configuration', () => {
  assert.throws(
    () => loadEnv({ PORT: 'not-a-port' }),
    /Invalid backend environment configuration/
  );
});


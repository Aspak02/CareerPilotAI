import assert from 'node:assert/strict';
import test from 'node:test';
import request from 'supertest';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';

test('GET /api/v1/health returns success envelope and requestId', async () => {
  const envConfig = loadEnv({ NODE_ENV: 'test', PORT: '4001', API_BASE_PATH: '/api/v1' });
  const app = createApp({
    envConfig,
    checkDatabase: async () => 'connected'
  });

  const res = await request(app).get('/api/v1/health');

  assert.equal(res.status, 200);
  assert.equal(res.body.success, true);
  assert.equal(res.body.data.status, 'ok');
  assert.equal(res.body.data.service, 'careerpilot-api');
  assert.equal(res.body.data.database, 'connected');
  assert.ok(res.body.data.timestamp);
  assert.ok(res.body.meta.requestId);
  assert.equal(res.headers['x-request-id'], res.body.meta.requestId);
});

test('GET /api/v1/health reports not_configured when database check is omitted', async () => {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const app = createApp({ envConfig });

  const res = await request(app).get('/api/v1/health');

  assert.equal(res.status, 200);
  assert.equal(res.body.data.database, 'not_configured');
});

test('Unknown route returns 404 NOT_FOUND envelope', async () => {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const app = createApp({ envConfig });

  const res = await request(app).get('/api/v1/does-not-exist');

  assert.equal(res.status, 404);
  assert.equal(res.body.success, false);
  assert.equal(res.body.error.code, 'NOT_FOUND');
  assert.ok(res.body.meta.requestId);
});


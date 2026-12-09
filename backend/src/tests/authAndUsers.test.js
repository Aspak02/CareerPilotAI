import assert from 'node:assert/strict';
import test from 'node:test';
import request from 'supertest';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';
import { computeProfileCompletion } from '../modules/users/users.schemas.js';

function createInMemoryUsersRepository() {
  const store = new Map();

  return {
    store,
    async getOrProvisionMe({ firebaseUid, email, displayName }) {
      if (!store.has(firebaseUid)) {
        const record = {
          id: `uuid-${firebaseUid}`,
          email: email || '',
          displayName: displayName || '',
          headline: null,
          location: null,
          educationLevel: null,
          experienceLevel: null,
          careerSummary: null,
          skills: [],
          updatedAt: new Date().toISOString()
        };
        record.profileCompletionPercent = computeProfileCompletion(record);
        store.set(firebaseUid, record);
      }
      return store.get(firebaseUid);
    },

    async updateMe({ firebaseUid, email, payload }) {
      const updated = {
        id: `uuid-${firebaseUid}`,
        email: email || store.get(firebaseUid)?.email || '',
        displayName: payload.displayName,
        headline: payload.headline ?? null,
        location: payload.location ?? null,
        educationLevel: payload.educationLevel ?? null,
        experienceLevel: payload.experienceLevel ?? null,
        careerSummary: payload.careerSummary ?? null,
        skills: [...new Set(payload.skills)],
        updatedAt: new Date().toISOString()
      };
      updated.profileCompletionPercent = computeProfileCompletion(updated);
      store.set(firebaseUid, updated);
      return updated;
    },

    async deleteMe({ firebaseUid }) {
      return store.delete(firebaseUid);
    }
  };
}

function createTestApp() {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const usersRepository = createInMemoryUsersRepository();

  const verifyIdToken = async (token) => {
    if (token === 'valid-alice-token') {
      return { uid: 'firebase-alice', email: 'alice@example.edu', name: 'Alice' };
    }
    if (token === 'valid-bob-token') {
      return { uid: 'firebase-bob', email: 'bob@example.edu', name: 'Bob' };
    }
    throw new Error('Token verification failed');
  };

  return {
    app: createApp({ envConfig, verifyIdToken, usersRepository }),
    usersRepository
  };
}

test('protected /users/me endpoints reject missing Authorization header with 401', async () => {
  const { app } = createTestApp();

  for (const method of ['get', 'put', 'delete']) {
    const res = await request(app)[method]('/api/v1/users/me');
    assert.equal(res.status, 401);
    assert.equal(res.body.success, false);
    assert.equal(res.body.error.code, 'UNAUTHORIZED');
  }
});

test('protected /users/me endpoints reject malformed and invalid bearer tokens with 401', async () => {
  const { app } = createTestApp();

  const basicRes = await request(app)
    .get('/api/v1/users/me')
    .set('Authorization', 'Basic abc123');
  assert.equal(basicRes.status, 401);
  assert.equal(basicRes.body.error.code, 'UNAUTHORIZED');

  const badTokenRes = await request(app)
    .get('/api/v1/users/me')
    .set('Authorization', 'Bearer forged-token');
  assert.equal(badTokenRes.status, 401);
  assert.equal(badTokenRes.body.error.code, 'UNAUTHORIZED');
});

test('GET /users/me provisions and reads only the verified token owner', async () => {
  const { app } = createTestApp();

  const res = await request(app)
    .get('/api/v1/users/me')
    .set('Authorization', 'Bearer valid-alice-token');

  assert.equal(res.status, 200);
  assert.equal(res.body.success, true);
  assert.equal(res.body.data.profile.email, 'alice@example.edu');
  assert.equal(res.body.data.profile.displayName, 'Alice');
});

test('PUT /users/me updates profile and ignores spoofed userId or firebaseUid in body', async () => {
  const { app, usersRepository } = createTestApp();

  const res = await request(app)
    .put('/api/v1/users/me')
    .set('Authorization', 'Bearer valid-alice-token')
    .send({
      userId: 'uuid-firebase-bob',
      firebaseUid: 'firebase-bob',
      displayName: 'Alice Sharma',
      headline: 'Final-year CS Student',
      location: 'Pune',
      educationLevel: 'B.Tech Computer Science',
      experienceLevel: 'Fresher',
      careerSummary: 'Building Android apps with Kotlin.',
      skills: ['Kotlin', 'XML', 'Kotlin']
    });

  assert.equal(res.status, 200);
  assert.equal(res.body.data.profile.id, 'uuid-firebase-alice');
  assert.equal(res.body.data.profile.displayName, 'Alice Sharma');
  assert.deepEqual(res.body.data.profile.skills, ['Kotlin', 'XML']);
  assert.equal(res.body.data.profile.profileCompletionPercent, 100);
  assert.equal(usersRepository.store.has('firebase-bob'), false);
});

test('PUT /users/me returns 400 VALIDATION_ERROR for empty displayName', async () => {
  const { app } = createTestApp();

  const res = await request(app)
    .put('/api/v1/users/me')
    .set('Authorization', 'Bearer valid-alice-token')
    .send({ displayName: '   ' });

  assert.equal(res.status, 400);
  assert.equal(res.body.error.code, 'VALIDATION_ERROR');
  assert.ok(res.body.error.fields.displayName);
});

test('DELETE /users/me deletes only authenticated user record', async () => {
  const { app, usersRepository } = createTestApp();

  await request(app).get('/api/v1/users/me').set('Authorization', 'Bearer valid-alice-token');
  await request(app).get('/api/v1/users/me').set('Authorization', 'Bearer valid-bob-token');

  const delRes = await request(app)
    .delete('/api/v1/users/me')
    .set('Authorization', 'Bearer valid-alice-token');

  assert.equal(delRes.status, 200);
  assert.equal(delRes.body.data.deleted, true);
  assert.equal(usersRepository.store.has('firebase-alice'), false);
  assert.equal(usersRepository.store.has('firebase-bob'), true);
});


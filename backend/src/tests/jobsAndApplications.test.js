import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import test from 'node:test';
import request from 'supertest';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';
import { DEMO_JOBS } from '../database/seedJobs.js';
import { ApiError } from '../utils/apiError.js';

function createInMemoryRepos() {
  const jobs = DEMO_JOBS.map((j) => ({ ...j, createdAt: '2026-12-09T00:00:00.000Z' }));
  const savedByUid = new Map();
  const applications = new Map();

  const getSavedSet = (uid) => {
    if (!savedByUid.has(uid)) {
      savedByUid.set(uid, new Set());
    }
    return savedByUid.get(uid);
  };

  const jobsRepository = {
    async listJobs({ q, jobType, remote, page, limit, firebaseUid }) {
      const saved = firebaseUid ? getSavedSet(firebaseUid) : new Set();
      const filtered = jobs.filter((job) => {
        const matchesQ = !q ||
          job.title.toLowerCase().includes(q.toLowerCase()) ||
          job.companyName.toLowerCase().includes(q.toLowerCase()) ||
          job.location.toLowerCase().includes(q.toLowerCase());
        const matchesType = !jobType || job.jobType === jobType;
        const isRemote = job.location.toLowerCase().includes('remote');
        const matchesRemote = remote === undefined || isRemote === remote;
        return matchesQ && matchesType && matchesRemote;
      });
      const offset = (page - 1) * limit;
      return {
        items: filtered.slice(offset, offset + limit).map((j) => ({
          ...j,
          isSaved: saved.has(j.id)
        })),
        pagination: { page, limit, total: filtered.length }
      };
    },

    async getJobById(jobId, firebaseUid) {
      const job = jobs.find((j) => j.id === jobId);
      if (!job) return null;
      const saved = firebaseUid ? getSavedSet(firebaseUid) : new Set();
      return { ...job, isSaved: saved.has(job.id) };
    },

    async listSavedJobs(firebaseUid) {
      const saved = getSavedSet(firebaseUid);
      return jobs.filter((j) => saved.has(j.id)).map((j) => ({ ...j, isSaved: true }));
    },

    async saveJob({ firebaseUid, jobId }) {
      const job = jobs.find((j) => j.id === jobId);
      if (!job) {
        throw ApiError.notFound('Job listing not found.');
      }
      getSavedSet(firebaseUid).add(jobId);
      return { jobId, saved: true };
    },

    async unsaveJob({ firebaseUid, jobId }) {
      getSavedSet(firebaseUid).delete(jobId);
      return { jobId, saved: false };
    }
  };

  const applicationsRepository = {
    async listMine({ firebaseUid, status }) {
      return [...applications.values()].filter(
        (a) => a.ownerUid === firebaseUid && (!status || a.status === status)
      ).map(({ ownerUid, ...publicFields }) => publicFields);
    },

    async create({ firebaseUid, payload }) {
      const id = crypto.randomUUID();
      const now = new Date().toISOString();
      const entry = {
        id,
        ownerUid: firebaseUid,
        jobId: payload.jobId ?? null,
        companyName: payload.companyName,
        roleTitle: payload.roleTitle,
        sourceUrl: payload.sourceUrl ?? null,
        status: payload.status,
        appliedAt: payload.appliedAt ?? null,
        reminderAt: payload.reminderAt ?? null,
        notes: payload.notes ?? null,
        createdAt: now,
        updatedAt: now
      };
      applications.set(id, entry);
      const { ownerUid, ...publicFields } = entry;
      return publicFields;
    },

    async updateMine({ firebaseUid, id, payload }) {
      const existing = applications.get(id);
      if (!existing || existing.ownerUid !== firebaseUid) {
        return null;
      }
      const updated = {
        ...existing,
        ...payload,
        updatedAt: new Date().toISOString()
      };
      applications.set(id, updated);
      const { ownerUid, ...publicFields } = updated;
      return publicFields;
    },

    async deleteMine({ firebaseUid, id }) {
      const existing = applications.get(id);
      if (!existing || existing.ownerUid !== firebaseUid) {
        return false;
      }
      applications.delete(id);
      return true;
    }
  };

  return { jobsRepository, applicationsRepository };
}

function createTestApp() {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const { jobsRepository, applicationsRepository } = createInMemoryRepos();

  const verifyIdToken = async (token) => {
    if (token === 'alice-token') {
      return { uid: 'uid-alice', email: 'alice@example.edu', name: 'Alice' };
    }
    if (token === 'bob-token') {
      return { uid: 'uid-bob', email: 'bob@example.edu', name: 'Bob' };
    }
    throw new Error('Invalid token');
  };

  return createApp({
    envConfig,
    verifyIdToken,
    jobsRepository,
    applicationsRepository
  });
}

test('GET /jobs supports search, type, and remote filters and marks demo listings', async () => {
  const app = createTestApp();

  const res = await request(app).get('/api/v1/jobs?q=Kotlin&remote=true');
  assert.equal(res.status, 200);
  assert.equal(res.body.success, true);
  assert.equal(res.body.data.items.length, 1);
  assert.equal(res.body.data.items[0].title, 'Junior Kotlin Engineer');
  assert.equal(res.body.data.items[0].isDemo, true);

  const internRes = await request(app).get('/api/v1/jobs?jobType=Internship');
  assert.equal(internRes.status, 200);
  assert.equal(internRes.body.data.items.length, 2);
});

test('save and unsave job are scoped per user and require authentication', async () => {
  const app = createTestApp();
  const jobId = DEMO_JOBS[0].id;

  const unauthRes = await request(app).post(`/api/v1/jobs/${jobId}/save`);
  assert.equal(unauthRes.status, 401);

  const saveRes = await request(app)
    .post(`/api/v1/jobs/${jobId}/save`)
    .set('Authorization', 'Bearer alice-token');
  assert.equal(saveRes.status, 200);
  assert.equal(saveRes.body.data.saved, true);

  const aliceSaved = await request(app)
    .get('/api/v1/jobs/saved')
    .set('Authorization', 'Bearer alice-token');
  assert.equal(aliceSaved.status, 200);
  assert.equal(aliceSaved.body.data.items.length, 1);

  const bobSaved = await request(app)
    .get('/api/v1/jobs/saved')
    .set('Authorization', 'Bearer bob-token');
  assert.equal(bobSaved.status, 200);
  assert.equal(bobSaved.body.data.items.length, 0);

  const unsaveRes = await request(app)
    .delete(`/api/v1/jobs/${jobId}/save`)
    .set('Authorization', 'Bearer alice-token');
  assert.equal(unsaveRes.status, 200);
  assert.equal(unsaveRes.body.data.saved, false);
});

test('applications API validates status and URLs and enforces strict ownership', async () => {
  const app = createTestApp();

  const badRes = await request(app)
    .post('/api/v1/applications')
    .set('Authorization', 'Bearer alice-token')
    .send({
      companyName: 'Acme',
      roleTitle: 'Android Intern',
      sourceUrl: 'javascript:alert(1)',
      status: 'BOGUS_STATUS'
    });
  assert.equal(badRes.status, 400);
  assert.equal(badRes.body.error.code, 'VALIDATION_ERROR');
  assert.ok(badRes.body.error.fields.sourceUrl);
  assert.ok(badRes.body.error.fields.status);

  const createRes = await request(app)
    .post('/api/v1/applications')
    .set('Authorization', 'Bearer alice-token')
    .send({
      companyName: 'Northstar Labs (Demo)',
      roleTitle: 'Android Developer Intern',
      sourceUrl: 'https://example.com/careers',
      status: 'APPLIED',
      appliedAt: '2026-12-09',
      notes: 'Applied manually on careers portal.'
    });
  assert.equal(createRes.status, 201);
  const appId = createRes.body.data.application.id;

  // Bob must not be able to update or delete Alice's application
  const bobPatch = await request(app)
    .patch(`/api/v1/applications/${appId}`)
    .set('Authorization', 'Bearer bob-token')
    .send({ status: 'OFFER' });
  assert.equal(bobPatch.status, 404);

  const bobDelete = await request(app)
    .delete(`/api/v1/applications/${appId}`)
    .set('Authorization', 'Bearer bob-token');
  assert.equal(bobDelete.status, 404);

  // Alice can update and delete her own application
  const alicePatch = await request(app)
    .patch(`/api/v1/applications/${appId}`)
    .set('Authorization', 'Bearer alice-token')
    .send({ status: 'INTERVIEW', notes: 'Technical interview scheduled.' });
  assert.equal(alicePatch.status, 200);
  assert.equal(alicePatch.body.data.application.status, 'INTERVIEW');

  const aliceDelete = await request(app)
    .delete(`/api/v1/applications/${appId}`)
    .set('Authorization', 'Bearer alice-token');
  assert.equal(aliceDelete.status, 200);
  assert.equal(aliceDelete.body.data.deleted, true);
});


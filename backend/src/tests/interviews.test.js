import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import test from 'node:test';
import request from 'supertest';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';
import { ApiError } from '../utils/apiError.js';

function createInMemoryInterviewsRepo() {
  const sessions = new Map();

  return {
    async createSession({ firebaseUid, roleCategory, difficulty, questions }) {
      const id = crypto.randomUUID();
      const item = {
        id,
        ownerUid: firebaseUid,
        roleCategory,
        difficulty,
        questions,
        answers: [],
        evaluation: null,
        createdAt: new Date().toISOString()
      };
      sessions.set(id, item);
      const { ownerUid, ...publicFields } = item;
      return publicFields;
    },

    async listMine({ firebaseUid }) {
      return [...sessions.values()]
        .filter((s) => s.ownerUid === firebaseUid)
        .map(({ ownerUid, ...publicFields }) => publicFields);
    },

    async findOwnedSession({ firebaseUid, id }) {
      const s = sessions.get(id);
      if (!s || s.ownerUid !== firebaseUid) return null;
      const { ownerUid, ...publicFields } = s;
      return publicFields;
    },

    async saveAnswer({ firebaseUid, id, questionId, answerText }) {
      const s = sessions.get(id);
      if (!s || s.ownerUid !== firebaseUid) return null;
      if (!s.questions.some((q) => q.id === questionId)) {
        throw ApiError.badRequest('Question does not belong to this interview session.');
      }
      s.answers = [
        ...s.answers.filter((a) => a.questionId !== questionId),
        { questionId, answerText, submittedAt: new Date().toISOString() }
      ];
      const { ownerUid, ...publicFields } = s;
      return publicFields;
    },

    async saveEvaluation({ firebaseUid, id, evaluation }) {
      const s = sessions.get(id);
      if (!s || s.ownerUid !== firebaseUid) return null;
      s.evaluation = evaluation;
      const { ownerUid, ...publicFields } = s;
      return publicFields;
    }
  };
}

function createTestApp({ geminiConfigured = true, geminiImpl = null } = {}) {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const interviewsRepository = createInMemoryInterviewsRepo();
  const verifyIdToken = async (token) => {
    if (token === 'alice-token') return { uid: 'uid-alice', email: 'alice@example.edu', name: 'Alice' };
    if (token === 'bob-token') return { uid: 'uid-bob', email: 'bob@example.edu', name: 'Bob' };
    throw new Error('Invalid token');
  };

  const geminiService = {
    isConfigured: () => geminiConfigured,
    generateText:
      geminiImpl ||
      (async () =>
        JSON.stringify({
          overallSummary: 'Good foundational explanation of coroutines and MVVM.',
          strengths: ['Clear structure and separation of concerns.'],
          improvements: ['Give a concrete example of handling errors offline.'],
          questionFeedback: [
            {
              questionId: 'q1',
              feedback: 'Accurately explained keeping work off the main thread.',
              tip: 'Mention Dispatchers.IO and viewModelScope.'
            }
          ],
          disclaimer: 'Constructive practice feedback only — never predicts interview selection.'
        }))
  };

  return createApp({
    envConfig,
    verifyIdToken,
    interviewsRepository,
    geminiService
  });
}

test('POST /interviews falls back to curated questions when AI quota/config is unavailable', async () => {
  const app = createTestApp({ geminiConfigured: false });

  const res = await request(app)
    .post('/api/v1/interviews')
    .set('Authorization', 'Bearer alice-token')
    .send({ roleCategory: 'Android Developer', difficulty: 'Entry', questionCount: 3 });

  assert.equal(res.status, 201);
  assert.equal(res.body.data.questionSource, 'curated_fallback');
  assert.equal(res.body.data.session.questions.length, 3);
  assert.equal(res.body.data.session.questions[0].id, 'q1');
});

test('interview answer submission, evaluation, and ownership checks work properly', async () => {
  const app = createTestApp({ geminiConfigured: false });

  const createRes = await request(app)
    .post('/api/v1/interviews')
    .set('Authorization', 'Bearer alice-token')
    .send({ roleCategory: 'Android Developer', difficulty: 'Entry' });
  const sessionId = createRes.body.data.session.id;

  // Cannot evaluate before answering any question
  const earlyEval = await request(app)
    .post(`/api/v1/interviews/${sessionId}/evaluate`)
    .set('Authorization', 'Bearer alice-token');
  assert.equal(earlyEval.status, 400);

  // Bob cannot submit an answer to Alice's session
  const bobAns = await request(app)
    .post(`/api/v1/interviews/${sessionId}/answers`)
    .set('Authorization', 'Bearer bob-token')
    .send({ questionId: 'q1', answerText: 'Bob answer' });
  assert.equal(bobAns.status, 404);

  // Alice submits an answer
  const ansRes = await request(app)
    .post(`/api/v1/interviews/${sessionId}/answers`)
    .set('Authorization', 'Bearer alice-token')
    .send({
      questionId: 'q1',
      answerText: 'I use Kotlin coroutines with viewModelScope and Dispatchers.IO.'
    });
  assert.equal(ansRes.status, 200);
  assert.equal(ansRes.body.data.session.answers.length, 1);

  // Alice evaluates her session
  const evalRes = await request(app)
    .post(`/api/v1/interviews/${sessionId}/evaluate`)
    .set('Authorization', 'Bearer alice-token');
  assert.equal(evalRes.status, 200);
  assert.ok(evalRes.body.data.session.evaluation.overallSummary.includes('coroutines'));
  assert.ok(evalRes.body.data.session.evaluation.disclaimer.includes('never predicts'));

  // History returns Alice's session and not Bob's
  const aliceHist = await request(app)
    .get('/api/v1/interviews')
    .set('Authorization', 'Bearer alice-token');
  assert.equal(aliceHist.body.data.items.length, 1);

  const bobHist = await request(app)
    .get('/api/v1/interviews')
    .set('Authorization', 'Bearer bob-token');
  assert.equal(bobHist.body.data.items.length, 0);
});


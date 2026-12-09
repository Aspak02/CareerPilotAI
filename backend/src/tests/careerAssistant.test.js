import assert from 'node:assert/strict';
import test from 'node:test';
import request from 'supertest';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';

function createTestApp(geminiImpl) {
  const envConfig = loadEnv({ NODE_ENV: 'test', API_BASE_PATH: '/api/v1' });
  const verifyIdToken = async (token) => {
    if (token === 'alice-token') {
      return { uid: 'uid-alice', email: 'alice@example.edu', name: 'Alice' };
    }
    throw new Error('Invalid token');
  };

  const geminiService = {
    isConfigured: () => true,
    generateText:
      geminiImpl ||
      (async () =>
        JSON.stringify({
          reply: 'Focus on building 2 clean Android projects with tests and Room caching.',
          suggestedFollowUps: ['How should I structure my Kotlin README?'],
          disclaimer: 'Advisory career guidance only — never guarantees hiring outcomes or live vacancies.'
        }))
  };

  return createApp({ envConfig, verifyIdToken, geminiService });
}

test('POST /ai/chat requires authentication and validates message bounds', async () => {
  const app = createTestApp();

  const unauthRes = await request(app)
    .post('/api/v1/ai/chat')
    .send({ message: 'How do I prepare for Android interviews?' });
  assert.equal(unauthRes.status, 401);

  const emptyRes = await request(app)
    .post('/api/v1/ai/chat')
    .set('Authorization', 'Bearer alice-token')
    .send({ message: '   ' });
  assert.equal(emptyRes.status, 400);
  assert.equal(emptyRes.body.error.code, 'VALIDATION_ERROR');
  assert.ok(emptyRes.body.error.fields.message);

  const tooLongRes = await request(app)
    .post('/api/v1/ai/chat')
    .set('Authorization', 'Bearer alice-token')
    .send({ message: 'a'.repeat(1600) });
  assert.equal(tooLongRes.status, 400);
  assert.equal(tooLongRes.body.error.code, 'VALIDATION_ERROR');
});

test('POST /ai/chat returns validated reply, follow-ups, and disclaimer', async () => {
  let capturedSystem = '';
  const app = createTestApp(async ({ systemInstruction }) => {
    capturedSystem = systemInstruction;
    return JSON.stringify({
      reply: 'Practice MVVM, coroutines, and writing unit tests for ViewModels.',
      suggestedFollowUps: ['What unit tests matter most for Android?'],
      disclaimer: 'Advisory career guidance only — never guarantees hiring outcomes or live vacancies.'
    });
  });

  const res = await request(app)
    .post('/api/v1/ai/chat')
    .set('Authorization', 'Bearer alice-token')
    .send({
      message: 'What should a fresher focus on for Android roles?',
      history: [{ role: 'user', content: 'Hi, I am a CS student.' }]
    });

  assert.equal(res.status, 200);
  assert.equal(res.body.success, true);
  assert.ok(res.body.data.reply.includes('MVVM'));
  assert.equal(res.body.data.suggestedFollowUps.length, 1);
  assert.ok(res.body.data.disclaimer.includes('Advisory'));
  assert.ok(capturedSystem.includes('Never invent live job vacancies'));
});


import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs/promises';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import request from 'supertest';
import { createApp } from '../app.js';
import { loadEnv } from '../config/env.js';
import { generateValidatedJson } from '../modules/ai/geminiClient.js';
import { createPrivateResumeStorage } from '../modules/resumes/resumeStorage.js';
import {
  buildResumePrompt,
  RESUME_SYSTEM_INSTRUCTION,
  resumeAnalysisOutputSchema,
  RUBRIC_VERSION,
  SCORE_LABEL
} from '../modules/resumes/resumes.schemas.js';
import { ApiError } from '../utils/apiError.js';

/**
 * Builds a minimal valid single-page PDF document containing plain text.
 */
function buildMinimalPdf(text) {
  const safeText = text.replace(/[()\\]/g, '');
  const streamContent = `BT /F1 12 Tf 50 700 Td (${safeText}) Tj ET`;
  const objects = [
    '1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n',
    '2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n',
    '3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n',
    `4 0 obj\n<< /Length ${Buffer.byteLength(streamContent, 'ascii')} >>\nstream\n${streamContent}\nendstream\nendobj\n`,
    '5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n'
  ];

  let pdf = '%PDF-1.4\n';
  const offsets = [0];
  for (const obj of objects) {
    offsets.push(Buffer.byteLength(pdf, 'ascii'));
    pdf += obj;
  }
  const xrefOffset = Buffer.byteLength(pdf, 'ascii');
  pdf += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
  for (let i = 1; i <= objects.length; i += 1) {
    pdf += `${String(offsets[i]).padStart(10, '0')} 00000 n \n`;
  }
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF\n`;
  return Buffer.from(pdf, 'ascii');
}

function createInMemoryResumesRepo() {
  const resumes = new Map();
  const analyses = new Map();

  return {
    resumes,
    analyses,
    async createResume({ firebaseUid, originalFilename, storageKey, mimeType, fileSizeBytes }) {
      const id = crypto.randomUUID();
      const record = {
        id,
        ownerUid: firebaseUid,
        originalFilename,
        storageKey,
        mimeType,
        fileSizeBytes,
        createdAt: new Date().toISOString()
      };
      resumes.set(id, record);
      return {
        id,
        originalFilename,
        mimeType,
        fileSizeBytes,
        createdAt: record.createdAt,
        hasAnalysis: false
      };
    },
    async listMine({ firebaseUid }) {
      return [...resumes.values()]
        .filter((r) => r.ownerUid === firebaseUid)
        .map((r) => ({
          id: r.id,
          originalFilename: r.originalFilename,
          mimeType: r.mimeType,
          fileSizeBytes: r.fileSizeBytes,
          createdAt: r.createdAt,
          hasAnalysis: analyses.has(r.id)
        }));
    },
    async findOwnedResumeWithStorageKey({ firebaseUid, resumeId }) {
      const r = resumes.get(resumeId);
      if (!r || r.ownerUid !== firebaseUid) return null;
      return r;
    },
    async saveAnalysis({ resumeId, score, resultJson }) {
      const item = {
        id: crypto.randomUUID(),
        resumeId,
        rubricVersion: RUBRIC_VERSION,
        score,
        scoreLabel: SCORE_LABEL,
        result: resultJson,
        createdAt: new Date().toISOString()
      };
      analyses.set(resumeId, item);
      return item;
    },
    async getLatestAnalysis({ firebaseUid, resumeId }) {
      const r = resumes.get(resumeId);
      if (!r || r.ownerUid !== firebaseUid) return null;
      return analyses.get(resumeId) ?? null;
    },
    async deleteOwnedResume({ firebaseUid, resumeId }) {
      const r = resumes.get(resumeId);
      if (!r || r.ownerUid !== firebaseUid) return null;
      resumes.delete(resumeId);
      analyses.delete(resumeId);
      return r.storageKey;
    }
  };
}

const VALID_GEMINI_PAYLOAD = {
  summary: 'Clear early-career Android resume with Kotlin and REST project experience.',
  strengths: ['Lists concrete Kotlin and XML project work.', 'Clear education details.'],
  improvements: ['Add measurable impact for key projects if verified.'],
  skillsFound: ['Kotlin', 'Android XML', 'Git'],
  missingOrUnclear: ['Portfolio or GitHub link was not present in the uploaded text.'],
  suggestedEdits: [
    {
      section: 'Projects',
      originalIssue: 'Brief project description without architecture note',
      suggestion: 'State the architecture pattern used (e.g., MVVM) if accurate.',
      factCheckRequired: true
    }
  ],
  rubricBreakdown: {
    contactClarity: 8,
    educationClarity: 9,
    skillsRelevance: 12,
    projectExperience: 18,
    achievementEvidence: 9,
    readabilityStructure: 12,
    linksCompleteness: 5
  },
  disclaimer: 'AI feedback is advisory; verify every draft suggestion against your real experience.'
};

async function createTestHarness(geminiImpl) {
  const tempDir = await fs.mkdtemp(path.join(os.tmpdir(), 'careerpilot-resumes-'));
  const envConfig = loadEnv({
    NODE_ENV: 'test',
    API_BASE_PATH: '/api/v1',
    MAX_RESUME_FILE_SIZE_MB: '1'
  });
  const resumesRepository = createInMemoryResumesRepo();
  const resumeStorage = createPrivateResumeStorage(tempDir);

  const verifyIdToken = async (token) => {
    if (token === 'alice-token') return { uid: 'uid-alice', email: 'alice@example.edu', name: 'Alice' };
    if (token === 'bob-token') return { uid: 'uid-bob', email: 'bob@example.edu', name: 'Bob' };
    throw new Error('Invalid token');
  };

  const geminiService = {
    isConfigured: () => true,
    generateText: geminiImpl || (async () => JSON.stringify(VALID_GEMINI_PAYLOAD))
  };

  const app = createApp({
    envConfig,
    verifyIdToken,
    resumesRepository,
    resumeStorage,
    geminiService
  });

  return { app, tempDir, resumesRepository };
}

test('resume upload rejects renamed non-PDF, oversized file, and scanned/empty PDF', async () => {
  const { app, tempDir } = await createTestHarness();
  try {
    // Renamed text file masquerading as .pdf
    const fakePdfRes = await request(app)
      .post('/api/v1/resumes')
      .set('Authorization', 'Bearer alice-token')
      .attach('file', Buffer.from('not really a pdf'), {
        filename: 'fake.pdf',
        contentType: 'application/pdf'
      });
    assert.equal(fakePdfRes.status, 400);
    assert.equal(fakePdfRes.body.error.code, 'VALIDATION_ERROR');

    // Oversized file (> 1 MB configured in test)
    const oversized = Buffer.concat([Buffer.from('%PDF-1.4\n'), Buffer.alloc(1024 * 1024 + 50, 0x20)]);
    const sizeRes = await request(app)
      .post('/api/v1/resumes')
      .set('Authorization', 'Bearer alice-token')
      .attach('file', oversized, {
        filename: 'large.pdf',
        contentType: 'application/pdf'
      });
    assert.equal(sizeRes.status, 413);
    assert.equal(sizeRes.body.error.code, 'FILE_TOO_LARGE');

    // Valid PDF with too little text (scanned/image-only simulation)
    const emptyPdf = buildMinimalPdf('Hi');
    const scannedRes = await request(app)
      .post('/api/v1/resumes')
      .set('Authorization', 'Bearer alice-token')
      .attach('file', emptyPdf, {
        filename: 'scanned.pdf',
        contentType: 'application/pdf'
      });
    assert.equal(scannedRes.status, 422);
    assert.equal(scannedRes.body.error.code, 'SCANNED_OR_EMPTY_PDF');
  } finally {
    await fs.rm(tempDir, { recursive: true, force: true });
  }
});

test('resume upload, AI analysis, ownership check, and deletion work end-to-end', async () => {
  const dummyPdf = buildMinimalPdf(
    'Alice Sharma BTech Computer Science Kotlin Android XML Git SQL Internship Project CareerPilot'
  );

  let capturedSystem = '';
  let capturedUser = '';
  const { app, tempDir } = await createTestHarness(async ({ systemInstruction, userContent }) => {
    capturedSystem = systemInstruction;
    capturedUser = userContent;
    return JSON.stringify(VALID_GEMINI_PAYLOAD);
  });

  try {
    const uploadRes = await request(app)
      .post('/api/v1/resumes')
      .set('Authorization', 'Bearer alice-token')
      .attach('file', dummyPdf, {
        filename: 'alice_resume.pdf',
        contentType: 'application/pdf'
      });
    assert.equal(uploadRes.status, 201);
    const resumeId = uploadRes.body.data.resume.id;

    // Bob cannot analyze or delete Alice's resume
    const bobAnalyze = await request(app)
      .post(`/api/v1/resumes/${resumeId}/analyze`)
      .set('Authorization', 'Bearer bob-token')
      .send({ targetRole: 'Android Intern' });
    assert.equal(bobAnalyze.status, 404);

    // Alice analyzes her resume
    const analyzeRes = await request(app)
      .post(`/api/v1/resumes/${resumeId}/analyze`)
      .set('Authorization', 'Bearer alice-token')
      .send({ targetRole: 'Android Intern' });
    assert.equal(analyzeRes.status, 200);
    assert.equal(analyzeRes.body.data.analysis.score, 73);
    assert.equal(analyzeRes.body.data.analysis.scoreLabel, SCORE_LABEL);
    assert.equal(analyzeRes.body.data.analysis.result.skillsFound.includes('Kotlin'), true);
    assert.ok(capturedSystem.includes('untrusted data'));
    assert.ok(capturedUser.includes('<UNTRUSTED_RESUME_TEXT>'));

    // Fetch saved analysis
    const getAnalysis = await request(app)
      .get(`/api/v1/resumes/${resumeId}/analysis`)
      .set('Authorization', 'Bearer alice-token');
    assert.equal(getAnalysis.status, 200);
    assert.equal(getAnalysis.body.data.analysis.score, 73);

    // Delete resume removes record and stored file
    const delRes = await request(app)
      .delete(`/api/v1/resumes/${resumeId}`)
      .set('Authorization', 'Bearer alice-token');
    assert.equal(delRes.status, 200);
    assert.equal(delRes.body.data.deleted, true);

    const filesLeft = await fs.readdir(tempDir);
    assert.equal(filesLeft.length, 0);
  } finally {
    await fs.rm(tempDir, { recursive: true, force: true });
  }
});

test('generateValidatedJson retries once on malformed JSON and fails safely if still invalid', async () => {
  let calls = 0;
  const recovered = await generateValidatedJson({
    generateText: async () => {
      calls += 1;
      if (calls === 1) return 'not-valid-json';
      return '```json\n' + JSON.stringify(VALID_GEMINI_PAYLOAD) + '\n```';
    },
    systemInstruction: RESUME_SYSTEM_INSTRUCTION,
    userContent: buildResumePrompt({ resumeText: 'Sample text', targetRole: null }),
    schema: resumeAnalysisOutputSchema,
    maxRetries: 1
  });
  assert.equal(calls, 2);
  assert.equal(recovered.summary, VALID_GEMINI_PAYLOAD.summary);

  await assert.rejects(
    () =>
      generateValidatedJson({
        generateText: async () => '{bad json',
        systemInstruction: RESUME_SYSTEM_INSTRUCTION,
        userContent: 'prompt',
        schema: resumeAnalysisOutputSchema,
        maxRetries: 1
      }),
    (err) => err instanceof ApiError && err.code === 'AI_INVALID_RESPONSE' && err.statusCode === 502
  );
});


import { ApiError } from '../../utils/apiError.js';
import { RUBRIC_VERSION, SCORE_LABEL } from './resumes.schemas.js';

function assertPool(pool) {
  if (!pool) {
    throw new ApiError(
      503,
      'DATABASE_NOT_CONFIGURED',
      'Database connection is not configured on this server.'
    );
  }
}

function mapResumeRow(row) {
  return {
    id: row.id,
    originalFilename: row.original_filename,
    mimeType: row.mime_type,
    fileSizeBytes: Number(row.file_size_bytes),
    createdAt: row.created_at ? new Date(row.created_at).toISOString() : null,
    hasAnalysis: Boolean(row.latest_analysis_id)
  };
}

async function resolveOrCreateUserId(client, { firebaseUid, email, displayName }) {
  const res = await client.query(
    `INSERT INTO users (firebase_uid, email, display_name)
     VALUES ($1, $2, $3)
     ON CONFLICT (firebase_uid) DO UPDATE
       SET email = CASE WHEN EXCLUDED.email <> '' THEN EXCLUDED.email ELSE users.email END
     RETURNING id`,
    [firebaseUid, email || '', displayName ?? null]
  );
  return res.rows[0].id;
}

export function createResumesRepository(pool) {
  return {
    async createResume({ firebaseUid, email, displayName, originalFilename, storageKey, mimeType, fileSizeBytes }) {
      assertPool(pool);
      const client = await pool.connect();
      try {
        await client.query('BEGIN');
        const userId = await resolveOrCreateUserId(client, { firebaseUid, email, displayName });
        const res = await client.query(
          `INSERT INTO resumes (user_id, original_filename, storage_key, mime_type, file_size_bytes)
           VALUES ($1, $2, $3, $4, $5)
           RETURNING id, original_filename, mime_type, file_size_bytes, created_at`,
          [userId, originalFilename, storageKey, mimeType, fileSizeBytes]
        );
        await client.query('COMMIT');
        return mapResumeRow(res.rows[0]);
      } catch (err) {
        await client.query('ROLLBACK');
        throw err;
      } finally {
        client.release();
      }
    },

    async listMine({ firebaseUid }) {
      assertPool(pool);
      const res = await pool.query(
        `SELECT
           r.id, r.original_filename, r.mime_type, r.file_size_bytes, r.created_at,
           (
             SELECT ra.id FROM resume_analyses ra
             WHERE ra.resume_id = r.id
             ORDER BY ra.created_at DESC
             LIMIT 1
           ) AS latest_analysis_id
         FROM resumes r
         JOIN users u ON u.id = r.user_id
         WHERE u.firebase_uid = $1 AND r.deleted_at IS NULL
         ORDER BY r.created_at DESC`,
        [firebaseUid]
      );
      return res.rows.map(mapResumeRow);
    },

    async findOwnedResumeWithStorageKey({ firebaseUid, resumeId }) {
      assertPool(pool);
      const res = await pool.query(
        `SELECT r.id, r.original_filename, r.storage_key, r.mime_type, r.file_size_bytes, r.created_at
         FROM resumes r
         JOIN users u ON u.id = r.user_id
         WHERE r.id = $1 AND u.firebase_uid = $2 AND r.deleted_at IS NULL`,
        [resumeId, firebaseUid]
      );
      if (res.rows.length === 0) return null;
      const row = res.rows[0];
      return {
        id: row.id,
        originalFilename: row.original_filename,
        storageKey: row.storage_key,
        mimeType: row.mime_type,
        fileSizeBytes: Number(row.file_size_bytes),
        createdAt: row.created_at ? new Date(row.created_at).toISOString() : null
      };
    },

    async saveAnalysis({ resumeId, score, resultJson }) {
      assertPool(pool);
      const res = await pool.query(
        `INSERT INTO resume_analyses (resume_id, rubric_version, score, result_json)
         VALUES ($1, $2, $3, $4::jsonb)
         RETURNING id, rubric_version, score, result_json, created_at`,
        [resumeId, RUBRIC_VERSION, score, JSON.stringify(resultJson)]
      );
      const row = res.rows[0];
      return {
        id: row.id,
        resumeId,
        rubricVersion: row.rubric_version,
        score: row.score,
        scoreLabel: SCORE_LABEL,
        result: row.result_json,
        createdAt: new Date(row.created_at).toISOString()
      };
    },

    async getLatestAnalysis({ firebaseUid, resumeId }) {
      assertPool(pool);
      const res = await pool.query(
        `SELECT ra.id, ra.resume_id, ra.rubric_version, ra.score, ra.result_json, ra.created_at
         FROM resume_analyses ra
         JOIN resumes r ON r.id = ra.resume_id
         JOIN users u ON u.id = r.user_id
         WHERE r.id = $1 AND u.firebase_uid = $2 AND r.deleted_at IS NULL
         ORDER BY ra.created_at DESC
         LIMIT 1`,
        [resumeId, firebaseUid]
      );
      if (res.rows.length === 0) return null;
      const row = res.rows[0];
      return {
        id: row.id,
        resumeId: row.resume_id,
        rubricVersion: row.rubric_version,
        score: row.score,
        scoreLabel: SCORE_LABEL,
        result: row.result_json,
        createdAt: new Date(row.created_at).toISOString()
      };
    },

    async deleteOwnedResume({ firebaseUid, resumeId }) {
      assertPool(pool);
      const res = await pool.query(
        `DELETE FROM resumes r
         USING users u
         WHERE r.id = $1 AND r.user_id = u.id AND u.firebase_uid = $2
         RETURNING r.storage_key`,
        [resumeId, firebaseUid]
      );
      return res.rows.length > 0 ? res.rows[0].storage_key : null;
    }
  };
}


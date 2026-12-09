import { ApiError } from '../../utils/apiError.js';

function assertPool(pool) {
  if (!pool) {
    throw new ApiError(
      503,
      'DATABASE_NOT_CONFIGURED',
      'Database connection is not configured on this server.'
    );
  }
}

function mapSessionRow(row) {
  return {
    id: row.id,
    roleCategory: row.role_category,
    difficulty: row.difficulty,
    questions: row.questions_json ?? [],
    answers: row.answers_json ?? [],
    evaluation: row.evaluation_json ?? null,
    createdAt: row.created_at ? new Date(row.created_at).toISOString() : null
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

export function createInterviewsRepository(pool) {
  return {
    async createSession({ firebaseUid, email, displayName, roleCategory, difficulty, questions }) {
      assertPool(pool);
      const client = await pool.connect();
      try {
        await client.query('BEGIN');
        const userId = await resolveOrCreateUserId(client, { firebaseUid, email, displayName });
        const res = await client.query(
          `INSERT INTO interview_sessions (
             user_id, role_category, difficulty, questions_json, answers_json
           )
           VALUES ($1, $2, $3, $4::jsonb, '[]'::jsonb)
           RETURNING *`,
          [userId, roleCategory, difficulty, JSON.stringify(questions)]
        );
        await client.query('COMMIT');
        return mapSessionRow(res.rows[0]);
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
        `SELECT s.*
         FROM interview_sessions s
         JOIN users u ON u.id = s.user_id
         WHERE u.firebase_uid = $1
         ORDER BY s.created_at DESC
         LIMIT 25`,
        [firebaseUid]
      );
      return res.rows.map(mapSessionRow);
    },

    async findOwnedSession({ firebaseUid, id }) {
      assertPool(pool);
      const res = await pool.query(
        `SELECT s.*
         FROM interview_sessions s
         JOIN users u ON u.id = s.user_id
         WHERE s.id = $1 AND u.firebase_uid = $2`,
        [id, firebaseUid]
      );
      return res.rows.length > 0 ? mapSessionRow(res.rows[0]) : null;
    },

    async saveAnswer({ firebaseUid, id, questionId, answerText }) {
      assertPool(pool);
      const existing = await this.findOwnedSession({ firebaseUid, id });
      if (!existing) return null;

      const hasQuestion = existing.questions.some((q) => q.id === questionId);
      if (!hasQuestion) {
        throw ApiError.badRequest('Question does not belong to this interview session.', {
          questionId: 'Unknown question ID.'
        });
      }

      const filtered = existing.answers.filter((a) => a.questionId !== questionId);
      const updatedAnswers = [
        ...filtered,
        { questionId, answerText, submittedAt: new Date().toISOString() }
      ];

      const res = await pool.query(
        `UPDATE interview_sessions s
         SET answers_json = $3::jsonb
         FROM users u
         WHERE s.id = $1 AND s.user_id = u.id AND u.firebase_uid = $2
         RETURNING s.*`,
        [id, firebaseUid, JSON.stringify(updatedAnswers)]
      );
      return res.rows.length > 0 ? mapSessionRow(res.rows[0]) : null;
    },

    async saveEvaluation({ firebaseUid, id, evaluation }) {
      assertPool(pool);
      const res = await pool.query(
        `UPDATE interview_sessions s
         SET evaluation_json = $3::jsonb
         FROM users u
         WHERE s.id = $1 AND s.user_id = u.id AND u.firebase_uid = $2
         RETURNING s.*`,
        [id, firebaseUid, JSON.stringify(evaluation)]
      );
      return res.rows.length > 0 ? mapSessionRow(res.rows[0]) : null;
    }
  };
}


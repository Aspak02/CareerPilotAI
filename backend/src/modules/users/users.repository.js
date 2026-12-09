import { ApiError } from '../../utils/apiError.js';
import { computeProfileCompletion } from './users.schemas.js';

function assertPool(pool) {
  if (!pool) {
    throw new ApiError(
      503,
      'DATABASE_NOT_CONFIGURED',
      'Database connection is not configured on this server.'
    );
  }
}

function mapUserRow(row, skills) {
  const base = {
    id: row.id,
    email: row.email,
    displayName: row.display_name ?? '',
    headline: row.headline ?? null,
    location: row.location ?? null,
    educationLevel: row.education_level ?? null,
    experienceLevel: row.experience_level ?? null,
    careerSummary: row.career_summary ?? null,
    skills,
    updatedAt: row.updated_at ? new Date(row.updated_at).toISOString() : null
  };
  return {
    ...base,
    profileCompletionPercent: computeProfileCompletion(base)
  };
}

export function createUsersRepository(pool) {
  async function loadUserProfile(client, firebaseUid) {
    const userResult = await client.query(
      `SELECT
         u.id,
         u.email,
         u.display_name,
         COALESCE(p.updated_at, u.updated_at) AS updated_at,
         p.headline,
         p.location,
         p.education_level,
         p.experience_level,
         p.career_summary
       FROM users u
       LEFT JOIN user_profiles p ON p.user_id = u.id
       WHERE u.firebase_uid = $1`,
      [firebaseUid]
    );

    if (userResult.rows.length === 0) {
      return null;
    }

    const row = userResult.rows[0];
    const skillsResult = await client.query(
      `SELECT s.name
       FROM user_skills us
       JOIN skills s ON s.id = us.skill_id
       WHERE us.user_id = $1
       ORDER BY s.name ASC`,
      [row.id]
    );
    const skills = skillsResult.rows.map((r) => r.name);
    return mapUserRow(row, skills);
  }

  return {
    async getOrProvisionMe({ firebaseUid, email, displayName }) {
      assertPool(pool);
      const client = await pool.connect();
      try {
        await client.query('BEGIN');

        let existing = await loadUserProfile(client, firebaseUid);
        if (!existing) {
          const inserted = await client.query(
            `INSERT INTO users (firebase_uid, email, display_name)
             VALUES ($1, $2, $3)
             ON CONFLICT (firebase_uid) DO UPDATE
               SET email = EXCLUDED.email
             RETURNING id`,
            [firebaseUid, email || '', displayName ?? null]
          );
          const userId = inserted.rows[0].id;

          await client.query(
            `INSERT INTO user_profiles (user_id)
             VALUES ($1)
             ON CONFLICT (user_id) DO NOTHING`,
            [userId]
          );

          existing = await loadUserProfile(client, firebaseUid);
        }

        await client.query('COMMIT');
        return existing;
      } catch (err) {
        await client.query('ROLLBACK');
        throw err;
      } finally {
        client.release();
      }
    },

    async updateMe({ firebaseUid, email, payload }) {
      assertPool(pool);
      const client = await pool.connect();
      try {
        await client.query('BEGIN');

        const userResult = await client.query(
          `INSERT INTO users (firebase_uid, email, display_name)
           VALUES ($1, $2, $3)
           ON CONFLICT (firebase_uid) DO UPDATE
             SET email = CASE WHEN EXCLUDED.email <> '' THEN EXCLUDED.email ELSE users.email END,
                 display_name = EXCLUDED.display_name,
                 updated_at = NOW()
           RETURNING id`,
          [firebaseUid, email || '', payload.displayName]
        );
        const userId = userResult.rows[0].id;

        await client.query(
          `INSERT INTO user_profiles (
             user_id, headline, location, education_level, experience_level, career_summary, updated_at
           )
           VALUES ($1, $2, $3, $4, $5, $6, NOW())
           ON CONFLICT (user_id) DO UPDATE
             SET headline = EXCLUDED.headline,
                 location = EXCLUDED.location,
                 education_level = EXCLUDED.education_level,
                 experience_level = EXCLUDED.experience_level,
                 career_summary = EXCLUDED.career_summary,
                 updated_at = NOW()`,
          [
            userId,
            payload.headline ?? null,
            payload.location ?? null,
            payload.educationLevel ?? null,
            payload.experienceLevel ?? null,
            payload.careerSummary ?? null
          ]
        );

        const uniqueSkills = [...new Set(payload.skills.map((s) => s.trim()).filter(Boolean))];
        await client.query('DELETE FROM user_skills WHERE user_id = $1', [userId]);

        for (const skillName of uniqueSkills) {
          const skillRes = await client.query(
            `INSERT INTO skills (name)
             VALUES ($1)
             ON CONFLICT (name) DO UPDATE SET name = EXCLUDED.name
             RETURNING id`,
            [skillName]
          );
          await client.query(
            `INSERT INTO user_skills (user_id, skill_id)
             VALUES ($1, $2)
             ON CONFLICT (user_id, skill_id) DO NOTHING`,
            [userId, skillRes.rows[0].id]
          );
        }

        const updated = await loadUserProfile(client, firebaseUid);
        await client.query('COMMIT');
        return updated;
      } catch (err) {
        await client.query('ROLLBACK');
        throw err;
      } finally {
        client.release();
      }
    },

    async deleteMe({ firebaseUid }) {
      assertPool(pool);
      const result = await pool.query(
        'DELETE FROM users WHERE firebase_uid = $1 RETURNING id',
        [firebaseUid]
      );
      return result.rowCount > 0;
    }
  };
}


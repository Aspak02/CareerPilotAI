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

function mapJobRow(row) {
  return {
    id: row.id,
    companyName: row.company_name,
    title: row.title,
    description: row.description,
    jobType: row.job_type,
    location: row.location,
    experienceLevel: row.experience_level,
    applyUrl: row.apply_url ?? null,
    sourceName: row.source_name,
    isDemo: Boolean(row.is_demo),
    isSaved: Boolean(row.is_saved),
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

export function createJobsRepository(pool) {
  return {
    async listJobs({ q, jobType, remote, page, limit, firebaseUid }) {
      assertPool(pool);

      const conditions = ['j.is_active = TRUE'];
      const params = [];

      if (q) {
        params.push(`%${q}%`);
        const p = `$${params.length}`;
        conditions.push(
          `(j.title ILIKE ${p} OR j.company_name ILIKE ${p} OR j.description ILIKE ${p} OR j.location ILIKE ${p})`
        );
      }

      if (jobType) {
        params.push(jobType);
        conditions.push(`j.job_type = $${params.length}`);
      }

      if (remote === true) {
        conditions.push(`j.location ILIKE '%remote%'`);
      } else if (remote === false) {
        conditions.push(`j.location NOT ILIKE '%remote%'`);
      }

      const whereClause = conditions.join(' AND ');

      const countResult = await pool.query(
        `SELECT COUNT(*)::INT AS total FROM jobs j WHERE ${whereClause}`,
        params
      );
      const total = countResult.rows[0].total;

      let savedJoin = 'FALSE AS is_saved';
      const dataParams = [...params];

      if (firebaseUid) {
        dataParams.push(firebaseUid);
        const uidParam = `$${dataParams.length}`;
        savedJoin = `EXISTS (
          SELECT 1 FROM saved_jobs sj
          JOIN users u ON u.id = sj.user_id
          WHERE sj.job_id = j.id AND u.firebase_uid = ${uidParam}
        ) AS is_saved`;
      }

      const offset = (page - 1) * limit;
      dataParams.push(limit, offset);
      const limitParam = `$${dataParams.length - 1}`;
      const offsetParam = `$${dataParams.length}`;

      const rowsResult = await pool.query(
        `SELECT
           j.id, j.company_name, j.title, j.description, j.job_type, j.location,
           j.experience_level, j.apply_url, j.source_name, j.is_demo, j.created_at,
           ${savedJoin}
         FROM jobs j
         WHERE ${whereClause}
         ORDER BY j.created_at DESC, j.title ASC
         LIMIT ${limitParam} OFFSET ${offsetParam}`,
        dataParams
      );

      return {
        items: rowsResult.rows.map(mapJobRow),
        pagination: { page, limit, total }
      };
    },

    async getJobById(jobId, firebaseUid) {
      assertPool(pool);
      const params = [jobId];
      let savedExpr = 'FALSE AS is_saved';
      if (firebaseUid) {
        params.push(firebaseUid);
        savedExpr = `EXISTS (
          SELECT 1 FROM saved_jobs sj
          JOIN users u ON u.id = sj.user_id
          WHERE sj.job_id = j.id AND u.firebase_uid = $2
        ) AS is_saved`;
      }

      const res = await pool.query(
        `SELECT
           j.id, j.company_name, j.title, j.description, j.job_type, j.location,
           j.experience_level, j.apply_url, j.source_name, j.is_demo, j.created_at,
           ${savedExpr}
         FROM jobs j
         WHERE j.id = $1 AND j.is_active = TRUE`,
        params
      );

      return res.rows.length > 0 ? mapJobRow(res.rows[0]) : null;
    },

    async listSavedJobs(firebaseUid) {
      assertPool(pool);
      const res = await pool.query(
        `SELECT
           j.id, j.company_name, j.title, j.description, j.job_type, j.location,
           j.experience_level, j.apply_url, j.source_name, j.is_demo, j.created_at,
           TRUE AS is_saved
         FROM saved_jobs sj
         JOIN users u ON u.id = sj.user_id
         JOIN jobs j ON j.id = sj.job_id
         WHERE u.firebase_uid = $1 AND j.is_active = TRUE
         ORDER BY sj.created_at DESC`,
        [firebaseUid]
      );
      return res.rows.map(mapJobRow);
    },

    async saveJob({ firebaseUid, email, displayName, jobId }) {
      assertPool(pool);
      const client = await pool.connect();
      try {
        await client.query('BEGIN');
        const jobRes = await client.query(
          'SELECT id FROM jobs WHERE id = $1 AND is_active = TRUE',
          [jobId]
        );
        if (jobRes.rows.length === 0) {
          throw ApiError.notFound('Job listing not found.');
        }

        const userId = await resolveOrCreateUserId(client, { firebaseUid, email, displayName });
        await client.query(
          `INSERT INTO saved_jobs (user_id, job_id)
           VALUES ($1, $2)
           ON CONFLICT (user_id, job_id) DO NOTHING`,
          [userId, jobId]
        );
        await client.query('COMMIT');
        return { jobId, saved: true };
      } catch (err) {
        await client.query('ROLLBACK');
        throw err;
      } finally {
        client.release();
      }
    },

    async unsaveJob({ firebaseUid, jobId }) {
      assertPool(pool);
      await pool.query(
        `DELETE FROM saved_jobs sj
         USING users u
         WHERE sj.user_id = u.id
           AND u.firebase_uid = $1
           AND sj.job_id = $2`,
        [firebaseUid, jobId]
      );
      return { jobId, saved: false };
    }
  };
}


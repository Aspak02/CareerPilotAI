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

function mapApplicationRow(row) {
  return {
    id: row.id,
    jobId: row.job_id ?? null,
    companyName: row.company_name,
    roleTitle: row.role_title,
    sourceUrl: row.source_url ?? null,
    status: row.status,
    appliedAt: row.applied_at ? String(row.applied_at).slice(0, 10) : null,
    reminderAt: row.reminder_at ? new Date(row.reminder_at).toISOString() : null,
    notes: row.notes ?? null,
    createdAt: row.created_at ? new Date(row.created_at).toISOString() : null,
    updatedAt: row.updated_at ? new Date(row.updated_at).toISOString() : null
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

export function createApplicationsRepository(pool) {
  return {
    async listMine({ firebaseUid, status }) {
      assertPool(pool);
      const params = [firebaseUid];
      let statusFilter = '';
      if (status) {
        params.push(status);
        statusFilter = 'AND a.status = $2';
      }

      const res = await pool.query(
        `SELECT
           a.id, a.job_id, a.company_name, a.role_title, a.source_url,
           a.status, a.applied_at, a.reminder_at, a.notes, a.created_at, a.updated_at
         FROM applications a
         JOIN users u ON u.id = a.user_id
         WHERE u.firebase_uid = $1 ${statusFilter}
         ORDER BY a.updated_at DESC, a.created_at DESC`,
        params
      );
      return res.rows.map(mapApplicationRow);
    },

    async create({ firebaseUid, email, displayName, payload }) {
      assertPool(pool);
      const client = await pool.connect();
      try {
        await client.query('BEGIN');
        const userId = await resolveOrCreateUserId(client, { firebaseUid, email, displayName });

        if (payload.jobId) {
          const jobRes = await client.query('SELECT id FROM jobs WHERE id = $1', [payload.jobId]);
          if (jobRes.rows.length === 0) {
            throw ApiError.badRequest('Referenced job does not exist.', { jobId: 'Job not found.' });
          }
        }

        const res = await client.query(
          `INSERT INTO applications (
             user_id, job_id, company_name, role_title, source_url,
             status, applied_at, reminder_at, notes
           )
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9)
           RETURNING *`,
          [
            userId,
            payload.jobId ?? null,
            payload.companyName,
            payload.roleTitle,
            payload.sourceUrl ?? null,
            payload.status,
            payload.appliedAt ?? null,
            payload.reminderAt ?? null,
            payload.notes ?? null
          ]
        );

        await client.query('COMMIT');
        return mapApplicationRow(res.rows[0]);
      } catch (err) {
        await client.query('ROLLBACK');
        throw err;
      } finally {
        client.release();
      }
    },

    async updateMine({ firebaseUid, id, payload }) {
      assertPool(pool);
      const updates = [];
      const params = [id, firebaseUid];

      const fieldColumnMap = {
        companyName: 'company_name',
        roleTitle: 'role_title',
        sourceUrl: 'source_url',
        status: 'status',
        appliedAt: 'applied_at',
        reminderAt: 'reminder_at',
        notes: 'notes'
      };

      for (const [key, column] of Object.entries(fieldColumnMap)) {
        if (Object.prototype.hasOwnProperty.call(payload, key)) {
          params.push(payload[key] ?? null);
          updates.push(`${column} = $${params.length}`);
        }
      }
      updates.push('updated_at = NOW()');

      const res = await pool.query(
        `UPDATE applications a
         SET ${updates.join(', ')}
         FROM users u
         WHERE a.id = $1
           AND a.user_id = u.id
           AND u.firebase_uid = $2
         RETURNING a.*`,
        params
      );

      return res.rows.length > 0 ? mapApplicationRow(res.rows[0]) : null;
    },

    async deleteMine({ firebaseUid, id }) {
      assertPool(pool);
      const res = await pool.query(
        `DELETE FROM applications a
         USING users u
         WHERE a.id = $1
           AND a.user_id = u.id
           AND u.firebase_uid = $2
         RETURNING a.id`,
        [id, firebaseUid]
      );
      return res.rowCount > 0;
    }
  };
}


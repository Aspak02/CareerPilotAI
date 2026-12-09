import pg from 'pg';

const { Pool } = pg;

export function createPool(databaseUrl) {
  if (!databaseUrl) {
    return null;
  }

  return new Pool({
    connectionString: databaseUrl,
    max: 10,
    idleTimeoutMillis: 30_000,
    connectionTimeoutMillis: 5_000
  });
}

export async function checkDatabaseHealth(pool) {
  if (!pool) {
    return 'not_configured';
  }
  try {
    await pool.query('SELECT 1');
    return 'connected';
  } catch {
    return 'unreachable';
  }
}


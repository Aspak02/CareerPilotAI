import { createApp } from './app.js';
import { env } from './config/env.js';
import { checkDatabaseHealth, createPool } from './database/pool.js';

const pool = createPool(env.databaseUrl);
const app = createApp({
  envConfig: env,
  checkDatabase: () => checkDatabaseHealth(pool)
});

const server = app.listen(env.port, () => {
  console.log(`CareerPilot API listening on port ${env.port} (${env.nodeEnv})`);
});

async function shutdown(signal) {
  console.log(`Received ${signal}; shutting down gracefully...`);
  server.close(async () => {
    if (pool) {
      await pool.end();
    }
    process.exit(0);
  });
}

process.on('SIGINT', () => shutdown('SIGINT'));
process.on('SIGTERM', () => shutdown('SIGTERM'));

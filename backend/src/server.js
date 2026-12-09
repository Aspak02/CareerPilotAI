import { createApp } from './app.js';
import { env } from './config/env.js';
import { createFirebaseTokenVerifier } from './config/firebase.js';
import { checkDatabaseHealth, createPool } from './database/pool.js';
import { createApplicationsRepository } from './modules/applications/applications.repository.js';
import { createJobsRepository } from './modules/jobs/jobs.repository.js';
import { createUsersRepository } from './modules/users/users.repository.js';

const pool = createPool(env.databaseUrl);
const verifyIdToken = createFirebaseTokenVerifier({
  projectId: env.firebaseProjectId,
  credentialsPath: env.googleApplicationCredentials
});

const usersRepository = createUsersRepository(pool);
const jobsRepository = createJobsRepository(pool);
const applicationsRepository = createApplicationsRepository(pool);

const app = createApp({
  envConfig: env,
  checkDatabase: () => checkDatabaseHealth(pool),
  verifyIdToken,
  usersRepository,
  jobsRepository,
  applicationsRepository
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

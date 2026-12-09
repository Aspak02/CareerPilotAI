import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { env } from '../config/env.js';
import { createPool } from './pool.js';

export const DEMO_JOBS = [
  {
    id: '11111111-1111-4111-8111-111111111101',
    companyName: 'Northstar Labs (Demo)',
    title: 'Android Developer Intern',
    description:
      'Sample demo listing: Collaborate on Kotlin + XML Views screens, REST integration, and local Room caching for early-career learners.',
    jobType: 'Internship',
    location: 'Bengaluru, India',
    experienceLevel: 'Student / Fresher',
    applyUrl: 'https://example.com/careers/android-intern',
    sourceName: 'CareerPilot Demo Catalog',
    isDemo: true
  },
  {
    id: '11111111-1111-4111-8111-111111111102',
    companyName: 'CivicTech Studio (Demo)',
    title: 'Junior Kotlin Engineer',
    description:
      'Sample demo listing: Build accessible mobile workflows, write unit tests, and maintain clean MVVM repositories.',
    jobType: 'Full-time',
    location: 'Remote',
    experienceLevel: '0-2 years',
    applyUrl: 'https://example.com/careers/junior-kotlin',
    sourceName: 'CareerPilot Demo Catalog',
    isDemo: true
  },
  {
    id: '11111111-1111-4111-8111-111111111103',
    companyName: 'Harbor Cloud Systems (Demo)',
    title: 'Backend Node.js Intern',
    description:
      'Sample demo listing: Assist with Express REST endpoints, PostgreSQL migrations, and automated integration tests.',
    jobType: 'Internship',
    location: 'Hybrid • Pune',
    experienceLevel: 'Student / Fresher',
    applyUrl: 'https://example.com/careers/node-intern',
    sourceName: 'CareerPilot Demo Catalog',
    isDemo: true
  },
  {
    id: '11111111-1111-4111-8111-111111111104',
    companyName: 'Veritas Apps (Demo)',
    title: 'Associate Mobile QA Engineer',
    description:
      'Sample demo listing: Design regression test plans, inspect accessibility contrast, and verify API error handling.',
    jobType: 'Full-time',
    location: 'Remote',
    experienceLevel: 'Fresher',
    applyUrl: 'https://example.com/careers/mobile-qa',
    sourceName: 'CareerPilot Demo Catalog',
    isDemo: true
  },
  {
    id: '11111111-1111-4111-8111-111111111105',
    companyName: 'Beacon Data Collective (Demo)',
    title: 'Junior SQL & API Analyst',
    description:
      'Sample demo listing: Write parameterized PostgreSQL queries, validate JSON contracts, and monitor service health.',
    jobType: 'Full-time',
    location: 'Remote',
    experienceLevel: '0-1 years',
    applyUrl: 'https://example.com/careers/sql-api-analyst',
    sourceName: 'CareerPilot Demo Catalog',
    isDemo: true
  }
];

export async function seedDemoJobs(pool) {
  let count = 0;
  for (const job of DEMO_JOBS) {
    await pool.query(
      `INSERT INTO jobs (
         id, company_name, title, description, job_type, location,
         experience_level, apply_url, source_name, is_demo, is_active
       )
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, TRUE)
       ON CONFLICT (id) DO UPDATE
         SET company_name = EXCLUDED.company_name,
             title = EXCLUDED.title,
             description = EXCLUDED.description,
             job_type = EXCLUDED.job_type,
             location = EXCLUDED.location,
             experience_level = EXCLUDED.experience_level,
             apply_url = EXCLUDED.apply_url,
             source_name = EXCLUDED.source_name,
             is_demo = EXCLUDED.is_demo,
             is_active = TRUE`,
      [
        job.id,
        job.companyName,
        job.title,
        job.description,
        job.jobType,
        job.location,
        job.experienceLevel,
        job.applyUrl,
        job.sourceName,
        job.isDemo
      ]
    );
    count += 1;
  }
  return count;
}

const __filename = fileURLToPath(import.meta.url);
const isCliExecution = process.argv[1] && path.resolve(process.argv[1]) === path.resolve(__filename);
if (isCliExecution) {
  if (!env.databaseUrl) {
    console.error('DATABASE_URL is not set. Configure backend/.env before seeding.');
    process.exit(1);
  }
  const pool = createPool(env.databaseUrl);
  try {
    const count = await seedDemoJobs(pool);
    console.log(`Seeded ${count} demo job listings.`);
  } catch (err) {
    console.error('Seeding failed:', err.message);
    process.exitCode = 1;
  } finally {
    await pool.end();
  }
}


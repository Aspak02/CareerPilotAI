# Database Design

## Source of truth
| Data | Primary store | Local cache |
|---|---|---|
| Credentials/identity | Firebase Auth | None |
| User/profile | PostgreSQL | Room |
| Jobs | PostgreSQL | Room |
| Saved jobs | PostgreSQL | Room |
| Applications | PostgreSQL | Room |
| Resume metadata/analysis | PostgreSQL | Limited Room metadata |
| Original PDF | Private file storage | None |
| AI chat | MongoDB optional | Optional recent cache |
| Interview sessions | PostgreSQL for MVP | Optional summary |

## PostgreSQL tables
- `users`: id UUID, firebase_uid unique, email, display_name, created_at, updated_at.
- `user_profiles`: id, user_id FK unique, headline, location nullable, education_level, experience_level, career_summary, updated_at.
- `skills`: id, name unique.
- `user_skills`: user_id FK, skill_id FK, proficiency; composite primary key.
- `jobs`: id, company_name, title, description, job_type, location, experience_level, apply_url nullable, source_name, is_demo, is_active, created_at.
- `saved_jobs`: user_id FK, job_id FK, created_at; composite primary key.
- `applications`: id, user_id FK, job_id nullable FK, company_name, role_title, source_url, status, applied_at, reminder_at, notes, created_at, updated_at.
- `resumes`: id, user_id FK, original_filename, storage_key, mime_type, file_size_bytes, created_at, deleted_at.
- `resume_analyses`: id, resume_id FK, rubric_version, score nullable, result_json JSONB, created_at.
- `interview_sessions`: id, user_id FK, role_category, difficulty, questions_json JSONB, answers_json JSONB, evaluation_json JSONB nullable, created_at.

## Room entities
Start with `CachedJobEntity`, `SavedJobEntity`, `ApplicationEntity`, `CachedProfileEntity`. Room is a cache, not the cloud source of truth. Add migrations; do not use destructive migration for production data.

## MongoDB (optional)
If implemented, use `ai_conversations` with `_id`, `userId`, messages array (`role`, `content`, `createdAt`), `createdAt`, `updatedAt`. Do not store full resume text in chat. Define retention/deletion behavior first.

## Integrity
Use foreign keys, indexes, transactions, parameterized SQL/ORM, UTC timestamps, validated enums, and per-user ownership checks. Never store plaintext passwords.

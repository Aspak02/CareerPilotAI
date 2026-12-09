# Antigravity Phase Prompts

Use one prompt at a time. Build and test after every phase.

## Phase 0 — Audit (start here)
```text
Read ANTIGRAVITY_MASTER_PROMPT.md and relevant docs. Inspect the workspace
without modifying files. Report Android build status, package ID, Kotlin/
Gradle versions, XML vs Compose, backend folder, Git status, and build result.
Compare with architecture and roadmap. Propose Phase 0 and list exact files.
Do not edit until I approve.
```

## Phase 1 — Android UI
```text
Implement only Phase 1 in 10_ROADMAP.md. Follow 04_ANDROID_GUIDE.md and
08_UI_UX.md. Build theme/resources, login/register UI, dashboard shell,
bottom navigation, placeholder destinations, and loading/empty/error
components. Use clearly labelled preview data; do not claim backend auth.
Inspect files first, avoid duplicate dependencies/files, run Gradle build,
and report exact results.
```

## Phase 2 — Backend
```text
Implement Node + Express foundation only: environment config, health route,
validation, centralized errors, PostgreSQL connection/migrations, and tests.
Read 03_ARCHITECTURE.md and 05_BACKEND_API.md. Create .env.example only;
never create/commit real secrets. Run tests and report results.
```

## Phase 3 — Auth/profile
```text
Integrate Firebase Auth on Android and Firebase Admin token verification
in backend. Implement protected GET/PUT /api/v1/users/me. Read database and
security docs. Do not store passwords. Derive user identity from verified
token, not request body. Add missing/invalid-token tests. Give Firebase
Console setup steps; do not ask me to paste credentials into chat/source.
```

## Phase 4 — Jobs/tracker
```text
Implement job listing/search/filter/detail, save/unsave, and manual tracker.
Use clearly labelled demo data only; no unauthorized scraping. PostgreSQL
is source of truth, Room is cache. Enforce ownership and status validation.
Opening external link must not be described as an application submission.
Add UI states and tests.
```

## Phase 5 — Resume AI
```text
Implement PDF upload and AI feedback. Read 07_AI_INTEGRATION.md and
09_SECURITY_PRIVACY.md. Validate PDF signature, MIME, size, and ownership;
store privately; extract text server-side. Call Gemini only from backend.
Validate strict JSON output. Label score guideline-based, not ATS. Handle
scanned PDFs, invalid files, quota, timeout, and delete flow. Do not log
resume text or expose API keys. Test with dummy resumes.
```

## Phase 6 — Career assistant
```text
Implement chat UI and backend endpoint. Keep AI calls server-side. Add
input limits, per-user rate limits, timeouts, error states, and disclaimer.
Do not invent live vacancies or hiring guarantees. Define retention before
saving conversation history.
```

## Phase 7 — Mock interview
```text
Implement typed mock interview: role/category, difficulty, questions,
typed answers, constructive evaluation, and history. Use curated fallback
questions if AI quota unavailable. Do not predict interview success. Add tests.
```

## Phase 8 — QA and portfolio
```text
Run the QA plan in 11_TESTING.md. Run Android build, backend tests, and
available UI tests. Review security, privacy, accessibility, offline and
error states. Fix issues. Prepare genuine screenshots, architecture diagram,
setup guide, known limitations, and demo checklist. List only technologies
actually implemented and tested.
```

## Bug-fix prompt
```text
Do not rewrite the whole project. Reproduce the issue, inspect relevant
files, identify root cause, propose the smallest safe fix, implement it,
run relevant tests/build, and report changed files and verification.
Preserve working behavior and architecture.
```

## UI polish prompt
```text
Review this screen against 08_UI_UX.md. Do not change backend contracts.
Improve hierarchy, spacing, typography, alignment, contrast, touch targets,
and empty/loading/error states. Keep design original. Build the app and
report changed files and test result.
```

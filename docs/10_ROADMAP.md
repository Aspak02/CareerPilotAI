# Development Roadmap

Build one tested vertical slice at a time.

## Phase 0 — Workspace audit
Check Android project/build, package ID, Kotlin/Gradle versions, XML vs Compose, backend folder, Git status. Create project plan. Exit: starter app builds.

## Phase 1 — Android UI foundation
Theme, resources, login/register UI, dashboard shell, bottom navigation, placeholder destinations, loading/empty/error components. Preview data must be labelled. Exit: navigation works and app builds.

## Phase 2 — Backend foundation
Node + Express, environment config, health endpoint, validation, central error handler, PostgreSQL connection/migrations, tests. Exit: server and health test pass.

## Phase 3 — Authentication/profile
Firebase Android SDK, register/login/logout, backend Firebase token verification, protected profile GET/PUT. Exit: invalid/missing token rejected.

## Phase 4 — Jobs/tracker
Seed clearly labelled demo listings, search/filter/detail, save/unsave, manual tracker, status updates, Room cache. Exit: end-to-end flow works.

## Phase 5 — Resume/AI
PDF picker/upload, private storage, text extraction, Gemini backend wrapper, JSON validation, transparent rubric, result screen, delete flow. Exit: dummy PDF succeeds and failure states work.

## Phase 6 — Career assistant
Chat UI/API, length limits, rate limits, timeout, disclaimer, optional history with deletion policy.

## Phase 7 — Mock interview
Role/difficulty, questions or curated fallback, typed answers, evaluation, history.

## Phase 8 — QA/portfolio
Tests, accessibility, offline/error review, privacy/security review, screenshots, demo video, architecture diagram, README, release build.

## Working rhythm
Inspect files → plan a small task → approve → implement → build/test → review diff → fix → commit. If build fails, stop and fix before adding more features.

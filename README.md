# CareerPilot AI

CareerPilot AI is a native Android career companion for students, freshers, and early-career job seekers, paired with a Node.js + Express REST backend and PostgreSQL persistence.

## Features Implemented
- **Onboarding & Authentication**: 3-slide skippable onboarding (`ViewPager2`), Firebase Email/Password sign-in, registration, password reset, and a clearly labelled local Preview Guest mode when `google-services.json` is not yet configured.
- **User Profile & Privacy Controls**: Profile viewing/editing (`GET/PUT /api/v1/users/me`), skills tags, transparent profile-completion percentage, and account deletion (`DELETE /api/v1/users/me`).
- **Curated Demo Jobs & Saved Roles**: Backend-powered search/filters (`q`, `jobType`, `remote`), clearly labelled demo listings (`is_demo = true`), save/unsave per user, Job Detail view with verified `http`/`https` external apply links, and explicit disclaimer that opening a link does not submit an application.
- **Manual Application Tracker**: Create, update, filter, and delete manual application records across 7 statuses (`SAVED`, `APPLIED`, `ASSESSMENT`, `INTERVIEW`, `OFFER`, `REJECTED`, `WITHDRAWN`) with Room offline caching.
- **PDF Resume Upload & AI Feedback**: System PDF picker (`<= 5 MB`), client and server `%PDF-` signature/MIME validation, private random-key disk storage, server-side PDF text extraction (`pdf-parse`), scanned/password-protected PDF detection, and Gemini AI JSON feedback scored against a transparent 100-point guideline rubric (*not* an ATS score) with draft-only edit suggestions and resume deletion.
- **Career Assistant**: Multi-turn career Q&A (`POST /api/v1/ai/chat`) with length limits, per-user AI rate limiting, starter/follow-up prompts, and advisory disclaimers.
- **Typed Mock Interview**: Role category and difficulty setup, Gemini question generation with curated fallback questions when AI is unavailable, typed answer saving, constructive evaluation, and session history.
- **Offline Cache & UI States**: Room (`SQLite`) cache for profile, jobs, saved jobs, and applications with Loading, Content, Empty, Error/Retry, and Offline/Stale states across data screens.

## Actual Technology Stack
- **Android Client (`app/`)**: Kotlin (`2.2.10` via AGP `9.5.3`), XML Views, Material Components (`1.14.0`), ViewBinding, Lifecycle `ViewModel` + Coroutines/StateFlow, Jetpack Navigation (`2.10.2`), Retrofit `3.0.0` + OkHttp `5.5.1`, Room `2.8.5` (with KSP `2.3.3`), Firebase Auth (`firebase-bom:34.5.0`).
- **Backend API (`backend/`)**: Node.js (`v24`), Express `5.3.0`, PostgreSQL (`pg`), Zod `4.6.7`, `firebase-admin` `14.6.0`, `multer` `2.5.0`, `pdf-parse` `2.4.5`, `@google/genai` `3.8.0`, Helmet, CORS, `express-rate-limit`.
- **Not Implemented in MVP**: MongoDB chat storage and Firebase Cloud Messaging (FCM) push notifications are intentionally deferred and not included in this build.

## Architecture

```text
Android (Kotlin + XML + MVVM + Repository)
  ├─ UI (Activities / Fragments / ViewBinding / Material 3)
  ├─ ViewModels + StateFlow
  ├─ Repositories (User, Jobs, Applications, Resumes, Ai, Interviews)
  ├─ Room SQLite Cache (CachedProfile, CachedJob, SavedJob, Application)
  ├─ Retrofit / OkHttp (+ Firebase Bearer Token Interceptor)
  └─ Firebase Auth SDK
          │ HTTPS (Release) / Local HTTP 10.0.2.2 (Debug)
          ▼
Node.js + Express REST API (/api/v1)
  ├─ Request ID, Helmet, CORS, Rate Limiting, Central Error Handler
  ├─ Firebase Admin ID Token Verification (derives req.auth.uid)
  ├─ Zod Request Validation & Per-User Ownership Checks
  ├─ PostgreSQL (Source of Truth + SQL Migrations + Demo Seed)
  ├─ Private Local Resume Storage (backend/private-uploads/, random UUID keys)
  └─ Gemini API (Server-side only: Resume Feedback, Career Chat, Mock Interview)
```

## API Overview (`/api/v1`)
- `GET /health` — Service and database connectivity status
- `GET / PUT / DELETE /users/me` — Authenticated user profile & deletion
- `GET /jobs`, `GET /jobs/:jobId`, `GET /jobs/saved`, `POST / DELETE /jobs/:jobId/save` — Job discovery & per-user bookmarks
- `GET / POST / PATCH / DELETE /applications` — Manual application tracker CRUD
- `POST / GET /resumes`, `POST /resumes/:id/analyze`, `GET /resumes/:id/analysis`, `DELETE /resumes/:id` — Private PDF upload, AI analysis, and deletion
- `POST /ai/chat` — Career assistant Q&A
- `POST / GET /interviews`, `POST /interviews/:id/answers`, `POST /interviews/:id/evaluate` — Typed mock interviews

## Setup

### 1. Backend (`backend/`)
1. Copy `backend/.env.example` to `backend/.env` (never commit `.env`).
2. Configure PostgreSQL (`DATABASE_URL`), Firebase Admin (`FIREBASE_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS` pointing outside the repo), and Gemini (`GEMINI_API_KEY`, `GEMINI_MODEL`).
3. Install dependencies, migrate PostgreSQL, seed demo jobs, and start the server:
```powershell
cd backend
npm install
npm run migrate
npm run seed
npm run dev
```

### 2. Android (`app/`)
1. In Firebase Console, enable **Email/Password** authentication, register `com.example.careerpilotai`, and place your downloaded `google-services.json` at `app/google-services.json` (git-ignored).
2. `BuildConfig.API_BASE_URL` defaults to `http://10.0.2.2:4000/api/v1/` for the Android emulator. For a physical device or deployed HTTPS backend, update `API_BASE_URL` in `app/build.gradle.kts`.
3. Build and run in Android Studio or via Gradle:
```powershell
.\gradlew.bat assembleDebug
```

## Verification & Tests
- **Android Lint, Debug/Release Builds, and Unit Tests**:
```powershell
.\gradlew.bat lintDebug assembleDebug assembleRelease testDebugUnitTest --no-daemon
```
  - Unit tests cover auth validation, `AuthViewModel`, `DashboardViewModel`, `ExploreJobsViewModel`, `ApplicationValidator`, Room-backed `JobsRepository` / `ApplicationsRepository` offline fallback, `PdfFileValidator`, `CareerAssistantViewModel`, and `MockInterviewViewModel` using fake services/DAOs.
- **Backend Automated Tests**:
```powershell
cd backend
npm test
```
  - Covers `/health`, request validation, production error masking, missing/invalid Firebase token rejection (`401`), `/users/me` spoofed-ID protection, job search/save isolation, application status/URL validation & ownership checks, PDF validation (fake/oversized/scanned PDFs) + AI JSON retry, `/ai/chat` guardrails, and mock interview curated fallback & ownership.

## Security & Privacy Practices
- Gemini API key, database credentials, and Firebase Admin service accounts stay strictly on the backend and out of Git/APK/logs.
- Release builds disable cleartext HTTP (`android:usesCleartextTraffic="false"`); OkHttp logs only `BASIC` metadata in debug builds and never headers or bodies.
- Backend derives user ownership solely from verified Firebase ID tokens, validates PDF magic bytes/MIME/size, stores resumes privately under UUID filenames, never logs resume text, and wraps untrusted user/resume inputs separately from system instructions.

## Known Limitations
- **Live external services**: Live end-to-end backend calls require provisioning PostgreSQL, Firebase credentials, and a Gemini API key locally; backend tests run against in-memory repositories and stubbed verifiers/AI responses.
- **Scanned PDFs**: Image-only PDFs are detected and rejected cleanly because OCR is not included in the MVP.
- **Job listings**: Uses an explicitly labelled demo catalog (`is_demo = true`); no third-party job scraping or live ATS submissions are performed.
- **Instrumented UI tests**: Android instrumented tests were not executed on an emulator during automated CLI runs; manual emulator/device walkthrough recommended before release.

## Portfolio Evidence Checklist
- [ ] Capture screenshots of Onboarding, Auth, Home Dashboard, Explore Jobs, Job Detail, Application Tracker, Resume AI Rubric Result, Career Assistant, and Mock Interview Feedback.
- [ ] Record a 60–120 second walkthrough video demonstrating live Firebase login, tracker updates, PDF upload/analysis, and offline mode.

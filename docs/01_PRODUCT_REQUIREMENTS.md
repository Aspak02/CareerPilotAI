# Product Requirements Document

## Product summary
CareerPilot AI helps students and early-career job seekers organize their career profile, discover curated opportunities, receive AI-assisted resume feedback, practice interviews, and track applications.

## Users
- College student looking for internships
- Fresher preparing a resume and interviews
- Early-career applicant organizing job applications

## Product principles
Trustworthy, simple, privacy-conscious, accessible, and useful. AI advice is advisory; it must not promise jobs, selection, salary, or hiring outcomes.

## Functional requirements
1. Onboarding: up to three skippable introduction screens.
2. Authentication: Firebase email/password sign-in, registration, sign-out, and password reset.
3. Profile: name, education, skills, experience level, career interests; optional location.
4. Jobs: backend-powered list, search, filters, detail screen, saved jobs. Demo listings must be labelled.
5. Applications: manually create and track statuses: SAVED, APPLIED, ASSESSMENT, INTERVIEW, OFFER, REJECTED, WITHDRAWN.
6. Resume: PDF upload first; validate file type/size; private storage; delete option.
7. Resume AI: structured strengths, improvements, skills found, unclear/missing sections, suggested edits. Never invent user facts.
8. Career assistant: career-related Q&A; no fabricated current vacancies or guarantees.
9. Mock interview: role/category, difficulty, questions, typed answers, constructive feedback.
10. Offline: Room cache for profile summary, saved jobs, and tracker data. Clearly label stale/offline content.
11. Notifications: optional reminders via Firebase Cloud Messaging in a later milestone.

## Non-functional requirements
- No network/file parsing on Android main thread.
- Kotlin coroutines for async work.
- HTTPS for deployed API.
- Per-user authorization on every protected record.
- Loading, success, empty, error, and offline states.
- Logs must not contain secrets or resume contents.
- Tests for critical business logic and API ownership checks.

## MVP acceptance criteria
- User can register/sign in/out.
- User can create/update profile.
- User can browse sample/curated jobs.
- User can save a job and manage a manual application record.
- User can upload a PDF and receive validated AI feedback.
- User can complete a typed mock interview and view feedback.
- No provider keys in APK or Git.
- Core screens handle loading, empty, error, and success states.
- Repository includes setup, screenshots, architecture, tests, and known limitations.

## Non-goals for MVP
No automated applications to third-party portals, unauthorized scraping, payment system, video interviews, job placement guarantees, or fake employer endorsements.

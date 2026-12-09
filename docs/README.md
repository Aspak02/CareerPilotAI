# CareerPilot AI

A portfolio-grade Android career companion for students, freshers, and job seekers.

## MVP
- Firebase email authentication and user profile
- Curated job/internship discovery
- Saved jobs and manual application tracker
- PDF resume upload and AI feedback
- Career assistant chatbot
- Typed mock interviews and feedback
- Room/SQLite offline cache

## Documentation
- `01_PRODUCT_REQUIREMENTS.md` — product scope and acceptance criteria
- `02_SCREENS_AND_USER_FLOWS.md` — screens and journeys
- `03_ARCHITECTURE.md` — components and technology responsibilities
- `04_ANDROID_GUIDE.md` — Kotlin/XML implementation guide
- `05_BACKEND_API.md` — REST API design
- `06_DATABASE.md` — PostgreSQL, Room, optional MongoDB
- `07_AI_INTEGRATION.md` — Gemini, prompts, structured output, quotas
- `08_UI_UX.md` — visual system and accessibility
- `09_SECURITY_PRIVACY.md` — security and privacy rules
- `10_ROADMAP.md` — milestone plan
- `11_TESTING.md` — QA checklist
- `12_GITHUB_DELIVERY.md` — portfolio and repository checklist
- `ANTIGRAVITY_MASTER_PROMPT.md` — master project instructions
- `ANTIGRAVITY_PHASE_PROMPTS.md` — prompts to build one phase at a time
- `.env.example` — backend environment variable template

## Important architecture decisions
- Native Android app: Kotlin + XML Views + Material Components.
- Backend: Node.js + Express REST API.
- Main relational source of truth: PostgreSQL.
- Local/offline cache: Room (SQLite).
- Identity: Firebase Authentication; backend verifies Firebase ID tokens.
- AI: Gemini API called by backend only; never expose its key in the APK.
- MongoDB is optional for flexible AI chat history. Do not add it just to claim database experience.
- Java, Flutter, and React Native are separate technologies; do not force them into this Kotlin app.
- Job listings are curated/admin-managed or clearly marked demo data. Do not scrape websites or claim live data without an authorized source.

## Start
1. Open the project folder in Antigravity.
2. Paste `ANTIGRAVITY_MASTER_PROMPT.md`.
3. Ask for a workspace audit first; no edits until you approve the plan.
4. Follow `ANTIGRAVITY_PHASE_PROMPTS.md` one phase at a time.
5. Build, test, inspect changes, and commit after each working milestone.

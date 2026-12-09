# CareerPilot AI

A career companion Android application for students, freshers, and early-career job seekers, built incrementally with Kotlin, XML Views, and Material Components.

## Current Project Status (Phase 0 — Baseline)
- **Implemented so far**: Android Gradle project (`com.example.careerpilotai`), clean MVVM package structure (`core`, `data`, `domain`, `ui`), ViewBinding enabled, starter `MainActivity`, and initial onboarding layout drafts.
- **Planned in upcoming phases** (not yet implemented): Full UI foundation, Node.js + Express REST API, PostgreSQL database, Firebase Authentication, curated jobs & application tracker, PDF resume upload & Gemini AI feedback, career assistant, typed mock interviews, and Room offline cache.

## Tech Stack (Active Baseline)
- **Android**: Kotlin, XML Views, Material Components (`1.12.0`), ViewBinding, ViewPager2, AndroidX SplashScreen
- **Build**: Gradle `9.6.0`, Android Gradle Plugin `9.5.3`, Min SDK `26`, Target/Compile SDK `37`

## Documentation
See [`docs/`](docs/README.md) for product requirements, architecture, UI/UX tokens, backend API specification, database schema, AI integration, security rules, and phased roadmap.

## Build & Verify
```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```


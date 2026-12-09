# Technical Architecture

## Overview

```text
Android Kotlin/XML
  ├─ UI + ViewModels
  ├─ Repositories
  ├─ Retrofit/OkHttp
  ├─ Room (SQLite cache)
  └─ Firebase Auth SDK
          │ HTTPS + Firebase ID token
          ▼
Node.js + Express REST API
  ├─ Firebase Admin token verification
  ├─ Validation / authorization
  ├─ Services (jobs, applications, resumes, AI)
  ├─ PostgreSQL (main data)
  ├─ Private resume file storage
  ├─ Gemini API (server-side only)
  └─ MongoDB (optional AI chat documents)
```

## Technology ownership
| Technology | Responsibility | MVP |
|---|---|---|
| Kotlin | Android client | Yes |
| XML + Material | UI | Yes |
| Retrofit/OkHttp | REST | Yes |
| Room/SQLite | Offline cache | Yes |
| Firebase Auth | Identity | Yes |
| Node + Express | Backend | Yes |
| PostgreSQL | Profiles, jobs, saved jobs, applications, resume metadata | Yes |
| Gemini API | AI feedback/chat/interview | Yes |
| MongoDB | Optional flexible AI chat history | Later/optional |
| FCM | Push notifications | Later |
| Java | Separate utility module or separate project | Not needed in MVP |
| Flutter/React Native | Separate cross-platform client | Not part of this app |

## Android pattern
Use pragmatic MVVM + Repository:
- presentation: screens, ViewModels, UI state
- domain: models and use cases as needed
- data: repositories, API DTOs, Room entities/DAOs
- core: network, common utilities, theme components

Keep Activities/Fragments thin. Use coroutines. No network work on main thread.

## Backend structure
```text
backend/src/
  app.js
  server.js
  config/
  middleware/
  modules/
    auth/
    users/
    jobs/
    applications/
    resumes/
    ai/
    interviews/
  database/
  utils/
  tests/
```

## Environment
Use separate local, development, and production configuration. Android emulator can access host machine localhost through `10.0.2.2`; physical device needs LAN IP or deployed HTTPS backend. Keep API base URL configurable.

## Data flow
Android obtains Firebase ID token → sends bearer token → backend verifies token → service validates ownership → database action → response. Gemini calls are made by backend only.

## Design rule
PostgreSQL is source of truth. Room is a cache. MongoDB is optional and must have a distinct data responsibility. Do not duplicate authoritative records across databases without a sync strategy.

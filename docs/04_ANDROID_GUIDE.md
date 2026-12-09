# Android Development Guide

## Project creation
- Android Studio: Empty Views Activity (not Compose for this XML-first plan).
- App name: CareerPilot AI.
- Package ID: choose a stable reverse-domain ID, e.g. `com.example.careerpilotai`, then replace `example` before publishing.
- Language: Kotlin.
- Minimum SDK: API 26 is a reasonable starting point; verify library/device requirements.
- Use compatible stable Gradle and Android Gradle Plugin versions recommended by installed Android Studio.

## UI rules
- XML layouts + Material Components.
- Use `dp` for dimensions and `sp` for text.
- Colors and text styles belong in resources/themes.
- Use string resources for user-visible text.
- Avoid fixed-height layouts that break on small screens.
- Touch targets around 48dp; content descriptions for meaningful icons.
- Test font scaling and contrast.

## Kotlin rules
- Use ViewModel for screen state.
- Use coroutines for asynchronous work.
- No network/file parsing on main thread.
- Keep business logic out of Activities, Fragments, and click listeners.
- Handle Loading, Content, Empty, Error, and Offline states.
- Never store Gemini/database secrets in Android code.

## Dependencies to evaluate
AndroidX Core/AppCompat, Material Components, Lifecycle ViewModel, Navigation (if needed), Room, Retrofit, OkHttp, one JSON serialization library, Firebase Auth. Add FCM/WorkManager later.
Ask Antigravity to choose current compatible stable versions from official documentation; do not copy stale version numbers.

## First runnable milestone
Theme resources, entry flow, login/register UI, home dashboard shell, bottom navigation, and placeholder destinations. Use clearly labelled preview data; do not pretend backend auth is connected before it is.

## Local database
Room caches profile summary, saved jobs, application tracker, and recent searches. Use migrations when schema changes. Do not store passwords or API keys locally.

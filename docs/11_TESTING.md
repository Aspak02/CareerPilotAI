# Testing and QA

## Android
- ViewModel state tests
- Input validation
- Repository tests with fakes
- Room DAO tests
- Navigation smoke tests
- UI tests for authentication/profile/jobs/tracker

## Backend
- Health endpoint
- Request validation
- Firebase token middleware
- Ownership checks
- Job search filters
- Save/unsave behavior
- Application status validation
- Resume upload validation
- AI schema validation
- Rate-limit behavior

## Manual critical tests
### Auth
Valid registration, invalid email, wrong password, offline login, sign-out/reopen, invalid/missing token.

### Jobs
Empty list, search results, no results, save/unsave, demo label, verified external link.

### Tracker
Create, edit status, notes, delete, cross-user access denied.

### Resume
Valid text PDF, wrong extension, renamed non-PDF, oversized file, password PDF, image-only PDF, AI quota, timeout, deletion.

### AI
Empty input, oversized input, prompt injection in resume, malformed JSON, provider unavailable, confirm no key in APK/logs.

## Release checklist
- [ ] Clean Android build
- [ ] App runs on emulator/real device
- [ ] Core flows do not crash
- [ ] No secrets in Git
- [ ] Deployed API uses HTTPS
- [ ] Ownership checks pass
- [ ] Privacy disclosure visible
- [ ] Resume deletion works
- [ ] Demo listings labelled
- [ ] Screenshots and README current
- [ ] Known limitations documented

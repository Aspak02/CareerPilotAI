# Security and Privacy

## Authentication
Firebase Authentication manages credentials. Backend verifies Firebase ID tokens. Do not trust user IDs from request bodies. Use role-based access for admin routes. Never store plaintext passwords.

## Secrets
Keep Gemini key, database credentials, and Firebase Admin credentials in backend environment variables or managed secrets. Commit `.env.example`, never `.env`. Add service account files, keystores, local config, and secret files to `.gitignore`. Rotate any exposed key.

## Resume files
PDF only initially. Validate size, file signature, MIME, ownership. Use random storage names and private storage. No public permanent URLs. Delete temporary processing files. Do not log resume text. Provide user deletion controls.

## API
Use HTTPS in deployed environments. Validate every request. Rate-limit auth and AI endpoints. Use parameterized SQL/ORM. Limit request size and timeouts. Do not expose production stack traces.

## AI privacy
Tell users resume text is sent to an external AI provider. Send only necessary data. Check current provider data-use/retention terms. Do not use real resumes in demos without permission. AI must not infer protected personal traits.

## Before public release
Publish a privacy policy describing collected data, purposes, providers, resume storage/deletion, AI processing, retention, and support contact. Do not claim legal compliance or certification without review.

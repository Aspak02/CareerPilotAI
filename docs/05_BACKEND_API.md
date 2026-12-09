# Backend REST API Specification

Base path: `/api/v1`. Protected endpoints require `Authorization: Bearer <Firebase_ID_Token>`. Backend verifies the token with Firebase Admin SDK.

## Response conventions
Success:
```json
{"success":true,"data":{},"meta":{"requestId":"server-generated-id"}}
```
Error:
```json
{"success":false,"error":{"code":"VALIDATION_ERROR","message":"Check submitted fields.","fields":{}},"meta":{"requestId":"server-generated-id"}}
```
Use ISO-8601 UTC timestamps, pagination (`page`, `limit`), validation, safe errors, and request IDs.

## Endpoints
| Method | Endpoint | Auth | Purpose |
|---|---|---|---|
| GET | `/users/me` | Yes | Read own profile |
| PUT | `/users/me` | Yes | Update own profile |
| DELETE | `/users/me` | Yes | Account deletion request |
| GET | `/jobs` | Optional | Search/filter listings |
| GET | `/jobs/:jobId` | Optional | Job detail |
| GET | `/jobs/saved` | Yes | Saved jobs |
| POST | `/jobs/:jobId/save` | Yes | Save |
| DELETE | `/jobs/:jobId/save` | Yes | Unsave |
| GET | `/applications` | Yes | Own tracker entries |
| POST | `/applications` | Yes | Create manual tracker entry |
| PATCH | `/applications/:id` | Yes | Update status/notes |
| DELETE | `/applications/:id` | Yes | Delete entry |
| POST | `/resumes` | Yes | Upload PDF multipart field `file` |
| GET | `/resumes` | Yes | List own resume metadata |
| POST | `/resumes/:id/analyze` | Yes | Run AI analysis |
| GET | `/resumes/:id/analysis` | Yes | Fetch analysis |
| DELETE | `/resumes/:id` | Yes | Delete resume/data |
| POST | `/ai/chat` | Yes | Career assistant |
| POST | `/interviews` | Yes | Create interview |
| POST | `/interviews/:id/answers` | Yes | Submit typed answer |
| POST | `/interviews/:id/evaluate` | Yes | Evaluate session |
| GET | `/interviews` | Yes | Own interview history |

## Example manual tracker request
```json
{
  "companyName":"Example Company",
  "roleTitle":"Android Intern",
  "sourceUrl":"https://example.com/careers",
  "status":"APPLIED",
  "appliedAt":"2026-12-09",
  "notes":"Applied through company website."
}
```

## Rules
- Never trust a user ID from request body; derive identity from verified token.
- A user can access only their own profile, resume, analysis, tracker, and interview data.
- Job data must be curated/admin-managed or explicitly labelled demo.
- Opening an external application link does not mean the app submitted an application.
- Validate uploads, request sizes, query parameters, and all write operations.

# Migration audit and compatibility checklist

Status checked against the mounted Express routers and the existing frontend source. Endpoint existence is separated from live verification: runtime/API compatibility is not confirmed until the Spring app runs against MySQL and HTTP integration checks pass.

## Endpoint inventory

| Express route | Spring route | Contract notes | Status |
| --- | --- | --- | --- |
| `POST /api/auth/signup` | Same | JSON `name,email,password,avatar`; 201 success, 400 missing fields, 409 duplicate | Implemented; not HTTP-tested |
| `POST /api/auth/signin` | Same | JSON `email,password`; 200 `{message,token,user}`; 400/401 errors | Implemented; not HTTP-tested |
| `PUT /api/auth/update-profile` | Same | Bearer token; JSON profile fields and optional password; returns `{message,user}` | Implemented; auth error parity not fully verified |
| `GET /api/protected/profile` | Same | Bearer token; response includes decoded claims | Implemented; not HTTP-tested |
| `PUT /api/profile` | Same | Bearer token; JSON `name,email,avatar`; returns `{message,user}` | Implemented; not HTTP-tested |
| `GET /api/candidates` | Same | Bearer token; owner-filtered JSON array | Implemented; not HTTP-tested |
| `POST /api/candidates` | Same | Bearer token; JSON candidate fields; 201 and best-effort notification | Implemented; not HTTP-tested |
| `PUT /api/candidates/{id}` | Same | Bearer token; owner-checked update; 200 or 404 | Implemented; not HTTP-tested |
| `DELETE /api/candidates/{id}` | Same | Bearer token; owner-checked delete; 200 or 404 | Implemented; FK behavior needs MySQL integration check |
| `GET /api/candidates/test` | Same | Bearer token; `{ok:true}` | Implemented; not HTTP-tested |
| `GET/POST /api/interviews` | Same | Bearer token; JSON array / 201 object | Implemented; not HTTP-tested |
| `PUT/DELETE /api/interviews/{id}` | Same | Bearer token; owner checked; 200 or 404 | Implemented; not HTTP-tested |
| `GET/POST /api/assigned-interviewers` | Same | Bearer token; JSON array / 201 object | Implemented; not HTTP-tested |
| `PUT/DELETE /api/assigned-interviewers/{id}` | Same | Bearer token; owner checked; update object / delete message | Implemented; not HTTP-tested |
| `GET /api/interview-questions/{interviewId}` | Same | Public; ordered JSON array | Implemented; not HTTP-tested |
| `POST /api/interview-questions` | Same | Public; 201 question object | Implemented; not HTTP-tested |
| `PUT/DELETE /api/interview-questions/{id}` | Same | Public; update object/null, delete `{success:true}` | Implemented; not HTTP-tested |
| `GET/POST /api/sections` | Same | Bearer token; active owner rows / 201 section | Implemented; not HTTP-tested |
| `PUT/DELETE /api/sections/{id}` | Same | Bearer token; owner-checked update / soft delete | Implemented; not HTTP-tested |
| `PUT /api/sections/reorder` | Same | Bearer token; JSON `{sectionIds:[...]}`; ordered active section array | Implemented; not HTTP-tested |
| `GET /api/notifications` | Same | Public; query `userId,read,type,limit,page`; pagination and unread count | Implemented; not HTTP-tested |
| `GET /api/notifications/unread-count` | Same | Public; query `userId`; `{unreadCount}` | Implemented; not HTTP-tested |
| `POST /api/notifications` | Same | Public; 201 populated notification object | Implemented; not HTTP-tested |
| `PATCH /api/notifications/{id}/read` | Same | Public; populated notification or 404 | Implemented; not HTTP-tested |
| `PATCH /api/notifications/mark-all-read` | Same | Public; JSON `{userId}`; `{message,modifiedCount}` | Implemented; not HTTP-tested |
| `DELETE /api/notifications/{id}` | Same | Public; delete message or 404 | Implemented; not HTTP-tested |
| `DELETE /api/notifications/clear-all` | Same | Public; JSON `{userId}`; `{message,deletedCount}` | Implemented; not HTTP-tested |
| `GET /` | Same | Text `Backend is running` | Implemented; not HTTP-tested |

The frontend uses these routes from `AuthPage`, `CandidatesPage`, `DashboardPage`, `InterviewsPage`, `SettingsPage`, `interviewQuestionsApi`, and `notificationApi`. Candidate/interview/section list requests expect arrays. IDs are emitted as Mongo-compatible `_id` fields. Candidate creation notifications remain best-effort. No Express router exposes an upload endpoint; the frontend currently sends avatar URL strings.

## Data and model checklist

| Mongoose model/collection | MySQL table | Coverage |
| --- | --- | --- |
| User / `users` | `users` | id, name, email, bcrypt hash, avatar, created/updated timestamps |
| Candidate / `candidates` | `candidates` | owner FK, scalar fields, skills JSON, timestamps |
| Interview / `interviews` | `interviews` | owner and candidate FKs, all interview fields, timestamps |
| AssignedInterviewer / `assignedinterviewers` | `assigned_interviewers` | owner FK, name/avatar, timestamps |
| InterviewQuestion / `interviewquestions` | `interview_questions` | interview FK, all question fields and timestamps |
| Section / `sections` | `sections` | owner FK, order, active flag, details and timestamps |
| Notification / `notifications` | `notifications` | optional owner FK, related ID, type/read/icon/priority and timestamps |

## Incomplete or unverified items

- **Integration tests:** not run; no local MySQL executable or confirmed listener was available during this audit. No production database was accessed.
- **Live API parity:** static route and frontend comparison is complete, but authentication responses, JSON serialization, SQL constraints and error statuses still need end-to-end HTTP verification.
- **JDK:** only JDK 26 is installed. Maven compiled with `--release 25`; tests ran on JDK 26. Run once with JDK 25 before accepting the runtime requirement.
- **Migration data:** not run. The dry-run utility now maps all seven exact Mongo collection names, checks dangling references, detects conflicting IDs, and supports retry-safe transactional apply. Actual source/target counts remain unknown until run by an operator.
- **Maven unit coverage:** the only current unit test covers JWT claim round-tripping. Controller, repository, and database integration tests are still needed.
- **Git verification:** this checkout has no `.git` directory; no repository was initialized.
- **Legacy cleanup:** Express and Mongo dependencies remain intentionally untouched. Removal requires a successful backup, migration report, JDK 25 build, and MySQL-backed frontend/API test run.

## JDK 25 setup (Windows PowerShell)

Install Temurin JDK 25, then select the installed JDK for this shell and verify it before running the wrapper:

```powershell
winget install --id EclipseAdoptium.Temurin.25.JDK --exact
$env:JAVA_HOME = Get-ChildItem "$env:ProgramFiles\Eclipse Adoptium" -Directory | Where-Object Name -Like 'jdk-25*' | Select-Object -First 1 -ExpandProperty FullName
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
cd Backend\spring
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

# Spring Boot backend

This is the parallel Java backend. The Express backend remains in `../` until this application has been built, started against the destination MySQL instance, and exercised against the existing frontend. Both servers use port 5000 by default, so run only one at a time.

## Requirements and configuration

- Java 25
- Maven 3.9+
- MySQL 8

Create a MySQL user/database with permission to create tables, then set these environment variables in PowerShell:

```powershell
cd Backend\spring
$env:MYSQL_URL = 'jdbc:mysql://localhost:3306/hr_interview_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:MYSQL_USER = 'root'
$env:MYSQL_PASSWORD = 'your-mysql-password'
$env:JWT_SECRET = (Get-Content ..\.env | Where-Object { $_ -match '^JWT_SECRET=' } | Select-Object -First 1) -replace '^JWT_SECRET=', ''
$env:PORT = '5000'
.\mvnw.cmd clean test
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

Flyway applies the ordered migrations in `src/main/resources/db/migration`. `CORS_ORIGINS` defaults to the two Vite ports used by this frontend. Do not put credentials in source files. Existing Express JWT tokens use the configured secret as-is to preserve compatibility.

If JDK 25 is not installed, install it and select it for the current PowerShell session before building:

```powershell
winget install --id EclipseAdoptium.Temurin.25.JDK --exact
$env:JAVA_HOME = Get-ChildItem "$env:ProgramFiles\Eclipse Adoptium" -Directory | Where-Object Name -Like 'jdk-25*' | Select-Object -First 1 -ExpandProperty FullName
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
```

## MongoDB data transfer

The tool in `../migration` maps the seven Mongoose collections to SQL tables in foreign-key order and retains each ObjectId as its 24-character hexadecimal identifier. The default is dry-run; it does not write. For a backup, run these commands with your protected MongoDB URI before migration:

```powershell
mongodump --uri $env:MONGO_URI --out .\backup-mongo-before-migration
mysqldump --host=$env:MYSQL_HOST --user=$env:MYSQL_USER --password --databases $env:MYSQL_DATABASE --result-file=.\backup-mysql-before-migration.sql
```

First run the Spring application once so Flyway creates the target schema, then install the migration tool dependencies and set `MONGO_URI`, `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_DATABASE`, and optionally `MONGO_DATABASE`:

```powershell
cd Backend\migration
npm install
npm run dry-run
npm run apply
```

Use `npm run apply` only after reviewing a clean dry-run. The tool checks references before writing, compares existing same-ID rows to avoid duplication or conflicting overwrite, and commits all collection inserts in one transaction. A failed run rolls back and can be retried. It verifies all source IDs exist in their target tables before commit. MongoDB is read-only throughout.

## API inventory

| Express endpoint | Spring equivalent |
| --- | --- |
| `POST /api/auth/signup`, `POST /api/auth/signin`, `PUT /api/auth/update-profile` | Same paths and methods |
| `GET /api/protected/profile`, `PUT /api/profile` | Same paths and methods |
| `GET /api/candidates`, `POST /api/candidates`, `PUT/DELETE /api/candidates/{id}`, `GET /api/candidates/test` | Same paths and methods |
| `GET/POST /api/interviews`, `PUT/DELETE /api/interviews/{id}` | Same paths and methods |
| `GET/POST /api/assigned-interviewers`, `PUT/DELETE /api/assigned-interviewers/{id}` | Same paths and methods |
| `GET /api/interview-questions/{interviewId}`, `POST /api/interview-questions`, `PUT/DELETE /api/interview-questions/{id}` | Same paths and methods |
| `GET/POST /api/sections`, `PUT/DELETE /api/sections/{id}`, `PUT /api/sections/reorder` | Same paths and methods |
| `GET/POST /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `PATCH /api/notifications/mark-all-read`, `DELETE /api/notifications/{id}`, `DELETE /api/notifications/clear-all` | Same paths and methods |

## Collections and tables

| MongoDB collection | MySQL table |
| --- | --- |
| `users` | `users` |
| `candidates` | `candidates` |
| `interviews` | `interviews` |
| `assignedinterviewers` | `assigned_interviewers` |
| `interviewquestions` | `interview_questions` |
| `sections` | `sections` |
| `notifications` | `notifications` |

MongoDB data has not been transferred by preparing this project. Run the utility against actual source and target databases and retain its verification output as the migration record.

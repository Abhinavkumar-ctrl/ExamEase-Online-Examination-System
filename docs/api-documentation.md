# ExamEase – Shared REST API Contract

> **Purpose:** Frozen endpoint contract shared by all 5 members so frontend and backend branches integrate cleanly.
> **Auth Mechanism:** Spring Security session-based authentication (`JSESSIONID` cookie) with BCrypt password hashing *(easy for static HTML/JS served from the same origin and Postman cookie jar)*.
> **Error Format:** JSON `{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "...", "path": "..." }`

## 1. Authentication (`/api/auth`) – Member 1

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new `STUDENT` or `TEACHER` (validates email uniqueness, password strength) |
| `POST` | `/api/auth/login` | Public | Authenticate user & establish session cookie |
| `POST` | `/api/auth/logout` | Authenticated | Invalidate current session |
| `GET` | `/api/auth/me` | Authenticated | Return current user profile & roles (no password hash) |

## 2. Admin Module (`/api/admin`) – Member 1

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/admin/users` | `ROLE_ADMIN` | List registered users (optional `?role=STUDENT\|TEACHER`) |
| `PATCH` | `/api/admin/users/{id}/status` | `ROLE_ADMIN` | Activate or deactivate user account (`{ "active": true/false }`) |
| `GET` | `/api/admin/stats` | `ROLE_ADMIN` | Platform counts: students, teachers, exams, attempts, avg percentage |

## 3. Exam Management (`/api/exams`) – Member 2

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/exams` | `ROLE_TEACHER` | Create new exam (title, description, instructions, durationMinutes, startTime, endTime) |
| `GET` | `/api/exams/teacher` | `ROLE_TEACHER` | List exams created by the logged-in teacher |
| `GET` | `/api/exams/available` | `ROLE_STUDENT` | List published exams currently within schedule / upcoming |
| `GET` | `/api/exams/{examId}` | Authenticated | Get exam details & instructions (teachers see own; students see published only) |
| `PUT` | `/api/exams/{examId}` | `ROLE_TEACHER` | Update exam metadata/schedule (owner only) |
| `PATCH` | `/api/exams/{examId}/availability` | `ROLE_TEACHER` | Toggle `published` flag (owner only) |
| `DELETE` | `/api/exams/{examId}` | `ROLE_TEACHER` | Delete exam (owner only) |

## 4. Question Management (`/api/exams/{examId}/questions`) – Member 3

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/exams/{examId}/questions` | `ROLE_TEACHER` | Add MCQ question with options (exactly one marked `isCorrect: true`) and marks |
| `GET` | `/api/exams/{examId}/questions` | `ROLE_TEACHER` | List all questions including `isCorrect` for exam owner |
| `PUT` | `/api/exams/{examId}/questions/{questionId}` | `ROLE_TEACHER` | Update question text, marks, or options |
| `DELETE` | `/api/exams/{examId}/questions/{questionId}` | `ROLE_TEACHER` | Delete a question |

## 5. Student Examination Attempts (`/api/attempts`) – Member 3

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/attempts/exams/{examId}/start` | `ROLE_STUDENT` | Start attempt (enforces schedule, single attempt rule, returns `deadlineAt` + questions **WITHOUT `isCorrect`**) |
| `GET` | `/api/attempts/{attemptId}` | `ROLE_STUDENT` | Resume active attempt (returns remaining seconds + sanitized questions **WITHOUT `isCorrect`**) |
| `POST` | `/api/attempts/{attemptId}/submit` | `ROLE_STUDENT` | Submit selected answers, enforce server-side deadline & reject duplicate submit, trigger automatic evaluation |

> **Security Rule:** Student endpoints MUST use `StudentOptionDTO { id, optionText }` — never expose `isCorrect`.

## 6. Results & Analytics (`/api/results`) – Member 4

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/results/attempt/{attemptId}` | Student (owner) / Teacher (exam owner) / Admin | View calculated score, total marks, percentage & grade |
| `GET` | `/api/results/my-history` | `ROLE_STUDENT` | Logged-in student's completed examination history |
| `GET` | `/api/results/exam/{examId}` | `ROLE_TEACHER` / `ROLE_ADMIN` | All student results for a specific exam |
| `GET` | `/api/results/leaderboard` | Authenticated | Top students ranked by average percentage (optional `?examId=`) |

## 7. Operational Health – Member 5

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/actuator/health` | Public | Container health check endpoint (`{ "status": "UP" }`) |

# ExamEase – Complete REST API Documentation

> **Auth Mechanism:** Spring Security session cookie (`JSESSIONID`, `HttpOnly`, `SameSite=Lax`). Enable Cookie Jar in Postman.
> **Postman Import:** [`docs/ExamEase-Postman-Collection.json`](ExamEase-Postman-Collection.json)
> **Standard Error Body:**
> ```json
> {
>   "timestamp": "2026-12-19T02:10:00",
>   "status": 400,
>   "error": "Bad Request",
>   "message": "Exam end time must be after the start time.",
>   "path": "/api/exams",
>   "fieldErrors": null
> }
> ```

## 1. Public & Health

| Method | Endpoint | Auth | Response |
|---|---|---|---|
| `GET` | `/actuator/health` | Public | `{ "status": "UP" }` |
| `GET` | `/api/public/platform-info` | Public | `PlatformInfoDto` (name, tagline, supportEmail, announcement) |

## 2. Authentication (`/api/auth`)

| Method | Endpoint | Auth | Request Body | Response |
|---|---|---|---|---|
| `POST` | `/api/auth/register` | Public | `{ fullName, email, password, role: "STUDENT"\|"TEACHER" }` | `201 Created` `UserDto` (`409` duplicate, `400` ADMIN blocked) |
| `POST` | `/api/auth/login` | Public | `{ email, password }` | `200 OK` `UserDto` + `Set-Cookie: JSESSIONID=...` |
| `POST` | `/api/auth/logout` | Authenticated | — | `200 OK` `{ "message": "Signed out successfully." }` |
| `GET` | `/api/auth/me` | Authenticated | — | `200 OK` `UserDto` |

## 3. Admin (`/api/admin`) — `ROLE_ADMIN` only

| Method | Endpoint | Query / Body | Response |
|---|---|---|---|
| `GET` | `/api/admin/users` | `?role=ALL\|STUDENT\|TEACHER\|ADMIN&active=&search=&page=0&size=10` | `PageResponse<UserDto>` |
| `PATCH` | `/api/admin/users/{id}/status` | `{ "active": false }` | `200 OK` `UserDto` (`400` self-deactivation) |
| `GET` | `/api/admin/stats` | — | `AdminStatsDto` |
| `GET` | `/api/admin/platform-info` | — | `PlatformInfoDto` |
| `PUT` | `/api/admin/platform-info` | `{ platformName, tagline, supportEmail, announcement }` | `PlatformInfoDto` |

## 4. Exams (`/api/exams`)

| Method | Endpoint | Auth | Request Body / Query | Response |
|---|---|---|---|---|
| `POST` | `/api/exams` | `ROLE_TEACHER` | `{ title, description, instructions, durationMinutes, startTime, endTime, accessCode? }` | `201 Created` `ExamResponse` |
| `GET` | `/api/exams/teacher` | `ROLE_TEACHER` | `?search=&published=&page=0&size=10` | `PageResponse<ExamResponse>` |
| `GET` | `/api/exams/available` | `ROLE_STUDENT` | `?search=&page=0&size=12` | `PageResponse<ExamResponse>` (hides `accessCode`) |
| `GET` | `/api/exams/{examId}` | Authenticated | — | `ExamResponse` (owner/admin/published student; hides `accessCode` for students) |
| `PUT` | `/api/exams/{examId}` | `ROLE_TEACHER` (owner) | `ExamRequest` | `200 OK` `ExamResponse` |
| `PATCH` | `/api/exams/{examId}/availability` | `ROLE_TEACHER` (owner) | `{ "published": true }` | `200 OK` `ExamResponse` (`400` if 0 questions) |
| `GET` | `/api/exams/access-code/generate` | `ROLE_TEACHER` | — | `200 OK` `{ "accessCode": "EXM-XXXXXX" }` |
| `POST` | `/api/exams/{examId}/access-code/generate` | `ROLE_TEACHER` (owner) | — | `200 OK` `ExamResponse` (assigns unique access code) |
| `PATCH` | `/api/exams/{examId}/access-code` | `ROLE_TEACHER` (owner) | `{ "accessCode": "..." \| null }` | `200 OK` `ExamResponse` (`409` if duplicate) |
| `DELETE` | `/api/exams/{examId}` | `ROLE_TEACHER` (owner) | — | `200 OK` `{ "message": "..." }` |

## 5. Questions (`/api/exams/{examId}/questions`) — `ROLE_TEACHER` (owner) only

| Method | Endpoint | Request Body | Response |
|---|---|---|---|
| `POST` | `/api/exams/{examId}/questions` | `{ questionText, marks, displayOrder, options: [{ optionText, correct }] }` | `201 Created` `QuestionResponse` (recalculates `totalMarks`) |
| `GET` | `/api/exams/{examId}/questions` | — | `List<QuestionResponse>` (includes `correct` for teacher) |
| `PUT` | `/api/exams/{examId}/questions/{questionId}` | `QuestionRequest` | `200 OK` `QuestionResponse` |
| `DELETE` | `/api/exams/{examId}/questions/{questionId}` | — | `200 OK` `{ "message": "..." }` |

## 6. Student Attempts (`/api/attempts`)

| Method | Endpoint | Auth | Request Body | Response |
|---|---|---|---|---|
| `POST` | `/api/attempts/exams/{examId}/start` | `ROLE_STUDENT` | `{ accessCode? }` | `201 Created` `AttemptViewResponse` (validates access code if configured; NO `correct` field!) |
| `GET` | `/api/attempts/{attemptId}` | `ROLE_STUDENT` (owner) | — | `AttemptViewResponse` with `remainingSeconds`, saved answers & `flaggedQuestionIds` |
| `PUT` | `/api/attempts/{attemptId}/answer` | `ROLE_STUDENT` (owner) | `{ questionId, selectedOptionId }` | `SavedAnswerDto` (`410` if expired) |
| `PUT` | `/api/attempts/{attemptId}/questions/{questionId}/flag` | `ROLE_STUDENT` (owner) | `{ "flagged": true \| false }` | `FlagQuestionResponse` (`attemptId, questionId, flagged, flaggedCount`) |
| `GET` | `/api/attempts/{attemptId}/flagged` | `ROLE_STUDENT` (owner) | — | `FlaggedQuestionsResponse` (`attemptId, flaggedQuestionIds, flaggedCount`) |
| `POST` | `/api/attempts/{attemptId}/submit` | `ROLE_STUDENT` (owner) | `{ answers: [{ questionId, selectedOptionId }] }` | `ResultResponse` (`409` duplicate submit) |
| `GET` | `/api/attempts/exam/{examId}` | `ROLE_TEACHER` / `ROLE_ADMIN` | — | `List<AttemptSummaryDto>` |

## 7. Results & Leaderboard (`/api/results`)

| Method | Endpoint | Auth | Query | Response |
|---|---|---|---|---|
| `GET` | `/api/results/attempt/{attemptId}` | Student owner / Exam Teacher / Admin | — | `ResultResponse` |
| `GET` | `/api/results/my-history` | `ROLE_STUDENT` | — | `List<ResultResponse>` |
| `GET` | `/api/results/exam/{examId}` | Exam Teacher / Admin | — | `List<ResultResponse>` |
| `GET` | `/api/results/leaderboard` | Authenticated | `?examId=` (optional) | `List<LeaderboardEntryDto>` |

# ExamEase – Shared Test Plan

> **Rule:** Testing is shared across all 5 team members. `Actual Result` fields remain `Pending` until executed and evidenced in `tests/test-evidence/`.

## 1. Automated Unit & Integration Tests (`src/test/java/com/examease/`)

| Test ID | Owner | Test Class | Scenario Tested | Expected Result | Actual Result |
|---|---|---|---|---|---|
| `UT-01` | Member 1 | `AuthServiceTest` | Register valid student encodes password & assigns `ROLE_STUDENT` | User saved with BCrypt hash & role | Pending |
| `UT-02` | Member 1 | `AuthServiceTest` | Register duplicate email rejected | Throws `BadRequestException` | Pending |
| `UT-03` | Member 1 | `AdminServiceTest` | Admin toggles user `active` status to `false` | Updated user persisted with `active = false` | Pending |
| `UT-04` | Member 2 | `ExamServiceTest` | Create exam with `endTime` before `startTime` | Throws `BadRequestException` | Pending |
| `UT-05` | Member 2 | `ExamServiceTest` | Non-owner teacher attempts to edit/delete exam | Throws access denied / `BadRequestException` | Pending |
| `UT-06` | Member 3 | `QuestionServiceTest` | Create MCQ with zero or multiple correct options | Throws `BadRequestException` | Pending |
| `UT-07` | Member 3 | `ExamAttemptServiceTest` | Student fetches attempt questions | `StudentOptionDTO` contains no `isCorrect` field | Pending |
| `UT-08` | Member 3 | `ExamAttemptServiceTest` | Duplicate submission or expired attempt submit | Throws `DuplicateSubmissionException` / marks `EXPIRED` | Pending |
| `UT-09` | Member 4 | `ResultServiceTest` | Evaluate attempt with mix of right/wrong answers | Correct score, total marks, percentage & grade | Pending |
| `UT-10` | Member 4 | `ResultServiceTest` | Leaderboard orders students by percentage descending | Highest percentage ranked first | Pending |
| `IT-01` | Member 5 | `ExamEaseIntegrationTest` | Spring context loads + `/actuator/health` returns `200 UP` | HTTP 200 with `status: UP` | Pending |

## 2. CI/CD Failure & Recovery Demonstration (Milestone 5)

| Step | Action | Expected CI Status | Actual Status | Screenshot |
|---|---|---|---|---|
| 1 | Push valid code & tests to `main` via PR | Success (green) | Pending | Pending |
| 2 | Intentionally break an assertion in `ResultServiceTest` on branch/PR | Failure (red) | Pending | Pending |
| 3 | Fix assertion, push commit | Success (green) | Pending | Pending |

## 3. Manual / Postman API Verification (Milestone 4)

- Admin login → view users → deactivate/reactivate user → stats (`Pending`)
- Teacher register/login → create exam → add MCQs → publish exam (`Pending`)
- Student cannot access `/api/admin/**` or `/api/exams` POST (`403 Forbidden`) (`Pending`)
- Student starts exam → inspects JSON confirming no `isCorrect` → submits → views score, history, leaderboard (`Pending`)
- Student attempts second submission → rejected (`409 Conflict` / `400 Bad Request`) (`Pending`)

## 4. Docker Persistence & Health Verification (Milestone 6)

- `docker images` and `docker ps` outputs captured (`Pending`)
- MySQL named volume persistence: create exam/user → `docker compose down` + `docker compose up -d` → data still present (`Pending`)
- Bridge network connectivity: backend reaches MySQL via hostname `mysql` (`Pending`)
- Container health checks report `(healthy)` (`Pending`)

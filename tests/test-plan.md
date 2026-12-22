# ExamEase – Test Plan & Executed Test Report

> **Executed Locally:** `2026-12-19` using `.\mvnw.cmd -B clean package` (Apache Maven 3.9.9, JDK 19.0.2 compiling `--release 17`, H2 in `MODE=MySQL` test profile).
> **Result:** **21 / 21 PASSED** (`0` Failures, `0` Errors, `0` Skipped). Executable JAR created at `target/examease.jar`.

## 1. Automated Unit & Integration Tests (`src/test/java/com/examease/`)

| Test Class | Owner | Tests | Pass / Fail | Time | Key Verified Scenarios |
|---|---|---:|---|---|---|
| `AuthServiceTest` | Member 1 | 4 | **PASS** (4/4) | 0.248 s | Register student (BCrypt + `ROLE_STUDENT`), duplicate email → `409`, block `ADMIN` self-reg → `400`, login persists security context |
| `AdminServiceTest` | Member 1 | 3 | **PASS** (3/3) | 1.450 s | Self-deactivation guard → `400`, deactivate target user, aggregate platform KPIs & rounded average |
| `ExamServiceTest` | Member 2 | 4 | **PASS** (4/4) | 0.015 s | Valid exam saved as draft, `endTime < startTime` → `400`, non-owner delete → `403`, publish zero-question exam → `400` |
| `QuestionServiceTest` | Member 3 | 3 | **PASS** (3/3) | 0.070 s | Valid MCQ recalculates `totalMarks`, multiple correct options → `400`, `StudentOptionDto` has zero `correct` fields |
| `ExamAttemptServiceTest` | Member 3 | 3 | **PASS** (3/3) | 0.164 s | Start attempt returns sanitized questions & deadline, duplicate submit → `409`, valid submit triggers grading |
| `ResultServiceTest` | Member 4 | 2 | **PASS** (2/2) | 0.008 s | Mixed right/wrong/unanswered math (`2/10 = 20%, F`), leaderboard sorts avg percentage descending |
| `ExamEaseIntegrationTest` | Member 5 | 2 | **PASS** (2/2) | 8.222 s | `/actuator/health` returns `200 UP`; full MockMvc lifecycle (register → login → exam → MCQ → publish → RBAC `403` → no `"correct"` key → `5/5 100% A+` → duplicate `409` → leaderboard) |
| **TOTAL** | **Team** | **21** | **21 / 21 PASS** | **10.18 s** | `BUILD SUCCESS` |

## 2. CI/CD Failure & Recovery Demonstration (GitHub Actions – Pending Remote Push)

| Step | Action | Expected CI Status | Actual Status | Screenshot |
|---|---|---|---|---|
| 1 | Push valid code & tests via PR to `main` | Success (green) | Pending (needs GitHub push) | Pending |
| 2 | Break assertion in `ResultServiceTest` (`"20.00"` → `"99.00"`) | Failure (red) | Pending (needs GitHub push) | Pending |
| 3 | Revert assertion & push commit | Success (green) | Pending (needs GitHub push) | Pending |

## 3. Manual / Postman Verification

Ready-to-import collection: [`docs/ExamEase-Postman-Collection.json`](../docs/ExamEase-Postman-Collection.json) (enable Cookie Jar to retain `JSESSIONID`).

- Run against live MySQL 8 instance or Docker Compose stack once deployed (`Pending`).

## 4. Docker Persistence & Health Verification (Pending Docker Desktop)

- `docker images` and `docker ps` showing `(healthy)` (`Pending`)
- Named MySQL volume (`mysql_data`) persistence after `docker compose down` + `up -d` (`Pending`)
- Bridge network DNS connectivity (`jdbc:mysql://mysql:3306/examease`) (`Pending`)

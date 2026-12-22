# ExamEase – 10-Minute Live Demonstration & Viva Preparation Guide

## Part A: 10-Minute Live Demonstration Script

| Time | Step | What to Show | Key Talking Point |
|---|---|---|---|
| 0:00 – 0:45 | 1. Introduction | Landing page (`/index.html`) | Official title, 24BECSE533, 5-member DevOps mini-project |
| 0:45 – 1:30 | 2. Admin Login | `/login.html` → `/admin/dashboard.html` | KPI charts, activate/deactivate user, platform announcement update |
| 1:30 – 2:45 | 3. Teacher Login & Exam Creation | `/teacher/dashboard.html` → Create Exam → `/teacher/manage-questions.html` | Schedule window, add MCQs, auto-recalculated `totalMarks`, publish toggle |
| 2:45 – 4:15 | 4. Student Login & Timed Exam | `/student/dashboard.html` → Instructions → `/student/take-exam.html` | Live server-synced countdown timer, palette, inspect DevTools Network tab showing **no `correct` field** |
| 4:15 – 5:00 | 5. Auto-Grading & Leaderboard | `/student/history.html` & `/student/leaderboard.html` | Backend-calculated score/percentage/grade, duplicate submit blocked (`409`), chart trend & podium |
| 5:00 – 6:15 | 6. GitHub Collaboration | GitHub Repo (`ExamEase-Online-Examination-System`) | 5 feature branches, commit history, PRs with review comments, `README.md` merge conflict screenshots |
| 6:15 – 7:30 | 7. GitHub Actions CI/CD | Actions tab (`.github/workflows/ci.yml`) | 6 stages, uploaded JAR artifact, **success → intentional test failure → fix → success** evidence |
| 7:30 – 9:00 | 8. Docker & Compose | Terminal + `docker/Dockerfile` + `docker/docker-compose.yml` | `docker compose up --build`, `docker images`, `docker ps` showing `(healthy)`, named volume persistence test (`down` → `up`) |
| 9:00 – 9:30 | 9. Docker Hub | Docker Hub Repository | Tagged image pushed via GitHub Secrets (no hardcoded credentials) |
| 9:30 – 10:00 | 10. Wrap-Up | Architecture summary | Recap DevOps lifecycle & answer evaluator questions |

---

## Part B: Expected Viva Questions & Technical Answers

1. **Why did you use Spring Boot with Maven instead of plain Servlets?**
   Spring Boot provides auto-configuration, embedded Tomcat, Spring Security RBAC, Spring Data JPA ORM, Bean Validation, and Actuator health checks with a single executable JAR built cleanly by Maven (`mvn clean package`).

2. **How do you guarantee students cannot inspect correct answers via browser DevTools?**
   We never return JPA `Option` entities to students. The service maps options to `StudentOptionDto(id, optionText)`, which intentionally omits the `correct` boolean field. This is verified by both `QuestionServiceTest` and `ExamEaseIntegrationTest`.

3. **What prevents a student from submitting fake marks or modifying the timer?**
   Scores are never accepted from the frontend. `ResultService.evaluateAttempt()` fetches `Option.isCorrect` directly from MySQL inside a transaction. `ExamAttempt.deadlineAt` is computed on the server and checked on every answer save and submit.

4. **How are duplicate submissions prevented?**
   Two layers: (1) DB unique constraint `uk_attempt_student_exam(student_id, exam_id)` on `exam_attempts` and unique `attempt_id` on `results`; (2) `ExamAttemptService.submitAttempt()` rejects any attempt whose status is no longer `IN_PROGRESS` with HTTP `409 Conflict`.

5. **Why is `user_roles` a Many-to-Many join table?**
   It follows normalized relational design and allows users to hold one or more roles without duplicating user records.

6. **How did you handle passwords securely?**
   Passwords are never stored or logged in plain text. `BCryptPasswordEncoder` hashes every password with a random salt before persisting `password_hash`.

7. **Why did you use a multi-stage Dockerfile?**
   Stage 1 (`maven:3.9.9-eclipse-temurin-17`) compiles and packages the app; Stage 2 (`eclipse-temurin:17-jre-alpine`) copies *only* `examease.jar`, producing a much smaller, faster, more secure runtime image running as a non-root `spring` user.

8. **Why shouldn't the Spring Boot container connect to MySQL at `localhost:3306`?**
   Inside a container, `localhost` refers to the *application container itself*, not the MySQL container. Placing both on a user-defined Docker bridge network (`examease-net`) enables Docker DNS so the app connects to `jdbc:mysql://mysql:3306/examease`.

9. **How did you prove MySQL data persists across container recreation?**
   The `mysql` service mounts a named Docker volume (`mysql_data:/var/lib/mysql`). When running `docker compose down` (without `-v`) and `docker compose up -d`, the database container is recreated from scratch while the named volume retains every user, exam, attempt, and result.

10. **What is your Bonus (+3 marks) implementation?**
    Both MySQL (`mysqladmin ping`) and the Spring Boot app (`wget --spider /actuator/health`) implement active health checks in `docker/docker-compose.yml` and `HEALTHCHECK` in `docker/Dockerfile`. The app waits for `mysql` via `depends_on: condition: service_healthy`.

11. **How does your CI pipeline catch broken code before merging to `main`?**
    `.github/workflows/ci.yml` runs on every push and Pull Request targeting `main`. It checks out code, sets up JDK 17 with Maven cache, compiles, runs JUnit 5 + Mockito + MockMvc tests, packages the JAR, and uploads artifacts. If any test fails, the PR check turns red.

12. **How are Docker Hub credentials protected?**
    Credentials are stored strictly in GitHub repository Secrets (`DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`) and referenced via `${{ secrets.* }}` inside `.github/workflows/docker-publish.yml`. Local DB passwords stay in a gitignored `.env` file.

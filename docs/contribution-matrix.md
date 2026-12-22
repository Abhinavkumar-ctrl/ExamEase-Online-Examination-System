# ExamEase – Contribution Matrix & Team Branch Guide

> **Integrity Note:** Do **not** fabricate commits, PR approvals, or screenshots. Update this table with actual GitHub usernames and PR links as each member pushes real code on their assigned branch.

| Member | Branch | Implemented Files / Modules | Assigned Tests | Target Commits | Actual PR Link |
|---|---|---|---|---:|---|
| **Member 1** (Team Lead) | `feature/authentication` | `Role`, `User`, `SecurityConfig`, `CustomUserDetails*`, `AuthService`, `AdminService`, `AuthController`, `AdminController`, `login.html`, `register.html`, `admin/dashboard.html` | `AuthServiceTest`, `AdminServiceTest` | 6–7 | Pending |
| **Member 2** | `feature/exam-management` | `Exam`, `ExamRepository`, `ExamService`, `ExamController`, `teacher/dashboard.html` | `ExamServiceTest` | 6 | Pending |
| **Member 3** | `feature/question-attempt` | `Question`, `Option`, `ExamAttempt`, `StudentAnswer`, `QuestionService`, `ExamAttemptService`, `QuestionController`, `AttemptController`, `teacher/manage-questions.html`, `student/dashboard.html`, `student/take-exam.html` | `QuestionServiceTest`, `ExamAttemptServiceTest` | 6 | Pending |
| **Member 4** | `feature/results-analytics` | `Result`, `ResultRepository`, `ResultService`, `ResultController`, `teacher/exam-results.html`, `student/history.html`, `student/leaderboard.html` | `ResultServiceTest` | 6 | Pending |
| **Member 5** (DevOps) | `feature/devops-integration` | `pom.xml`, `mvnw*`, `application*.properties`, `schema.sql`, `DataInitializer`, `ci.yml`, `docker-publish.yml`, `docker/Dockerfile`, `docker/docker-compose.yml`, docs & PDF report | `ExamEaseIntegrationTest` | 6 | Pending |

## Pull Request Checklist
- [ ] Branch rebased/merged cleanly with latest `main`
- [ ] `mvnw test` (or `mvn test`) passes locally
- [ ] GitHub Actions `ci.yml` check is green
- [ ] No hardcoded passwords, `.env`, or tokens in diff
- [ ] At least 1 meaningful technical review comment addressed
- [ ] Screenshot saved if part of conflict demo or CI demo

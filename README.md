# ExamEase – Online Examination and Quiz Management System

> **Official Project Title:** ExamEase: Design, Development and DevOps-Based Deployment of an Online Examination and Quiz Management System
> **Course:** Foundations of DevOps (`24BECSE533`)
> **Repository:** `ExamEase-Online-Examination-System`

## Project Overview

ExamEase is a full-stack online examination and quiz management platform built with **Java 17**, **Spring Boot 3.3.5**, **MySQL 8**, and **HTML5 / CSS3 / Bootstrap 5 / Chart.js / JavaScript**. It enforces **RBAC**, **BCrypt hashing**, **zero answer leakage before submission**, **server-side exam timers**, **duplicate submission protection**, and **backend-only evaluation** — paired with a complete **GitHub Actions CI/CD** and **Docker Compose** deployment workflow.

**Project Status:** Complete application, 21/21 automated tests passing (`target/examease.jar` built), CI/CD workflows, Docker/Compose stack, Postman collection, docs, and 12-page PDF report ready. Remote GitHub push, CI failure/fix screenshots, and live Docker Hub push are pending user credentials/Docker Desktop.

<!-- NOTE: The "Project Status" line above is designated for the genuine merge conflict demonstration between Member 1 (feature/authentication) and Member 5 (feature/devops-integration). -->

## Team & Branch Ownership

| Member | Role | Branch | Primary Responsibilities |
|---|---|---|---|
| **Member 1** | Team Lead | `feature/authentication` | Registration, login/logout, RBAC, Admin module & auth tests |
| **Member 2** | Exam Management | `feature/exam-management` | Exam CRUD, scheduling, availability toggle & exam tests |
| **Member 3** | Question & Examination | `feature/question-attempt` | MCQ bank, timer UI, answer submission, expiry/duplicate guards & tests |
| **Member 4** | Results & Analytics | `feature/results-analytics` | Auto-evaluation, scores/percentages, history, leaderboard & tests |
| **Member 5** | Integration & DevOps | `feature/devops-integration` | MySQL config, integration tests, GitHub Actions, Docker, Compose, Docker Hub & docs |

## Implemented Highlights

- **Admin Portal** (`/admin/dashboard.html`): KPI dashboard with Chart.js, paginated/searchable user management (Students & Teachers), activate/deactivate accounts (self-deactivation blocked), public platform info editor.
- **Teacher Portal** (`/teacher/dashboard.html`, `/teacher/manage-questions.html`, `/teacher/exam-results.html`): Exam CRUD, scheduling & publish toggle, MCQ builder (2–6 options, 1 correct, auto `totalMarks`), results chart & CSV export.
- **Student Portal** (`/student/dashboard.html`, `/student/take-exam.html`, `/student/history.html`, `/student/leaderboard.html`): Exam instructions modal, server-synced countdown timer with auto-submit, question navigator palette & auto-save, backend-evaluated score breakdown, history trend chart, and leaderboard podium.
- **Security**: BCrypt passwords, HttpOnly `SameSite=Lax` sessions, strict URL RBAC, `StudentOptionDto` omits `correct`, DB unique constraints prevent duplicate attempts/answers, zero hardcoded credentials.
- **DevOps Bonus (+3 Marks)**: Spring Boot Actuator `/actuator/health`, Dockerfile `HEALTHCHECK`, and MySQL `mysqladmin ping` health checks with `depends_on: condition: service_healthy`.

## Quick Start

### 1. Run Automated Build & Tests (Verified: 21 / 21 Passed)
```bash
# Windows
.\mvnw.cmd -B clean package

# Linux / macOS
./mvnw -B clean package
```

### 2. Run with Local MySQL 8
Set environment variables from `.env.example` (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, optional `ADMIN_EMAIL`/`ADMIN_PASSWORD`, `APP_SEED_DEMO=true` for sample quiz data), then:
```bash
java -jar target/examease.jar --spring.profiles.active=dev
```
Open `http://localhost:8080`.

### 3. Run Full Stack with Docker Compose
```bash
cp .env.example .env    # Edit with your own local passwords
docker compose -f docker/docker-compose.yml up --build -d
docker ps               # Both containers should report (healthy)
```
Verify persistence across container recreation:
```bash
docker compose -f docker/docker-compose.yml down
docker compose -f docker/docker-compose.yml up -d
```

### 4. GitHub Secrets Required (for Docker Hub Publishing)
Add these under **GitHub Repository → Settings → Secrets and variables → Actions**:
- `DOCKERHUB_USERNAME`
- `DOCKERHUB_TOKEN` (Docker Hub Personal Access Token)

## Key Documentation & Artifacts

- **12-Page Project Report (PDF):** [`docs/ExamEase-Project-Report.pdf`](docs/ExamEase-Project-Report.pdf)
- **DevOps & System Architecture:** [`docs/architecture.md`](docs/architecture.md)
- **Database Design & ER Diagram:** [`docs/database-design.md`](docs/database-design.md)
- **REST API Reference:** [`docs/api-documentation.md`](docs/api-documentation.md)
- **Postman Collection:** [`docs/ExamEase-Postman-Collection.json`](docs/ExamEase-Postman-Collection.json)
- **Git Workflow & Merge Conflict Plan:** [`docs/git-workflow.md`](docs/git-workflow.md)
- **Contribution Matrix:** [`docs/contribution-matrix.md`](docs/contribution-matrix.md)
- **Executed Test Report:** [`tests/test-plan.md`](tests/test-plan.md)
- **10-Min Live Demo & Viva Q&A:** [`docs/demo-and-viva.md`](docs/demo-and-viva.md)

## Milestone Status

- [x] Milestone 1: Project Planning & Architecture Blueprint *(pending cross-check if official PDF is added)*
- [x] Milestone 2: Repository Structure, `.gitignore`, Docs & 5 Feature Branches
- [x] Milestone 3: Complete Spring Boot 3 Backend + Responsive Bootstrap 5 Frontend
- [x] Milestone 4: Automated Testing (21/21 JUnit 5 + Mockito + MockMvc tests PASSED)
- [x] Milestone 5: GitHub Actions Workflows (`ci.yml`, `docker-publish.yml`) *(remote green/red/green run screenshots pending push)*
- [x] Milestone 6: Multi-Stage Dockerfile, Compose, Volumes, Bridge Net & Health Checks *(live Docker run & Hub push pending Docker Desktop/credentials)*
- [x] Milestone 7: 12-Page PDF Report, Postman Collection, Demo Script & Viva Q&A *(real screenshot placeholders marked)*

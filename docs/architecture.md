# ExamEase – DevOps & System Architecture Document

> **Module II Deliverable** (Target: 1–2 pages in final PDF report)
> **Note:** Pipeline execution screenshots and live Docker outputs will be embedded after Milestones 5 and 6.

## 1. Selected Application & Components

**ExamEase** is a three-role Online Examination and Quiz Management System supporting **Admins**, **Teachers**, and **Students**. Its core components are:
- **Presentation Tier:** Static HTML5, CSS3, Bootstrap 5, and Vanilla JavaScript served directly from Spring Boot (`src/main/resources/static/`), communicating via JSON REST APIs.
- **Application Tier:** Java 17 + Spring Boot layered architecture (`Controller → Service → Repository → Entity`) secured with Spring Security RBAC and Bean Validation.
- **Data Tier:** MySQL 8 relational database persisting roles, users, exams, questions, options, attempts, student answers, and results.

## 2. Tools & Technologies Used

| Category | Tool | Role in DevOps Lifecycle |
|---|---|---|
| Version Control | Git & GitHub | Branching, PR reviews, merge conflict resolution, code history |
| Build & Dependencies | Maven | Compiles Java 17 code, manages dependencies, packages JAR |
| Automated Testing | JUnit 5, Mockito, Spring Boot Test | Unit & integration tests inside CI pipeline |
| API Testing | Postman | Manual and collection-based REST API verification |
| CI/CD | GitHub Actions *(exclusively)* | Automated build, test, artifact generation & status feedback |
| Containerization | Docker & Docker Compose | Portable runtime image, volume persistence, networking, health checks |
| Container Registry | Docker Hub | Stores versioned, deployable Spring Boot application image |

## 3. DevOps Principles Applied

1. **Version Control Everything:** Source code, tests, CI workflow (`ci.yml`), `Dockerfile`, `docker-compose.yml`, and documentation live together in GitHub.
2. **Shift-Left Quality & Fast Feedback:** Automated Maven builds and JUnit tests run on every push and Pull Request targeting `main` so bugs are caught before merge.
3. **Automation over Manual Steps:** Building, testing, artifact packaging, and Docker image deployment are automated via GitHub Actions and `docker compose up`.
4. **Environment Parity:** Docker packages the Spring Boot app and MySQL database with consistent versions and environment-based configuration so "it works on my machine" issues are eliminated.
5. **Security by Design:** No credentials are committed; local secrets stay in gitignored `.env` files, and Docker Hub/CI credentials live in GitHub Secrets. RBAC prevents privilege escalation and DTOs hide correct answers before exam submission.

## 4. The 8-Stage DevOps Lifecycle

```mermaid
flowchart LR
    P["Plan\n(Issues & ER Design)"] --> C["Code\n(5 Feature Branches)"]
    C --> B["Build\n(Maven Package)"]
    B --> T["Test\n(JUnit 5 + Mockito)"]
    T --> R["Release\n(JAR Artifact & Docker Tag)"]
    R --> D["Deploy\n(Docker Compose Up)"]
    D --> O["Operate\n(Volumes & RBAC)"]
    O --> M["Monitor\n(Health Checks & Logs)"]
    M -.->|"Continuous Feedback"| P
```

| Stage | How ExamEase Implements It |
|---|---|
| **Plan** | Requirement checklist, ER schema, API contract, and 5-member branch plan |
| **Code** | Parallel development on 5 feature branches with conventional commits |
| **Build** | GitHub Actions runs Maven build targeting Java 17 |
| **Test** | Automated unit & integration tests execute in CI; Postman verifies live APIs |
| **Release** | Passing PRs merge to `main`; JAR artifact uploaded and Docker image tagged/pushed to Docker Hub |
| **Deploy** | Single command `docker compose -f docker/docker-compose.yml up` launches app + MySQL |
| **Operate** | Named MySQL volume preserves exam data across container restarts; bridge network isolates DB traffic |
| **Monitor** | Spring Boot Actuator (`/actuator/health`), Docker Compose health checks, container logs, and Actions status badges |

## 5. End-to-End CI/CD & Container Architecture

```mermaid
flowchart TD
    TEAM["5 Team Members\n(Feature Branches)"] -->|"Push / PR"| GH["GitHub Repo\nExamEase-Online-Examination-System"]
    GH -->|"Trigger"| GHA["GitHub Actions\n(.github/workflows/ci.yml)"]
    GHA --> MAVEN["Maven Build & JUnit Tests"]
    MAVEN -->|"Pass"| ART["JAR Artifact & Docker Image"]
    MAVEN -->|"Fail"| BLOCK["Failed Check Feedback on PR"]
    ART -->|"Push via GitHub Secrets"| HUB["Docker Hub\n(<username>/examease-app:tag)"]
    HUB -->|"Pull / Run"| COMP["Docker Compose"]

    subgraph BRIDGE["Bridge Network: examease-net"]
        APP["examease-app\n(Spring Boot :8080)"]
        DB["examease-mysql\n(MySQL 8 :3306)"]
    end

    VOL[("Volume: mysql_data")]
    COMP --> APP
    COMP --> DB
    APP -->|"jdbc:mysql://mysql:3306/examease"| DB
    DB --- VOL
```

## 6. How PR Reviews & Automated Pipeline Feedback Improve Collaboration

- **Shared Safety Net:** When Member 2 or Member 3 updates exam or attempt logic, GitHub Actions immediately compiles and runs *every member's* unit tests, catching regressions before code touches `main`.
- **Objective Gatekeeping:** Pull Requests require both passing automated checks and at least one peer review comment, keeping reviews focused on design, security (e.g., never exposing `isCorrect`), and edge cases rather than manual compilation checks.
- **Traceable Recovery:** The deliberate CI failure demo (breaking one test → red check → fixing → green check) proves the team relies on automated feedback to protect `main` from broken commits.

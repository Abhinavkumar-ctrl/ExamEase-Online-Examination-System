# ExamEase – Online Examination and Quiz Management System

> **Official Project Title:** ExamEase: Design, Development and DevOps-Based Deployment of an Online Examination and Quiz Management System
> **Course:** Foundations of DevOps (`24BECSE533`)
> **Repository:** `ExamEase-Online-Examination-System`

## Project Overview

ExamEase is a full-stack online examination and quiz management platform built with **Java 17**, **Spring Boot**, **MySQL**, and **HTML/CSS/Bootstrap/JavaScript**. Beyond web functionality, this project demonstrates the end-to-end **DevOps lifecycle** using **Git/GitHub collaboration**, **GitHub Actions CI/CD**, **automated testing (JUnit 5 + Mockito)**, **Docker**, **Docker Compose**, and **Docker Hub**.

**Project Status:** Milestone 2 – Repository and Git collaboration setup complete (CI/CD and Docker milestones pending).

<!-- NOTE: The "Project Status" line above is designated for the genuine merge conflict demonstration between Member 1 (feature/authentication) and Member 5 (feature/devops-integration). -->

## Team & Branch Ownership

| Member | Role | Branch | Primary Responsibilities |
|---|---|---|---|
| **Member 1** | Team Lead | `feature/authentication` | Registration, login/logout, RBAC, Admin module & auth tests |
| **Member 2** | Exam Management | `feature/exam-management` | Exam CRUD, scheduling, availability toggle & exam tests |
| **Member 3** | Question & Examination | `feature/question-attempt` | MCQ bank, timer UI, answer submission, expiry/duplicate guards & tests |
| **Member 4** | Results & Analytics | `feature/results-analytics` | Auto-evaluation, scores/percentages, history, leaderboard & tests |
| **Member 5** | Integration & DevOps | `feature/devops-integration` | MySQL config, integration tests, GitHub Actions, Docker, Compose, Docker Hub & docs |

## Technology Stack

- **Frontend:** HTML5, CSS3, Bootstrap 5, Vanilla JavaScript
- **Backend:** Java 17, Spring Boot (Web, Data JPA, Security, Validation, Actuator)
- **Database:** MySQL 8
- **Build & Test:** Maven, JUnit 5, Mockito, Spring Boot Test, Postman
- **Version Control & CI/CD:** Git, GitHub, **GitHub Actions** (exclusively)
- **Containerization & Registry:** Docker, Docker Compose, Docker Hub

## Folder Structure

```text
ExamEase-Online-Examination-System/
├── src/
│   ├── main/
│   │   ├── java/com/examease/   # Backend source (config, entity, repo, dto, service, controller)
│   │   └── resources/           # application.yml & static frontend (HTML/CSS/JS)
│   └── test/
│       └── java/com/examease/   # Automated JUnit 5, Mockito & Spring Boot tests
├── tests/
│   ├── test-plan.md             # Shared team test plan and tracking matrix
│   └── test-evidence/           # Screenshots / exported test logs
├── docker/
│   ├── Dockerfile               # Pending (Milestone 6)
│   └── docker-compose.yml       # Pending (Milestone 6)
├── docs/
│   ├── architecture.md          # DevOps & system architecture document
│   ├── git-workflow.md          # Branching, PR rules & merge conflict guide
│   ├── api-documentation.md     # Shared REST API contract
│   └── screenshots/             # Git, PR, CI/CD, Docker & app evidence
├── .github/
│   └── workflows/
│       └── ci.yml               # Pending (Milestone 5)
├── .gitignore
├── README.md
└── pom.xml                      # Pending (Milestone 3)
```

## Prerequisites

- **Git** (2.x+)
- **Java 17 JDK**
- **Maven** (3.9+, or use Maven Wrapper once added in Milestone 3)
- **MySQL 8** (for local non-Docker runs)
- **Docker Desktop** with Docker Compose v2 (for Milestone 6)
- **Postman** (for API verification)

## Setup Instructions

> Application source code (`pom.xml`), GitHub Actions (`ci.yml`), and Docker files will be added in Milestones 3–6. Use the environment template below once Milestone 3 is complete.

### 1. Clone the Repository
```bash
git clone https://github.com/<your-org-or-username>/ExamEase-Online-Examination-System.git
cd ExamEase-Online-Examination-System
```

### 2. Configure Environment Variables (Never Commit Secrets)
Copy `.env.example` (added in Milestone 3/6) to `.env` and fill in your local credentials:
```bash
DB_HOST=localhost
DB_PORT=3306
DB_NAME=examease
DB_USERNAME=examease_user
DB_PASSWORD=<your-local-password>
ADMIN_EMAIL=admin@examease.local
ADMIN_PASSWORD=<your-admin-password>
```

### 3. Run Locally (Available after Milestone 3)
```bash
mvn clean test
mvn spring-boot:run
```
Access the application at `http://localhost:8080`.

### 4. Run with Docker Compose (Available after Milestone 6)
```bash
docker compose -f docker/docker-compose.yml up --build
```

## Documentation

- [DevOps & System Architecture](docs/architecture.md)
- [Git Workflow & Merge Conflict Guide](docs/git-workflow.md)
- [REST API Contract](docs/api-documentation.md)
- [Shared Test Plan](tests/test-plan.md)

## Milestone Status

- [x] Milestone 1: Project Planning & Architecture Blueprint *(pending cross-check against course PDF)*
- [x] Milestone 2: GitHub Setup, Folder Structure & Collaboration Rules
- [ ] Milestone 3: Application Development (Backend + Frontend)
- [ ] Milestone 4: Automated Testing & PR Integration
- [ ] Milestone 5: CI/CD Pipeline with GitHub Actions (success + failure/fix demo)
- [ ] Milestone 6: Docker, Volumes, Networking, Compose, Health Checks & Docker Hub
- [ ] Milestone 7: Final 10–12 Page PDF Report, 10-Min Demo & Viva Prep

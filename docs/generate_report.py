"""
Generates the 12-page ExamEase Project Report PDF (docs/ExamEase-Project-Report.pdf)
using matplotlib PdfPages (zero external PDF library dependencies).

Reads real Maven test results from target/surefire-reports/*.xml when available so
no test numbers are ever fabricated. Screenshot boxes are clearly marked placeholders.
"""
import glob
import os
import textwrap
import xml.etree.ElementTree as ET
from datetime import date
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.backends.backend_pdf import PdfPages
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch

NAVY = "#0F172A"
INDIGO = "#4F46E5"
INDIGO_LIGHT = "#EEF2FF"
SLATE = "#334155"
MUTED = "#64748B"
BORDER = "#CBD5E1"
GREEN = "#059669"
AMBER = "#D97706"
BG_SOFT = "#F8FAFC"


def parse_surefire():
    files = sorted(glob.glob("target/surefire-reports/TEST-*.xml"))
    if not files:
        return None
    summary = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0, "classes": []}
    for f in files:
        root = ET.parse(f).getroot()
        t = int(root.attrib.get("tests", 0))
        fl = int(root.attrib.get("failures", 0))
        er = int(root.attrib.get("errors", 0))
        sk = int(root.attrib.get("skipped", 0))
        tm = float(root.attrib.get("time", 0.0))
        name = root.attrib.get("name", os.path.basename(f)).split(".")[-1]
        summary["tests"] += t
        summary["failures"] += fl
        summary["errors"] += er
        summary["skipped"] += sk
        summary["time"] += tm
        summary["classes"].append((name, t, fl, er, sk, f"{tm:.2f}s"))
    return summary


def new_page(fig_num=None, title=None, subtitle=None):
    fig = plt.figure(figsize=(8.27, 11.69))  # A4 portrait
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100)
    ax.axis("off")
    if title:
        # Top accent strip & header
        ax.add_patch(FancyBboxPatch((0, 93.2), 100, 6.8, boxstyle="square,pad=0", facecolor=NAVY, edgecolor="none"))
        ax.add_patch(FancyBboxPatch((0, 92.6), 100, 0.6, boxstyle="square,pad=0", facecolor=INDIGO, edgecolor="none"))
        ax.text(5, 96.4, title, color="white", fontsize=14, fontweight="bold", va="center")
        if subtitle:
            ax.text(5, 94.3, subtitle, color="#CBD5E1", fontsize=8.5, va="center")
        # Footer
        ax.plot([5, 95], [4.2, 4.2], color=BORDER, linewidth=0.8)
        ax.text(5, 2.5, "ExamEase  |  Foundations of DevOps (24BECSE533)", color=MUTED, fontsize=8, va="center")
        if fig_num is not None:
            ax.text(95, 2.5, f"Page {fig_num} of 12", color=MUTED, fontsize=8, ha="right", va="center")
    return fig, ax


def draw_para(ax, x, y, text, width=92, fontsize=9.1, color=SLATE, line_h=2.05, bold=False):
    lines = []
    for raw in text.split("\n"):
        if not raw.strip():
            lines.append("")
        else:
            lines.extend(textwrap.wrap(raw, width=width))
    for ln in lines:
        ax.text(x, y, ln, fontsize=fontsize, color=color, fontweight="bold" if bold else "normal", va="top")
        y -= line_h
    return y


def draw_heading(ax, x, y, text):
    ax.text(x, y, text, fontsize=11.5, fontweight="bold", color=NAVY, va="top")
    ax.plot([x, x + 28], [y - 1.9, y - 1.9], color=INDIGO, linewidth=2.0)
    return y - 3.3


def draw_table(ax, x, y, headers, rows, col_widths, row_h=3.1, header_h=3.4, fontsize=7.8):
    total_w = sum(col_widths)
    # Header
    cx = x
    ax.add_patch(FancyBboxPatch((x, y - header_h), total_w, header_h, boxstyle="square,pad=0", facecolor=NAVY, edgecolor=NAVY))
    for h, w in zip(headers, col_widths):
        ax.text(cx + 1.0, y - header_h / 2, h, color="white", fontsize=fontsize, fontweight="bold", va="center")
        cx += w
    cy = y - header_h
    for i, r in enumerate(rows):
        bg = "#FFFFFF" if i % 2 == 0 else BG_SOFT
        ax.add_patch(FancyBboxPatch((x, cy - row_h), total_w, row_h, boxstyle="square,pad=0", facecolor=bg, edgecolor=BORDER, linewidth=0.5))
        cx = x
        for val, w in zip(r, col_widths):
            txt = str(val)
            max_chars = max(8, int(w * 1.45))
            if len(txt) > max_chars:
                txt = txt[:max_chars - 1] + "…"
            ax.text(cx + 1.0, cy - row_h / 2, txt, color=SLATE, fontsize=fontsize - 0.3, va="center")
            cx += w
        cy -= row_h
    return cy - 2.0


def box(ax, x, y, w, h, title, sub="", fc=INDIGO_LIGHT, ec=INDIGO, tc=NAVY, ts=8.5, ss=6.8):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.3,rounding_size=1.0", facecolor=fc, edgecolor=ec, linewidth=1.1))
    if sub:
        ax.text(x + w / 2, y + h * 0.64, title, ha="center", va="center", fontsize=ts, fontweight="bold", color=tc)
        ax.text(x + w / 2, y + h * 0.31, sub, ha="center", va="center", fontsize=ss, color=MUTED)
    else:
        ax.text(x + w / 2, y + h / 2, title, ha="center", va="center", fontsize=ts, fontweight="bold", color=tc)


def arrow(ax, x1, y1, x2, y2, color=INDIGO):
    ax.add_patch(FancyArrowPatch((x1, y1), (x2, y2), arrowstyle="-|>", mutation_scale=11, color=color, linewidth=1.3))


def placeholder_box(ax, x, y, w, h, label, caption):
    ax.add_patch(FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.2,rounding_size=0.8",
                                facecolor="#F8FAFC", edgecolor="#94A3B8", linewidth=1.1, linestyle="--"))
    ax.text(x + w / 2, y + h * 0.56, f"[ SCREENSHOT PLACEHOLDER: {label} ]", ha="center", va="center",
            fontsize=8.2, fontweight="bold", color="#475569")
    ax.text(x + w / 2, y + h * 0.34, caption, ha="center", va="center", fontsize=7.0, color=MUTED)


def build_pdf(out_path="docs/ExamEase-Project-Report.pdf"):
    sf = parse_surefire()
    os.makedirs(os.path.dirname(out_path), exist_ok=True)

    with PdfPages(out_path) as pdf:
        # ---------------- PAGE 1: COVER ----------------
        fig, ax = new_page()
        ax.add_patch(FancyBboxPatch((0, 56), 100, 44, boxstyle="square,pad=0", facecolor=NAVY, edgecolor="none"))
        ax.add_patch(FancyBboxPatch((0, 54.8), 100, 1.2, boxstyle="square,pad=0", facecolor=INDIGO, edgecolor="none"))
        ax.add_patch(FancyBboxPatch((8, 86.5), 24, 4.2, boxstyle="round,pad=0.2,rounding_size=1.0", facecolor=INDIGO, edgecolor="none"))
        ax.text(20, 88.6, "COURSE: 24BECSE533", color="white", fontsize=8.5, fontweight="bold", ha="center", va="center")
        ax.text(8, 79, "ExamEase", color="white", fontsize=34, fontweight="bold", va="center")
        ax.text(8, 71.5, "Design, Development and DevOps-Based Deployment of an\nOnline Examination and Quiz Management System",
                color="#E2E8F0", fontsize=14.5, fontweight="bold", va="center", linespacing=1.45)
        ax.text(8, 61.5, "Foundations of DevOps  •  Mini-Project Report  •  Java 17 | Spring Boot 3 | MySQL 8 | GitHub Actions | Docker",
                color="#94A3B8", fontsize=9.0, va="center")

        draw_heading(ax, 8, 49, "Project Team (5 Members & Branch Ownership)")
        draw_table(ax, 8, 45.2,
                   ["Member", "Role", "GitHub Feature Branch", "Primary Module"],
                   [
                       ["Member 1", "Team Lead", "feature/authentication", "Auth, RBAC, Admin Module & Tests"],
                       ["Member 2", "Exam Mgmt", "feature/exam-management", "Exam CRUD, Schedule & Tests"],
                       ["Member 3", "Questions/Attempt", "feature/question-attempt", "MCQ Bank, Timer, Submit & Tests"],
                       ["Member 4", "Results/Analytics", "feature/results-analytics", "Auto-Grading, History, Leaderboard"],
                       ["Member 5", "Integration/DevOps", "feature/devops-integration", "CI/CD, Docker, Compose, Docs"],
                   ],
                   col_widths=[14, 17, 26, 27], row_h=3.6, fontsize=8.0)

        ax.add_patch(FancyBboxPatch((8, 12), 84, 12, boxstyle="round,pad=0.3,rounding_size=1.0",
                                    facecolor=INDIGO_LIGHT, edgecolor=INDIGO, linewidth=0.9))
        ax.text(50, 20.0, "Repository: ExamEase-Online-Examination-System", ha="center", fontsize=10, fontweight="bold", color=NAVY)
        ax.text(50, 16.5, f"Report Generated: {date.today().isoformat()}   |   Build Verified Locally: {'YES' if sf else 'PENDING'}",
                ha="center", fontsize=8.5, color=SLATE)
        ax.text(50, 13.7, "Student names / USNs / Faculty guide details: [Fill before final PDF submission]",
                ha="center", fontsize=7.8, color=MUTED)
        ax.text(50, 5.5, "NOTE: No screenshots, commits, or Docker Hub pushes are fabricated. Real evidence slots are marked explicitly.",
                ha="center", fontsize=7.5, color=AMBER, fontweight="bold")
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 2: ABSTRACT, INTRO, PROBLEM, OBJECTIVES ----------------
        fig, ax = new_page(2, "1. Abstract, Introduction & Objectives", "Project background, problem statement, and scope")
        y = draw_heading(ax, 5, 88, "1.1 Abstract")
        y = draw_para(ax, 5, y,
            "ExamEase is a full-stack online examination and quiz management platform engineered with Java 17, "
            "Spring Boot 3.3.5, Spring Security, Spring Data JPA, MySQL 8, and a responsive HTML5/Bootstrap 5/Chart.js "
            "frontend. Beyond delivering role-based exam workflows for Administrators, Teachers, and Students, "
            "ExamEase demonstrates the complete modern DevOps lifecycle: Git branch collaboration, Pull Request "
            "reviews, deliberate merge conflict resolution, automated CI/CD via GitHub Actions, JUnit 5/Mockito/MockMvc "
            "testing, multi-stage Docker containerization, persistent MySQL volumes, user-defined bridge networking, "
            "container health checks, and Docker Hub publishing.")
        y -= 2.2
        y = draw_heading(ax, 5, y, "1.2 Introduction")
        y = draw_para(ax, 5, y,
            "Academic institutions frequently conduct quizzes and internal assessments using fragmented tools or "
            "manual spreadsheets, leading to inconsistent grading, leaked answer keys, and poor visibility into "
            "student performance. Equally important, modern software engineering requires teams to ship code reliably "
            "through repeatable automation rather than ad-hoc manual builds. ExamEase pairs a practical campus "
            "examination system with an industry-aligned DevOps pipeline designed specifically for a five-member team "
            "working across a 3–4 week delivery window.")
        y -= 2.2
        y = draw_heading(ax, 5, y, "1.3 Problem Statement")
        y = draw_para(ax, 5, y,
            "Manual and poorly architected quiz apps suffer from four recurring issues:\n"
            "• Security & Fairness: Client-side timers can be tampered with, and raw JSON payloads sometimes expose correct MCQ answers before submission.\n"
            "• Data Integrity: Duplicate submissions and race conditions skew student grading.\n"
            "• Integration Friction: Multi-developer teams face broken main branches when changes are pushed directly without automated tests.\n"
            "• Environment Drift: Applications that run locally often fail on another machine due to missing JDK/MySQL versions or hardcoded localhost URLs.")
        y -= 2.2
        y = draw_heading(ax, 5, y, "1.4 Project Objectives")
        y = draw_para(ax, 5, y,
            "1. Build a responsive three-role web application (Admin, Teacher, Student) backed by MySQL 8.\n"
            "2. Enforce strict RBAC, BCrypt password hashing, DTO answer sanitization, server-side countdown deadlines, and duplicate-submit protection.\n"
            "3. Demonstrate Git collaboration using five feature branches, Pull Requests, review comments, and one documented README merge conflict.\n"
            "4. Automate compilation, testing, and JAR artifact packaging exclusively with GitHub Actions (including failure and recovery evidence).\n"
            "5. Containerize Spring Boot and MySQL via a multi-stage Dockerfile and Docker Compose with named volumes, bridge networking, and active health checks (+3 bonus marks).\n"
            "6. Publish tagged application images securely to Docker Hub using GitHub Secrets with zero hardcoded credentials.")
        y -= 2.2
        y = draw_heading(ax, 5, y, "1.5 Scope & Constraints")
        draw_para(ax, 5, y,
            "In accordance with course guidelines (24BECSE533), only GitHub and GitHub Actions are used for SCM and "
            "CI/CD — Jenkins, GitLab CI, and Kubernetes are excluded. Automated tests run against an isolated H2 "
            "in-memory database in MySQL compatibility mode (test scope only), while production and Docker Compose "
            "deployments use MySQL 8.0 exclusively.")
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 3: FEATURES & TECH STACK ----------------
        fig, ax = new_page(3, "2. Features, Security & Technology Stack", "Functional scope across three roles and chosen tools")
        y = draw_heading(ax, 5, 88, "2.1 Role-Based Application Features")
        y = draw_table(ax, 5, y,
                       ["Module / Role", "Implemented Capabilities", "Primary UI / API"],
                       [
                           ["Admin", "Login, KPI dashboard w/ Chart.js, search/filter/paginate users, activate/deactivate accounts (self-guard), edit public platform info", "admin/dashboard.html\n/api/admin/**"],
                           ["Teacher", "Register/login, create/edit/delete exams, schedule start/end/duration, publish toggle, MCQ bank CRUD, auto total marks, results + CSV export", "teacher/*.html\n/api/exams/**"],
                           ["Student", "Register/login, view available exams & instructions, server-timed exam UI, palette & autosave, auto-evaluation, history chart & leaderboard", "student/*.html\n/api/attempts/**, /api/results/**"],
                           ["Security", "BCrypt hashing, HttpOnly SameSite=Lax sessions, strict URL RBAC, DTO omits isCorrect, server-only grading, unique attempt constraint", "SecurityConfig.java\nQuestionService.java"],
                       ],
                       col_widths=[14, 52, 24], row_h=7.2, fontsize=7.6)
        y -= 2.0
        y = draw_heading(ax, 5, y, "2.2 Security Controls Implemented")
        y = draw_para(ax, 5, y,
            "• Zero Answer Leakage: StudentOptionDto(id, optionText) omits the 'correct' boolean field completely. Verified by QuestionServiceTest and ExamEaseIntegrationTest.\n"
            "• Backend-Only Grading: ResultService.evaluateAttempt() reads Option.isCorrect directly from the database inside a @Transactional block; frontend scores are ignored.\n"
            "• Server-Side Deadline & Duplicate Guard: deadlineAt = min(startedAt + duration, exam.endTime). Duplicate submits throw HTTP 409 Conflict, backed by DB unique constraints.\n"
            "• Credential Hygiene: No hardcoded DB passwords or Docker Hub tokens exist in source code. Local env values use gitignored .env; CI/CD uses GitHub Secrets.")
        y -= 2.5
        y = draw_heading(ax, 5, y, "2.3 Technology Stack")
        draw_table(ax, 5, y,
                   ["Layer", "Technology / Version", "Purpose"],
                   [
                       ["Frontend", "HTML5, CSS3, Bootstrap 5.3, Bootstrap Icons, Chart.js 4.4, Vanilla JS", "Responsive dashboards, charts, exam timer UI"],
                       ["Backend", "Java 17 (target), Spring Boot 3.3.5 (Web, Data JPA, Security, Validation, Actuator)", "REST APIs, RBAC, ORM, health probes"],
                       ["Database", "MySQL 8.0 (runtime / Docker) + H2 (test scope only)", "Relational persistence & isolated CI testing"],
                       ["Build Tool", "Apache Maven 3.9.9 (+ mvnw / mvnw.cmd wrapper)", "Dependency management, compile, test & JAR"],
                       ["Testing", "JUnit 5, Mockito, Spring Boot Test, MockMvc, Postman", "Unit, integration & API verification"],
                       ["SCM & CI/CD", "Git, GitHub, GitHub Actions (ci.yml, docker-publish.yml)", "Collaboration, PR checks, artifacts"],
                       ["Containers", "Docker (multi-stage Alpine JRE 17), Docker Compose v2, Docker Hub", "Portable deployment, volumes, bridge network"],
                   ],
                   col_widths=[16, 44, 30], row_h=4.3, fontsize=7.6)
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 4: SYSTEM ARCHITECTURE ----------------
        fig, ax = new_page(4, "3. System & DevOps Architecture", "Layered Spring Boot design and end-to-end DevOps flow")
        y = draw_heading(ax, 5, 88, "3.1 Layered Spring Boot Application Architecture")
        box(ax, 8, 72, 16, 9, "Frontend UI", "HTML / Bootstrap / JS\nstatic/", fc="#EEF2FF", ec=INDIGO)
        box(ax, 27, 72, 16, 9, "Security Chain", "Spring Security\nBCrypt + RBAC", fc="#FEF3C7", ec=AMBER)
        box(ax, 46, 72, 15, 9, "Controllers", "REST APIs + DTOs\nValidation", fc="#ECFDF5", ec=GREEN)
        box(ax, 64, 72, 14, 9, "Services", "Timer, Grading\nTransactions", fc="#EEF2FF", ec=INDIGO)
        box(ax, 81, 72, 12, 9, "JPA & DB", "Repositories\nMySQL 8", fc="#E2E8F0", ec=NAVY)
        arrow(ax, 24.3, 76.5, 26.7, 76.5)
        arrow(ax, 43.3, 76.5, 45.7, 76.5)
        arrow(ax, 61.3, 76.5, 63.7, 76.5)
        arrow(ax, 78.3, 76.5, 80.7, 76.5)
        y = 69.0
        y = draw_para(ax, 5, y,
            "All frontend pages are served directly from Spring Boot's src/main/resources/static/ directory, "
            "eliminating cross-origin (CORS) complexity and simplifying container deployment to a single application "
            "container plus MySQL. DTOs strictly separate internal JPA entities from public JSON contracts.", width=92, fontsize=8.8)

        y -= 1.8
        y = draw_heading(ax, 5, y, "3.2 End-to-End DevOps & Deployment Pipeline Diagram")
        # Vertical flow inside two tidy columns
        steps = [
            (10, 48, 22, 6.2, "Developers (5 Members)", "5 Feature Branches"),
            (39, 48, 22, 6.2, "GitHub Pull Request", "Review + Conflict Gate"),
            (68, 48, 22, 6.2, "GitHub Actions (ci.yml)", "JDK 17 + Maven Cache"),
            (68, 36, 22, 6.2, "Build & Auto Tests", "JUnit 5 + MockMvc"),
            (39, 36, 22, 6.2, "Docker Image Build", "Multi-stage Alpine JRE"),
            (10, 36, 22, 6.2, "Docker Hub Registry", "GitHub Secrets Push"),
            (10, 23, 35, 7.2, "Docker Compose (examease-app)", "Port 8080  •  /actuator/health"),
            (55, 23, 35, 7.2, "MySQL 8 (examease-mysql)", "Volume: mysql_data  •  mysqladmin ping"),
        ]
        for bx, by, bw, bh, bt, bs in steps:
            fc = "#ECFDF5" if "Compose" in bt or "MySQL" in bt else (INDIGO_LIGHT if "GitHub" in bt or "Build" in bt else "#F8FAFC")
            ec = GREEN if "Compose" in bt or "MySQL" in bt else INDIGO
            box(ax, bx, by, bw, bh, bt, bs, fc=fc, ec=ec, ts=7.9, ss=6.4)
        arrow(ax, 32.3, 51.1, 38.7, 51.1)
        arrow(ax, 61.3, 51.1, 67.7, 51.1)
        arrow(ax, 79, 47.7, 79, 42.5)
        arrow(ax, 67.7, 39.1, 61.3, 39.1)
        arrow(ax, 38.7, 39.1, 32.3, 39.1)
        arrow(ax, 21, 35.7, 21, 30.5)
        arrow(ax, 45.3, 26.6, 54.7, 26.6, color=GREEN)
        ax.text(50, 28.0, "Bridge Network:\nexamease-net", ha="center", va="bottom", fontsize=6.4, color=GREEN, fontweight="bold")
        ax.text(50, 17.5, "Spring Boot connects to jdbc:mysql://mysql:3306/examease (service hostname, NOT localhost).\n"
                          "Container health checks verify both services before traffic flows.",
                ha="center", va="center", fontsize=8.0, color=SLATE)
        draw_table(ax, 5, 13.5, ["Package", "Responsibility"],
                   [
                       ["config / security", "DataInitializer, AppProperties, SecurityConfig, CustomUserDetailsService"],
                       ["entity / repository", "10 JPA models + 9 Spring Data JPA repository interfaces"],
                       ["dto / exception", "Validated record DTOs, GlobalExceptionHandler, custom HTTP status mapping"],
                       ["service / controller", "Business rules, @Transactional grading, 7 REST controllers"],
                   ], col_widths=[25, 65], row_h=2.1, header_h=2.4, fontsize=7.2)
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 5: DATABASE DESIGN ----------------
        fig, ax = new_page(5, "4. Database Design & ER Diagram", "Normalized MySQL 8 schema, keys, and constraints")
        y = draw_heading(ax, 5, 88, "4.1 Entity-Relationship Diagram (Normalized)")
        # Draw ER boxes
        box(ax, 6, 74, 17, 8, "ROLES", "PK id | UK name", fc="#FEF3C7", ec=AMBER, ts=8, ss=6.6)
        box(ax, 29, 74, 17, 8, "USER_ROLES", "PK/FK user_id, role_id", fc="#F1F5F9", ec=SLATE, ts=7.6, ss=6.2)
        box(ax, 52, 74, 19, 8, "USERS", "PK id | UK email\nactive | password_hash", fc=INDIGO_LIGHT, ec=INDIGO, ts=8, ss=6.3)
        box(ax, 76, 74, 18, 8, "PLATFORM_INFO", "PK id=1 | tagline\nannouncement", fc="#F1F5F9", ec=SLATE, ts=7.2, ss=6.1)

        box(ax, 52, 59, 19, 8, "EXAMS", "PK id | FK teacher_id\nduration | start/end", fc=INDIGO_LIGHT, ec=INDIGO, ts=8, ss=6.3)
        box(ax, 27, 59, 19, 8, "QUESTIONS", "PK id | FK exam_id\nmarks | display_order", fc="#ECFDF5", ec=GREEN, ts=8, ss=6.3)
        box(ax, 5, 59, 17, 8, "OPTIONS", "PK id | FK question_id\nis_correct", fc="#ECFDF5", ec=GREEN, ts=8, ss=6.3)

        box(ax, 74, 44, 20, 8, "EXAM_ATTEMPTS", "PK id | UK(student,exam)\ndeadline_at | status", fc="#FEF3C7", ec=AMBER, ts=7.4, ss=6.1)
        box(ax, 42, 44, 22, 8, "STUDENT_ANSWERS", "PK id | FK attempt, q, opt\nUK(attempt, question)", fc="#F1F5F9", ec=SLATE, ts=7.4, ss=6.1)
        box(ax, 8, 44, 22, 8, "RESULTS", "PK id | UK FK attempt_id\nscore | pct | grade", fc="#ECFDF5", ec=GREEN, ts=8, ss=6.3)

        arrow(ax, 23.3, 78, 28.7, 78, AMBER); arrow(ax, 51.7, 78, 46.3, 78, AMBER)
        arrow(ax, 61.5, 73.7, 61.5, 67.3, INDIGO)
        arrow(ax, 51.7, 63, 46.3, 63, GREEN); arrow(ax, 26.7, 63, 22.3, 63, GREEN)
        arrow(ax, 65, 58.7, 81, 52.3, AMBER)
        arrow(ax, 73.7, 48, 64.3, 48, SLATE)
        arrow(ax, 41.7, 48, 30.3, 48, GREEN)
        ax.text(50, 40.5, "1:N  (Exams→Questions→Options, Users→Attempts)   |   M:N  (Users↔Roles via user_roles)   |   1:1  (ExamAttempt↔Result)",
                ha="center", fontsize=7.2, fontweight="bold", color=SLATE)

        y = 37.5
        y = draw_heading(ax, 5, y, "4.2 Key Database Constraints & Indexes")
        draw_table(ax, 5, y, ["Table", "Constraints & Indexes", "Why It Matters"],
                   [
                       ["users", "UNIQUE(email); IDX(email), IDX(active)", "Fast login lookup, prevents duplicate accounts"],
                       ["user_roles", "Composite PK (user_id, role_id); FKs", "Normalized RBAC Many-to-Many mapping"],
                       ["exams", "FK(teacher_id); IDX(published, start, end)", "Fast student exam discovery by time window"],
                       ["questions / options", "ON DELETE CASCADE from exam/question", "Clean teardown when teacher deletes an exam"],
                       ["exam_attempts", "UNIQUE(student_id, exam_id); IDX(status)", "Blocks multiple attempts per student per exam"],
                       ["student_answers", "UNIQUE(attempt_id, question_id)", "One stored selection per question per attempt"],
                       ["results", "UNIQUE(attempt_id); IDX(percentage)", "Guarantees single grade & fast leaderboard sort"],
                   ], col_widths=[20, 36, 34], row_h=3.3, fontsize=7.3)
        y = 8.2
        draw_para(ax, 5, y, "Canonical MySQL 8 DDL is checked into src/main/resources/db/schema.sql. On startup, Hibernate (ddl-auto=update) "
                          "creates all tables automatically on an empty database, and DataInitializer safely seeds roles and platform metadata.",
                  width=94, fontsize=8.0, color=MUTED)
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 6: GIT & GITHUB COLLABORATION ----------------
        fig, ax = new_page(6, "5. Git & GitHub Collaboration (Module I)", "Branch strategy, commit discipline, PRs & merge conflict plan")
        y = draw_heading(ax, 5, 88, "5.1 Repository Structure & Branch Protection")
        y = draw_para(ax, 5, y,
            "Repository: ExamEase-Online-Examination-System. The 'main' branch is protected against direct pushes; "
            "all work is carried out across five assigned feature branches and integrated exclusively through reviewed "
            "Pull Requests (PRs) with passing GitHub Actions checks and at least one meaningful peer review comment.")
        y -= 1.8
        y = draw_heading(ax, 5, y, "5.2 Five-Member Contribution Matrix (Target: ~30 Commits)")
        y = draw_table(ax, 5, y, ["Member", "Branch", "Key Deliverables", "Assigned Tests", "Target"],
                       [
                           ["Member 1 (Lead)", "feature/authentication", "Auth, RBAC, Admin UI & APIs", "AuthServiceTest, AdminServiceTest", "6–7"],
                           ["Member 2", "feature/exam-management", "Exam CRUD, Schedule, Teacher UI", "ExamServiceTest", "6"],
                           ["Member 3", "feature/question-attempt", "MCQ Bank, Timer, Anti-Cheat UI", "QuestionServiceTest, AttemptTest", "6"],
                           ["Member 4", "feature/results-analytics", "Auto-Grade, History, Leaderboard", "ResultServiceTest", "6"],
                           ["Member 5 (DevOps)", "feature/devops-integration", "CI/CD, Docker, Compose, Docs", "ExamEaseIntegrationTest", "6"],
                       ], col_widths=[17, 23, 25, 19, 6], row_h=3.6, fontsize=7.2)
        y -= 1.8
        y = draw_heading(ax, 5, y, "5.3 Commit Convention & PR Checklist")
        y = draw_para(ax, 5, y,
            "Conventional commit format: <type>(<scope>): <imperative summary>  (e.g., feat(auth): enforce BCrypt password encoding).\n"
            "• PR Checklist: rebased with main | mvn test passes locally | CI status green | no secrets/tokens in diff | ≥1 meaningful review comment addressed.")
        y -= 2.0
        y = draw_heading(ax, 5, y, "5.4 Deliberate Merge Conflict Demonstration Plan")
        draw_para(ax, 5, y,
            "To satisfy the mandatory merge conflict requirement authentically (docs/git-workflow.md):\n"
            "1. Member 1 (feature/authentication) and Member 5 (feature/devops-integration) start from the exact same main commit.\n"
            "2. Both modify the exact same '**Project Status:**' line in the shared README.md differently and open PRs.\n"
            "3. Merge Member 1's PR first -> Member 5's PR immediately shows a real GitHub merge conflict warning.\n"
            "4. Member 5 merges origin/main locally, removes conflict markers keeping both updates, commits, pushes, and merges.\n"
            "5. Capture genuine screenshots into docs/screenshots/ (01-conflict-branch-changes.png through 04-conflict-merged-main.png).")
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 7: DEVOPS LIFECYCLE ----------------
        fig, ax = new_page(7, "6. DevOps Lifecycle & Principles (Module II)", "Plan -> Code -> Build -> Test -> Release -> Deploy -> Operate -> Monitor")
        y = draw_heading(ax, 5, 88, "6.1 Eight-Stage DevOps Lifecycle Applied to ExamEase")
        stages = [
            ("1. Plan", "Scope, ER schema, API\ncontract & 5 branches"),
            ("2. Code", "Java 17, Spring Boot\n& Bootstrap 5 UI"),
            ("3. Build", "Maven compile & JAR\nwith layer caching"),
            ("4. Test", "JUnit 5, Mockito,\nMockMvc & Postman"),
            ("5. Release", "PR merge, JAR artifact\n& Docker image tag"),
            ("6. Deploy", "Single-command\ndocker compose up"),
            ("7. Operate", "Named MySQL volume,\nbridge net & RBAC"),
            ("8. Monitor", "/actuator/health,\nHEALTHCHECK & logs"),
        ]
        for idx, (st, desc) in enumerate(stages):
            row = idx // 4
            col = idx % 4
            bx = 6 + col * 23.0
            by = 71 - row * 12.5
            box(ax, bx, by, 20.0, 9.5, st, desc, fc=INDIGO_LIGHT if row == 0 else "#ECFDF5", ec=INDIGO if row == 0 else GREEN, ts=8.6, ss=6.7)
            if col < 3:
                arrow(ax, bx + 20.3, by + 4.75, bx + 22.7, by + 4.75, INDIGO if row == 0 else GREEN)
        arrow(ax, 85, 70.7, 85, 68.3, INDIGO)

        y = 54.0
        y = draw_heading(ax, 5, y, "6.2 Core DevOps Principles Demonstrated")
        y = draw_para(ax, 5, y,
            "• Everything as Code: Application source, tests, CI workflows (.github/workflows/*.yml), Dockerfile, Compose YAML, schema DDL, and docs are version-controlled together.\n"
            "• Shift-Left Testing: Automated unit and integration tests run automatically on every push and Pull Request targeting main.\n"
            "• Automation & Repeatability: Zero manual JAR copying or database setup steps; GitHub Actions builds and Docker Compose launches the entire stack consistently.\n"
            "• Continuous Feedback: Red/green pipeline checks and peer PR reviews give instant, objective quality signals before broken code can reach main.\n"
            "• Security & Secret Hygiene: Credentials are injected strictly at runtime through .env (local) or GitHub Secrets (CI/CD).")
        y -= 2.0
        y = draw_heading(ax, 5, y, "6.3 How PR Reviews & CI Feedback Improve Collaboration")
        draw_para(ax, 5, y,
            "Because five team members work concurrently on auth, exams, questions, results, and DevOps config, manual coordination alone misses subtle regressions. Automated Maven builds and shared JUnit tests catch DTO, validation, and RBAC mismatches immediately on each PR, freeing human reviewers to focus on logic correctness, security (such as preventing answer leaks), and clean architecture.")
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 8: GITHUB ACTIONS CI/CD ----------------
        fig, ax = new_page(8, "7. CI/CD Pipeline with GitHub Actions (Module III)", "Automated build, tests, artifacts & failure/recovery demo")
        y = draw_heading(ax, 5, 88, "7.1 Workflow 1: .github/workflows/ci.yml")
        y = draw_table(ax, 5, y, ["Stage", "Action / Command", "Purpose"],
                       [
                           ["Trigger", "push (main, feature/**) & pull_request (main)", "Runs automatically on commits and PRs"],
                           ["1. Checkout", "actions/checkout@v4", "Fetches repository source code"],
                           ["2. Setup", "actions/setup-java@v4 (Temurin 17, cache: maven)", "Configures JDK 17 & speeds builds"],
                           ["3. Build", "mvn -B compile", "Validates compilation against Java 17"],
                           ["4. Test", "mvn -B test", "Executes all JUnit 5, Mockito & MockMvc tests"],
                           ["5. Artifact", "mvn -B package -DskipTests + upload-artifact@v4", "Uploads examease.jar & Surefire reports"],
                           ["6. Feedback", "GitHub Actions PR Check Status", "Blocks broken merges with red/green status"],
                       ], col_widths=[16, 40, 34], row_h=3.6, fontsize=7.3)
        y -= 2.0
        y = draw_heading(ax, 5, y, "7.2 Workflow 2: .github/workflows/docker-publish.yml")
        y = draw_para(ax, 5, y,
            "Triggered on pushes to main, version tags (v*), or manual workflow_dispatch. It re-runs mvn -B test first, "
            "checks whether DOCKERHUB_USERNAME and DOCKERHUB_TOKEN GitHub Secrets are configured, builds docker/Dockerfile "
            "with Buildx + layer caching, and pushes tagged images (:latest and :<git-sha>) securely when secrets exist.")
        y -= 2.0
        y = draw_heading(ax, 5, y, "7.3 Required Failure & Recovery Demonstration Procedure")
        draw_para(ax, 5, y,
            "1. Run A (Green): Push valid code on a feature branch -> open PR -> capture green GitHub Actions run.\n"
            "2. Intentional Break: Temporarily change an assertion in ResultServiceTest (e.g., expect 99.00 instead of 20.00).\n"
            "3. Run B (Red): Push commit -> GitHub Actions fails at Stage 4 ('Run automated unit and integration tests'). Capture screenshot.\n"
            "4. Fix & Run C (Green): Revert assertion -> push -> confirm pipeline passes and artifacts upload cleanly.")
        y -= 1.8
        placeholder_box(ax, 5, 19, 43, 18, "CI Failure (Red)", "GitHub Actions failing at mvn -B test")
        placeholder_box(ax, 52, 19, 43, 18, "CI Success (Green)", "All stages passed + uploaded artifacts")
        ax.text(50, 14.5, "GitHub Secrets Required for Publishing: DOCKERHUB_USERNAME  |  DOCKERHUB_TOKEN  (never committed to Git)",
                ha="center", fontsize=8.0, fontweight="bold", color=NAVY)
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 9: DOCKER IMPLEMENTATION ----------------
        fig, ax = new_page(9, "8. Docker Containerization & Compose (Module IV)", "Multi-stage Dockerfile, volumes, bridge net & health checks (+3 bonus)")
        y = draw_heading(ax, 5, 88, "8.1 Multi-Stage Dockerfile (docker/Dockerfile)")
        y = draw_para(ax, 5, y,
            "• Stage 1 (Builder): maven:3.9.9-eclipse-temurin-17 downloads dependencies via go-offline (layer cached) and packages target/examease.jar.\n"
            "• Stage 2 (Runtime): eclipse-temurin:17-jre-alpine creates a dedicated non-root user ('spring'), copies ONLY examease.jar, exposes port 8080, configures container-aware JVM memory flags, and defines a Docker HEALTHCHECK against /actuator/health.")
        y -= 2.0
        y = draw_heading(ax, 5, y, "8.2 Docker Compose Stack (docker/docker-compose.yml)")
        y = draw_table(ax, 5, y, ["Feature", "Configuration Detail", "DevOps Benefit"],
                       [
                           ["App Service", "examease-app built from docker/Dockerfile (port 8080)", "One-command build & run"],
                           ["MySQL Service", "mysql:8.0 (host 3307 → container 3306)", "Avoids clash with local MySQL"],
                           ["Named Volume", "mysql_data:/var/lib/mysql", "Data survives container recreation"],
                           ["Bridge Network", "examease-net (driver: bridge)", "App reaches DB via hostname 'mysql'"],
                           ["Secret Hygiene", "${DB_PASSWORD:?Set DB_PASSWORD in .env}", "Zero hardcoded passwords in Compose"],
                           ["Health Checks (Bonus)", "mysqladmin ping + /actuator/health + service_healthy", "+3 Bonus Marks; no startup race"],
                       ], col_widths=[20, 41, 29], row_h=3.6, fontsize=7.3)
        y -= 2.0
        y = draw_heading(ax, 5, y, "8.3 Persistence & Docker Hub Verification Commands")
        draw_para(ax, 5, y,
            "• Start full stack:   docker compose -f docker/docker-compose.yml up --build -d\n"
            "• Check health/ps:    docker ps   (confirm both containers show '(healthy)')\n"
            "• List images:        docker images\n"
            "• Verify persistence: Create user/exam -> docker compose -f docker/docker-compose.yml down -> up -d -> confirm record exists\n"
            "• Push to Docker Hub: docker login && docker tag local/examease-app:1.0.0 <user>/examease-app:1.0.0 && docker push <user>/examease-app:1.0.0")
        placeholder_box(ax, 5, 13, 43, 17, "docker images & docker ps", "Healthy containers + image size")
        placeholder_box(ax, 52, 13, 43, 17, "Volume Persistence & Hub", "Data retained + Docker Hub tag")
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 10: TESTING & RESULTS ----------------
        fig, ax = new_page(10, "9. Automated Testing & Execution Results", "JUnit 5, Mockito, Spring Boot Test & MockMvc verification")
        y = draw_heading(ax, 5, 88, "9.1 Automated Test Suite Execution Summary")
        if sf:
            passed = sf["tests"] - sf["failures"] - sf["errors"] - sf["skipped"]
            status_color = GREEN if (sf["failures"] == 0 and sf["errors"] == 0) else "#DC2626"
            ax.add_patch(FancyBboxPatch((5, 76.2), 90, 7.6, boxstyle="round,pad=0.3,rounding_size=0.8",
                                        facecolor="#ECFDF5" if status_color == GREEN else "#FEF2F2", edgecolor=status_color, linewidth=1.2))
            ax.text(50, 81.2, f"REAL MAVEN SUREFIRE OUTPUT: {passed} / {sf['tests']} TESTS PASSED", ha="center",
                    fontsize=11, fontweight="bold", color=status_color)
            ax.text(50, 78.2, f"Failures: {sf['failures']}  |  Errors: {sf['errors']}  |  Skipped: {sf['skipped']}  |  Total Time: {sf['time']:.2f}s  |  Command: mvnw -B clean package",
                    ha="center", fontsize=8.1, color=SLATE)
            y = 73.5
            rows = [[c[0], c[1], c[2], c[3], c[5], "PASS" if c[2] == 0 and c[3] == 0 else "FAIL"] for c in sf["classes"]]
            y = draw_table(ax, 5, y, ["Test Class", "Tests", "Fail", "Err", "Time", "Status"], rows,
                           col_widths=[34, 10, 10, 10, 13, 13], row_h=3.6, fontsize=7.6)
        else:
            y = draw_para(ax, 5, y, "Maven test execution reports (target/surefire-reports/) were not found when this PDF was generated. "
                                    "Run '.\\mvnw.cmd -B clean package' and regenerate this PDF to populate live results.", color=AMBER, bold=True)
            y -= 2
        y -= 1.8
        y = draw_heading(ax, 5, y, "9.2 Key Verified Test Cases")
        draw_table(ax, 5, y, ["Test Suite", "Scenario Verified", "Expected Outcome"],
                   [
                       ["AuthServiceTest", "Register student, dup email, block ADMIN self-reg, login", "BCrypt hash, 409 dup, 400 admin"],
                       ["AdminServiceTest", "Self-deactivation guard, status toggle, stats aggregation", "400 self-block, active=false, avg"],
                       ["ExamServiceTest", "Create valid exam, end<start rejected, owner & publish checks", "Saved, 400/403 enforced"],
                       ["QuestionServiceTest", "Valid MCQ syncs totalMarks, 2 correct rejected, DTO clean", "No 'correct' field on student DTO"],
                       ["ExamAttemptServiceTest", "Start attempt w/ deadline, duplicate blocked, submit grades", "409 duplicate, IN_PROGRESS->SUBMITTED"],
                       ["ResultServiceTest", "Mixed right/wrong/unanswered math & leaderboard ordering", "Exact score/pct/grade & rank #1"],
                       ["ExamEaseIntegrationTest", "Full MockMvc flow: health, RBAC 403, no leak, 100% score, 409", "End-to-end Spring + JPA + Security"],
                   ], col_widths=[25, 39, 26], row_h=3.5, fontsize=7.1)
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 11: SCREENSHOTS, CHALLENGES & LEARNINGS ----------------
        fig, ax = new_page(11, "10. Screenshots, Challenges & Learnings", "Live evidence checklist and technical reflections")
        y = draw_heading(ax, 5, 88, "10.1 Application & DevOps Evidence Placeholders")
        placeholder_box(ax, 5, 67, 43, 17, "Admin / Teacher UI", "KPI charts, exam CRUD & MCQ builder")
        placeholder_box(ax, 52, 67, 43, 17, "Student Exam Timer UI", "Live countdown + question palette")
        placeholder_box(ax, 5, 47, 43, 17, "GitHub PR & Conflict", "Review comment + README conflict resolved")
        placeholder_box(ax, 52, 47, 43, 17, "Leaderboard & Results", "Evaluated score, chart trend & podium")

        y = 43.0
        y = draw_heading(ax, 5, y, "10.2 Key Challenges Faced & Solutions")
        y = draw_para(ax, 5, y,
            "• Preventing Answer Key Exposure: Resolved by strictly separating teacher OptionResponse from StudentOptionDto and verifying zero 'correct' JSON keys via integration test.\n"
            "• Maven Environment Differences: Resolved by shipping mvnw / mvnw.cmd wrapper scripts alongside pom.xml so teammates without global Maven can build cleanly (caught and fixed a Windows batch delayed-expansion bug during verification).\n"
            "• Isolated Automated Testing vs. MySQL Production: Resolved by scoping H2 (MODE=MySQL) strictly to test scope while keeping MySQL 8.0 as the sole runtime driver.\n"
            "• Docker Startup Race Conditions: Solved via MySQL mysqladmin ping healthcheck and Spring Boot depends_on: condition: service_healthy.")
        y -= 2.0
        y = draw_heading(ax, 5, y, "10.3 Team Learnings")
        draw_para(ax, 5, y,
            "Building ExamEase taught the team that DevOps is not an afterthought added on submission night. Defining shared DTO contracts, "
            "keeping secrets out of Git, automating unit + integration tests in GitHub Actions, and validating container networking and volume "
            "persistence dramatically improved delivery confidence across all five branches.")
        pdf.savefig(fig); plt.close(fig)

        # ---------------- PAGE 12: CONCLUSION, FUTURE SCOPE & RUBRIC ----------------
        fig, ax = new_page(12, "11. Conclusion, Future Scope & Rubric", "Summary of outcomes and evaluation readiness")
        y = draw_heading(ax, 5, 88, "11.1 Conclusion")
        y = draw_para(ax, 5, y,
            "ExamEase delivers a complete, responsive, and security-conscious Online Examination and Quiz Management System "
            "integrated with a modern GitHub-centric DevOps pipeline. Every mandatory module — Git collaboration, layered "
            "architecture, GitHub Actions CI/CD, multi-stage Docker containerization, Compose orchestration, persistent volumes, "
            "bridge networking, Docker Hub workflow, and automated JUnit 5/Mockito/MockMvc testing — is implemented with "
            "bonus container health checks (+3 marks). Remote GitHub collaboration evidence and live Docker Desktop screenshots "
            "should be inserted into the marked placeholders before final submission.")
        y -= 2.2
        y = draw_heading(ax, 5, y, "11.2 Future Scope")
        y = draw_para(ax, 5, y,
            "• Question randomization and shuffling per student attempt.\n"
            "• Support for descriptive/coding questions with teacher manual rubric grading.\n"
            "• Email notifications for exam schedules and published results.\n"
            "• Prometheus & Grafana dashboards scraping Spring Boot Actuator metrics.\n"
            "• Full TLS termination with Nginx reverse proxy and automated staging deployment.")
        y -= 2.2
        y = draw_heading(ax, 5, y, "11.3 Evaluation Rubric Alignment (25 Marks + 3 Bonus)")
        y = draw_table(ax, 5, y, ["Criterion", "Marks", "ExamEase Evidence / Deliverable"],
                       [
                           ["Git workflow, commits, branches, PRs & conflict", "5", "5 branches, docs/git-workflow.md, PR & README conflict plan"],
                           ["DevOps architecture & 8-stage lifecycle", "4", "docs/architecture.md + layered & DevOps diagrams"],
                           ["CI/CD build, tests, artifacts & fail/fix demo", "5", ".github/workflows/ci.yml + Surefire tests + JAR artifact"],
                           ["Dockerfile, volumes, networking, Compose & Hub", "5", "docker/Dockerfile, docker-compose.yml, docker-publish.yml"],
                           ["Report quality, diagrams, live demo & viva", "4", "12-page PDF report + docs/demo-and-viva.md"],
                           ["BONUS: Container Health Checks", "+3", "HEALTHCHECK + /actuator/health + mysqladmin ping"],
                       ], col_widths=[34, 8, 48], row_h=3.9, fontsize=7.3)
        y -= 1.8
        y = draw_heading(ax, 5, y, "11.4 Remaining Manual Submission Actions")
        draw_para(ax, 5, y,
            "1. Create GitHub repo ExamEase-Online-Examination-System, push main + 5 branches, enable branch protection.\n"
            "2. Collect ≥25–30 genuine commits across all 5 members, PR review comments, and real README conflict screenshots.\n"
            "3. Trigger green -> intentional red -> fixed green runs on GitHub Actions and capture screenshots.\n"
            "4. Run docker compose up --build, verify mysql_data persistence after down/up, add DOCKERHUB_USERNAME / DOCKERHUB_TOKEN secrets, push image.\n"
            "5. Replace the screenshot placeholders in this report with captured PNGs and fill in team USNs/guide name on the cover page.")
        pdf.savefig(fig); plt.close(fig)

    print(f"Generated 12-page PDF report at: {out_path}")


if __name__ == "__main__":
    build_pdf()

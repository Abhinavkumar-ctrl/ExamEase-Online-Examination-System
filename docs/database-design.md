# ExamEase – Database Design & ER Documentation

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    ROLE ||--o{ USER_ROLES : "assigned"
    USER ||--o{ USER_ROLES : "has"
    USER ||--o{ EXAM : "creates (teacher)"
    EXAM ||--o{ QUESTION : "contains"
    QUESTION ||--o{ OPTION : "offers"
    USER ||--o{ EXAM_ATTEMPT : "attempts (student)"
    EXAM ||--o{ EXAM_ATTEMPT : "attempted in"
    EXAM_ATTEMPT ||--o{ STUDENT_ANSWER : "records"
    QUESTION ||--o{ STUDENT_ANSWER : "answered for"
    OPTION ||--o{ STUDENT_ANSWER : "selected"
    EXAM_ATTEMPT ||--|| RESULT : "evaluated into"

    ROLE {
        bigint id PK
        varchar name UK
    }
    USER {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        boolean active
        datetime created_at
        datetime updated_at
    }
    USER_ROLES {
        bigint user_id PK, FK
        bigint role_id PK, FK
    }
    EXAM {
        bigint id PK
        varchar title
        text description
        text instructions
        int duration_minutes
        datetime start_time
        datetime end_time
        decimal total_marks
        boolean published
        boolean results_visible
        varchar access_code UK
        bigint teacher_id FK
        datetime created_at
        datetime updated_at
    }
    QUESTION {
        bigint id PK
        bigint exam_id FK
        text question_text
        decimal marks
        int display_order
    }
    OPTION {
        bigint id PK
        bigint question_id FK
        varchar option_text
        boolean is_correct
    }
    EXAM_ATTEMPT {
        bigint id PK
        bigint student_id FK
        bigint exam_id FK
        datetime started_at
        datetime deadline_at
        datetime submitted_at
        varchar status
    }
    STUDENT_ANSWER {
        bigint id PK
        bigint attempt_id FK
        bigint question_id FK
        bigint selected_option_id FK
        boolean flagged
    }
    RESULT {
        bigint id PK
        bigint attempt_id UK, FK
        decimal score_obtained
        decimal total_marks
        decimal percentage
        int correct_count
        int wrong_count
        int unanswered_count
        varchar grade
        datetime evaluated_at
    }
    PLATFORM_INFO {
        bigint id PK
        varchar platform_name
        varchar tagline
        varchar support_email
        text announcement
        datetime updated_at
    }
```

## 2. Table Specifications & Constraints

| Table | Primary Key | Foreign Keys | Unique Constraints | Indexes |
|---|---|---|---|---|
| `roles` | `id` | — | `name` (`ROLE_ADMIN`, `ROLE_TEACHER`, `ROLE_STUDENT`) | Unique on `name` |
| `users` | `id` | — | `email` | `idx_users_email`, `idx_users_active` |
| `user_roles` | `(user_id, role_id)` | `user_id → users.id`, `role_id → roles.id` | Composite PK | PK index |
| `exams` | `id` | `teacher_id → users.id` | `access_code` (nullable unique) | `idx_exams_teacher`, `idx_exams_published_window` |
| `questions` | `id` | `exam_id → exams.id` (CASCADE) | — | `idx_questions_exam` |
| `options` | `id` | `question_id → questions.id` (CASCADE) | — | `idx_options_question` |
| `exam_attempts` | `id` | `student_id → users.id`, `exam_id → exams.id` | `uk_attempt_student_exam (student_id, exam_id)` | `idx_attempts_exam`, `idx_attempts_status` |
| `student_answers` | `id` | `attempt_id → exam_attempts.id`, `question_id → questions.id`, `selected_option_id → options.id` | `uk_answer_attempt_question (attempt_id, question_id)` | Unique index |
| `results` | `id` | `attempt_id → exam_attempts.id` (CASCADE) | `attempt_id` (1-to-1) | `idx_results_percentage` |
| `platform_info` | `id` (fixed `1`) | — | PK `1` | PK index |

## 3. Relationship Summary

- **Many-to-Many:** `users` ↔ `roles` via `user_roles`.
- **One-to-Many:** `users (teacher)` → `exams`, `exams` → `questions`, `questions` → `options`, `users (student)` → `exam_attempts`, `exams` → `exam_attempts`, `exam_attempts` → `student_answers`.
- **One-to-One:** `exam_attempts` → `results` (unique constraint prevents duplicate evaluation).

## 4. Reference DDL & Initialization

- Canonical SQL schema: [`src/main/resources/db/schema.sql`](../src/main/resources/db/schema.sql).
- At runtime, Hibernate (`spring.jpa.hibernate.ddl-auto=update`) automatically creates/updates all tables on an empty MySQL 8 database.
- `DataInitializer` automatically seeds the 3 roles (`ROLE_ADMIN`, `ROLE_TEACHER`, `ROLE_STUDENT`) and platform metadata on startup.
- Admin bootstrap occurs safely only when `ADMIN_EMAIL` and `ADMIN_PASSWORD` environment variables are provided.
- Development demo accounts and sample DevOps Quiz are seeded **only** when `APP_SEED_DEMO=true` (`dev` profile).

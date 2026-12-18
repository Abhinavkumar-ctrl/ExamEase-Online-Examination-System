# Git Workflow & Collaboration Guidelines

Repository: `ExamEase-Online-Examination-System`

## 1. Branch Strategy

| Branch | Owner | Purpose |
|---|---|---|
| `main` | Protected (Team Lead reviews) | Always buildable, tested integration branch. **No direct pushes.** |
| `feature/authentication` | Member 1 (Team Lead) | Auth, RBAC, Admin module & unit tests |
| `feature/exam-management` | Member 2 | Exam CRUD, scheduling, availability & unit tests |
| `feature/question-attempt` | Member 3 | MCQ bank, exam timer, submissions & unit tests |
| `feature/results-analytics` | Member 4 | Auto-grading, history, leaderboard & unit tests |
| `feature/devops-integration` | Member 5 | MySQL config, integration tests, CI/CD, Docker, Compose, Hub & docs |

## 2. Commit Message Convention

Target: **≥ 25 meaningful commits** (goal: **~30 commits**, ~6 per member).

Format:
```text
<type>(<scope>): <concise imperative summary>
```
Examples:
- `feat(auth): implement user registration and BCrypt password encoding`
- `feat(exam): add exam scheduling and availability toggle endpoints`
- `fix(attempt): block duplicate submissions on already submitted exam`
- `test(result): add JUnit tests for score and percentage calculation`
- `ci(actions): add GitHub Actions Maven build and test workflow`
- `docker(compose): add MySQL named volume, bridge network, and healthcheck`
- `docs(readme): document local setup and Docker Compose commands`

## 3. Daily Developer Workflow (Each Member)

```bash
# 1. Switch to your assigned branch and sync with latest main
git checkout main
git pull origin main
git checkout feature/<your-branch>
git merge main

# 2. Make small, logical changes and verify tests pass locally
mvn test

# 3. Stage, commit meaningfully, and push to your feature branch
git status
git add <specific-files>
git commit -m "feat(<scope>): describe change"
git push origin feature/<your-branch>
```

## 4. Pull Request (PR) & Code Review Rules

1. Open a PR from your `feature/*` branch targeting `main`.
2. Fill in the PR description: **What changed**, **How it was tested**, **Related endpoints/files**.
3. Wait for GitHub Actions CI (`ci.yml`) to pass (once added in Milestone 5).
4. **At least 1 peer reviewer** must inspect the diff and leave **at least 1 meaningful technical review comment** (e.g., validating edge cases, DTO field safety, or error handling — not just "LGTM").
5. Address any requested changes on the same feature branch, push, and re-verify CI.
6. Merge via **Merge pull request** (keep branch history clear so commits by all 5 members remain visible in `main`).

## 5. GitHub Branch Protection Setup (Member 1 – Team Lead)

On GitHub: **Settings → Branches → Add branch protection rule** for `main`:
- [x] Require a pull request before merging
- [x] Require approvals (at least `1`)
- [x] Require status checks to pass before merging *(enable once `ci.yml` runs in Milestone 5)*
- [x] Do not allow bypassing the above settings *(optional if team wants strict enforcement)*

## 6. Deliberate Merge Conflict Demonstration Plan

> **Important:** Capture genuine screenshots during execution — do not fabricate evidence.

**Participants:** Member 1 (`feature/authentication`) and Member 5 (`feature/devops-integration`)
**Shared File & Line:** `README.md` → the `**Project Status:**` line under `## Project Overview`.

### Step-by-Step Instructions
1. Ensure both branches are up to date with the exact same commit on `main`.
2. **Member 1** edits the `**Project Status:**` line on `feature/authentication`:
   ```markdown
   **Project Status:** Authentication and role-based access control completed (Member 1).
   ```
   Commits (`docs(readme): update project status with auth milestone`) and pushes.
3. **Member 5** edits the **exact same line** on `feature/devops-integration`:
   ```markdown
   **Project Status:** DevOps CI/CD scaffolding and Docker setup in progress (Member 5).
   ```
   Commits (`docs(readme): update project status with devops milestone`) and pushes.
4. Both open Pull Requests into `main`.
   - **Screenshot 1:** Member 1's diff and Member 5's diff modifying the same line.
5. Merge **Member 1's PR** into `main` first.
6. Refresh **Member 5's PR** on GitHub → GitHub displays *"This branch has conflicts that must be resolved."*
   - **Screenshot 2:** GitHub PR showing the merge conflict warning.
7. Member 5 resolves the conflict locally (or via GitHub conflict editor) so **both** updates are preserved:
   ```bash
   git checkout feature/devops-integration
   git fetch origin
   git merge origin/main
   # Edit README.md to remove <<<<<<<, =======, >>>>>>> markers and combine both updates
   git add README.md
   git commit -m "fix(readme): resolve merge conflict preserving auth and devops status"
   git push origin feature/devops-integration
   ```
   - **Screenshot 3:** Conflict markers in editor & final resolved `README.md`.
8. Reviewer approves and merges Member 5's PR into `main`.
   - **Screenshot 4:** Successful merge confirmation and GitHub network graph / commit history.

Save screenshots in `docs/screenshots/` with descriptive names:
- `01-conflict-branch-changes.png`
- `02-conflict-pr-warning.png`
- `03-conflict-resolution-diff.png`
- `04-conflict-merged-main.png`

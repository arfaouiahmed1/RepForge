# Work rules

Follow these steps in order for every task.

## 1. Before you change anything

1. Read the task twice. Write down in one sentence what will be true when you are done.
2. If the task is unclear, or would touch more than the files it names, stop and ask.
3. Find the code first: search with `rg`, then open only the files you need.
4. Create a branch from an up-to-date `main`: `feat/<topic>`, `fix/<topic>`, `docs/<topic>`
   or `chore/<topic>`. Never work on `main`.

## 2. While you work

1. Make the smallest change that does the task. No extra features, no drive-by refactors,
   no renaming things you were not asked to rename.
2. Commit each working step on its own, with a message that follows CONTRIBUTING.md
   (`type(scope): lower-case summary`, at most 72 characters). One purpose per commit.
3. Before each commit run `git status` and `git diff --stat`. Stage files by name. Never
   stage build output, logs, `.env` files, keystores or editor folders.
4. If a check fails, read the error and fix the cause. Do not retry hoping it passes, and
   do not disable the check.
5. If you are stuck after two real attempts, stop and report what you tried.

## 3. Checking your work

CI is the source of truth. A local build is optional; when you do run one, use the commands
in CONTRIBUTING.md.

- Kotlin: `./gradlew spotlessApply` before committing, then the lint and test tasks for the
  modules you touched.
- Python: `cd ml && uv run ruff format && uv run ruff check && uv run pytest`.
- Web: `cd web && npm ci && npm run check`.
- Workflows: keep every action pinned to a full commit SHA with the version in a comment.

## 4. Finishing

1. Add a line under `## [Unreleased]` in CHANGELOG.md for anything a user would notice, written
   for users, not as a commit summary.
2. Push your branch and open a pull request. The title follows the commit format; the body
   says what changed, why, and how it was tested. Add screenshots for visible changes.
3. Wait for CI. Fix anything red.
4. A pull request into `rebuild` may be merged once every check is green. Anything into `main`
   waits for a maintainer. You do not tag or release.

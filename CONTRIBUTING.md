# Contributing

Thanks for helping. This is the rulebook for people and for coding agents; agents also follow
[AGENTS.md](AGENTS.md). The practices here are borrowed from projects that have run open
contribution for years: Now in Android, Signal, NewPipe, Mihon and Home Assistant.

## Before you start

- **Bugs:** open an issue with the steps to reproduce, your RepForge version and your device
  and Android version. Comment on an existing issue only to add new information; do not post
  "+1".
- **Features and bigger changes:** open an issue first and wait for a maintainer to answer.
  A pull request for something nobody agreed to may be closed, however good the code is.
- **Small fixes** (typos, an obvious bug in one file) can go straight to a pull request.
- **Security problems** are not issues; follow [SECURITY.md](SECURITY.md).

## Set up

```sh
git clone https://github.com/arfaouiahmed1/RepForge.git
cd RepForge
git config core.hooksPath .githooks   # checks commit messages; runs gitleaks if installed
```

You do not need a local Android setup: CI builds and tests every pull request. To build
locally you need JDK 21 and the Android SDK (API 37.2); the commands are in the
[README](README.md#build). Open the project in the current stable Android Studio.

## Making a change

1. Branch from an up-to-date `main`: `feat/<topic>`, `fix/<topic>`, `docs/<topic>` or
   `chore/<topic>`.
2. Keep the change small and about one thing. A pull request that mixes a fix, a refactor
   and a feature will be asked to split. Aim for under about 400 changed lines.
3. Follow [docs/architecture.md](docs/architecture.md) for where code goes and
   [DESIGN.md](DESIGN.md) for anything visible.
4. Add or update tests (see below), and a line under `## [Unreleased]` in
   [CHANGELOG.md](CHANGELOG.md) for anything a user would notice.
5. Run the checks you can; CI runs all of them.
6. Open the pull request, fill in the template, and keep the branch up to date by rebasing on
   `main`. Do not merge `main` into it.

`main` is protected: it always builds, history stays linear, and nothing lands without green
checks and a maintainer's review. Small single-purpose pull requests are squash-merged, so
the pull-request title becomes the commit.

## Commits and titles

```
type(scope): short imperative summary
```

- **Types:** `feat`, `fix`, `perf`, `refactor`, `docs`, `test`, `build`, `ci`, `chore`,
  `revert`. **Scope** is the module or area: `designsystem`, `app`, `wear`, `backend`, `ml`,
  `web`, `release`.
- Lower case, imperative ("add", "fix", "drop"), no full stop, at most 72 characters.
- A body only when the reason is not obvious from the diff: what was wrong and why this
  fixes it, wrapped at 72.
- One purpose per commit. A refactor, a fix and a feature are three commits; renames and
  formatting go in their own commit.

`scripts/check-commit-msg.sh` enforces this in the commit hook and on every pull request.

| Bad | Good |
|---|---|
| `Update files` | `feat(app): show the design-system catalog on launch` |
| `fix: various improvements.` | `fix(designsystem): reset press scale after release` |

## Pull requests

The title follows the commit format. The body says what changed, why, and how you tested it
(commands and results, or the CI run). Add before and after screenshots, in light and dark,
for anything visible. Link the issue with `Closes #12`.

Reviews are a conversation: answer comments, push fixes as new commits, and debug your own
red CI. A pull request that goes quiet for a few weeks may be closed; reopen it any time.

## Checks every pull request must pass

| Check | Run locally |
|---|---|
| Kotlin format (ktlint through Spotless) | `./gradlew spotlessCheck`, fix with `spotlessApply` |
| Android Lint, warnings are errors | `./gradlew :app:lintDebug :wear:lintDebug :core:designsystem:lintDebug :core:brand:lintDebug` |
| Unit tests | `./gradlew :core:designsystem:testDebugUnitTest :backend:test` |
| Release builds with R8 | `./gradlew :app:assembleRelease :wear:assembleRelease` |
| Python | `cd ml && uv run ruff check && uv run ruff format --check && uv run pytest` |
| Web | `cd web && npm ci && npm run check` |
| Shell scripts | `shellcheck scripts/*.sh .githooks/*` |
| Secrets, dependency review, CodeQL | CI only |

A flaky check is fixed or removed, never re-run until it passes. Do not disable a check, lint
rule or test to get green; change the code, or explain in the pull request why the rule is
wrong.

## Code

- **Kotlin style:** the [Android Kotlin style guide](https://developer.android.com/kotlin/style-guide),
  enforced by ktlint with the `android_studio` style. The one deliberate difference is a
  120-column limit instead of 100, set in `.editorconfig`. Run `./gradlew spotlessApply`
  before committing.
- **Architecture:** layers, module rules, state handling and data rules are in
  [docs/architecture.md](docs/architecture.md). The short version: the UI reads ViewModel
  state, ViewModels talk to repositories, Room is the source of truth, and nothing in the UI
  touches the database or network directly.
- **Design:** colours, type and shapes come from the design-system tokens, never raw values in
  feature code. Text a user sees goes in string resources.
- **Tests:** new logic comes with a test that checks behaviour. Use fakes, not mocks. Do not
  add a test that only proves a mock was called or that a value is not null.
- **Honest code:** no fake data shown as real, no button that does nothing, no stub that
  returns success, no swallowed exceptions. Unfinished work stays on its branch or is visibly
  marked unfinished.
- **Dependencies:** a new library goes in `gradle/libs.versions.toml`, and the pull request
  says what it is for, its licence, and why existing code is not enough. Prefer open-source
  libraries with active maintenance, and nothing that sends data off the device without a
  discussion first.
- **No secrets and no personal data** in code, logs, screenshots or test fixtures.

## Using AI tools

AI-assisted contributions are welcome under the same rules as any other:

- You are responsible for every line you submit. Read it, run it, and be able to explain it.
- Say in the pull request that AI tools helped, and for what.
- Answer reviewers' questions yourself, in your own words.
- Autonomous agents do not open pull requests or issues on their own. A person reviews and
  submits.
- The project's own agent setup is in [AGENTS.md](AGENTS.md); a maintainer reviews agent
  work like anyone else's.

## Releases

Only maintainers release. The steps are in [docs/releasing.md](docs/releasing.md).

## Licence

By contributing you agree that your work is licensed under the
[Apache License 2.0](LICENSE), the same as the project.

# Contributing

Thanks for helping. This page is the rulebook for people and agents alike; agents also
follow [AGENTS.md](AGENTS.md).

## Set up

```sh
git clone https://github.com/arfaouiahmed1/RepForge.git
cd RepForge
git config core.hooksPath .githooks   # commit-message check, and gitleaks if installed
```

A local build is optional (see the README); CI builds and tests every pull request.

## Branches

- `main` is always releasable. It is protected: changes land only through pull requests
  with green checks, and history stays linear.
- One short-lived branch per change: `feat/<topic>`, `fix/<topic>`, `docs/<topic>`,
  `chore/<topic>`. Rebase on `main` to resolve conflicts; do not merge `main` in.
- Small single-purpose pull requests are squash-merged, so the PR title becomes the commit.
  A clean multi-commit branch can be rebase-merged instead.

## Commits

```
type(scope): short imperative summary
```

- Types: `feat`, `fix`, `perf`, `refactor`, `docs`, `test`, `build`, `ci`, `chore`,
  `revert`. The scope is the module or area: `designsystem`, `app`, `wear`, `backend`,
  `ml`, `web`, `release`.
- Summary in lower case, imperative ("add", "fix", "drop"), no full stop, at most 72
  characters.
- Add a body only when the reason is not obvious from the diff: what was wrong and why this
  fixes it, wrapped at 72.
- Keep one purpose per commit. A refactor, a fix and a feature are three commits; renames and
  formatting go in their own. Aim for under about 400 changed lines.
- No AI attribution trailers.

`scripts/check-commit-msg.sh` enforces the format in the commit hook and on every pull request.

| Bad | Good |
|---|---|
| `Update files` | `feat(app): show the design-system catalog on launch` |
| `fix: various improvements.` | `fix(designsystem): reset press scale after release` |

## Checks every pull request must pass

| Check | Run locally |
|---|---|
| Kotlin format (ktlint through Spotless) | `./gradlew spotlessCheck` (fix with `spotlessApply`) |
| Android Lint, warnings are errors | `./gradlew :app:lintDebug :wear:lintDebug` |
| Unit tests | `./gradlew :core:designsystem:testDebugUnitTest :backend:test` |
| Release builds with R8 | `./gradlew :app:assembleRelease :wear:assembleRelease` |
| Python | `cd ml && uv run ruff check && uv run pytest` |
| Web | `cd web && npm ci && npm run check` |
| Secrets, dependencies, CodeQL | CI only |

A flaky check is fixed or removed, never re-run until green.

## Pull requests

The title follows the commit format. The body says what changed, why, and how you tested
it; add screenshots for anything visible and link the issue (`Closes #12`). Keep it to a few
plain sentences.

## Code

- Follow [DESIGN.md](DESIGN.md) for anything visible: colours, type and shapes come from
  the design-system tokens, never raw values in feature code.
- User-facing text goes in string resources.
- No fake data shipped as real, no stubs that pretend to work, no swallowed exceptions.
  Unfinished work either stays on its branch or is hidden and says so.
- No hard-coded secrets, device names, user paths or magic numbers; configuration lives in
  one place (`gradle/libs.versions.toml`, `VERSION`, environment variables).
- Tests check behaviour, not that a mock was called.

## Releases

Only maintainers release. The steps are in [docs/releasing.md](docs/releasing.md).

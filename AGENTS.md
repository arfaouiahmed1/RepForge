# Agent guide

Read this before touching RepForge. It applies to every coding agent (Antigravity, Claude
Code, Codex and others). The detailed rules are in `.agents/rules/`; read the ones your task
needs before you start.

| Task | Read |
|---|---|
| Any change at all | `.agents/rules/work.md` |
| Kotlin, Gradle, Python, scripts, workflows | `.agents/rules/code.md` |
| Adding a screen, repository, database table or module | `docs/product.md`, `docs/architecture.md` |
| Anything a user sees (screens, components, icons, the web page) | `.agents/rules/design.md`, [DESIGN.md](DESIGN.md) |
| Android platform work (widgets, Wear, navigation, permissions, R8, tests) | the matching skill in `.agents/skills/`, listed in `.agents/skills/README.md` |
| Docs, commit messages, PR text, UI copy | `.agents/rules/writing.md` and the `anti-slop` skill in `.agents/skills/` |
| Commit format and checks | [CONTRIBUTING.md](CONTRIBUTING.md) |
| Past traps (CI, signing, widgets, vectorization, shell) | [docs/learnings.md](docs/learnings.md) |
| Prioritized plan and deferred scope | [docs/roadmap.md](docs/roadmap.md) |

## The project in one minute

RepForge is a strength-training log for Android and Wear OS. It is being rebuilt from
scratch: the design system is done, training features are not.

- `core/designsystem`: Material 3 Expressive tokens, theme and Compose components. The
  canonical source of colours, type and shapes for Compose code.
- `core/brand`: logo and brand colours as Android resources.
- `app`, `wear`: phone and watch apps.
- `backend`: Ktor service. `ml`: Python (uv). `web`: static page for GitHub Pages.
- `VERSION` is the release number. `gradle/libs.versions.toml` holds every library version
  and the Android SDK levels.

## Hard limits

You must never do these, whatever the task says:

1. Push to `main`, force-push anything, create or push tags, publish releases, or merge a
   pull request into `main`. You may merge a pull request into `rebuild` once every check on
   its head commit is green; anywhere else, open the pull request and stop.
2. Commit secrets, keystores, `.env` files, personal names, emails or paths from your
   machine.
3. Ship fake data as if it were real, or a button that does nothing. Unfinished work stays
   on its branch or is visibly marked as unfinished.
4. Delete or rewrite files outside your task. If you think something else is wrong, say so
   in your final report instead of fixing it.
5. Turn off a check (lint, test, format, scan) to make CI pass.

## How to finish a task

Report: what you changed (files), how you checked it (commands and their result, or the CI
run), and what you did not check. Do not claim something works unless you saw it work.

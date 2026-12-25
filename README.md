# RepForge

[![CI](https://github.com/arfaouiahmed1/RepForge/actions/workflows/ci.yml/badge.svg)](https://github.com/arfaouiahmed1/RepForge/actions/workflows/ci.yml)
[![Licence: Apache-2.0](https://img.shields.io/badge/licence-Apache--2.0-0B4A36)](LICENSE)

A strength-training log for Android and Wear OS, aimed at logging a set in one tap and
tracking estimated one-rep max over time.

**Status: being rebuilt from scratch.** The phone app can set up your gym and take you through
a workout: load, lift, rest, save. Statistics, plan editing, food and the watch app are not
built; [docs/product.md](docs/product.md) has the plan. There is no public release yet.

## What is here

| Path | What it is | Checked in CI by |
|---|---|---|
| `core` | Design system ([DESIGN.md](DESIGN.md)), equipment drawings, training maths, database, sound | ktlint, Android Lint, unit tests |
| `feature` | The phone app's screens | ktlint, Android Lint, unit tests |
| `app` | Android phone app | Lint, debug and R8 release builds |
| `wear` | Wear OS app | Lint, debug and R8 release builds |
| `backend` | Ktor service, shipped as a container image | Tests, image smoke test |
| `ml` | Python workspace for training on-device models | ruff, pytest |
| `web` | Static project page, deployed to GitHub Pages | html-validate |

Supported: Android 9 (API 28) and newer on phones, Wear OS 3 (API 30) and newer on watches.

## Build

You do not need a local setup to contribute: every pull request is built and tested by
GitHub Actions. To build on your own machine you need JDK 21 and the Android SDK
(API 37.2), then:

```sh
./gradlew :app:assembleDebug          # phone APK in app/build/outputs/apk/debug
./gradlew test                        # all Kotlin tests
cd ml && uv run pytest                # Python, with uv installed
```

## Releases

Releases are cut by pushing a `vX.Y.Z` tag that matches [`VERSION`](VERSION). CI then
runs the Android and backend tests, builds signed phone and watch apps, writes `SHA256SUMS` with build
provenance, pushes the backend image to GHCR and publishes the GitHub release with the
matching [CHANGELOG](CHANGELOG.md) section. See [docs/releasing.md](docs/releasing.md).

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) for branches, commits and checks, and
[docs/architecture.md](docs/architecture.md) for how the code is organised. AI
coding agents start at [AGENTS.md](AGENTS.md). Report security problems as described in
[SECURITY.md](SECURITY.md).

## Licence

Apache License 2.0, see [LICENSE](LICENSE). Google Sans Flex is under the SIL Open Font
License 1.1, see [NOTICE](NOTICE).

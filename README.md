# RepForge

[![CI](https://github.com/arfaouiahmed1/RepForge/actions/workflows/ci.yml/badge.svg)](https://github.com/arfaouiahmed1/RepForge/actions/workflows/ci.yml)
[![Licence: Apache-2.0](https://img.shields.io/badge/licence-Apache--2.0-9C2A00)](LICENSE)

A strength-training log for Android and Wear OS, aimed at logging a set in one tap and
tracking estimated one-rep max over time.

**Status: being rebuilt from scratch.** The design system is done; none of the training
features are. There is no public release yet, and the app currently opens on a catalog of its
own components. Screenshots arrive with the first release.

## What is here

| Path | What it is | Checked in CI by |
|---|---|---|
| `core/designsystem` | Material 3 Expressive tokens, theme and Compose components ([DESIGN.md](DESIGN.md)) | ktlint, Android Lint, unit tests |
| `core/brand` | Logo and brand colours as Android resources | Android Lint |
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
./gradlew :core:designsystem:testDebugUnitTest :backend:test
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

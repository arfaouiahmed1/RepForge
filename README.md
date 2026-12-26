# RepForge

![RepForge hero banner showing Today, plate loading, orange Lift room and blue Rest room](docs/media/hero.png)

[![CI](https://github.com/arfaouiahmed1/RepForge/actions/workflows/ci.yml/badge.svg)](https://github.com/arfaouiahmed1/RepForge/actions/workflows/ci.yml)
[![Pre-release](https://img.shields.io/github/v/release/arfaouiahmed1/RepForge?include_prereleases&label=pre-release&color=0B4A36)](https://github.com/arfaouiahmed1/RepForge/releases/tag/v0.5.0-rc.1)
[![Licence: Apache-2.0](https://img.shields.io/badge/licence-Apache--2.0-0B4A36)](LICENSE)

An offline-first strength-training and food log for Android and Wear OS. Load plates straight
onto the bar, lift in the orange room, rest in the blue room, and keep every record on your
phone with no account.

**Download:** [v0.5.0-rc.1 pre-release (signed phone & watch APKs)](https://github.com/arfaouiahmed1/RepForge/releases/tag/v0.5.0-rc.1)
(Release `0.6.0` is prepared in [`VERSION`](VERSION) and [`CHANGELOG.md`](CHANGELOG.md).)

## Walkthrough

![Animated RepForge walkthrough: Today, plate loading, orange lift room, blue rest room and dark analytics](docs/media/repforge-demo.gif)

[Watch or download the full HD MP4 (1280×720, 17 s)](docs/media/repforge-demo.mp4)

## Screenshots

![Light theme workout flow: Today, Load, Lift and Rest](docs/media/workout-flow.png)

![Dark theme features: Exercise and muscle map, Food diary, Stats and You](docs/media/features-dark.png)

## What works today

- **Equipment-first workouts:** load barbells plate by plate, adjust dumbbells, or move a cable
  stack pin, with matching metal sounds and haptics. Supports warm-up, working, drop and failure
  sets, set editing with undo, extra sets and unplanned workouts.
- **Persistent sessions and notifications:** the active workout and rest timer live on disk so
  they survive process death. Rest alerts and workout buttons (`Done`, `+15 s`, `Skip`) run
  directly from the notification.
- **Training plans and library:** weekday or rotating plans, rep and RIR ranges, rest ranges,
  custom exercises, front-and-back muscle maps, and 10 starter lifts with editorial vector art.
- **Stats and profile:** estimated one-rep max (including effort-adjusted max and rep-max
  table), strength and body-weight trend forecasts, plateau detection, 20-week training grid,
  weekly sets per muscle and past-workout calendar.
- **Offline food diary:** built-in USDA FoodData Central search, calories-first daily target
  with linked macro bar, grams or servings, barcode scanning (CameraX + ZXing), Open Food Facts
  lookup for unknown barcodes, and food stats.
- **Customisation and widgets:** six colour palettes (including Material Wallpaper), five
  canvas backgrounds, variable font width (`Google Sans Flex`), four app icons, and two Glance
  home-screen widgets (`Today` and `Training days`).
- **Local data and integrations:** JSON backup/restore, CSV export, Strong and Hevy CSV import
  in Settings, and optional Health Connect workout writing (off by default).
- **Wear OS companion:** logs sets and rests on the wrist, with tile and complication.

## What is not ready yet

- Pre-releases have been tested in emulators and unit tests, not yet across a month of real
  gym use on physical phones and watches.
- Live GPS run/walk tracking, altitude logging, Health Connect reads, a 60–80 lift catalogue
  database, and a local context assistant are planned for later phases in
  [docs/roadmap.md](docs/roadmap.md).
- `ml/` holds baseline Epley and Brzycki formulas only; there is no trained on-device model yet.
- `backend/` is a skeleton Ktor service for optional future sync.

## How RepForge compares

| Area | RepForge | Hevy / Strong | MacroFactor |
|---|---|---|---|
| Account required | No (local only) | Yes (Strong optional) | Yes (subscription) |
| Price | Free, Apache-2.0 | Freemium / paid | Paid subscription |
| Offline food diary | Built in (USDA) | No | Best-in-class |
| Exercise catalogue | 10 starter + custom | Hundreds | N/A |
| Cross-device sync & social | Not built | Mature | Cloud sync |
| Adaptive TDEE coaching | Planned | No | Mature |

Hevy, Strong and MacroFactor are far more mature on catalogue size, cloud sync and years of
field testing. RepForge exists for lifters who want one free, local-only app with no account
and direct plate/stack controls.

## Install and verify

Download `RepForge-<version>.apk` (phone, Android 9 / API 28+) or `RepForge-Wear-<version>.apk`
(Wear OS 3 / API 30+) plus `SHA256SUMS` from the
[Releases page](https://github.com/arfaouiahmed1/RepForge/releases):

```sh
sha256sum -c --ignore-missing SHA256SUMS
gh attestation verify RepForge-0.5.0-rc.1.apk --repo arfaouiahmed1/RepForge
```

Back up your log from Settings before upgrading pre-releases.

## Privacy and permissions

All logs live in local Room databases (`user.db`, `foods.db`, `off_cache.db`) and DataStore on
your device. There are no accounts, ads or analytics SDKs. The network is used only when you
look up a barcode or run an online food search. See [SECURITY.md](SECURITY.md) for the exact
list of declared Android permissions and how to report vulnerabilities.

## Repository layout

| Path | What it is | Checked in CI by |
|---|---|---|
| `core` | Design system ([DESIGN.md](DESIGN.md)), equipment, training maths, database, food, health, sound | ktlint, Android Lint, unit tests |
| `feature` | Phone app screens | ktlint, Android Lint, unit tests |
| `app` | Android phone app | Lint, debug and R8 release builds |
| `wear` | Wear OS app | Lint, debug and R8 release builds |
| `backend` | Skeleton Ktor service | Tests, container smoke test |
| `ml` | Python workspace (baseline e1RM formulas) | ruff, pytest |
| `web` | Static GitHub Pages site | html-validate |

## Build

GitHub Actions builds and tests every pull request. To build locally you need JDK 21 and the
Android SDK (API 37.2):

```sh
./gradlew :app:assembleDebug          # phone APK
./gradlew test                        # Kotlin unit tests
cd ml && uv run pytest                # Python checks
```

Releases are built by `.github/workflows/release.yml` when a maintainer pushes a `vX.Y.Z` or
`vX.Y.Z-rc.N` tag matching [`VERSION`](VERSION). See [docs/releasing.md](docs/releasing.md).

## Docs and contributing

- [docs/roadmap.md](docs/roadmap.md) — phased plan toward `1.0`
- [docs/product.md](docs/product.md) and [docs/architecture.md](docs/architecture.md)
- [docs/learnings.md](docs/learnings.md) — Android, CI and asset pitfalls
- [CONTRIBUTING.md](CONTRIBUTING.md) and [AGENTS.md](AGENTS.md)

## Licence

Apache License 2.0 ([LICENSE](LICENSE)). Google Sans Flex is under SIL Open Font License 1.1
([NOTICE](NOTICE)).

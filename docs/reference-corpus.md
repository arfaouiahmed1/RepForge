# Design & Product Engineering Reference Corpus

Curated external references studied read-only (metadata, source screenshots, releases and GitHub
issue/PR discussions) to inform RepForge's onboarding, workout flow, accessibility, adaptive
testing and release hygiene.

**Clean-room & licence rule:** Five of the seven references below are licensed under **GPL-3.0**,
while RepForge is **Apache-2.0**. No code, vector/bitmap artwork, exercise datasets or strings may
be copied from GPL-3.0 repositories. Only high-level interaction patterns, UX failure lessons and
product ergonomics are adapted into RepForge's own [DESIGN.md](../DESIGN.md) ("Forge", Material 3
Expressive) design language. Only `android/nowinandroid` is Apache-2.0.

---

## 1. Verified Reference Inventory & Direct Source Screenshot Paths

| Reference | Licence | Verified direct screenshot / reference paths | Why studied |
|---|---|---|---|
| **[MetrolistGroup/Metrolist](https://github.com/MetrolistGroup/Metrolist)** | `GPL-3.0` | `fastlane/metadata/android/en-US/images/phoneScreenshots/android-1.png` .. `android-6.png`; `fastlane/metadata/android/en-US/images/Screenshots/desktop-1.png` .. `desktop-3.png` | Material 3 Expressive motion, predictive back, persistent active mini-bar continuity, curated release highlights |
| **[LibreFitOrg/LibreFit](https://github.com/LibreFitOrg/LibreFit)** | `GPL-3.0` | `fastlane/metadata/android/en-US/images/phoneScreenshots/1.png` .. `5.png`; `fastlane/metadata/android/en-US/images/featureGraphic.png` | Offline-first M3 Expressive workout logger, welcome screen, equipment/muscle filtering, routine templates, progress charts |
| **[Emanuel5014/Trainable](https://github.com/Emanuel5014/Trainable)** | `GPL-3.0` | `SCREENS/dashboard.png`, `SCREENS/workout.png`, `SCREENS/routines.png`, `SCREENS/routine_detail.png`, `SCREENS/program.png`, `SCREENS/exercise.png`, `SCREENS/history.png`, `SCREENS/analytics.png` | Simple default dashboard, opt-in advanced programming, workout panel + rest timer, local backup, clear pre-release data warnings |
| **[stslex/Workeeper](https://github.com/stslex/Workeeper)** | `GPL-3.0` | `fastlane/metadata/android/en-US/images/phoneScreenshots/1_en-US.jpg` .. `6_en-US.jpg`; `fastlane/metadata-wear/android/en-US/images/wearScreenshots/1_en-US.png` .. `4_en-US.png`; `documentation/wear-emulator-acceptance/reports/2026-09-27-style-mvi/screens/` | Compose navigation & predictive back hardening, atomic live-workout state writes, before/after emulator acceptance reports |
| **[android/nowinandroid](https://github.com/android/nowinandroid)** | `Apache-2.0` | `app/src/testDemo/screenshots/{compact,medium,expanded}Width_{compact,medium,expanded}Height_showsNavigation{Bar,Rail}.png`; `app/src/testDemo/kotlin/.../NiaAppScreenSizesScreenshotTests.kt`; `SnackbarInsetsScreenshotTests.kt`; `benchmarks/.../StartupBenchmark.kt`; `.github/workflows/NightlyBaselineProfiles.yaml` | Official Google reference for Navigation 3, 3x3 `WindowSizeClass` screenshot testing, snackbar inset verification, Baseline Profiles and startup benchmarking |
| **[nyas1/Material-You-app-list](https://github.com/nyas1/Material-You-app-list)** | Unspecified (curated list) | Curated `MD3E` / `MDY` entries: Workout (`LibreFit`, `hōtter`, `Just Another Workout Timer`), Health (`Caffeine Health`, `Table Habit`), Clocks/Timers (`Clock Master`, `Fossify Clock`, `Workout Timer`), Media (`Metrolist`) | Landscape benchmark of community MD3E typography, timer legibility, and expressive non-fitness ergonomics |
| **[realidkroo/mochy-music](https://github.com/realidkroo/mochy-music)** | `GPL-3.0` | [Releases](https://github.com/realidkroo/mochy-music/releases) (`mochy-10.6.7`, `mochy-10.5.0`) | Hybrid release notes (short human `What's changed` bullets above auto-generated PR history + New Contributors) and Compose touch/contrast regression lessons |

---

## 2. Recurring UX Complaints & Regressions Found in Issues/PRs

Lessons drawn from real user bug reports and discussions (not README claims):

| Source & Issue / PR | Real user problem or regression | How RepForge avoids or addresses it |
|---|---|---|
| **Metrolist `#1741` (47 comments), `#1512` (22), `#1745` (21)** | Expanding/collapsing the mini-player caused visible jank; 120 Hz refresh-rate animation glitches | Defer active-pill / sheet animations to draw/graphics phase (`graphicsLayer`), avoid recomposition during drag/expand, and benchmark `FrameTimingMetric` at 120 Hz (Stage `0.8`). |
| **Metrolist `#2556` (196), `#2755` (106), `#3910` (28)** | Major release waves triggered crash/playback megathreads | Keep `1.0` a long-horizon milestone gated on `0.9` multi-device physical beta and R8 smoke tests across API 28–36. |
| **LibreFit `#29` (30 comments — #1 issue)** | Users strongly rejected uncanny/inconsistent AI exercise images | Directly validates RepForge's `F2` gate: never map unrelated movements to substitute figures; use honest `EquipmentThumbnail` fallback until authentic vector poses exist. |
| **LibreFit `#12` (16), `#204`, `#206`, `#203`, `#200`** | Slow load/rep input; accidental swipe-to-delete during workouts; missed rest timers when phone is on silent with headphones; missing exercise name aliases; list flicker when toggling filters | Preserve RepForge's direct equipment loading + confirm/undo (no unprotected swipe-delete); add >=48 dp plate-removal alternative (`F12`); test headphone rest-alert routing in Stage `0.9`; consider search/CSV exercise aliases; verify zero flicker on Library filter toggles. |
| **Trainable `#67`, `#78`, `#75`, `#74`, `#69`** | Users asked for persistent per-exercise setup notes (seat height, pin hole, grip) across sessions, 1-tap repeat/unplanned workouts, and hit bugs where editing broke routine links or month boundaries shifted history dates | Surface last session's lift note on `Load` (sticky setup context); expose quick unplanned workout on `Today` even when a plan exists; add month-boundary & UTC-offset tests in `HistoryViewModelTest`. |
| **Workeeper `#238` (96 comments), `v.1.53.1`** | Enabling predictive back exposed hidden transition/state glitches; concurrent watch/phone writes needed compare-and-set serialization | Explicitly test predictive back on every flow (`Welcome -> Setup`, `Today -> Session`, `Library -> ExerciseDetails`); add write-error surfacing (`DB-1`) on top of existing `SessionViewModel`/`SessionControl` mutexes. |
| **Mochy Music PR `#743`, `#204` (9 comments), `#182` (9)** | Full-width `pointerInput` accidentally blocked taps on tabs/mini-player; light imagery made player text unreadable; scrolling lyrics lagged | Audit `MomentOverlay` (`pointerInput`) and `FloatingTabs` hit-testing; keep `ColorContrastTest` >=4.5:1 and eliminate raw `Color.White` (`TOK-1`). |

---

## 3. Comparative Feature & Interaction Matrix

| Dimension | Best external pattern | Why it matters | RepForge-specific adaptation (Forge M3E) |
|---|---|---|---|
| **First-run onboarding** | LibreFit `v0.5.0` Welcome + routine templates (`#162`); Trainable simple default dashboard with opt-in advanced controls | New lifters abandon dense 14-control forms before lifting; returning lifters need immediate restore/import | 3-step Forge flow (`Goal/Days/Units` -> `Gym Preset` + fine-tune sheet -> `Matched Starter Plan`), plus `Restore / Import CSV` and `Use standard gym` on `Welcome` (see [onboarding-and-main-journey.md](onboarding-and-main-journey.md)) |
| **Active-session continuity** | Metrolist persistent mini-player across tabs | Leaving a workout to check `Food`, `Stats`, or `You` should never lose sight of an active set or running rest countdown | Compact Forge **Active-Workout Pill** docked above `FloatingTabs` / bottom of `WideNavigationRail`, tinted orange (Lift) or blue (Rest) with live tabular countdown; 1 tap returns to `Session` |
| **Sticky lift setup notes** | Trainable `#67` persistent exercise setup info (seat height, angles, grip) | Lifters re-check machine/bench setup every week; per-workout notes disappear once the session ends | Keep existing per-lift note in `Load`, and display the most recent non-empty note from past sessions as a quiet one-line cue right under the lift header (editable/updatable in place) |
| **Adaptive & inset verification** | Now in Android `NiaAppScreenSizesScreenshotTests` + `SnackbarInsetsScreenshotTests` + `StartupBenchmark` | Catches tab/rail clipping, snackbar/UndoBar collisions and startup jank before release | Add compact/medium/expanded x height screenshot matrix and `UndoBar`/`FloatingTabs` inset checks in Stage `0.7`–`0.8`, plus Macrobenchmark + Baseline Profiles |
| **Release notes & communication** | Mochy Music curated `What's changed` + auto PR list; Trainable `v4.0.0-beta3` data-safety callout; Metrolist `Highlights` | Gives users plain-language highlights at the top and maintainers full auditable PR/contributor provenance below | Extend `release.yml` (Stage `0.9`+) to prepend the curated `CHANGELOG.md` section above `--generate-notes` PR history, gated strictly on passing CI, R8 smoke, `SHA256SUMS` and provenance attestation |

---

## 4. Ranked Ideas for RepForge's Onboarding & Workout Flow (Top 5)

Ranked by user impact per unit of risk while strictly preserving `DESIGN.md`:

1. **Preset-First 3-Step Onboarding + Matched Starter Plan (`Phase 1` — Highest impact)**
   - Replace the 14-control `GymScreen` wall on first launch with `Goal/Days/Units` -> `Gym Preset` (`Commercial` / `Home barbell` / `Dumbbells only` + expandable plate fine-tune) -> `Matched Starter Plan Preview`, and add `Restore backup / Import CSV` + `Use standard gym` on `Welcome`. Fixes the `TodayViewModel` `daysPerWeek` mismatch and prevents assigning equipment the lifter does not own.
2. **Active-Workout Pill Across Secondary Tabs (`Phase 2` — High daily utility)**
   - Inspired by Metrolist's persistent mini-bar, adapted into Forge's Three Rooms colour language: whenever `workouts.active != null` and the lifter opens `Food`, `Stats`, or `You`, show a slim 48 dp+ pill above `FloatingTabs` displaying lift name + live rest countdown (blue) or active set (orange), tapping straight back into `Session`. Keep animations in draw/graphics phase to avoid Metrolist `#1741` jank.
3. **Carry Over Last Setup Note on `Load` (`Phase 2` — High gym ergonomics, tiny schema cost)**
   - Inspired by Trainable `#67`: without adding any Room migration, read the newest non-empty `WorkoutLift.note` for the current `exercise.id` from `history` and show it subtly in `Load` (e.g., `"Last setup: Seat 4, narrow grip"`) when the current lift's note is still blank. Zero visual clutter, immediate weekly value.
4. **Accessible Plate Removal + Safe Non-Gesture Set Actions (`Phase 3` — Reliability & a11y)**
   - Informed by LibreFit `#12` (fast load input), `#204` (accidental delete gestures) and RepForge `F12`: keep direct plate-tray loading and confirm/undo protection, and add a >=48 dp "Remove last plate" / plate-list control alongside direct disc taps so light 1.25 kg / 2.5 lb discs never trap thumbs or TalkBack users.
5. **Exercise Search & CSV Aliases + Headphone Rest-Alert Check (`Phase 3` / Stage `0.9`)**
   - Informed by LibreFit `#203` (alternative exercise names) and `#206` (silent phone with headphones): maintain a clean alias map for common gym synonyms (e.g., `OHP`, `RDL`, `Bench`, `Squat`) benefiting both `Library` search and Strong/Hevy CSV matching, and explicitly test headphone audio routing on physical devices during Stage `0.9`.

---

## 5. Proposed Quality-Gated Release Notes Workflow (Stage 0.9 / 1.0)

Inspired by `mochy-music`'s clean hybrid release notes and `Trainable`'s honest pre-release data
warnings, adapted to RepForge's existing `.github/workflows/release.yml`:

1. **Automated gate (must all be green before tag creation):** `ci.yml` (format, lint, all unit tests,
   debug & R8 release builds, backend, ml, web, shellcheck, gitleaks, dependency-review),
   `compatibility.yml` (API 28/31/34/36 R8 smoke), CodeQL, and Stage `0.8` instrumented tests.
2. **Human release gate:** Maintainer verifies physical-device checklist, bumps `VERSION`, writes
   plain-language user bullets under `## [X.Y.Z]` in `CHANGELOG.md` (with a clear data/backup notice
   for any `0.x-rc` pre-release), and pushes an annotated tag `vX.Y.Z`.
3. **Hybrid GitHub Release body (in `release.yml`):**
   - Top section: exact extracted `CHANGELOG.md` section (curated, user-facing, jargon-free).
   - Middle section: SHA-256 verification command and signed APK/AAB + `SHA256SUMS` + provenance
     attestation links.
   - Bottom section: collapsible `<details><summary>Pull requests & contributors</summary>` populated
     via GitHub's `--generate-notes` API between the previous tag and the new tag.

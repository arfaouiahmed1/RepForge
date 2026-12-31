# Roadmap: 0.x to 1.0

`1.0.0` is a long-horizon product and reliability milestone, not a near-term deadline. RepForge is
currently an unverified `0.6.x` pre-release: core training, stats, food, widget and watch code
exist in the repository, but known data-integrity bugs, unverified runtime paths, art mismatches,
accessibility gaps, missing performance baselines and zero physical-device verification keep it far
from `1.0`.

No version is released until every automated and manual gate for that stage passes with recorded
evidence.

---

## 1. Current State (Source-Verified Baseline)

Baseline verified against `rebuild` (`c1b3493`), open PR #24 (`feat/catalogue-art-and-poses` at
`3dabd65`, 20/20 CI checks green), and local unpushed reliability branches.

### A. Shipped in Source

| Area | Implemented scope | Verification state |
|---|---|---|
| **Onboarding & gym setup** | `WelcomeScreen`, `GymScreen` (`feature/setup`): units (kg/lb), bar, plates, dumbbells, cable stack + add-on, body weight, training goal, weekly target | Unit tests (`GymUiStateTest`); emulator screenshot walk; unverified on real devices |
| **Plan & library** | `TrainScreen`, `LibraryScreen`, `ExerciseScreen`: add/edit/remove days, reorder/remove lifts with undo, search/filter 72 lifts, custom exercises, front/back muscle map, 3 cues per lift | Unit tests (`TrainViewModelTest`, `LibraryViewModelTest`); unverified on real devices |
| **Workout logger ("Three Rooms")** | `SessionScreen`, `SessionControl`: Load / Lift / Rest rooms, warm-up/working/drop/failure sets, drop sets, set edit/remove/undo, unplanned workouts, live-session persistence in Room, double-log guard, rest alerts, Android 16 `ProgressStyle` and Android 17 `MetricStyle` notifications | Unit tests (`SessionViewModelTest`, `LiveSessionRepositoryTest`); Doze/screen-off and Live Updates unverified on hardware |
| **Stats, history & profile** | `StatsScreen`, `HistoryScreen`, `YouScreen`: Epley 1RM (1–15 reps, rough >10), rep-max table, effort-adjusted max, plateau check, body-weight forecast, training grid, weekly sets per muscle | Unit tests (`StatsViewModelTest`, `HistoryViewModelTest`, `YouViewModelTest`) |
| **Food diary** | `FoodScreen`, `AddFoodScreen`, `ScanScreen`, `FoodStats`: ~4,700 prepared/generic USDA foods (`foods.db`), 32 Tunisian estimates, custom foods, meal macros, calorie-split bar, CameraX + ZXing barcode scan, Open Food Facts (`off_cache.db`) | Unit tests (`FoodDiaryRepositoryTest`, `OpenFoodFactsLookupTest`, `FoodStatsTest`); camera barcode scan and live OFF rate limits unverified on hardware |
| **Backup, export & CSV import** | Validated all-or-nothing v1–v3 JSON backup/restore (64 MB cap), CSV export with formula-injection escaping, Strong/Hevy CSV import, delete everything | `BackupRepositoryTest`, `WorkoutCsvImportTest`, `CsvWorkoutImportTest`, `SettingsViewModelTest`; real Strong/Hevy export files not yet tested |
| **Platform surfaces** | Two Glance widgets (`TodayWidget`, `GridWidget`), Health Connect workout writes (off by default), Wear OS app + tile + complication | Compiles and passes lint/unit tests in CI; launcher widgets, Health Connect and watch hardware unverified |
| **Design system & motion** | `DESIGN.md` "Forge" Material 3 Expressive tokens, `Google Sans Flex`, `ColorContrastTest` (>=4.5:1), `MaterialTheme.motionScheme` transitions, predictive back, shared-element figure carryover, set-slam, morphing rest clock, cable stack spring | `ColorContrastTest` in CI; TalkBack, 1.6x fonts and animations-off unverified on hardware |

### B. Known Bugs & Technical Debt

| ID | Severity | Area | Verified issue | Status |
|---|---|---|---|---|
| **F2** | High | Catalogue art (PR #24) | Multiple distinct lifts map to substitute figures (leg press/calf raise/leg extension/abduction/kickback -> leg curl; shrugs/back extension/pull-through -> deadlift; push-up -> dip; pec deck/cable fly/pullover -> bench press; goblet/front squat -> back squat). `FigureMappingTest` only checks non-null. | Open — requires user approval (visual change) |
| **F3–F6** | High | CSV import | `normalizeName` strips `(Equipment)` qualifiers (corrupting barbell vs dumbbell records and colliding IDs); bare `Weight` ignores app unit setting and inline unit suffixes fail parsing; unmatched lifts saved hidden/deleted as `Back`; duplicate counts misreported. | Fixed locally on unpushed `fix/csv-import-safety` (`532a5fc`); awaiting push approval & CI |
| **CI-1** | High | CI test coverage | `:feature:settings:testDebugUnitTest` omitted from `.github/workflows/ci.yml`, so Settings and CSV import tests were skipped by CI. | Fixed locally on unpushed `fix/csv-import-safety` (`532a5fc`) |
| **F7** | Medium | Session summary | Workout note and condition (`Deload`/`Illness`) stored in `rememberSaveable` inside `AnimatedContent`, lost when returning to workout, adding a lift, or adding a set. | Fixed in-process on `fix/summary-draft-state` (pending push & CI); cross-process persistence needs Room v3->v4 migration |
| **F8** | Medium | Accessibility | No `liveRegion` semantics across `core`/`feature`; TalkBack does not announce set logged, rest ready, or rest over; `MomentOverlay` clears semantics. | Open |
| **DB-1** | Medium | Session persistence | Repository writes in `SessionViewModel` (`write`/`hold`) have no user-visible error handling if a write fails. | Open |
| **F9** | Low | Session summary | Warm-up-only workout disables Save with no explanation. | Fixed locally on `fix/summary-draft-state` |
| **F10** | Low | History & stats | Removing every set from a past workout leaves an empty workout that still marks the calendar day and weekly totals. | Open |
| **F11** | Low | Motion | Squat two-pose crossfade loops indefinitely on Today and Exercise screens with no pause control (stops only when system animations are off). | Open |
| **F12** | Low | Touch targets | Light barbell discs render down to ~25 dp wide in `Barbell.kt`/`Disc.kt`, below the 48 dp minimum touch target. | Open |
| **TOK-1** | Low | Design tokens | `RestingContent.kt` uses raw `Color.White` instead of a theme token from `RepForgeColors.kt`. | Open |
| **SEC-1** | Medium | Static analysis | `codeql.yml` analyzes GitHub Actions and Python only; Kotlin/Android source is not analyzed by CodeQL. | Open |
| **DOC-1** | Low | Docs drift | `DESIGN.md` still states bench press is the only figure; `README.md` still names 10 starter lifts; `AGENTS.md` marks built training features unfinished; `VERSION` (`0.6.0`) vs `CHANGELOG.md` unreleased scope. | Open |
| **AUD-1** | Medium | Audit coverage | Wear OS, Glance widgets, Food/Barcode, Health Connect, `backend/`, `ml/`, and `web/` have not received a full line-by-line product audit yet. | Open |

### C. Proposed New Work Before 1.0 (Bounded, Requires Approval Where Noted)

These are **not built yet** and do not ship without explicit scope approval:

- **Adaptive layouts (`DESIGN.md` "Specified"):** `ShortNavigationBar` / `WideNavigationRail` switching at medium width, plus landscape, tablet and foldable layouts so large screens and split-screen do not stretch single-column phone layouts.
- **Authentic exercise art & recordings:** Dedicated figures for unrepresented movement families (or honest fallback to `EquipmentThumbnail`) and real gym metal recordings replacing the 24 synthesised OGG clips.
- **Coach cue & legal sign-off:** Qualified coach review of form cues across all 72 lifts; Open Food Facts API usage form and ODbL/USDA licence check; in-app open-source licence view (SIL OFL 1.1 notice for `Google Sans Flex`).
- **Benchmark & instrumented test modules:** Compose UI end-to-end instrumentation tests and a Macrobenchmark + Baseline Profile module.

### D. Post-1.0 Scope (Explicitly Deferred)

Do not pull these into `0.x` before `1.0.0` gates are green:

- Wear OS standalone parity beyond current companion logger, tile and complication.
- Health Connect reads (steps, activities, bodyweight) with source deduplication.
- GPS runs/walks and altitude tracking.
- On-device log assistant with safety guardrails.
- Adaptive daily burn estimates and learned progression models (`ml/`).
- Optional account and cloud sync (`backend/`).
- Additional equipment kinds (EZ bar, trap bar, Smith machine, plate-loaded machines, kettlebell, assisted negative load) and non-rep measures (time/distance holds and carries).
- Unagreed convenience ideas: recent foods, copy yesterday's meal, quick-add calories, automatic warm-up set suggestions, weekly review card on Today.

---

## 2. True Asset & Catalogue Inventory

| Asset class | Verified count & location | Gaps to close before 1.0 |
|---|---|---|
| **Built-in exercises** | **72** (`10` starter in `core/data/.../SeedCallback.kt` + `62` catalogue in `core/data/.../Catalogue.kt`) | Coach review of all 72 cue sets; real Strong/Hevy name mapping fixtures |
| **Anatomy muscle maps** | **15** `muscle_*.xml` vector layers in `core/equipment/src/main/res/drawable/` | Verify all 15 `Muscle` enum values highlight cleanly in light and dark themes |
| **Exercise figures** | **10** drawables on `rebuild` (`figure_*.xml`); **16** on PR #24 (`+5` movement figures + `figure_back_squat_start.xml`) | Resolve `F2`: map every lift only to a genuine matching movement figure or fall back to `EquipmentThumbnail`; enforce exact ID-to-figure table in `FigureMappingTest`; record source/licence in `NOTICE` |
| **Gym sound effects** | **24** synthesised `.ogg` clips in `core/sound/src/main/res/raw/` (`chain`, `dumbbell`, `pin`, `plate_{light,medium,heavy,off}`, `rack`, `rest_over`) | Replace with real gym or CC0 recordings and list each in `NOTICE`; verify audibility, silent-mode compliance and music non-ducking on physical phones |
| **Offline food database** | `core/food/src/main/assets/foods.db` (~4,700 USDA prepared/generic foods + 32 Tunisian recipe estimates) | Verify missing-nutrient handling (never show `0` for unknown), attribution on About screen, and Open Food Facts ODbL separation |
| **Brand & typography** | `ic_repforge_mark*.xml` in `core/brand`; `google_sans_flex.ttf` in `core/designsystem` | Ship SIL OFL 1.1 text in-app (`docs/releasing.md` release requirement) |

---

## 3. Design System Direction (Material 3 Expressive Preservation)

RepForge keeps its established `DESIGN.md` ("Forge") Material 3 Expressive identity. There is **no
redesign**. Every UI change must follow these rules:

- **Preserve:** The Three Rooms (Load mint/pine, Lift orange, Rest blue), flat semantic colour
  blocks (`lime`, `coral`, `sky`, `forest`) with zero shadows and zero outlined cards, `Google Sans
  Flex` variable-width typography with tabular digits, `MaterialTheme.motionScheme` springs/effects,
  and interactive code-drawn equipment (`Barbell`, `Dumbbell`, `WeightStack`, `PullUpBar`).
- **Enrich purposefully:**
  1. Remove remaining token violations (replace literal `Color.White` in `RestingContent.kt` with a
     defined role in `RepForgeColors.kt`).
  2. Build the already-specified adaptive navigation (`ShortNavigationBar` / `WideNavigationRail`) and
     landscape/tablet/foldable spacing using `DESIGN.md` tokens.
  3. Upgrade exercise visuals honestly: genuine movement art or `EquipmentThumbnail` fallback, never
     misleading substitute poses (`F2`).
  4. Harden accessibility inside the existing visual language: >=48 dp plate interaction targets
     (`F12`), TalkBack live regions (`F8`), bounded/pausable pose loops (`F11`), and verified 1.6x
     font scaling.
- **Approval rule:** Any visible layout, art, colour, or motion change requires explicit user
  approval with light/dark screenshots before merge.

---

## 4. Staged 0.x-to-1.0 Roadmap

### Stage 0.6.x — Core Reliability & Data Integrity (Current Priority)

**Goal:** Eliminate silent data corruption, lost user input, and blind spots in CI before adding any
surface area.

| Priority | Work item | Dependencies | Approval required |
|---|---|---|---|
| P0 | Merge or resolve PR #24 (`feat/catalogue-art-and-poses`) and decide `F2` figure-mapping policy | Owner decision on `F2` | **Yes** (visual art mapping & PR merge) |
| P0 | Land safe Strong/Hevy CSV import (`F3`–`F6`) + `:feature:settings:testDebugUnitTest` in CI (`fix/csv-import-safety`) | Push & CI run | **Yes** (push/PR) |
| P0 | Land Summary draft persistence (`F7`) + warm-up-only save explanation (`F9`) (`fix/summary-draft-state`) | Push & CI run | **Yes** (push/PR) |
| P1 | Handle empty past workouts after removing last set (`F10`) and surface/handle DB write failures in `SessionViewModel` (`DB-1`) | None | Code review |
| P1 | Add real anonymised Strong (kg + lb) and Hevy (kg + lb) CSV test fixtures | Sample exports provided by user | User fixture input |
| P1 | Persist Summary draft across OS process death (Room `live_session` v3 -> v4 migration + `4.json` schema + `MigrationTest`) | Local or CI JDK/KSP schema generation | Code review |

**Exit gate:** Zero High-severity data-integrity findings; all feature & core unit test suites wired
into `ci.yml` and green; Room migrations `1 -> 2 -> 3 -> 4` tested; JSON backup/restore round-trip
passing.

---

### Stage 0.7 — Accessibility, Honest Art & Adaptive Compatibility

**Goal:** Make every shipped screen usable across font scales, screen readers, short phones,
landscape, tablets and foldables, with honest exercise visuals.

| Priority | Work item | Dependencies | Approval required |
|---|---|---|---|
| P0 | TalkBack `liveRegion` announcements for set logged, rest ready, and rest over without countdown chatter (`F8`) | Stage 0.6.x | Code review |
| P0 | Accessible >=48 dp barbell plate removal equivalent (`F12`), bounded/pausable squat pose loop (`F11`), remove `Color.White` literal (`TOK-1`) | Stage 0.6.x | **Yes** if layout changes |
| P0 | Complete `F2` artwork resolution (dedicated figures or `EquipmentThumbnail` fallback) + full 72-ID assertion table in `FigureMappingTest` | Owner art review | **Yes** (visual) |
| P1 | Implement `ShortNavigationBar` / `WideNavigationRail` and adaptive layouts for short screens, landscape, tablets and foldables (`DESIGN.md` "Specified") | `DESIGN.md` spec | **Yes** (visual mockups/screenshots) |
| P1 | Complete source audit of unaudited modules: Wear OS, Glance widgets, Food/Barcode, Health Connect (`AUD-1`) | None | None |
| P2 | Reconcile `DESIGN.md`, `README.md`, `AGENTS.md`, `NOTICE`, and in-app open-source licence screen (SIL OFL 1.1) (`DOC-1`) | Art & scope settled | Code review |

**Exit gate:** `ColorContrastTest` green; zero hardcoded colours outside `RepForgeColors.kt`; TalkBack
walkthrough documented with zero critical blockers; 1.6x font scale, short-screen, landscape and
animations-off screenshots verified in light and dark modes.

---

### Stage 0.8 — Performance, Security & Instrumented Verification

**Goal:** Replace assumptions with measured baselines, close static-analysis gaps, and automate
end-to-end regressions.

| Priority | Work item | Dependencies | Approval required |
|---|---|---|---|
| P0 | Add Android instrumented Compose UI test suite covering full offline journeys (onboarding -> plan -> workout -> process-death restore -> summary -> history -> backup/restore -> CSV import) | CI emulator / JDK environment | Code review |
| P0 | Add Macrobenchmark + Baseline Profile / Startup Profile module (`docs/architecture.md`) and capture real baselines on hardware/CI | Instrumented runner | Code review |
| P0 | Enable Kotlin/Android CodeQL analysis (`SEC-1`) and audit R8 keep rules (`app/proguard-rules.pro` + `wear`) with `r8-analyzer` | CI workflow edit | Code review |
| P1 | Security, privacy & dependency audit: verify every declared permission, `allowBackup=false`, SAF export/restore validation, Open Food Facts rate-limit/timeout/error behaviour, and zero PII in logs/crash paths | Stage 0.7 | Security sign-off |
| P1 | Add real gym metal recordings (or verified CC0 clips) to replace synthesised OGGs + update `NOTICE` | Audio capture / sourcing | **Yes** (audio review) |

**Exit gate:** Instrumented UI suite green in CI; Baseline Profile generated and measured; Kotlin
CodeQL + gitleaks + dependency-review green; full security & privacy checklist signed off.

---

### Stage 0.9 — Real-Device Beta & Release Hardening

**Goal:** Validate every hardware-only behavior on physical phones and watches across real workouts
before cutting `1.0.0`.

| Priority | Work item | Dependencies | Approval required |
|---|---|---|---|
| P0 | Multi-device physical test pass (see Section 5.6 checklist) across at least one older API 28–31 device and one Android 16/17 device | Signed `0.9.x-rc` APK via `release.yml` | **Yes** (tag/pre-release) |
| P0 | Fix every defect found in real-device beta; run regression suite and re-verify on hardware | Physical test log | Code review |
| P0 | Complete Open Food Facts API usage form, licence review (ODbL split + USDA + SIL OFL), and coach review of exercise cues | External reviews | **Yes** (maintainer) |
| P0 | Resolve `rebuild` vs `main` orphan-branch strategy (`docs/learnings.md`) before `1.0.0` tagging | Maintainer decision | **Yes** (branch strategy) |

**Exit gate:** Multi-week real training use with zero data loss, zero crashes, verified Doze rest
alerts, verified clean-install restore, and green `v0.9.x-rc` release workflow with verified
`SHA256SUMS` and provenance attestation.

---

### Stage 1.0.0 — Public Release

Cut **only** after Stages `0.6.x` through `0.9` are complete and verified:

1. `VERSION` set to `1.0.0`, `CHANGELOG.md` finalized with user-facing notes, `NOTICE` and in-app
   licences complete.
2. Every CI job green on the release commit (format, lint, unit tests, instrumented tests, debug &
   R8 release builds, API 28/31/34/36 compatibility smoke, CodeQL, gitleaks, dependency review).
3. Maintainer tags `v1.0.0` on `main`, `release.yml` builds signed APK/AAB + `SHA256SUMS` +
   provenance attestation, and maintainer smoke-tests the downloaded release APK on a physical phone
   before announcing.

---

## 5. Engineering Standards, Baselines & Verification Plans

### 5.1 Persistence, Data Integrity, Migrations & Offline Contract

- **Offline-first invariant:** All training, planning, stats, history, body-weight, backup/restore,
  CSV import/export, and bundled USDA food search flows must work in Airplane Mode with zero errors.
  Only barcode lookup / explicit online product search touches the network (`world.openfoodfacts.org`).
- **Schema rules:** `fallbackToDestructiveMigration()` remains banned. Every Room schema bump must
  commit exported JSON in `core/database/schemas/`, an explicit `Migration`, and a passing
  `MigrationTest` covering the full upgrade chain (`1 -> 2 -> 3 -> ...`).
- **Backup/restore contract:** Restore validates schema version, keys, foreign references, enums,
  ranges, and finite non-negative numbers before opening a write transaction. Clean-install restore
  of a realistic multi-week log must match workouts, lifts, sets, notes, conditions, plan, gym, body
  weights, food diary, and settings (with Health Connect intentionally reset to off).
- **Process death:** Every completed set writes immediately to Room before advancing phase;
  `live_session` restores active phase, lift, loaded weight/plates, and rest end timestamp after OS
  kill.

### 5.2 Device Compatibility Matrix

| Dimension | Supported target | Verification method |
|---|---|---|
| **Phone Android API** | `minSdk 28` to `targetSdk 37` (`compileSdk 37.2`) | CI `compatibility.yml` R8 smoke on API 28, 31, 34, 36 + physical device check on Android 16/17 and an older API 28–31 device |
| **Wear OS API** | `wearMinSdk 30`+ | `:wear:testDebugUnitTest` + watch screenshot artifacts + physical Wear OS check |
| **Screen sizes & orientation** | Compact/short phone, standard phone, landscape, tablet, foldable (unfolded/folded + multi-window resize) | Instrumented layout tests + light/dark screenshot checks at 1.0x and 1.6x font scale; state preservation across rotation/fold |
| **System settings** | Light/dark theme, animations off (`Animator duration scale = 0`), silent/DND mode, exact alarms denied, notifications denied | Manual + instrumented matrix |

### 5.3 Accessibility Acceptance Criteria

- Text contrast >= 4.5:1 and large text / control boundaries >= 3.1:1 (`ColorContrastTest` in CI).
- Every interactive target >= 48 x 48 dp (or explicit accessible alternative where equipment geometry
  is narrower, closing `F12`).
- Colour never sole indicator of state (Load/Lift/Rest differ in wording, layout and controls).
- Spoken `contentDescription` / `describedAs` on all equipment drawings, charts, calendar cells and
  bare numbers.
- `liveRegion` announcements on key workout state changes (`F8`) with zero countdown tick spam.
- Complete TalkBack linear-navigation walkthrough of onboarding, full workout, summary, history,
  food logging, and settings on a physical device.

### 5.4 Performance Plan (Realistic Methods — No Baseline Captured Yet)

**Current status:** No runtime performance measurements have been collected yet. Do not invent or
cite numbers until measured with the methods below during Stage `0.8`:

| Metric | How to measure | Target baseline protocol |
|---|---|---|
| **Cold / warm startup (TTID, TTFD)** | Macrobenchmark `StartupTimingMetric` (compilation modes `None` vs `Partial` with Baseline Profile) on release R8 build | Record median & P95 across >=10 iterations on a mid-range physical device; re-measure after adding Baseline Profile |
| **Frame pacing & jank** | Macrobenchmark `FrameTimingMetric` + `adb shell dumpsys gfxinfo com.repforge.app framestats` during Today scroll, Library filter/scroll, plate loading, Rest tank animation, and Stats charts | Record P50 / P90 / P95 / P99 frame durations and janky-frame %; fix any >16.6 ms (60 Hz) or >8.3 ms (120 Hz) regressions |
| **Memory & allocations** | Android Studio Profiler / `adb shell dumpsys meminfo com.repforge.app` across 30-minute workout + Library scrolling all 72 vector figures | Verify bounded PSS/heap growth, no Activity/ViewModel leaks (LeakCanary in debug check), and Glance widget RemoteViews bitmap limits |
| **Battery & background work** | `adb shell dumpsys batterystats` + Android Studio Power Profiler over a 60-minute workout with rest timers, screen-off Doze, and Live Update active | Verify no runaway wake locks, no busy loops when backgrounded (`RestingContent` uses `repeatOnLifecycle(STARTED)`), and accurate Doze wake-up |
| **Database & cold restore** | Timed Robolectric / instrumented benchmark against a seeded 2-year dataset (~300 workouts, ~6,000 sets, ~1,500 meal entries) | Measure cold process-death restore, `history` flow load, Stats 1RM/forecast computation, and JSON backup/restore duration; add SQLite indices or caches only if measured slow |

### 5.5 Security, Privacy & Dependency Review

- **Local storage & backups:** `allowBackup="false"`, `backup_rules.xml` and
  `data_extraction_rules.xml` exclude all app domains from cloud backup/device transfer. User data
  stays in app-private Room (`user.db`, `off_cache.db`) and DataStore; user-initiated JSON backups
  use Android SAF (`CreateDocument`) and remain unencrypted plain JSON (document clearly in Settings
  backup hint so users choose a trusted location).
- **Network & permissions:** Zero accounts, analytics or ad SDKs. Single outbound HTTPS endpoint
  (`https://world.openfoodfacts.org/api/v2/product/`). Audit every manifest permission (`INTERNET`,
  `CAMERA`, `POST_NOTIFICATIONS`, `POST_PROMOTED_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `VIBRATE`,
  `health.WRITE_EXERCISE`, Wear `WAKE_LOCK`) to confirm least privilege and clean denial handling.
- **Supply chain & static scans:** All GitHub Actions pinned to full commit SHAs; CI runs gitleaks,
  dependency-review (`fail-on-severity: moderate`), shellcheck, and CodeQL (extend CodeQL to Kotlin
  in Stage `0.8`). Review `gradle/libs.versions.toml` licences and `NOTICE` before `1.0`.

### 5.6 Testing Pyramid & Real-Device Acceptance Checklist

1. **Unit tests (CI, every PR):** Pure logic (`core:model`, `core:training`, `core:equipment`),
   ViewModels across all features (using fakes, never mocks), and `:backend` / `ml` / `web`.
2. **Database & Robolectric tests (CI, every PR):** `core:database` (`MigrationTest`), `core:data`
   (`RepositoriesTest`, `BackupRepositoryTest`, `LiveSessionRepositoryTest`, `FoodDiaryRepositoryTest`),
   `core:designsystem` (`ColorContrastTest`).
3. **Compatibility & screenshot tests (CI):** R8 release smoke on API 28/31/34/36 emulators; light
   and dark emulator screenshot walks.
4. **Instrumented Compose UI & Macrobenchmark (Stage `0.8`):** End-to-end flows, process death,
   startup and frame timing.
5. **Physical-device acceptance checklist (mandatory before `1.0.0`):**
   - Full real gym workout from start to finish, including mid-workout process kill and reopen.
   - Rest-end alert with screen locked in Doze, with exact alarms allowed and with exact alarms denied.
   - Android 16 `ProgressStyle` and Android 17 `MetricStyle` Live Updates (chip, lock screen, shade
     actions `Done` / `+15 s` / `Skip`, swipe-to-dismiss persistence).
   - Home-screen Glance widgets (`TodayWidget`, `GridWidget`) placed, resized, and tapped in launcher.
   - Camera barcode scan under gym/kitchen lighting + offline USDA search + missing-nutrient entry.
   - Health Connect workout write verified inside the Health Connect system app.
   - Metal sounds and haptics checked by ear with music playing, silent mode on, and switches toggled.
   - Clean-install JSON backup restore and real Strong/Hevy CSV import.
   - TalkBack navigation, 1.6x font scaling, animations-off, short screen and landscape rotation.
   - Wear OS companion session, tile, complication and sync back to phone (if watch ships in `1.0`).

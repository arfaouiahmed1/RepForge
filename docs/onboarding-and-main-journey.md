# Onboarding & Main User Journey UX Plan

This document specifies RepForge's primary user story — from first launch to completing Session 1
and returning for Session 2 — grounded in the actual codebase (`rebuild@c1b3493`) and the canonical
[DESIGN.md](../DESIGN.md) ("Forge", Material 3 Expressive). It preserves the existing colour system,
Three Rooms, `Google Sans Flex` typography and `MaterialTheme.motionScheme` physics rather than
redesigning the app.

Nothing in Phases 1–3 below is implemented without explicit design and code review approval.

---

## 1. Critical Path vs Secondary Surfaces

First-time lifters fail when onboarding exposes every knob at once or buries the first workout under
secondary dashboards.

| Priority tier | Surfaces | Role on Day 1 vs Week 2+ |
|---|---|---|
| **Critical path (Primary)** | `Welcome` -> `Guided Setup` (Goal/Units -> Gym Preset -> Starter Plan) -> `Today` -> `Session` (`Load` / `Lift` / `Rest` / `LastSet` / `Summary`) -> `History` -> Return to `Today` (Session 2) | Front and centre immediately. Every step has one clear bottom 88 dp thumb-zone primary CTA and reversible back/skip. |
| **Supporting training** | `Train` (plan editor), `Library` (72 lifts), `ExerciseDetails` (form guide & history) | One tap from `Today` or `Summary`; never required before finishing the first workout. |
| **Secondary tabs & tools** | `Food` (diary + barcode), `Stats` (1RM/forecasts/body), `You` (profile/weigh-in), `Settings` (look, backup, CSV, Health Connect), Widgets, Wear OS | Keep reachable in the 5-tab bar (`FloatingTabs` / `WideNavigationRail`) with zero gatekeeping, but keep Day-1 `Today` focused on the first workout (e.g. show quiet setup prompt instead of a competing `0` kcal tile when no food target exists yet). |

---

## 2. Source-Verified Gaps in Current Implementation

Verified directly in `WelcomeScreen.kt`, `GymScreen.kt`, `GymViewModel.kt`, `SeedCallback.kt`,
`TodayScreen.kt`, `TodayViewModel.kt`, `TabBar.kt`, and `SessionScreen.kt`:

1. **No escape hatches on `WelcomeScreen`:** Only one action (`Set up my gym`). Returning lifters
   restoring a JSON backup or migrating from Strong/Hevy must complete full gym setup first and hunt
   inside `You -> Settings -> Your data`. Lifters already standing in the gym have no quick-start
   default.
2. **Single-screen 14+ control wall on `GymScreen`:** Units, bar, 7 individual plate-pair steppers,
   heaviest dumbbell, cable stack max, stack add-on toggle, body weight, training goal and days/week
   are all stacked in one long scrolling form before the user ever sees Today.
3. **No gym presets or progressive disclosure:** No one-tap `Commercial gym`, `Home barbell`, or
   `Dumbbells only` starting point with an expandable `Fine-tune plates & weights` sheet.
4. **Onboarding choices disconnected from starter plan (`SeedCallback.kt` + `TodayViewModel.kt:139`):**
   - `SeedCallback.kt` always seeds a fixed 3-day Monday/Wednesday/Friday `Legs / Pull / Push` plan
     requiring barbells, dumbbells, cables and a pull-up bar.
   - `TodayViewModel.kt:139` sets `targetPerWeek = days.count { it.exercises.isNotEmpty() }.takeIf { it > 0 } ?: settings.daysPerWeek`,
     so the `daysPerWeek` chosen during onboarding is immediately ignored because the starter plan has
     3 non-empty days.
   - Choosing dumbbell-only equipment still assigns barbell squats, deadlifts, bench press and cable
     pushdowns.
5. **Reused setup screen creates duplicate controls:** Opening `Your gym` later from `Settings`
   shows `Training goal` and `Days a week` at the bottom even though `Settings` already has its own
   `Training` section.
6. **Day-1 `TodayScreen` friction:**
   - Shows a `0` kcal `FoodTile` beside `0/3` `ThisWeekTile` before the user has configured nutrition
     or logged a single set.
   - `Start unplanned workout` is only exposed in `TodayUiState.NoPlan`, not when a plan exists.
   - When a workout is in progress and the user switches to `Food`, `Stats`, or `You`, there is no
     persistent in-app active-workout pill/banner to jump straight back to the running session/rest
     timer.
7. **Session & accessibility gaps already tracked:** Summary draft loss (`F7`) and unexplained
   warm-up-only disabled Save (`F9`) — fixed locally on `fix/summary-draft-state` (`716620f`,
   in-process); TalkBack `liveRegion` missing (`F8`); light barbell discs ~25 dp < 48 dp (`F12`);
   unbounded squat pose loop (`F11`); `RestingContent.kt` literal `Color.White` (`TOK-1`); missing
   DB write error state (`DB-1`); empty past workouts after deleting all sets (`F10`); `F2`
   substitute artwork mappings on PR #24.

---

## 3. Target Screen & State Transition Map (No Dead Ends)

```text
[App Launch]
   │
   ├─ onboarded == false ──► [0. Welcome (Forest Hero)]
   │                            ├─ Primary (88 dp lime): "Set up in 30 sec" ──► [1. Goal, Days & Units]
   │                            ├─ Secondary: "Restore backup / Import CSV" ──► [SAF Picker → Validate → Today]
   │                            └─ Quiet text: "Use standard gym" ────────────► [Save preset + default plan → Today]
   │
   │  [1. Goal, Days & Units] ──(Back → Welcome, draft kept)──
   │     ├─ Units (kg / lb)
   │     ├─ Goal (Strength / Muscle / Fitness)
   │     ├─ Days per week (2–6, default 3)
   │     └─ Primary CTA: "Next: Your gym" ──► [2. Gym Preset]
   │
   │  [2. Gym Preset] ──(Back → Step 1, draft kept)──
   │     ├─ Preset cards: Commercial gym | Home barbell | Dumbbells only
   │     ├─ Progressive disclosure row: "Fine-tune bar, plates & stack" ──► [Sheet / Expandable editor]
   │     ├─ Optional body weight field (inline validation, never blocks if blank)
   │     └─ Primary CTA: "Next: Your plan" ──► [3. Starter Plan Preview]
   │
   │  [3. Starter Plan Preview] ──(Back → Step 2, draft kept)──
   │     ├─ Generated from Goal + Days/wk + Equipment (e.g., 2d Full Body, 3d Full Body/PPL, 4d Upper/Lower)
   │     ├─ Swap template / toggle weekdays (optional)
   │     ├─ Secondary: "Customize in Train" ──► [Save + open Train]
   │     └─ Primary CTA: "Save & see Today" ──► [Save atomically → Today (onboarded = true)]
   │
   └─ onboarded == true ──► [4. Today (Hub)]
                               ├─ If active workout exists: top "Resume [Workout]" hero + active pill on all tabs
                               ├─ Primary CTA: "Start workout" / "Resume" ──► [5. Session]
                               ├─ Secondary: "Quick unplanned workout" (reachable even with a plan)
                               └─ Tap any lift ──► [ExerciseDetails (form cues, muscle map, history)]

[5. Session — Three Rooms]
   ├─ Empty (unplanned, 0 lifts) ──► Add first lift ──► Load
   ├─ Load (Quiet Mint/Pine)
   │    ├─ Tap plate / dumbbell step / stack pin / belt weight (sound + haptic + >=48 dp removal)
   │    ├─ Edit reps, set type (Warm-up / Working / Drop / Failure), note, swap lift, form guide
   │    ├─ Leave ("×") ──► Returns to Today; workout stays active in Room (`live_session`)
   │    └─ Primary CTA: "Start set N" ──► [Lifting (Full-Screen Orange)]
   ├─ Lifting (Full-Screen Orange)
   │    ├─ Back / "Weight" ──► Returns to Load without logging
   │    ├─ ±1 rep adjustment
   │    └─ Primary CTA: "Done" ──► Saves set to Room immediately ──► SetSlam ──► NewBest? / Resting / LastSet
   ├─ Resting (Draining Blue Tank)
   │    ├─ Rate reps left (0 / 1 / 2 / 3+), −15 s / Skip / +15 s, Drop set shortcut, Logged sets edit+undo
   │    ├─ Exact-alarm hint banner if system denied SCHEDULE_EXACT_ALARM
   │    └─ Clock ends / Skip ──► "Go" moment (polite liveRegion) ──► Next set Load
   ├─ LastSet (Blue) ──► Rate reps left ──► "See summary" ──► [Summary]
   └─ Summary
        ├─ Duration, tonnage, set count, lifts, muscle map, edit logged sets + undo
        ├─ Condition (As usual / Deload / Sick) + Workout note (hoisted to ViewModel; persists across add-lift/add-set/back)
        ├─ Warm-up-only explanation when working sets == 0 && logged sets > 0
        ├─ "Discard workout" ──► AlertDialog confirmation ──► Today
        └─ Primary CTA: "Save workout" ──► Room finish + clear live_session ──► [Today / History / Stats updated]

[6. Return Loop — Session 2]
   └─ Today shows next scheduled day + NextWeight tile ("Step up" / "Same again" / "Step down")
      └─ Load displays "Last time ..." and one-line `SuggestionReason`
```

### Edge, Recovery & Accessibility Contracts

- **Interruption / OS kill:** `OfflineLiveSessionRepository` + `SessionControl.pickUp()` restore
  exact workout, phase, lift, plates and rest deadline on cold launch. Add an in-app active-session
  pill above the tab bar on `Food`, `Stats` and `You` whenever `workouts.active != null`.
- **Offline:** 100% of onboarding, plan generation, workout logging, history, stats, JSON
  backup/restore, CSV export/import and bundled USDA food search work with Airplane Mode enabled.
  Only barcode lookup shows a clear offline message with manual custom-food fallback.
- **Error states:** Surface Room write errors cleanly in `SessionViewModel` (`DB-1`) with retry
  instead of failing silently; keep JSON restore atomic (validate entire file before touching DB).
- **Accessibility:** >=48 dp targets everywhere (including an accessible barbell plate-removal
  stepper/button alongside direct disc taps for `F12`), `LiveRegionMode.Polite` on set logged /
  rest ready / rest over (`F8`), `1.6x` font scale reflow without clipped `BigNumber`s, and
  animations-off showing immediate final states.

---

## 4. Phased Implementation Plan (With Motion & Asset Requirements)

Every visible phase requires user approval and light/dark screenshots before merge.

| Phase | Scope | Interaction & motion requirements | Asset / copy requirements | Dependencies & exit gate |
|---|---|---|---|---|
| **Phase 0 (Foundation — in progress)** | Reliability blockers on critical path: safe CSV import (`532a5fc`), Summary draft persistence & warm-up explanation (`716620f`), DB write error surfacing (`DB-1`), empty-history cleanup (`F10`) | Zero motion changes; preserve existing transitions | `session_warm_ups_only` string (added in `716620f`) | Unit tests green in CI (including `:feature:settings:testDebugUnitTest`) |
| **Phase 1 (Guided 3-Step Onboarding & Matched Starter Plan)** | Split first-run `Setup` into `Welcome` (with Restore/CSV/Skip) -> `Step 1 Goal/Days/Units` -> `Step 2 Gym Preset + Fine-Tune Sheet` -> `Step 3 Matched Starter Plan Preview`; fix `TodayViewModel` weekly target mismatch; keep `YourGym` from Settings focused on equipment only | `AnimatedContent` horizontal step slide using `MaterialTheme.motionScheme.defaultSpatialSpec()`; `LinearWavyProgressIndicator` for 1/3 -> 2/3 -> 3/3; instant state switch when `MotionDurationScale == 0` | Copy strings (`setup_*` prefix) for 3 presets + starter plan templates (`2d` Full Body, `3d` PPL / Full Body, `4d` Upper/Lower, `5–6d` PPL/UL); reuse existing `ExercisePicture` & `EquipmentThumbnail` | Pure Kotlin starter-plan generator unit tests (every goal x days x preset produces only loadable exercises); `GymUiStateTest` & `SetupViewModelTest`; light/dark screenshots approved |
| **Phase 2 (Day-1 Today & Persistent Active-Session Affordance)** | Quiet Day-1 `Today` (avoid competing `0` kcal tile when no food target is set); expose quick unplanned workout when a plan exists; add persistent active-session resume pill across `Food`/`Stats`/`You` tabs | Spring enter/exit on active-session pill (`defaultSpatialSpec`); shared-element figure carryover preserved; tabular countdown if resting | Existing `RepForgeIcons` + `today_*` / `app_*` strings; no new heavy assets | `TodayViewModelTest` + navigation tests; zero overlap with `FloatingTabs` / `WideNavigationRail` |
| **Phase 3 (Tactile & Accessibility Polish on Main Loop)** | TalkBack `liveRegion` (`F8`); >=48 dp barbell plate removal control (`F12`); bounded/pausable squat pose loop (`F11`); replace `Color.White` token drift (`TOK-1`); resolve `F2` honest figure mappings + `FigureMappingTest` full-table check; medium/expanded adaptive screen layouts | Respect `MotionDurationScale == 0` everywhere; haptic + sound parity on plate add/remove/pin/rack; no countdown TalkBack spam | Honest exercise art (dedicated figures or `EquipmentThumbnail` fallback) with `NOTICE` entries; later: real gym metal OGG recordings | `ColorContrastTest`, semantics unit/UI tests, 1.6x font + short-screen + landscape + TalkBack device check |

---

## 5. Curated Skill Proposals (Inspection Only — Nothing Installed)

Checked against RepForge's tracked `.agents/skills/` (21 skills, including 15 pinned from
`github.com/android/skills` at `c3391a1`) and the global canonical inventory
(`~/Projects/agent-skills/skills.json`, 50 managed skills).

**Already covered well (do not duplicate):**
- `navigation-3`, `navigation-event`, `edge-to-edge`, `adaptive`, `jetpack-compose-performance`,
  `testing-setup`, `r8-analyzer`, `android-permissions-security`, `android-intent-security`,
  `glance-canonical-layouts`, `glance-appwidget-updates-and-memory`, `wear-compose-m3`,
  `wear-widgets` (all vendored from `android/skills`), plus `material-design-3-ui`,
  `m3-expressive`, `compose-animations`, `compose-m3-motion`, `antislop*`, `impeccable`, `tdd`,
  `diagnosing-bugs`.

**Targeted gaps worth reviewing with Ahmed before any adoption (extract or author locally):**

| # | Proposed skill / extract | Original source | Gap it fills in RepForge | Recommendation |
|---|---|---|---|---|
| 1 | **Compose Accessibility & TalkBack Testing** (local project skill or curated extract) | Official Android Developers: [Accessibility in Compose](https://developer.android.com/develop/ui/compose/accessibility) & [Testing Compose accessibility](https://developer.android.com/develop/ui/compose/accessibility/testing) | Neither `.agents/skills/` nor global `skills.json` has a Compose-specific accessibility skill covering `LiveRegionMode`, `mergeDescendants`, `stateDescription`, `AccessibilityChecks.enable()`, and TalkBack focus traversal (`F8`, `F12`). | Author a small repo-local skill `.agents/skills/compose-accessibility/SKILL.md` distilled from official Android docs after Ahmed's review. |
| 2 | **Macrobenchmark & Baseline Profiles** (local project skill or curated extract) | Official Android Developers: [Macrobenchmark overview](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview) & [Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview) | `docs/architecture.md` mandates Baseline/Startup Profiles and startup measurement, and Stage `0.8` needs `StartupTimingMetric` + `FrameTimingMetric` on release builds, which `jetpack-compose-performance` does not scaffold. | Author a concise repo-local skill `.agents/skills/android-benchmarks/SKILL.md` grounded in official Android docs when entering Stage `0.8`. |
| 3 | **Room 3 Migrations & Offline Integrity** (local project skill or curated extract) | Official Android Developers: [Migrate your Room database](https://developer.android.com/training/data-storage/room/migrating-db-versions) & [Offline-first architecture](https://developer.android.com/topic/architecture/data-layer/offline-first) | RepForge uses Room 3 (`androidx.room3` 3.0.3), bans `fallbackToDestructiveMigration()`, and has an upcoming v3->v4 migration + multi-DB (`user.db`/`foods.db`/`off_cache.db`) backup invariant. | Extract a short repo-local checklist skill `.agents/skills/room-migrations/SKILL.md` tied to `core/database/schemas/` and `MigrationTest.kt`. |
| 4 | **Upstream `android/skills` sync check** (review before bumping commit) | Official Google repo: [github.com/android/skills](https://github.com/android/skills) (currently pinned at `c3391a1` in `.agents/android-skills.txt`) | Upstream `android/skills` now hosts 40+ skills (including `agp-9-upgrade` and expanded Compose/testing guidance). RepForge is already on AGP 9.5.3, so only audit upstream diff for new accessibility/testing/Room skills before updating `.agents/android-skills.txt`. | Inspect upstream diff manually; never run `sync-android-skills.sh` blindly or alter global `skills.json` without approval. |

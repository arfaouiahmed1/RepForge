# Next-phase plan

Grounded in the `e1c8c87` review of the code, docs, 74 emulator screenshots and forecast
simulations. Public pre-release `v0.5.0-rc.1` is already published with signed phone and watch
APKs and `SHA256SUMS`.

## Priority order

Build in phases. Do not start run tracking, sensors or an assistant before the strength logger
and notifications are reliable on a real phone.

### Phase 1: Make the strength logger trustworthy (next session)

1. **Set types, editing, extra sets and unplanned workouts.**
   - Expose `Warm-up`, `Working`, `Drop` and `Failure` in the session UI (`SessionViewModel.kt`
     currently hard-codes `Working`). Exclude warm-ups from planned-set counts, tonnage, volume
     and progression suggestions.
   - Wire up `removeSet` (`Repositories.kt`) and allow editing logged sets during a workout and
     in `HistoryScreen.kt`, with undo.
   - Allow adding extra sets and starting an unplanned workout.
   - Fix `Portion.kt` four-digit truncation (`9,990 g` wrapping to `1,000 g`) and ask for
     `reps left` on the final set before moving to `Summary`.
2. **Stored session controller.**
   - Move the live workout phase out of the ViewModel's `Cursor` into persisted state shared by
     the app, notification and widget.
   - Fixes the silent rest bell when leaving `Rest` (`RestOverReceiver.kt` / `SessionScreen.kt`)
     and enables notification action buttons after process death.
3. **Log the data future models need (same Room migration).**
   - Store set type, reps left on every set, set start time, suggestion shown vs value logged,
     a `day fully logged` marker on food days, and a deload or illness flag on workouts.
   - Add a real Room migration test (database is currently version 1).

Done when: a workout with warm-ups, one corrected set, one extra set and a rest timer survives
process death, and the rest alert rings from every screen.

### Phase 2: Notifications, layout fixes and shared inputs

4. **Standard notification and Live Update redesign.**
   - Use standard notification layout for both Lift and Rest so the status chip stays steady
     between sets; let segments show sets and the system clock show time.
   - Rest: title `Rest, 2:54`, text `Next: Back squat, 82.5 kg x 4 (set 2 of 4)`, actions
     `+15 s` and `Skip`. Lift: `Back squat, 82.5 kg x 4`, `Set 2 of 4`, actions `Done`, `Open`.
   - Fix rest notifications using orange icon/segments (colour rule: orange is lift, blue is rest).
   - Wire `setDeleteIntent` so dismissed updates are not reposted. Surface exact-alarm access
     when missing. Verify the API 36+ Live Update on a real phone.
5. **Visual bugs and floating bar clearance.**
   - Fix clipped `0` and `330` numbers on `YouScreen.kt:139-142` (`light-27`, `light-29`,
     `light-36`).
   - Add a bottom fade and scroll clearance under the floating tab bar (`light-13`, `light-29`).
   - Verify keyboard/IME insets on a real phone (screenshots hide the keyboard first).
6. **Shared input components and Daily target redesign.**
   - Add `ForgeNumberField`, `ForgeTextField` and `RangeStepper` to
     `core/designsystem/component/Inputs.kt`, and give `Sheet` a pinned action area.
   - Replace the eight raw `OutlinedTextField` usages across `FoodForms.kt`, `ScanScreen.kt`,
     `OwnExerciseSheet.kt`, `SessionSheets.kt`, `SummaryContent.kt`, `GymScreen.kt`,
     `PlanSheets.kt` and `WeighInSheet.kt`.
   - Rebuild `Daily target` with one large editable kcal stepper, a stacked macro calorie bar,
     protein/fat rows (with g/kg when weight is known), auto-filled carbs unless locked, and an
     informational sum check (`Macros add up to 2,560, 40 under`). Allow tracking calories and
     protein alone.
   - Fix other form gaps: prefill last weigh-in with date and undo; check own-food limits
     (<= 900 kcal and <= 100 g macro per 100 g); show rest as `2:30` with presets and
     hold-to-repeat; verify barcode check digits; label `1 serving` vs grams in `Portion`.
7. **Ranges where ranges belong.**
   - Single `4-6` rep-range control (shown on `Load`, not just `4`).
   - Target `reps left` range (e.g. `1-2`); stop treating unanswered sets as on target.
   - Adjustable calorie band (~+/-5%), protein/fat minimums, rest minimum/ideal.
   - Weekly muscle sets against usual range plus a sourced guide (not scaled to the top muscle).
   - Start strength forecast confidence band with real width, not zero.
   - Lift the 10-rep ceiling in `StrengthMath.kt` where appropriate so curls, pushdowns, leg curls
     and lateral raises produce maxes and charts.

### Phase 3: Honest docs, README and forecast accuracy

8. **Fix inaccurate public claims and rebuild `README.md`.**
   - Update the GitHub repo description (remove claims of an on-device progression model and
     250+ 3D animations).
   - Fix `SECURITY.md` (actual permissions list; `v0.5.0-rc.1` is public), `web/index.html`,
     `docs/product.md`, `DESIGN.md` and `NOTICE` (credit the six generated vector figures).
   - Rewrite `README.md` with a one-line pitch, hero screenshot or 10 s Load/Lift/Rest clip,
     download button for `v0.5.0-rc.1`, feature summary, honest status/missing items, install
     and `SHA256SUMS` verification, privacy summary, roadmap, and an honest comparison with
     Hevy, Strong and MacroFactor.
9. **Fix statistical models as readable rules before any ML.**
   - Fit body-weight trend to raw weigh-ins (not overlapping 7-day averages, which understate
     uncertainty: 36-64% coverage at 4 weeks instead of 80%).
   - Test plateau against recent trend and effort instead of luckiest single day (currently
     24-40% false positives on improving lifters).
   - Add effort-adjusted estimated max (using reps left) and a rep-max table.
   - Show unknown food calories explicitly in averages instead of counting them as zero.
   - Backtest damping (`0.92`) once real logged data exists.
   - Later rules: adaptive daily burn (after 3 weeks of intake + weight), plateau reasons,
     fatigue vs usual baseline (no arbitrary readiness score).
10. **Strong/Hevy CSV import and rotating plans.**
    - Stop `NextDay.kt` from repeating a day trained off-schedule.
    - Add Strong and Hevy CSV import tested against real export files.

### Phase 4: Larger exercise catalogue (60-80 checked lifts)

- Split `EquipmentKind` into equipment, load type (per side, pair, single, stack, added,
  assisted, band, none), measure (reps, time, distance) and unilateral flag. Fix doubled
  dumbbell tonnage for goblet squats and one-arm rows, and support per-machine stack settings.
- Ship the catalogue as a read-only database (like `foods.db`) so existing users receive new
  exercises without re-seeding `user.db`. Source from `free-exercise-db` (verify licence per
  source; keep share-alike datasets separate).
- Use three visual tiers instead of 100 bespoke SVGs:
  1. Front/back muscle map coloured from data for every exercise.
  2. ~15 shared movement figures (squat, hinge, press, row, etc.).
  3. Editorial vector art for the 20 most-used lifts (finish replacing the remaining four
     legacy rig figures: `pull_up`, `triceps_pushdown`, `lateral_raise`, `leg_curl`).

### Phase 5: Health expansion (after a month of real gym use)

- **Health Connect reads first, not live GPS recording.** Split Health Connect permission sets
  by feature first so adding reads never breaks existing workout-write grants.
- Add `activity_session` and `daily_metric` tables with source and source ID deduplication.
  Read combined steps from Health Connect (avoid double counting with a custom step sensor).
- Keep GPS recording, barometer climb tracking and outdoor run/walk screens as a separate
  milestone: they require location foreground services, persistent notifications, separate GPS
  storage and real-device battery testing.
- **Context-aware assistant (last).** Start with deterministic questions answered by code
  (`Why this weight?`). When adding an LLM layer, use read-only tools over the local log where
  the app prints every number and date from tool output, prefer on-device or user-supplied API
  key over a backend, and return fixed safety replies for pain, injury, medication or extreme
  dieting.

## Deferred or frozen

- **Freeze:** `backend/` (plus tracked build output in `backend/bin/`), `ml/` (only two Epley/
  Brzycki formulas today — no model), and additional themes, backgrounds or app icons.
- **Remove or use:** `goal` and `daysPerWeek` in `Settings.kt` (stored but unused).
- **Defer:** live GPS runs/altitude, assistant, learned models, account sync, 100+ catalogue
  and further Wear OS features until Phase 1-3 are solid on real hardware.
- **Device checks needed:** TalkBack, 1.6x font scaling, animations off, live barcode scanning,
  API 36+ Live Updates, and widgets in a real launcher.

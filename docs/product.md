# Product plan

What RepForge does, the data behind it and the order it gets built. The screens started from
the mockup in `design/mockups/forge/`. Pre-release `v0.5.0-rc.1` covers the phone and watch
loggers, plans, stats, food diary, widgets and Health Connect writing; see
[roadmap.md](roadmap.md) for what is still planned. The code rules are in
[architecture.md](architecture.md); widgets, notifications and the watch are in
[android-integrations.md](android-integrations.md).

## The idea

You load the weight on screen the way you load it in the gym. A bench press shows a bar and you tap
plates onto it; a pushdown shows a stack and you move the pin; each one sounds like the metal it is.
Then the screen turns orange while you lift and blue while you rest.

The log works with no account and no network. RepForge only ever asks for a weight you can build from
the plates you own.

## Screens

| Screen | What you do there |
|---|---|
| Welcome, Goal, Your gym | Pick a goal and days per week, enter body weight, mark the plates, bars, dumbbells and stacks you have |
| Today | See today's workout, tap Start; calories left; tonnage this week |
| Train | Edit the plan: add, drop, reorder lifts per day |
| Load | Set weight on the equipment, set reps, add a note, swap the lift, open the form guide |
| Lift (orange) | One number and one button: Done |
| Rest (blue) | Countdown drains; say how many reps you had left; ±15 s; skip |
| New best | Appears only when a set beats your best estimated max |
| Finished | Tonnage, sets, note, save |
| Library, Exercise | Search by name, muscle or equipment; figure, steps, cues, your history |
| Food, Add food, Scan | Calories and macros left, meals, search, grams, barcode |
| Stats: Strength, Body, Food | Estimated max, body weight, sets per muscle, intake against target |
| Past workouts | Calendar; open any day |
| Settings | Units, sound, vibration, rest, theme, Health Connect, backup, delete everything |
| Lock screen, widget, watch | Rest countdown, today's workout, Done from the wrist |

Every screen also needs an empty, loading and error state. Those are not in the mockup yet and are
designed with the screen when it is built.

## Equipment on screen

Each exercise has one `EquipmentKind`, and that decides what is drawn, how the weight changes and what
you hear.

| Kind | Drawn as | Changing the weight | Sound |
|---|---|---|---|
| Barbell | Bar end with plates in competition colours | Tap a plate on or off, both sides at once | Plate slides on and hits the last one; heavier plates ring lower |
| Dumbbell | A pair with the number on the head | Steps through the pairs you own | Short knock |
| Stack | Cable stack with a pin | Tap a plate to move the pin; add-on weight | Pin click, plates settling |
| Body weight | Pull-up bar, plate on a belt | Added weight, zero allowed | Chain |

Later kinds: EZ bar, trap bar, Smith machine, plate-loaded machine, kettlebell, and assisted
(negative weight).

**Loading rule.** The plate calculator finds plates per side for a target from what you own, including
how many pairs. If a target cannot be built it offers the nearest weight below and above, and never
rounds silently. This is a pure function with tests, shared by phone and watch.

**Sound.** The app plays short clips through `SoundPool`, with several takes per sound so repeats do
not sound robotic. For now they are synthesised by `core/sound/tools/make_sounds.py`. It
does not take audio focus, so your music keeps playing, and it follows the phone's silent mode.
Recordings will replace them, made by us in a gym or CC0, and each one is listed in `NOTICE`. Vibration matches the
sound and has its own switch.

## Data

### Storage

Room 3 (`androidx.room3`, 3.0.3 stable in December 2026) for records and DataStore for settings. There
are three separate database files:

| File | Holds | In the backup |
|---|---|---|
| `user.db` | Everything you typed or logged | Yes |
| `foods.db` | Generic foods from USDA and Tunisian estimates, shipped with the app, read-only | No |
| `off_cache.db` | Products fetched from Open Food Facts | No |

They are split because Open Food Facts data is under the ODbL, which asks that a database built on it be
shared under the same terms. Keeping it apart keeps your log and the USDA data out of that question.

### Tables in `user.db`

| Table | Main columns |
|---|---|
| `exercise` | id, name, kind, bar id, default rest, `custom` flag |
| `exercise_muscle` | exercise, muscle, role (main or helper) |
| `gym` | id, name, active (home and commercial gym can differ) |
| `gym_bar`, `gym_plate`, `gym_dumbbell`, `gym_stack` | gym, weight, plate pairs or stack steps |
| `plan`, `plan_day` | plan name, active; day name, weekday, order |
| `plan_exercise` | day, exercise, order, sets, rep range, target reps left, rest |
| `workout` | id, plan day, start, end, UTC offset, note, body weight that day, condition (deload or illness) |
| `workout_exercise` | workout, exercise, order, note, swapped from |
| `workout_set` | workout exercise, order, type (warm-up, working, drop, failure), grams, unit entered, reps, reps left, started at, completed at, suggested grams and reps |
| `live_session` | one row: the running workout, its phase, the lift, the chosen weight and reps, when the rest ends |
| `body_measure` | time, type (weight, waist, arm and so on), value |
| `food_custom`, `recipe`, `recipe_item` | your own foods and meals |
| `meal_entry` | local date, meal, food source and id, grams, copied name, kcal, protein, carbs, fat |
| `food_day` | local date, whether everything eaten that day is logged |
| `target` | valid from, kcal, protein, carbs, fat |

Rules that are expensive to change later:

- **Weights are whole grams**, with the unit you typed stored beside them. 45 lb is stored as 20,412 g
  and shown as 45 lb, never 45.01.
- **IDs are UUIDs made on the device**, so two devices can be merged later without renumbering.
- **Rows carry `updated_at` and `deleted_at`.** Undo and a future sync need both.
- **A meal entry copies the numbers** from the food, so a corrected product does not rewrite last month.
- **Bests, tonnage and charts are calculated from sets**, not stored. If a query proves slow, add a
  cache that can be rebuilt.
- **Every finished set is saved at once.** If Android kills the app mid-workout, it reopens on the same set.

### Kotlin types

`core/model` holds plain types with no Android in them: `Weight` (a value class over grams),
`EquipmentKind`, `Exercise`, `Gym`, `Loadout` (the plates per side), `PlanDay`, `Workout`, `WorkoutSet`,
`Food`, `Nutrients`, `MealEntry` and `BodyMeasure`. Database rows and network responses are mapped to these
and never reach a screen.

## Food

- **Search** covers `foods.db` and your own foods, so it is instant and works offline. The source is USDA
  FoodData Central, published as CC0; USDA asks to be named, so it is on the About screen.
- **Tunisian dishes** are not measured. `core/food/tools/dishes.json` holds a home recipe for each, the
  builder adds up the USDA ingredients, and every name ends in "(Tunisian estimate)".
- **Barcodes** ask Open Food Facts, then stay in the cache. Its limits are 15 product reads and 10 searches
  per minute, per user for a mobile app, and it blocks search-as-you-type. Online search is therefore a
  button you press, never something that runs while you type.
- **Missing or wrong products** are normal in a community database. If calories or a macro are missing the app
  says so and asks you to fill it in; it never shows zero for unknown.
- **Also planned:** recent foods, copy yesterday's meal, recipes, serving sizes, quick-add calories.
- **Targets** are typed by you in the first version. Later the app can estimate your real daily burn from three
  weeks of intake and weight trend. It does not suggest a target from day one, because it knows nothing yet.

Before launch: complete the API usage form Open Food Facts asks for, credit it on every product, and get the
licence split above checked by someone qualified. It is our reading, not legal advice.

## Your stats

| Stat | How it is worked out |
|---|---|
| Estimated max | Epley, `weight × (1 + reps / 30)`; working sets of 1 to 15 reps, marked as rough above 10, because the formula drifts there |
| New best | Higher estimated max than any earlier set of that exercise; the first session sets the baseline and is not celebrated |
| Tonnage | Weight × reps over working sets. Dumbbells count both hands; pull-ups count body weight plus the belt |
| Sets per muscle | A main muscle counts 1, a helper counts 0.5. Shown against a general guide of 10 to 20 a week and your usual range, the middle half of your last eight finished weeks |
| Body weight trend | Seven-day average, so one salty dinner is not a trend |
| Intake average | Finished days with something logged; empty days are left out and the count is shown |
| Consistency | Workouts done against days planned, by week. A rest day never breaks it |

Charts show gaps as gaps. A chart with fewer than three points shows the numbers instead of a line.

## Suggesting the next weight

**Version 1 is a rule you can read**, and the app shows its reason in one line:

1. Every working set reached the top of the rep range with the planned reps left, or could have: go up by the
   smallest jump you can load.
2. Every set reached the top but you did not say how hard the last one was: same weight, and it asks. A set
   without an answer never counts as on target.
3. Reps landed inside the range: same weight, aim for one more rep.
4. Below the range in two sessions running: drop about 10% to a weight you can load.

You can always change it, and the change is what gets logged.

**Version 2 may be a learned model** (`ml/`), small and running on the phone. It ships only if it predicts the
next session's reps better than the rule on lifters it has not seen, and it stays quiet when unsure. The blocker
is data: we have none, and will not invent any. It needs a public dataset whose licence allows this or exports
people choose to donate, so nothing else waits for it.

## Privacy, backup and sync

- No account, analytics or ads. The network is used only for barcodes and online food search.
- Backup is one versioned JSON file you save where you like. Restore checks the whole file before it touches
  anything. CSV export is for spreadsheets.
- Import from Strong and Hevy CSV files, once we have real files to test against.
- "Delete everything" removes all three databases and settings, and offers a backup first.
- Health Connect is off by default. First version: write finished workouts. Body weight and nutrition come later,
  each with its own switch.
- `backend/` stays a skeleton. If sync is wanted it will be optional and added after the local app is finished.

## New modules

```
core/model, core/database, core/data     as in architecture.md
core/training                            plate maths, estimated max, suggestions (plain Kotlin)
core/equipment                           drawn bars, dumbbells and stacks; metal sounds; haptics
core/figures                             exercise figures
feature/onboarding, today, train, session, library, food, stats, settings
```

## Build order

One pull request per screen or data piece. Each phase ends with an app you can use.

| Phase | Contents | Done when |
|---|---|---|
| 0. Look | New palette and type in `core/designsystem`, contrast tests, DESIGN.md; catalog replaced | Emulator screenshots match the mockup in light and dark |
| 1. Log a workout | `core/model`, `training`, `database`, `data`; Your gym, Today, Load, Lift, Rest, Finished; sound | A full workout survives the app being killed halfway, with no network |
| 2. Plan and look back | Train, Library, Exercise, Past workouts, Strength and Body stats, suggestions | You can run a program for a month without another app |
| 3. Keep it safe | Backup, restore, export, delete; settings; pounds plates; accessibility pass | Restore on a clean install gives the same log. First public release |
| 4. Food | USDA search, meals, targets, barcode, Food stats | A day of eating is logged offline apart from barcodes |
| 5. Outside the app | Live Update, widgets, Health Connect, shortcuts | Rest countdown is right on a real phone with the screen off |
| 6. Watch | Session on the wrist, tile, complication | A workout can be finished without touching the phone |
| 7. Later | Learned suggestions, optional sync, more equipment | Each only if it earns its place |

Food comes after the first release on purpose. It is close to a second app, and the training log has to be good first.

## Content that must be made

- **Figures:** the bench press is drawn; the other nine starter exercises are not. An exercise without a figure
  shows its equipment, never a placeholder person.
- **Exercises:** ten to start. Steps and muscles come from free-exercise-db (public domain). A qualified coach
  must review the form cues before release.
- **Sound recordings:** plate on, plate off, dumbbell, pin, chain, bar into rack, rest over.

## Open decisions

| Decision | Recommended | Needed by |
|---|---|---|
| Accounts and sync | None at first; optional sync later | Phase 7 |
| How rest ends with the screen off | Test the options in android-integrations.md on a real phone | Phase 5; until then the alert is only promised with the app open |
| Who records the metal | Record your own gym, so we own the sound | End of phase 1 |
| Watch without the phone nearby | Yes, sync when it is back | Phase 6 |

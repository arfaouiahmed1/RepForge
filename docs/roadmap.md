# Plan to 1.0

Where the app stands, what is left before `1.0` and what waits. Checked against the code and the
emulator screenshots of `224d550`. Nothing here has been tried on a real phone or watch yet.

## Where it stands

| Area | State |
|---|---|
| Logger: set types, editing, extra and unplanned work, stored session, rest alerts | Built |
| Notifications, forms, ranges, daily target | Built |
| Forecasts, plateau check, Strong and Hevy import, honest food averages | Built. The import is not tested against real export files |
| Effort-adjusted max and rep-max table | Maths only, no screen shows it |
| Exercise catalogue | 10 lifts. The model for load type, measure and movement pattern exists |
| Animations | Loading equipment, rest tank, new best, rep ball, tab bar. Figures do not move |
| Health Connect reads, GPS, assistant | Not started |

## Left before 1.0, in order

### 1. Motion

- Transitions between tabs and pages, predictive back with the page previewed behind, fades, and
  the figure carrying over from a card to its page.
- Feedback: numbers roll when the weight changes, the set ball fills when a set is done, rows move
  when reordered, charts and the training grid draw in.
- Every one takes its spec from `MaterialTheme.motionScheme` and shows its final state when
  animations are off.

### 2. Live Updates

- Android 17: `MetricStyle`, with the rest timer, the next load and the set count as separate
  values, and the timer in the status chip.
- Android 16: `ProgressStyle` over the whole workout, one segment per set and a mark per lift.
- Short text, few actions, nothing repeated between title and body.

### 3. Training

- Drop sets as a flow: log the set, get the next lower weight you can load, lift again with no rest.
- Estimated one-rep max, rep-max table and effort-adjusted max where you can see them.

### 4. Food

- A much larger list: USDA prepared dishes (CC0) next to the ingredients already shipped.
- Tunisian dishes, worked out from recipes over USDA ingredients and labelled as estimates.
- Macros per meal and per day.

### 5. Catalogue of about 70 lifts

- The list is in code and missing lifts are added to the log, so an existing log receives new ones.
- Only rep-counted lifts on the four drawn equipment kinds. Holds and carries wait.
- Count one dumbbell once for goblet squats and one-arm rows.
- Art in three tiers: a muscle map for every lift, about 15 shared movement drawings, and own
  artwork for the 20 most used.
- Figures with their own artwork move between a start pose and an end pose. One finished lift is
  approved before the rest are drawn.
- Source and licence of every name, muscle list and instruction goes in `NOTICE`.

### 6. Interface cleanup and fixes

- The dotted background shows through the gaps of grouped rows and reads as a dashed line.
- The food chart looks broken on the first day: an empty plot under a dashed line.
- `goal` and `daysPerWeek` are stored but no screen asks for them or uses them.
- `README.md`, `web/index.html` and `SECURITY.md` name `v0.5.0-rc.1`; the README also claims a
  rep-max table.
- Build output is tracked in `backend/bin/`.

### 7. Quality pass

- Large fonts, TalkBack, animations off, short screens, tablets and landscape.
- One round of bug fixing across the whole app.

## Ideas, not yet agreed

- Ask goal and training days at first start and pick a starting plan from the answers.
- Recent foods, copy yesterday's meal, quick-add calories.
- Suggested warm-up sets from the working weight.
- A weekly review on Today.

## After 1.0

- Wear OS beyond what it does now.
- Health Connect reads: steps and activities, deduplicated by source.
- GPS runs and walks, altitude.
- An assistant that answers from your log, with fixed replies for pain, injury, medication and
  extreme dieting.
- Adaptive daily burn, learned progression models, sync.

## Only a real device can show

Rest alert with the screen off and with exact alarms denied, Android 16 Live Update, widgets in a
launcher, barcode scanning with a camera, Health Connect, the watch app, and sounds by ear.

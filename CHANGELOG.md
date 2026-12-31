# Changelog

All notable changes are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). The version lives in `VERSION`.

## [Unreleased]

### Added

- First setup is now three steps: goal and days, your equipment, then a plan built from it that you can look
  at before you start. You can also start with the standard gym, or restore a backup or import first.
- Finishing a set slams its rep ball onto the screen and fills its arc of the ring.
- Added editorial movement figures for barbell row, cable row, lunge, hip thrust and dip (covering 47 matching lifts; the other 25 show their equipment), and a bounded two-pose back squat animation.
- Exercise pages show equipment and default rest time as pills under the title.
- Training goal and weekly workout target can now be set in Gym setup and Settings; new lifts default to matching sets and reps.
- Today shows workout pills (lifts, sets, duration, muscles) and weekly progress; You shows a grid legend, goal tile and thumbnails on best lifts.
- The training grid and muscle range bars draw themselves in, and lifts animate when reordered or filtered.
- Train shows estimated workout time, primary muscles, set badges and rest times; All lifts shows match count and equipment.
- Food and Food stats show a calorie-split bar across protein, carbs and fat, plus today's breakdown on day one.
- The workout summary shows duration, sets, lifts and a muscle map of what you trained.
- The cable stack pin and plates spring into place, the "Go" burst pops in and the new-best shape turns slowly.
- The rest clock sits on a shape that grows points as the time runs out, beats through the last three
  seconds and bursts when the rest is over.
- About 60 more lifts to choose from, each with a muscle map and three short cues. They also reach a log
  you already have.
- Strength stats show what your estimated max means for 3 to 12 reps, and a higher figure when you had
  reps left on your best set.
- Drop set: right after a set, one tap loads about a fifth less and starts again with no rest.
- About 4,700 cooked and prepared foods in the offline search, and 32 Tunisian dishes, labelled as
  estimates.
- Each meal shows its calories, protein, carbs and fat.
- Pages slide and tabs fade when you move around, and the back gesture previews where it goes.
- A lift's figure travels from the list into its page. The weight rolls when it changes and charts draw
  themselves in.

### Changed

- The workout notification is rebuilt. On Android 17 it shows weight, reps and set as large values, and
  the rest countdown in the status bar. On Android 16 its bar covers the whole workout, one stretch per lift.

### Fixed

- Strong and Hevy CSV imports now keep dumbbell, barbell, cable and bodyweight variants separate, use your
  selected weight unit for bare Weight columns, save unmatched lifts visibly in your library, and report
  only newly imported workouts.
- Storage write failures during an active workout now show a dismissible message instead of crashing the
  session, leaving the set on screen so you can retry.
- Workout summary notes and deload/sick selections now stay filled in when you return to the workout,
  add a set or add a lift, and warm-up-only workouts explain why Save is disabled.
- Screen readers now announce set completion, rest-ready state, and rest-over cues, even when animations
  are turned off.
- Barbell loading now includes a full-size button below the plate tray to remove the last added plate.
- Removing the last set from a past workout takes the empty workout out of your history and weekly count.
  Undo brings it back.

## [0.6.0] - 2026-12-26

This is a pre-release. Check on a real phone and watch before relying on it, and back up from
Settings first.

### Added

- Warm-up, working, drop and failure sets. Warm-ups stay out of your set count, weight moved,
  statistics and suggestions.
- Correct or remove a logged set, during the workout and in past workouts, and undo it.
- One more set than planned, another lift, or a whole workout without a plan.
- The last set also asks how many reps you had left.
- Mark a workout as a deload or as done while ill, and a food day as fully logged. For now this is
  only stored and backed up.
- The workout widget shows the lift you are on and when your rest ends.
- Ranges for reps, reps left and rest. Change the goal of a lift while you load it. After the shortest
  rest, the rest screen says "Ready when you are".
- Buttons in the workout notification: Done, +15 s and Skip. They also work when Android has closed
  the app. If you swipe the notification away, it stays away for that workout; the end of a rest
  still rings.
- The rest screen tells you when Android does not allow exact alarms, and opens the setting.
- A calorie target counts as reached within 5%, or a margin you choose. You can also follow calories and
  protein only.
- Your weekly sets per muscle, next to what you usually do and a general guide of 10 to 20 sets.
- Sets of 11 to 15 reps now give an estimated max, marked as a rough one.
- Effort-adjusted estimated max and rep-max table helpers, plus Strong and Hevy CSV import in
  Settings.
- Front and back muscle map on the exercise screen showing primary and secondary muscles from data.
- Split exercise load/measure/pattern model and feature-scoped Health Connect permission sets as
  foundations for a larger catalogue and future activity reads.
- Undo after removing a weigh-in.

### Changed

- All ten starter exercises now use editorial vector illustrations, replacing the procedural rig.
- The body-weight forecast fits raw daily weigh-ins instead of overlapping seven-day averages.
- Plateau warnings check whether your trend since the last best is flat or falling instead of firing
  after a single high day.
- Food stats count days with unknown calories explicitly instead of treating them as zero.
- Training a day off-schedule rotates forward instead of repeating that day immediately.
- The app now remembers where you are in a workout after Android has closed it.
- A set without an answer for reps left no longer counts as on target. RepForge then says what it does not know
  and keeps the weight.
- The daily target starts with calories, then protein and fat in grams. Carbs take what is left unless
  you set them.
- A weigh-in starts from your last one and asks again after a large jump.
- Own foods and typed barcodes are checked for impossible numbers.
- Forms have one flat style, and Save stays above the keyboard.
- The notification keeps one layout through sets and rests, orange for a set and blue for a rest.
- Backups have a new format. This version reads older backups; older versions cannot read new ones.

### Fixed

- The totals on the You screen are no longer cut off, and pages fade out under the tab bar.
- The strength forecast starts as wide as your last weeks vary, not as a single point.
- The end of a rest sounds on every screen of the app, not only on the rest screen.
- The plus button for a portion no longer turns 9,990 g into 1,000 g.

## [0.5.0] - 2026-12-25

The first version of the app rebuilt from scratch. It does not read data from the 0.4.0 beta.

This is a pre-release. The screens were checked on an emulator, not yet on a real phone or watch,
so back up from Settings before you rely on it.

### Added

- Workouts: load the bar plate by plate, lift, rest and save. RepForge suggests the next weight
  from your past sessions and says why.
- A notification that shows the set to do, then counts down the rest.
- A plan with training days, sets, rep ranges and rest times, and a library of exercises with
  drawings and instructions. You can add your own.
- Statistics: estimated one-rep max, where a lift is heading, plateaus, weight moved per week,
  and a calendar of past workouts.
- A food diary with calories and macros, offline search, barcode scanning and your own foods.
  Unknown barcodes are looked up in Open Food Facts.
- Your profile: training days as a grid, weeks on plan, best lifts, and body weight with a
  seven-day average and a forecast.
- Colours, backgrounds, type width and app icons to choose from, in light and dark.
- Two home screen widgets: the next workout, and your training days.
- Backup to a file, export to CSV, and sharing workouts with Health Connect if you turn it on.
- A Wear OS app that logs the same workouts. It is at an earlier stage than the phone app.

Everything is stored on your phone. There is no account.

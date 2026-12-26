# Changelog

All notable changes are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). The version lives in `VERSION`.

## [Unreleased]

### Added

- Warm-up, working, drop and failure sets. Warm-ups stay out of your set count, weight moved,
  statistics and suggestions.
- Correct or remove a logged set, during the workout and in past workouts, and undo it.
- One more set than planned, another lift, or a whole workout without a plan.
- The last set also asks how many reps you had left.
- Mark a workout as a deload or as done while ill, and a food day as fully logged. For now this is
  only stored and backed up.
- The workout widget shows the lift you are on and when your rest ends.

### Changed

- The app now remembers where you are in a workout after Android has closed it.
- Backups have a new format. This version reads older backups; older versions cannot read new ones.

### Fixed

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

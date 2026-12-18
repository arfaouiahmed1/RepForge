# Android integrations plan

What RepForge uses from the Android platform beyond its own screens, what the official docs say
about each, and what is still unverified. Every fact below was read from developer.android.com in
December 2026; "unverified" means the page did not say, so test it before relying on it.

## The surfaces, in priority order

| # | Surface | What it does for a lifter | Needs |
|---|---|---|---|
| 1 | Live Update notification | Shows set progress and the rest countdown on the lock screen and as a status-bar chip, so you never open the app to see the timer | Android 16 (API 36) for the promoted version; a normal ongoing notification elsewhere |
| 2 | Rest-end alert and haptics | A distinct buzz when rest is over, even with the screen off | `VIBRATE`, a reliable wake-up (see Open decisions) |
| 3 | Home-screen widgets | Start today's workout, see streak and week volume, resume a session | Jetpack Glance |
| 4 | Wear OS app | Complete sets from the wrist, rest timer, tile and complications | Wear OS 3+, Data Layer, Ongoing Activity |
| 5 | Health Connect | Write finished workouts so other health apps see them; optionally read bodyweight | Health Connect permissions and a privacy policy |
| 6 | Launcher shortcuts, Quick Settings tile, Assistant | Start a workout from the icon, the shade or by voice | `ShortcutManager`, `TileService`, App Actions |
| 7 | Reminders and weekly summary | Opt-in nudges on training days | `POST_NOTIFICATIONS` (runtime on Android 13+) |

## What the docs say

**Live Updates (Android 16)**
- Built from a notification with `Notification.ProgressStyle` (new in API 36): `Segment`s and `Point`s
  can mark sets and exercises. Also works with standard, BigText, Call and Metric styles.
- Needs the manifest permission `POST_PROMOTED_NOTIFICATIONS` and a request to promote
  (`setRequestPromotedOngoing(true)`). The notification must be ongoing, have a content title, and
  not use custom RemoteViews or be colorized. The channel cannot be `IMPORTANCE_MIN`.
- Meant for ongoing, user-initiated, time-sensitive things; the docs' own example is starting a
  workout. The user can switch it off per app, so check `canPostPromotedNotifications()` and
  offer a way to `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS`.
- The status-bar chip is at most 96 dp wide. It takes short text via `setShortCriticalText`, or a
  timer via `setUsesChronometer` plus `setChronometerCountdown` (countdown shows from 2 minutes
  ahead). Do not repost an update the user dismissed; watch `setDeleteIntent`.
- Unverified: the docs name no fallback for older Android, say OEMs may add their own rules, and do
  not say whether the system ticks a chronometer while the app is not running.

**Keeping a workout alive in the background**
- Foreground services need a declared type on Android 14+. The `health` type needs one of:
  `ACTIVITY_RECOGNITION`, `READ_HEART_RATE`, `BODY_SENSORS` (up to API 35) or the manifest's
  `HIGH_SAMPLING_RATE_SENSORS`. A rest timer alone does not qualify. Play Console must declare
  foreground-service types.
- Exact alarms: `SCHEDULE_EXACT_ALARM` is user-granted and not pre-granted on Android 13+;
  `USE_EXACT_ALARM` is granted automatically but limited to alarm-style use cases. Unverified:
  whether `setAlarmClock()` needs a permission.
- Notification posting needs `POST_NOTIFICATIONS` at runtime on Android 13+, and posts can be
  dropped if sent too often.

**Haptics**
- Android 16's `VibrationEffect.Builder` (presets such as `PRESET_CLICK` and `PRESET_TICK`, envelopes)
  supersedes `VibrationEffect.Composition`, with automatic fallback except for the waveform-envelope
  builder. Any `VibrationEffect` needs `VIBRATE`; `View.performHapticFeedback` needs no permission.
  Background vibration must use alarm audio attributes. Respect the user's touch-feedback setting.

**Widgets**
- Jetpack Glance builds widgets with Compose-style Kotlin, but it is not interoperable with normal
  Compose UI. Use `SizeMode.Responsive`, `ActionCallback` for taps, `updateAppWidgetState` plus
  `update()` to refresh, WorkManager for slow work, and `providePreview` on Android 15+. Widgets
  take touch and vertical swipe only. Provider XML: `targetCellWidth/Height`, resize bounds,
  `description`, `previewLayout`.
- Quality tiers from the widget quality page: Tier 1 (featured) needs resizing to 2x1 plus at least two
  of 1x1, 2x2, 4x2, 4x4, a header, light and dark palettes, a unique description, the system corner
  radius, no custom padding, the system loading state and launch transition. Every widget needs 48 dp
  touch targets, accurate picker previews, empty states, and one primary use case.
- Unverified: Glance's current stable version and its Material 3 / dynamic colour support.

**Wear OS**
- Tiles use ProtoLayout and the Tiles library, not Compose, and run in a separate process: keep them
  light and cache data. Complications supply data (short text, long text, ranged value, small image)
  that watch faces render.
- Ongoing Activity: from Wear OS 7, pair an ongoing notification with an `OngoingActivity` or a Live
  Update; tracked workouts are a stated use and a Wear quality requirement (WO-V4). It needs a
  static icon and a touch intent or it throws.
- Health Services (`ExerciseClient`) records workouts on the watch. Unverified: whether a
  strength-training exercise type exists there.
- Phone to watch: the Data Layer (`DataClient`, `MessageClient`) for control and small state. Google
  says to use your own cloud for saving workouts. Package name and signing key must match on both.

**Health Connect**
- Built into Android 14+; a Play Store app on 13 and older. Declare `READ_`/`WRITE_` permissions in the
  manifest and request them at runtime. The app needs an activity that shows its privacy policy for
  `ACTION_SHOW_PERMISSIONS_RATIONALE`, and Play Console needs the data types declared.
- Relevant types: `ExerciseSessionRecord` (including `EXERCISE_TYPE_STRENGTH_TRAINING` and
  `EXERCISE_TYPE_WEIGHTLIFTING`), `HeartRateRecord`, `WeightRecord`, `TotalCaloriesBurnedRecord`.
  Reads reach back 30 days before permission was granted unless `READ_HEALTH_DATA_HISTORY` is held.

**Shortcuts, Quick Settings, Assistant**
- Quick Settings tile: `TileService` with `BIND_QUICK_SETTINGS_TILE`; the docs' fitness example is
  "start a workout". The user adds it, or on Android 13+ the app can ask via `requestAddTileService()`.
  At most two tiles per app.
- Shortcuts: static, dynamic and pinned; launchers show about four. Keep sensitive data out of them.
- Assistant: the built-in intent `actions.intent.START_EXERCISE` is declared as a capability in
  `shortcuts.xml` (`actions.xml` is deprecated).

## Open decisions (these change the build)
1. **How the rest timer survives the screen turning off.** Options: a foreground service (needs a type
   we can justify, for example by reading heart rate from the watch), or a Live Update whose countdown
   the system draws plus a wake-up for the end-of-rest buzz (needs exact-alarm permission or accepts a
   late buzz). Prototype both on real devices before choosing.
2. **Health Connect scope for v1.** Recommended: write finished workouts only. Reading heart rate or
   bodyweight adds permissions, a Play declaration and privacy copy.
3. **Older Android.** Live Updates are Android 16 only; below that we ship a standard ongoing
   notification with the same content. Confirm that is acceptable for the 28+ minSdk.
4. **Wear: standalone or companion.** Standalone means the watch keeps a session without the phone.

## Agents for this track
Design (HTML mockups on the shared design system, in `design/mockups/`):
- **Widgets:** Today, Streak and volume, and Active workout, each at several sizes, in light, dark and
  dynamic colour, with picker previews, empty and loading states.
- **Notifications and Live Updates:** status-bar chip, lock screen, expanded shade (sets as segments,
  exercises as points), rest countdown, rest-end alert, new-best, reminder, weekly summary, and the
  pre-Android-16 fallback, plus the permission prompts and the "Live updates are off" recovery.
- **Wear surfaces:** tile, complications, Ongoing Activity on the watch face and recents.
- **Launcher and system:** themed icon, long-press shortcuts, Quick Settings tile states, Assistant voice
  flow, share sheet summary.
- **Integrations screens:** Health Connect connect and rationale, notification and alarm permission
  explainers, export and import, delete data.

Build (Kotlin, verified by CI): a session service and notification, Glance widgets, Wear tile and
complications, Health Connect writer, shortcuts and tile, haptics. None starts before its mockup is
approved and the open decisions above are settled.

#!/usr/bin/env bash
# Install the debug app on the running emulator, walk through a first workout and photograph
# each screen. Usage: scripts/screenshots.sh light|dark. Writes screenshots/<theme>-<step>.png, and in the light
# theme short clips of the moving parts, screenshots/<name>.mp4.
set -euo pipefail

theme=${1:?light or dark}
package=com.repforge.app.debug
mkdir -p screenshots

# Runs however the walk ends, so a crash halfway is reported instead of a missing button.
check_log() {
  local status=$?
  if adb logcat -d -b crash | grep -q "$package"; then
    adb logcat -d -b crash
    status=1
  fi
  if adb logcat -d -b events | grep am_anr | grep "$package"; then
    status=1
  fi
  exit "$status"
}
trap check_log EXIT

adb install -r app/build/outputs/apk/debug/*.apk

shot() { sleep 2 && adb exec-out screencap -p >"screenshots/$theme-$1.png"; }

# The emulator's own apps sometimes freeze at boot and their dialog covers ours. Our own freezes are
# read from the log at the end.
dismiss_frozen_app() {
  if grep -q "isn&apos;t responding\|isn't responding" <<<"$1"; then
    local wait left top right bottom
    wait=$(tr '>' '\n' <<<"$1" |
      sed -n 's/.*text="Wait".*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1)
    adb shell am force-stop com.android.launcher3 || true
    adb shell am force-stop com.google.android.apps.nexuslauncher || true
    # A frozen System UI cannot be stopped, and back does not close its dialog.
    if [[ -n $wait ]]; then
      read -r left top right bottom <<<"$wait"
      adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
    else
      adb shell input keyevent KEYCODE_BACK
    fi
    adb shell am start -W -n "$package/com.repforge.app.LauncherForest" >/dev/null
  fi
}

dump_ui() {
  adb shell rm -f /sdcard/ui.xml
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb shell cat /sdcard/ui.xml 2>/dev/null || true
}

open_shade() {
  adb shell cmd statusbar expand-notifications
  sleep 2
}

close_shade() {
  adb shell cmd statusbar collapse
  sleep 1
}

# Tries uiautomator briefly, then falls back to screen-ratio coordinates if a live chronometer blocks idle.
tap_or_xy() {
  local label=$1 x_permille=$2 y_permille=$3 bounds screen size w h
  for _ in 1 2 3; do
    screen=$(dump_ui)
    bounds=$(tr '>' '\n' <<<"$screen" | grep -iE "(text|content-desc)=\"$label\"" |
      sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | head -1) || true
    if [[ -n $bounds ]]; then
      read -r left top right bottom <<<"$bounds"
      adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
      return
    fi
    sleep 1
  done
  size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -n 1)
  w=${size%x*}
  h=${size#*x}
  adb shell input tap $((w * x_permille / 1000)) $((h * y_permille / 1000))
}

# Taps the middle of the element whose text or description matches the pattern: the first one, or the
# last when the second argument says so.
tap() {
  local bounds screen pick="head"
  [[ ${2:-first} == last ]] && pick="tail"
  for _ in $(seq 10); do
    screen=$(dump_ui)
    dismiss_frozen_app "$screen"
    bounds=$(tr '>' '\n' <<<"$screen" | grep -E "(text|content-desc)=\"$1\"" |
      sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | "$pick" -1) || true
    if [[ -n $bounds ]]; then
      read -r left top right bottom <<<"$bounds"
      adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
      return
    fi
    sleep 1
  done
  adb exec-out screencap -p >"screenshots/$theme-stuck.png"
  echo "Nothing on screen matches: $1" >&2
  return 1
}

# Scrolls until the element is on screen, then taps it. Scrolls down unless told how far, and which way.
tap_below() {
  local _
  for _ in $(seq 8); do
    grep -qE "(text|content-desc)=\"$1\"" <<<"$(dump_ui)" && break
    scroll "${2:-800}"
  done
  tap "$1"
}

type_in() {
  tap "$1"
  adb shell input text "$2"
  # Hides the keyboard, which may cover the next field.
  adb shell input keyevent KEYCODE_ESCAPE
}

# Films the next few seconds, while the walk goes on. A still cannot show how something moves.
recorder=
record() {
  [[ $theme == light ]] || return 0
  clip=$1
  adb shell screenrecord --size 540x1200 --time-limit "$2" "/sdcard/$clip.mp4" &
  recorder=$!
  sleep 1
}

# Waits for the clip to reach its length and fetches it. A missing clip does not stop the walk.
save_clip() {
  [[ -n $recorder ]] || return 0
  wait "$recorder" || echo "Recording $clip failed" >&2
  adb pull "/sdcard/$clip.mp4" "screenshots/$clip.mp4" >/dev/null || true
  recorder=
}

# The seconds left on the rest clock, or nothing when there is no clock on screen.
rest_left() {
  dump_ui | tr '>' '\n' | sed -n 's/.*text="\([0-9]*\):\([0-9][0-9]\)".*/\1 \2/p' | head -1 |
    awk '{ print $1 * 60 + $2 }'
}

# Moves the page up by the given number of pixels, a third of a screen unless told otherwise.
scroll() {
  adb shell input swipe 500 1700 500 $((1700 - ${1:-800})) 400
  sleep 1
}

# Stops the process the way Android does to an app in the background. The alarms it has set stay.
kill_in_background() {
  adb shell input keyevent KEYCODE_HOME
  for _ in 1 2 3 4 5 6 7 8 9 10; do
    sleep 1
    adb shell am kill "$package"
    if ! adb shell pidof "$package" >/dev/null; then return; fi
  done
  echo "The app is still running" >&2
  return 1
}

wait_for_notification() {
  local posted
  for _ in $(seq 60); do
    posted=$(adb shell dumpsys notification --noredact)
    if grep -q "$1" <<<"$posted"; then return; fi
    sleep 2
  done
  echo "No notification says: $1" >&2
  return 1
}

adb shell cmd uimode night "$([[ $theme == dark ]] && echo yes || echo no)"
adb shell pm clear "$package" >/dev/null
adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS
adb shell am start -W -n "$package/com.repforge.app.LauncherForest" >/dev/null
sleep 4
dismiss_frozen_app "$(adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml)"
shot 01-welcome
tap "Set up my gym"
shot 02-goal
tap "Next: Your gym"
shot 02-gym
tap "Next: Your plan"
shot 02-plan
tap "Start with this plan"
shot 03-today
scroll
shot 04-today-end
tap "Start"
shot 05-load-empty
tap "Add 20 kg to each side"
tap "Add 10 kg to each side"
tap "Add 1.25 kg to each side"
shot 06-load
tap ".* reps, .* left"
shot 06-goal
adb shell input keyevent KEYCODE_BACK
tap "Start set 1"
shot 07-lift
record set-done 10
tap "Done"
save_clip
shot 08-rest
adb shell input keyevent KEYCODE_HOME
sleep 1
open_shade
shot 09-rest-notification
tap_or_xy "\+15 s" 210 466
sleep 1
tap_or_xy "Skip" 355 466
wait_for_notification "82.5 kg.*, set 2 of"
shot 09-set-notification
close_shade
adb shell am start -W -n "$package/com.repforge.app.LauncherForest" >/dev/null
sleep 1
shot 10-load-second
tap "Logged sets"
shot 10-logged-sets
tap ".* × .*"
shot 10-edit-set
tap "Save set"
# A second set, to film a rest running out: take off all but the last seconds and let it end.
tap "Start set 2"
tap "Done"
shot 10-rest-drop-set
record rest-end 30
tap "−15"
for _ in $(seq 2 $((($(rest_left) - 5) / 15))); do
  adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
done
save_clip
shot 10-after-rest
tap "Skip or finish"
shot 11-skip-or-finish
tap "Finish workout"
shot 12-summary
tap "Save workout"
shot 13-today-after

tap "Train" last
shot 14-train

# A workout without a plan, with a rest that ends after the process has died.
adb shell appops set "$package" SCHEDULE_EXACT_ALARM allow
scroll
tap "Start without a plan"
shot 14-unplanned
tap "Add a lift"
shot 14-unplanned-add-lift
tap "Bench press"
tap "Warm-up"
tap "Start warm-up"
tap "Done"
tap "−15"
# The same button again, without looking for it each time.
for _ in 1 2 3 4 5 6; do
  adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
done
kill_in_background
wait_for_notification "Rest is over"
open_shade
shot 14-unplanned-rest-over
# Logs a set although the process has died.
tap "Done"
wait_for_notification "Next: Bench press, .*, set 2 of"
close_shade
adb shell am start -W -n "$package/com.repforge.app.LauncherForest" >/dev/null
tap "Logged sets"
tap ".* × .*"
tap "Remove set"
shot 14-unplanned-removed
tap "Skip rest"
tap "Skip or finish"
tap "Finish workout"
tap_below "Discard workout"
tap "Discard"
# A tab that is opened again starts at the top.
tap "Today" last
tap "Train" last
tap "All lifts"
shot 15-library
tap_below "Bench press"
shot 16-exercise
tap "Back"
tap "Back"

tap "Food" last
tap "Set a daily target"
type_in "Calories" 2600
type_in "Protein" 160
type_in "Fat" 80
shot 17-target
tap "Save"
# The first one opens the search, the second one is its text field.
tap "Search foods"
sleep 1
type_in "Search foods" banana
shot 18-food-search
tap "Banana.*"
shot 19-portion
tap "Add"
shot 20-food
scroll
shot 21-food-end
scroll -800
tap "Scan a barcode"
shot 22-scan-permission
# The permission dialog belongs to the system and its wording changes, so decline it with back.
adb shell input keyevent KEYCODE_BACK
shot 23-scan
tap "Back"

tap "Stats" last
shot 24-strength
scroll
shot 25-strength-end
scroll -800
tap "Food"
shot 26-food-stats

tap "You" last
shot 27-you
# The tiles above it leave this button at the floating tabs, which would take the tap.
scroll 500
tap "Log body weight"
type_in "Body weight" 82.4
shot 28-weigh-in
tap "Save"
sleep 1
scroll
shot 29-you-end
scroll -800
tap "Log body weight"
shot 29-weigh-in-again
adb shell input keyevent KEYCODE_BACK
# A closing sheet can swallow a swipe, so scroll up until the header buttons are back.
tap_below "Past workouts" -1200
shot 30-history
tap "Back squat"
shot 30-history-sets
adb shell input keyevent KEYCODE_BACK
tap "Back"
tap "Settings"
shot 31-settings
tap "Colours, background, type and icon"
shot 32-look
tap "Cobalt"
tap "Dots"
scroll
shot 33-look-end
tap "Wide"
scroll -800
shot 34-look-cobalt
tap "Back"
scroll 1200
shot 35-settings-end
scroll -1200
tap "Back"
shot 36-you-cobalt
tap "Today" last
shot 37-today-cobalt

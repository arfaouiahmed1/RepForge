#!/usr/bin/env bash
# Install the debug app on the running emulator, walk through a first workout and photograph
# each screen. Usage: scripts/screenshots.sh light|dark. Writes screenshots/<theme>-<step>.png.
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
    adb shell am force-stop com.android.launcher3
    adb shell input keyevent KEYCODE_BACK
    adb shell am start -W -n "$package/com.repforge.app.MainActivity" >/dev/null
  fi
}

# Taps the middle of the element whose text or description matches the pattern: the first one, or the
# last when the second argument says so.
tap() {
  local bounds screen pick="head"
  [[ ${2:-first} == last ]] && pick="tail"
  for _ in 1 2 3 4 5 6 7 8; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    screen=$(adb shell cat /sdcard/ui.xml)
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

type_in() {
  tap "$1"
  adb shell input text "$2"
  # Hides the keyboard, which may cover the next field.
  adb shell input keyevent KEYCODE_ESCAPE
}

adb shell cmd uimode night "$([[ $theme == dark ]] && echo yes || echo no)"
adb shell pm clear "$package" >/dev/null
adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS
adb shell am start -W -n "$package/com.repforge.app.MainActivity" >/dev/null
sleep 4
dismiss_frozen_app "$(adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml)"
shot 1-welcome
tap "Set up my gym"
shot 2-gym
tap "Save my gym"
shot 3-today
tap "Start"
shot 4-load-empty
tap "Add 20 kg to each side"
tap "Add 10 kg to each side"
tap "Add 1.25 kg to each side"
shot 5-load
tap "Start set 1"
shot 6-lift
tap "Done"
shot 7-rest
adb shell cmd statusbar expand-notifications
shot 7-rest-notification
adb shell cmd statusbar collapse
sleep 1
tap "Skip rest"
shot 8-load-second
tap "Skip or finish"
shot 9-skip-or-finish
tap "Finish workout"
shot 10-summary
tap "Save workout"
shot 11-today-after

tap "Train"
shot 12-train
tap "All lifts"
shot 13-library
tap "Bench press"
shot 14-exercise
tap "Back"
tap "Back"
tap "Past workouts"
shot 15-history
tap "Back"

tap "Food" last
tap "Set a daily target"
type_in "Calories" 2600
type_in "Protein" 160
type_in "Carbs" 300
type_in "Fat" 80
shot 16-target
tap "Save"
tap "Add to Breakfast"
type_in "Search foods" banana
shot 17-food-search
tap "Banana.*"
shot 18-portion
tap "Add"
shot 19-food
# The last meal starts below the tabs.
adb shell input swipe 500 1600 500 700 300
sleep 1
tap "Add to Snacks"
tap "Scan a barcode"
shot 20-scan-permission
# The permission dialog belongs to the system and its wording changes, so decline it with back.
adb shell input keyevent KEYCODE_BACK
shot 21-scan
tap "Back"
tap "Back"

tap "Stats"
shot 22-strength
tap "Body"
shot 23-body
tap "Food"
shot 24-food-stats
tap "Today"
tap "Settings"
shot 25-settings
adb shell input swipe 500 1800 500 600 300
shot 26-settings-end

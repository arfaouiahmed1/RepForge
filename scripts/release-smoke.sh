#!/usr/bin/env bash
# Install the R8 release APK on an emulator, verify launch stability and walk key screens.
# Usage: scripts/release-smoke.sh <api-level> <apk-path>
set -euo pipefail

api=${1:?api level}
apk_input=${2:?apk path or directory}
if [[ -d $apk_input ]]; then
  apk=$(find "$apk_input" -name '*.apk' | head -n 1)
else
  apk=$apk_input
fi
if [[ -z $apk || ! -f $apk ]]; then
  echo "No APK found at: $apk_input" >&2
  exit 1
fi
echo "Testing $apk on API $api"
package=com.repforge.app
out=compat/api-$api
mkdir -p "$out"

save_logs() {
  local status=$?
  adb logcat -d -b crash >"$out/crash.log" || true
  adb logcat -d -v time >"$out/full.log" || true
  if grep -q "$package" "$out/crash.log" || grep -q "FATAL EXCEPTION" "$out/crash.log"; then
    echo "=== CRASH ON API $api ===" >&2
    cat "$out/crash.log" >&2
    status=1
  fi
  if adb logcat -d -b events | grep -q "am_anr.*$package"; then
    echo "=== ANR ON API $api ===" >&2
    adb logcat -d -b events | grep "am_anr.*$package" >&2
    status=1
  fi
  adb exec-out screencap -p >"$out/final.png" || true
  exit "$status"
}
trap save_logs EXIT

adb logcat -c
# A fresh install starts with no data. "pm clear" can finish late and kill the app just launched.
adb uninstall "$package" >/dev/null 2>&1 || true
adb install "$apk"
if [[ $api -le 29 ]]; then
  adb shell settings put global window_animation_scale 0 || true
  adb shell settings put global transition_animation_scale 0 || true
  adb shell settings put global animator_duration_scale 0 || true
fi
if [[ $api -ge 33 ]]; then
  adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS || true
fi

# The emulator's own launchers sometimes freeze at boot and their ANR dialog covers our app.
dismiss_frozen_app() {
  if grep -q "isn&apos;t responding\|isn't responding" <<<"$1"; then
    adb shell am force-stop com.android.launcher3 || true
    adb shell am force-stop com.google.android.apps.nexuslauncher || true
    adb shell input keyevent KEYCODE_BACK
    adb shell am start -W -n "$package/com.repforge.app.LauncherForest" >/dev/null
  fi
}

adb shell am start -W -n "$package/com.repforge.app.LauncherForest" >"$out/launch.txt" 2>&1 || true
sleep 6

if ! adb shell pidof "$package" >/dev/null 2>&1; then
  echo "App process is not running 6s after launch on API $api" >&2
  exit 1
fi
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
dismiss_frozen_app "$(adb shell cat /sdcard/ui.xml 2>/dev/null || true)"
adb exec-out screencap -p >"$out/01-welcome.png"

tap() {
  local label=$1
  local pick=${2:-first}
  local head_or_tail="head"
  [[ $pick == last ]] && head_or_tail="tail"
  local bounds screen
  for _ in $(seq 10); do
    adb shell rm -f /sdcard/ui.xml
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    screen=$(adb shell cat /sdcard/ui.xml 2>/dev/null || true)
    dismiss_frozen_app "$screen"
    bounds=$(tr '>' '\n' <<<"$screen" | grep -iE "(text|content-desc)=\"$label\"" |
      sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p' | "$head_or_tail" -1) || true
    if [[ -n $bounds ]]; then
      read -r left top right bottom <<<"$bounds"
      adb shell input tap $(((left + right) / 2)) $(((top + bottom) / 2))
      sleep 2
      return 0
    fi
    sleep 1
  done
  echo "Element not found on API $api: $label" >&2
  adb exec-out screencap -p >"$out/stuck.png" || true
  return 1
}

# Android 9's uiautomator waits for 500ms of UI idle, which never happens while Rest ticks every 200ms.
tap_skip_rest() {
  if [[ $api -le 29 ]]; then
    local size w h
    size=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -n 1)
    w=${size%x*}
    h=${size#*x}
    adb shell input tap $((w / 2)) $((h * 88 / 100))
    sleep 2
  else
    tap "Skip rest"
  fi
}

tap "Set up my gym"
tap "Next: Your gym"
adb exec-out screencap -p >"$out/02-gym.png"
tap "Next: Your plan"
tap "Start with this plan"
adb exec-out screencap -p >"$out/03-today.png"
tap "Start"
adb exec-out screencap -p >"$out/04-load.png"
tap "Start set 1"
adb exec-out screencap -p >"$out/05-lift.png"
tap "Done"
adb exec-out screencap -p >"$out/06-rest.png"
tap_skip_rest
adb shell input keyevent KEYCODE_BACK
sleep 1
tap "Food" last
adb exec-out screencap -p >"$out/07-food.png"
tap "Stats" last
adb exec-out screencap -p >"$out/08-stats.png"
tap "You" last
adb exec-out screencap -p >"$out/09-you.png"
echo "API $api release smoke passed"

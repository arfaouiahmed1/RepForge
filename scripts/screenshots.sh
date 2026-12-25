#!/usr/bin/env bash
# Install the debug app on the running emulator and photograph it, scrolling down page by
# page, in light and dark. Writes screenshots/<theme>-<page>.png.
set -euo pipefail

package=com.repforge.app.debug
pages=5
mkdir -p screenshots
adb install -r app/build/outputs/apk/debug/*.apk
read -r width height < <(adb shell wm size | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1)

for theme in light dark; do
  adb shell cmd uimode night "$([[ $theme == dark ]] && echo yes || echo no)"
  adb shell am force-stop "$package"
  adb shell monkey -p "$package" -c android.intent.category.LAUNCHER 1 >/dev/null
  sleep 8
  for page in $(seq 1 "$pages"); do
    adb exec-out screencap -p >"screenshots/$theme-$page.png"
    adb shell input swipe $((width / 2)) $((height * 3 / 4)) $((width / 2)) $((height / 4)) 800
    sleep 2
  done
done

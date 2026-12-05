#!/usr/bin/env bash
set -euo pipefail
APK="$1"
PKG=com.hatkid.mkxpz.debug
mkdir -p rpgm-smoke-report
adb install -r "$APK"
failed=0
for rgss in 1 2 3; do
  adb shell am force-stop "$PKG"
  adb logcat -c
  adb shell am start -W -n "$PKG/com.hatkid.mkxpz.ForjaSmokeActivity" --ei rgss "$rgss"
  dir="files/forja-smoke/rgss$rgss"
  started=0
  for attempt in $(seq 1 45); do
    if adb shell run-as "$PKG" cat "$dir/forja-smoke-started.txt" 2>/dev/null | grep -q 'graphics initialized'; then
      started=1; break
    fi
    sleep 2
  done
  saved=0
  case "$rgss" in 1) ext=rxdata;; 2) ext=rvdata;; 3) ext=rvdata2;; esac
  if adb shell run-as "$PKG" cat "$dir/forja-smoke-saves.txt" 2>/dev/null | grep -q "save routing confirmed" && adb shell run-as "$PKG" test -f "files/forja-smoke/saves-rgss$rgss/Save01.$ext" && ! adb shell run-as "$PKG" test -f "$dir/Save01.$ext"; then saved=1; fi
  input=0
  if [ "$started" = 1 ]; then
    adb exec-out screencap -p > "rpgm-smoke-report/rgss$rgss.png"
    for attempt in $(seq 1 8); do
      adb shell input keyevent KEYCODE_ENTER
      adb shell input keyevent KEYCODE_Z
      sleep 1
      if adb shell run-as "$PKG" cat "$dir/forja-smoke-input.txt" 2>/dev/null | grep -q 'input received'; then
        input=1; break
      fi
    done
  fi
  adb logcat -d -v threadtime > "rpgm-smoke-report/rgss$rgss-logcat.txt"
  printf 'RGSS%s graphics=%s input=%s saves=%s\n' "$rgss" "$started" "$input" "$saved" | tee -a rpgm-smoke-report/results.txt
  if [ "$started" != 1 ] || [ "$input" != 1 ] || [ "$saved" != 1 ]; then failed=1; fi
done
adb shell am force-stop "$PKG"
exit "$failed"

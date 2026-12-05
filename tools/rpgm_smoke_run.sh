#!/usr/bin/env bash
set -euo pipefail
APK="$1"
PKG="${2:-com.hatkid.mkxpz.debug}"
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
  menu=0
  capture=0
  if [ "$started" = 1 ]; then
    adb exec-out screencap -p > "rpgm-smoke-report/rgss$rgss.png"
    if python3 tools/rpgm_touch.py "Forja Menu" "rpgm-smoke-report/rgss$rgss-menu-before.xml" &&
       python3 tools/rpgm_touch.py "Ocultar / mostrar controles" "rpgm-smoke-report/rgss$rgss-menu.xml" &&
       python3 tools/rpgm_touch.py "Forja Menu" "rpgm-smoke-report/rgss$rgss-hidden.xml" &&
       python3 tools/rpgm_touch.py "Ocultar / mostrar controles" "rpgm-smoke-report/rgss$rgss-menu2.xml"; then
      menu=1
    fi
    if python3 tools/rpgm_touch.py "Forja Captura" "rpgm-smoke-report/rgss$rgss-camera.xml"; then
      for attempt in $(seq 1 10); do
        if adb shell run-as "$PKG" test -s "files/forja-smoke-captures/rgss$rgss.png"; then
          adb exec-out run-as "$PKG" cat "files/forja-smoke-captures/rgss$rgss.png" > "rpgm-smoke-report/rgss$rgss-scene.png"
          capture=1;break
        fi
        sleep 1
      done
    fi
    if python3 tools/rpgm_touch.py "Forja OK" "rpgm-smoke-report/rgss$rgss-ok.xml"; then
      for attempt in $(seq 1 8); do
        if adb shell run-as "$PKG" cat "$dir/forja-smoke-input.txt" 2>/dev/null | grep -q 'input received'; then input=1;break;fi
        sleep 1
      done
    fi
  fi
  adb logcat -d -v threadtime > "rpgm-smoke-report/rgss$rgss-logcat.txt"
  printf 'RGSS%s graphics=%s touch=%s saves=%s menu=%s capture=%s\n' "$rgss" "$started" "$input" "$saved" "$menu" "$capture" | tee -a rpgm-smoke-report/results.txt
  if [ "$started" != 1 ] || [ "$input" != 1 ] || [ "$saved" != 1 ] || [ "$menu" != 1 ] || [ "$capture" != 1 ]; then failed=1; fi
done
adb shell am force-stop "$PKG"
exit "$failed"

#!/usr/bin/env bash
set -euo pipefail
APK="$1"
PKG="${2:-com.hatkid.mkxpz.debug}"
DIRECT="${3:-0}"
mkdir -p rpgm-smoke-report
: > rpgm-smoke-report/results.txt
adb install -r "$APK"
if [ "$DIRECT" = 1 ]; then adb shell appops set "$PKG" MANAGE_EXTERNAL_STORAGE allow; fi
failed=0
# Count real accessibility nodes, not labels inferred from a screenshot.
expect_ok(){
  python3 -c 'import sys, xml.etree.ElementTree as ET; n=sum(x.get("content-desc")=="Forja OK" for x in ET.parse(sys.argv[1]).iter("node")); expected=int(sys.argv[2]); print("Forja OK nodes=%d expected=%d"%(n,expected)); sys.exit(n!=expected)' "$1" "$2"
}
# Read the real application namespace observation; never infer success from OpenGL logs.
observe(){
  adb exec-out run-as "$PKG" cat files/forja-direct-observation.json 2>/dev/null > "rpgm-smoke-report/rgss$rgss-observation.json" || return 1
  python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); sys.exit(0 if d.get("rgss")==int(sys.argv[2]) and d.get(sys.argv[3]) is True else 1)' "rpgm-smoke-report/rgss$rgss-observation.json" "$rgss" "$1"
}
for rgss in 1 2 3; do
  # Retry only the affected generation, on the same boot, if the system
  # MediaProvider crash disconnected its external storage during startup.
  for round in 1 2; do
  adb shell am force-stop "$PKG"
  adb logcat -c
  dir="files/forja-smoke/rgss$rgss"
  savedir="files/forja-smoke/saves-rgss$rgss"
  if [ "$DIRECT" = 1 ]; then
    adb shell run-as "$PKG" rm -f files/forja-direct-test.json files/forja-direct-observation.json "files/forja-smoke-captures/rgss$rgss.png"
    adb shell am start -W -n "$PKG/com.hatkid.mkxpz.ForjaDirectSmokeActivity" --ei rgss "$rgss"
    for attempt in $(seq 1 30); do
      if adb shell run-as "$PKG" cat files/forja-direct-test.json > "rpgm-smoke-report/rgss$rgss-paths.json" 2>/dev/null; then break; fi
      sleep 1
    done
    if ! dir=$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["game"])' "rpgm-smoke-report/rgss$rgss-paths.json"); then
      adb logcat -d > "rpgm-smoke-report/rgss$rgss-logcat.txt";failed=1;break
    fi
    savedir=$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["saves"])' "rpgm-smoke-report/rgss$rgss-paths.json")
  else
    adb shell am start -W -n "$PKG/com.hatkid.mkxpz.ForjaSmokeActivity" --ei rgss "$rgss"
  fi
  started=0
  for attempt in $(seq 1 45); do
    if { [ "$DIRECT" = 1 ] && observe graphics; } || { [ "$DIRECT" = 0 ] && adb shell "run-as $PKG cat '$dir/forja-smoke-started.txt'" 2>/dev/null | grep -q 'graphics initialized'; }; then
      started=1; break
    fi
    sleep 2
  done
  saved=0
  case "$rgss" in 1) ext=rxdata;; 2) ext=rvdata;; 3) ext=rvdata2;; esac
  if [ "$DIRECT" = 1 ]; then
    for attempt in $(seq 1 10); do
      if observe saves; then saved=1;break;fi
      sleep 1
    done
  elif adb shell "run-as $PKG cat '$dir/forja-smoke-saves.txt'" 2>/dev/null | grep -q "save routing confirmed" && adb shell "run-as $PKG test -f '$savedir/Save01.$ext'" && ! adb shell "run-as $PKG test -f '$dir/Save01.$ext'"; then saved=1; fi
  translated=1
  if [ "$DIRECT" = 1 ]; then
    translated=0
    for attempt in $(seq 1 10); do
      if observe translation; then translated=1;break;fi
      sleep 1
    done
  fi
  input=0
  menu=0
  capture=0
  if [ "$started" = 1 ]; then
    adb exec-out screencap -p > "rpgm-smoke-report/rgss$rgss.png"
    # Direct fixtures use the app default (hidden); isolated legacy fixtures
    # start visible. Assert the actual UI state on both sides of the toggle.
    initial=1
    if [ "$DIRECT" = 1 ]; then initial=0; fi
    opposite=$((1-initial))
    if python3 tools/rpgm_touch.py "Forja Abrir painel" "rpgm-smoke-report/rgss$rgss-menu-before.xml" &&
       expect_ok "rpgm-smoke-report/rgss$rgss-menu-before.xml" "$initial" &&
       python3 tools/rpgm_touch.py "Ocultar / mostrar controles" "rpgm-smoke-report/rgss$rgss-menu.xml" &&
       python3 tools/rpgm_touch.py "Forja Abrir painel" "rpgm-smoke-report/rgss$rgss-toggled.xml" &&
       expect_ok "rpgm-smoke-report/rgss$rgss-toggled.xml" "$opposite" &&
       python3 tools/rpgm_touch.py "Ocultar / mostrar controles" "rpgm-smoke-report/rgss$rgss-menu2.xml"; then
      if [ "$initial" = 1 ]; then
        menu=1
      elif python3 tools/rpgm_touch.py "Forja Abrir painel" "rpgm-smoke-report/rgss$rgss-hidden.xml" &&
           expect_ok "rpgm-smoke-report/rgss$rgss-hidden.xml" 0 &&
           python3 tools/rpgm_touch.py "Ocultar / mostrar controles" "rpgm-smoke-report/rgss$rgss-show-for-input.xml"; then
        menu=1
      fi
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
        if { [ "$DIRECT" = 1 ] && observe touch; } || { [ "$DIRECT" = 0 ] && adb shell "run-as $PKG cat '$dir/forja-smoke-input.txt'" 2>/dev/null | grep -q 'input received'; }; then input=1;break;fi
        sleep 1
      done
    fi
  fi
  if [ "$DIRECT" = 1 ]; then
    observe graphics || true
    cat "rpgm-smoke-report/rgss$rgss-observation.json" || true
    adb shell "ls -la '$dir' '$savedir'" > "rpgm-smoke-report/rgss$rgss-shell-files.txt" 2>&1 || true
  fi
  adb exec-out screencap -p > "rpgm-smoke-report/rgss$rgss-final.png" || true
  adb logcat -d -v threadtime > "rpgm-smoke-report/rgss$rgss-logcat.txt"
  if [ "$started" != 1 ] || [ "$saved" != 1 ] || [ "$translated" != 1 ] || [ "$input" != 1 ] || [ "$menu" != 1 ] || [ "$capture" != 1 ]; then
    echo "::group::RGSS$rgss startup diagnostics"
    grep -E 'ForjaRGSS|ForjaDirectSmoke|mkxp +:|SDL +:|AndroidRuntime|FATAL EXCEPTION|Fatal signal|mkxp-z|Unable to open|UnsatisfiedLinkError|dlopen' "rpgm-smoke-report/rgss$rgss-logcat.txt" | tail -n 100 || true
    echo "::endgroup::"
  fi
  if [ "$DIRECT" = 1 ] && [ "$round" = 1 ] && [ "$started" = 0 ] &&
     grep -Eq 'Fatal signal .*rs.media.module' "rpgm-smoke-report/rgss$rgss-logcat.txt" &&
     grep -Fq 'Errno::ENOTCONN' "rpgm-smoke-report/rgss$rgss-logcat.txt"; then
    echo "::warning::RGSS$rgss: MediaProvider caiu e desconectou o armazenamento. Repetir somente este motor no mesmo Android, com fixture nova."
    mkdir -p "rpgm-smoke-report/first-attempt-rgss$rgss"
    mv rpgm-smoke-report/rgss"$rgss"-* "rpgm-smoke-report/first-attempt-rgss$rgss/"
    if [ -f "rpgm-smoke-report/rgss$rgss.png" ]; then
      mv "rpgm-smoke-report/rgss$rgss.png" "rpgm-smoke-report/first-attempt-rgss$rgss/"
    fi
    adb shell am force-stop "$PKG"
    # Allow the system provider to restart; do not reboot into the same
    # first-launch crash. The next Activity creates a new external game and
    # must satisfy every original graphics/save/translation/input assertion.
    sleep 5
    continue
  fi
  printf 'RGSS%s graphics=%s touch=%s saves=%s translation=%s menu=%s capture=%s\n' "$rgss" "$started" "$input" "$saved" "$translated" "$menu" "$capture" | tee -a rpgm-smoke-report/results.txt
  if [ "$started" != 1 ] || [ "$input" != 1 ] || [ "$saved" != 1 ] || [ "$translated" != 1 ] || [ "$menu" != 1 ] || [ "$capture" != 1 ]; then failed=1; fi
  break
  done
done
adb shell am force-stop "$PKG"
exit "$failed"

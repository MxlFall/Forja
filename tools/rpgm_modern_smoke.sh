#!/usr/bin/env bash
set -euo pipefail
APK="$1"
PKG=com.mxlfall.forja
adb install -r "$APK"
adb shell appops set "$PKG" MANAGE_EXTERNAL_STORAGE allow
for kind in MV MZ; do
  adb shell am force-stop "$PKG"
  adb logcat -c
  adb shell am start -W -n "$PKG/.RpgModernSmokeActivity" --es kind "$kind"
  passed=0
  for i in $(seq 1 65); do
    log=$(adb logcat -d -s ForjaModern:I)
    if grep -Fq "FORJA_MODERN_SMOKE OK $kind" <<< "$log"; then passed=1;break;fi
    if grep -Fq "FORJA_MODERN_SMOKE FAIL $kind" <<< "$log"; then break;fi
    sleep 2
  done
  adb logcat -d -s ForjaModern:I
  if [ "$passed" != 1 ]; then
    adb logcat -d -t 300
    echo "::error::MV/MZ synthetic runtime test failed: $kind"
    exit 1
  fi
  adb logcat -d -s ForjaModern:I | grep -F "FORJA_MODERN_SMOKE DESKTOP_AUDIO $kind"
  adb logcat -d -s ForjaModern:I | grep -F "FORJA_MODERN_SMOKE VIDEO_READY $kind"
  adb logcat -d -s ForjaModern:I | grep -F "FORJA_MODERN_SMOKE MEDIA_SEQUENCE $kind"
  if [ "$kind" = MV ]; then
    adb logcat -d -s ForjaModern:I | grep -F "FORJA_TRANSLATION_SMOKE OK"
    adb logcat -d -s ForjaModern:I | grep -F "FORJA_MODERN_SMOKE MEDIA_FALLBACK MV"
    adb logcat -d -s ForjaModern:I | grep -F "FORJA_MODERN_SMOKE LONG_MP4 MV"
  fi
  echo "$kind: local resource, offline block and save after reload passed." | tee -a "$GITHUB_STEP_SUMMARY"
done
adb shell am force-stop "$PKG"

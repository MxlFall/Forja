#!/usr/bin/env bash
set -euo pipefail
if bash tools/rpgm_smoke_run.sh "$@"; then exit 0; fi
# An exact MediaProvider/ENOTCONN failure was already retried on the same
# boot by the generation runner. Do not loop through another cold boot.
if find rpgm-smoke-report -maxdepth 1 -type d -name 'first-attempt-rgss*' | grep -q .; then exit 1; fi
if ! grep -Eq 'Fatal signal .*rs.media.module|Fatal signal .*media.codec|Fatal signal .*mediaserver' rpgm-smoke-report/rgss*-logcat.txt; then exit 1; fi
echo "::warning::Serviço de mídia do Android caiu; reiniciar AVD e repetir todos os testes RGSS uma vez."
adb reboot
timeout 180 adb wait-for-device
timeout 180 bash -c 'until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d "\r")" = 1 ]; do sleep 3; done'
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0.0
adb shell settings put global transition_animation_scale 0.0
adb shell settings put global animator_duration_scale 0.0
mv rpgm-smoke-report rpgm-smoke-report-first-attempt
bash tools/rpgm_smoke_run.sh "$@"

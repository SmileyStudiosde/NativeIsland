#!/usr/bin/env bash
# Read-only verification of the running launcher's dynamic receiver table.
set -euo pipefail
test "$(adb get-state)" = device
test "$(adb shell getprop ro.product.device | tr -d '\r')" = cheetah
test "$(adb shell am get-current-user | tr -d '\r')" = 0
home=com.google.android.apps.nexuslauncher
adb shell ps -A -o ETIME,NAME | tr -d '\r' | grep -F "$home"
adb shell dumpsys package de.nativeisland.diag | grep -E '^ *version(Code|Name)=|lastUpdateTime='
filters=$(adb shell dumpsys activity broadcasts "$home" | grep -F 'Action: "de.nativeisland.diag.' || true)
if [[ "$filters" == *'.PROBE_V15"'* && "$filters" == *'.REQUEST_V15"'* ]]; then
    echo 'Empfänger 0.9.0 registriert. Antwort in der App prüfen.'
else
    echo 'Empfänger 0.9.0 nicht nachgewiesen. Master aus lassen.'
    exit 1
fi

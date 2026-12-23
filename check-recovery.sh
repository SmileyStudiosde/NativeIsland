#!/usr/bin/env bash
# Read-only. Never start, stop, install, disable or remove an app here.
set -euo pipefail
test "$(adb get-state)" = device
test "$(adb shell getprop ro.product.device | tr -d '\r')" = cheetah
test "$(adb shell am get-current-user | tr -d '\r')" = 0
test "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1
adb shell pm help | grep -F 'disable-user [--user USER_ID]' >/dev/null
adb shell pm help | grep -F 'uninstall [-k] [--user USER_ID]' >/dev/null
adb shell cmd activity help | grep -F 'force-stop [--user' >/dev/null
echo 'ADB erreichbar · cheetah · Nutzer 0 · Befehlssyntax vorhanden'
if adb shell pm list packages --user 0 de.nativeisland.diag | tr -d '\r' | grep -Fx package:de.nativeisland.diag >/dev/null; then
    echo 'Diagnosepaket vorhanden. Version prüfen:'
    adb shell dumpsys package de.nativeisland.diag | tr -d '\r' | grep -E '^ *version(Code|Name)='
else
    echo 'Diagnosepaket derzeit nicht gefunden.'
fi
echo 'Keine Zustandsänderung ausgeführt. Dies ist kein Test im Absturzfall.'

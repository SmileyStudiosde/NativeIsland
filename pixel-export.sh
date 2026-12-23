#!/usr/bin/env bash
# Nur lesend auf dem Pixel. Neue Dateien entstehen im aktuellen PC-Ordner.
set -euo pipefail
adb devices
adb get-state | grep -qx device
folder=$(mktemp -d ./NativeIsland-Pixel.XXXXXX)
for pkg in com.google.android.apps.nexuslauncher com.android.systemui; do
    mkdir "$folder/$pkg"
    adb shell dumpsys package "$pkg" | tr -d '\r' | grep -E '^[[:space:]]*version(Code|Name)=' | tee "$folder/$pkg/version.txt"
    if [[ "$pkg" == com.google.android.apps.nexuslauncher ]]; then
        grep -Eq 'versionCode=907([[:space:]]|$)' "$folder/$pkg/version.txt" || {
            echo "Launcher ist nicht Version 907. Export abgebrochen." >&2
            exit 1
        }
    fi
    paths=$(adb shell pm path "$pkg" | tr -d '\r')
    count=0
    while IFS= read -r line; do
        [[ "$line" == package:/*.apk ]] || { echo "Kein gültiger APK-Pfad" >&2; exit 1; }
        path=${line#package:}
        adb pull "$path" "$folder/$pkg/${count}-${path##*/}"
        count=$((count+1))
    done <<< "$paths"
done
printf 'Lokaler Export in %s\n' "$folder"

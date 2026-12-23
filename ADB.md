# Phase 4 vorbereiten · Nur lesen

Der Export für den vorliegenden Build ist abgeschlossen. Die folgenden Schritte sind bei einem späteren Neuabgleich optional. Für 0.3.0-diag zuerst [Rückweg](RECOVERY.md) und [Diagnoseablauf](DIAGNOSE.md) lesen. Während des Versuchs die bereits autorisierte ADB-Verbindung erhalten. Für Phase 3 brauchst du kein ADB. Auf deinem eigenen Rechner brauchst du Googles [Platform Tools](https://developer.android.com/tools/releases/platform-tools) mit adb im Suchpfad. Wenn du USB-Debugging nutzen möchtest, schließe nur dein Pixel an und bestätige den angezeigten Schlüssel nur für deinen eigenen Rechner. Nach dem Export kannst du USB-Debugging wieder ausschalten und die Autorisierung widerrufen. Keine Seriennummer oder kompletten dumpsys-Ausgaben weitergeben.

## Linux, macOS oder Git Bash

Im Ordner des mitgelieferten Skripts ausführen.

```bash
adb devices
bash pixel-export.sh
```

Der Eintrag muss „device“ anzeigen. Das Skript erstellt einen neuen Ordner auf dem Rechner. Es prüft die Launcher-Version, liest beide Paketpfade, kopiert auch alle Splits und schreibt Versionsnummern in zwei kleine Textdateien. Es nimmt keine Änderungen an den Paketen vor.

## Einzelbefehle zur Kontrolle

```bash
adb shell dumpsys package com.google.android.apps.nexuslauncher | grep -E 'versionCode=|versionName='
adb shell dumpsys package com.android.systemui | grep -E 'versionCode=|versionName='
adb shell pm path com.google.android.apps.nexuslauncher
adb shell pm path com.android.systemui
```

Das Skript führt für jeden gemeldeten Pfad ohne den Präfix package: den Befehl adb pull aus. Keine festen Pfade annehmen. Bei abweichendem Launcher, fehlender Autorisierung oder „Permission denied“ abbrechen. Keine Root-Ausweichlösung. Die extrahierten APKs lokal und privat aufbewahren. Für die spätere Prüfung sind nur die rechtmäßig zugänglichen APKs einschließlich Splits und die zugehörigen Versionen relevant. Das Skript wurde lokal geprüft, kein Export am Pixel durchgeführt.

[Android-Dokumentation zu adb und Package Manager](https://developer.android.com/tools/adb)

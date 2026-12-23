# v0.9.0-beta · Vor dem Test

Der folgende Gerätecheck mit cheetah gilt nur für das Referenzgerät. Auf anderen ROMs muss der eigene Rückweg vor dem Einschalten separat geprüft werden. Der Scope besteht aus dem aktiven System-Launcher und optional System UI. Bei Problemen Master aus, NativeIsland im LSPosed-Manager deaktivieren und normal neu starten. Keine Launcher- oder SystemUI-Daten löschen. Die Fehlerdiagnose und die bewusste Freigabe nach einer Störung liegen jetzt unter Info → Developer & Diagnostics. V15 erfordert nach Installation einen vollständigen Neustart.

---

# Phase 6b · Vor Freigabe der Systemleiste
Bei 0.6.1 verwendet die Island ein separates SystemUI-Panel. Falls Eingaben blockiert werden oder ein Fenster nach dem Stopp bleibt, den Test sofort beenden und die Schritte für SystemUI unten anwenden.

Für den reinen Geschwindigkeitstest genügt der Pixel Launcher. Für die zusätzliche Island und das Öffnen aus der Statusleiste kommt ausschließlich com.android.systemui hinzu. Vor der ersten Aktivierung des Zusatzes ADB-Verbindung, Zugriff auf den Manager und die folgenden Schritte prüfen. Nach dem Update vollständig neu starten. Zuerst mit ausgeschaltetem Master normale Statusleiste, Sperrbildschirm, Benachrichtigungen und schnelle Einstellungen prüfen. Erst danach die zusätzliche Funktion in der App bewusst einschalten.

Bei Auffälligkeiten Master aus. Im Manager zuerst NativeIsland deaktivieren, beide Zielpakete abwählen und normal neu starten. Ist der Manager unerreichbar, die gezielten ADB-Schritte unten anwenden. Weder Launcher noch SystemUI beenden oder deren Daten löschen. Die Deaktivierung allein entlädt bereits geladenen Code nicht. Die alten Prüfungen der ADB-Hilfe bestätigen keine Wiederherstellung unter Ausfallbedingungen. Es gab keinen Absturztest auf dem Telefon.

# Rückweg vor dem ersten Diagnoseversuch

**Nur für NativeIsland 0.9.0-beta, Paket de.nativeisland.diag, versionCode 15, Nutzer 0.** NativeIsland Lab 0.2.0 ist ein anderes Paket. Die Befehle unten lassen PLE, Pixel Motion Suite, Iconify, Launcher-Daten und SystemUI-Pakete unangetastet. Keine vollständige Sicherheit, die Beta kann eine laufende Home-Animation verändern. Bei einem Fehler zuerst den Master ausschalten. Der bereits gewählte Zielpfad lässt sich nicht garantiert zurücksetzen.

## Was bereits geprüft wurde

Auf dem angeschlossenen, vollständig gestarteten Pixel 7 Pro wurde [check-recovery.sh](check-recovery.sh) ohne Zustandsänderung ausgeführt. ADB war autorisiert, cheetah und Nutzer 0 wurden bestätigt. Der auf diesem ROM installierte Paket- und Aktivitätsmanager führt force-stop, disable-user und uninstall mit den angegebenen Nutzeroptionen in seiner Hilfe. Bei der ursprünglichen Vorprüfung war die Diagnose-App noch nicht installiert. Später wurde 0.3.0 vom Nutzer installiert. Die unten angegebene Versionssperre 15 gilt nur nach dem Update auf 0.9.0-beta. Kein Stopp, keine Deaktivierung, kein Reboot, kein Safe Mode, kein simulierter Launcher-Absturz und keine Deinstallation auf dem Pixel. Diese Wege wurden **nicht im Ernstfall getestet**. Das Gerät kann bei frühem Boot oder gesperrtem Bildschirm für ADB unerreichbar sein.

## Vor dem Aktivieren

Sichere wichtige Daten und mache einen Screenshot deiner Widgets. Prüfe, dass der LSPosed-Manager über einen von Home unabhängigen Weg erreichbar ist. Notiere den derzeitigen Modulzustand. Verwende nur deinen bereits autorisierten Rechner und halte ihn beim ersten Test verbunden. Im Projektordner kannst du den lesenden Test jederzeit mit Bash wiederholen.

```bash
bash check-recovery.sh
```

Alternativ einzeln abfragen. Die Seriennummer nicht teilen.

```bash
adb get-state
adb shell getprop ro.product.device
adb shell am get-current-user
adb shell pm path --user 0 de.nativeisland.diag
adb shell dumpsys package de.nativeisland.diag | grep -E 'versionCode=|versionName='
```

Erwartet sind device, cheetah und 0 sowie nach manueller Installation der Diagnose-APK ein Pfad und versionCode 15. Bei Abweichung, fehlendem Zugriff oder unerreichbarem Manager nicht starten. Optional nach Installation und vor der LSPosed-Aktivierung nur die neue Diagnose-App mit dem unten genannten force-stop beenden, sie anschließend manuell wieder öffnen. Das prüft die Adressierung, aber keinen Launcher-Crash.

## Wenn die Oberfläche noch bedienbar ist

1. In NativeIsland den Master ausschalten. Das beendet die Verbindung zu beiden Prozessen. Bei einem Fehler keine weitere Sitzung starten.
2. Im LSPosed-Manager unter Module → NativeIsland den Modulschalter ausschalten und Pixel Launcher und System UI aus dem Scope entfernen. Android-System und system_server bleiben immer ausgeschlossen. Alle anderen Module unverändert lassen. Bei einem abweichenden Fork können die Bezeichnungen variieren.
3. Falls gewährt, in den Android-Einstellungen den Benachrichtigungszugriff nur für **NativeIsland** entziehen. Nach dem Ausschalten im Manager das Telefon normal neu starten, damit Launcher und SystemUI ihre bisherigen Prozesse ersetzen. Bereits geladener Modulcode verschwindet erst mit dem jeweiligen Prozess.
4. Normale Home-Geste, Übersicht, Statusleiste und PLE prüfen. Eine Sperre in der App erst nach Fehlerklärung manuell zurücksetzen.

## Wenn Home wiederholt abstürzt oder SystemUI nicht reagiert

Seit 0.6.0 kann NativeIsland in SystemUI geladen sein. Bei flackernder Statusleiste, ausbleibenden Eingaben oder wiederholtem Absturz sofort den Test abbrechen. Bei erreichbaren Schnelleinstellungen direkt die Einstellungen oder den Manager öffnen. Andernfalls am bereits autorisierten Rechner zuerst Gerät und Nutzer wie oben kontrollieren. Die folgenden **Notfallbefehle ändern den Zustand des Diagnosepakets**. Einzeln und nur bei Bedarf ausführen.

```bash
adb shell am force-stop --user 0 de.nativeisland.diag
```

Das beendet den Diagnoseprozess. Ein aktiver Empfänger in jedem Zielprozess soll den Binder-Tod erkennen. Das ist keine Garantie für das Entladen von Xposed-Code. Der Hook wird nach einem Launcher-Neustart nicht automatisch wieder aktiviert.

```bash
adb shell pm disable-user --user 0 de.nativeisland.diag
adb shell pm list packages -d --user 0 de.nativeisland.diag
```

Erwartet wird package:de.nativeisland.diag in der zweiten Ausgabe. Das Sperren des APK-Pakets allein beweist nicht, dass LSPosed seine Modulzuordnung entfernt hat. Sobald erreichbar, Modul im Manager deaktivieren. Bei Ablehnung durch den Paketmanager keine Root-Befehle improvisieren.

Wenn das Problem fortbesteht und du die Diagnose-App einschließlich eigener Einstellungen entfernen möchtest, ist die gezielte Deinstallation der nächste Schritt.

```bash
adb shell pm uninstall --user 0 --versionCode 15 de.nativeisland.diag
adb shell pm list packages --user 0 de.nativeisland.diag
```

Nur bei passender Version. Bei Erfolg zuerst „Success“, danach kein exakter Pakettreffer. Nach Abschaltung bzw. bestätigter Entfernung normal neu starten, sofern möglich. Kein force-stop gegen den Launcher oder SystemUI und keine Löschung ihrer Daten. Bei „unauthorized“ oder mehreren Geräten abbrechen.

## Notfall bei Startproblemen

- [Magisk 31.1 FAQ](https://github.com/topjohnwu/Magisk/blob/v31.1/docs/faq.md) beschreibt den Safe Mode im Neustartmenü der Magisk-App und einen automatischen Schutz bei wiederholt nicht vollständig abgeschlossenem Boot. Ein Launcher-Absturz nach boot_completed kann diesen Schutz verfehlen. Laut FAQ kann der Modus **alle Magisk-Module und Zygisk deaktivieren**. Nur als breiten Notfallweg in Betracht ziehen. Vorherigen Zustand dokumentieren. Keine pauschale Modul-Löschung.
- [Google Pixel-Hilfe](https://support.google.com/pixelphone/answer/2852139?hl=de) beschreibt den abgesicherten Android-Start. Aus ausgeschaltetem Zustand normal einschalten und ab der Startanimation Leiser gedrückt halten, bis Android im abgesicherten Modus startet. Widgets können verschwinden, Flugmodus kann aktiv sein. Die Magisk-Erkennung kann früher erfolgen. Dieser Android-Ablauf garantiert keinen Magisk Safe Mode auf Evolution X. Wenn möglich nur die Diagnose-App entfernen und normal neu starten.
- Keinen ungeprüften LSPosed-Tastencode verwenden. Wenn weder ADB noch abgesicherter Start erreichbar sind, den Bootzustand klären. Keine Flash-, Reset- oder Partitionsschritte.

[Androids ADB-Dokumentation](https://developer.android.com/tools/adb) beschreibt die Befehlsfamilien. Die auf dem Gerät angezeigte Hilfe ist für diese ROM-Version entscheidend.

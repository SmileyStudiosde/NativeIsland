# Aktuelle Version 0.4.0-alpha

Für das Update und beide Betriebsarten gilt [PHASE5.md](PHASE5.md). Die Anleitung unten dokumentiert den früheren Diagnose-Build.

---

# NativeIsland Diagnose 0.3.1-diag auf deinem Pixel 7 Pro

**Nur ein freiwilliger Test.** Die App beobachtet eine Stelle beim Wischen zu Home. Sie zeichnet keine Island und verschiebt kein Fenster. Für die Lab-Vorschau 0.2.0 brauchst du kein LSPosed. Für den neuen Launcher-Test brauchst du ein aktives LSPosed-Modul und anschließend eine einmalige Freigabe in der Diagnose-App. Zu keinem Zeitpunkt SystemUI, Android-System, Spotify oder Lab in den Scope aufnehmen.

## 1 · Vorbereiten

- [Rückweg](RECOVERY.md) vollständig lesen und den bereits autorisierten Rechner verbunden lassen. Das Skript kontrolliert Verbindung und verfügbare Befehlssyntax. Die Wiederherstellung im Absturzfall ist auf diesem Smartphone noch nicht erprobt. Falls der Manager nur über Home erreichbar ist oder der ADB-Test fehlschlägt, hier anhalten.
- Im entpackten Projektordner mit Bash ausführen.

```bash
bash check-recovery.sh
```

- Erwarte cheetah und Nutzer 0. Prüfe, dass deine Home-App weiter Pixel Launcher 907 ist und der bisherige Zustand einschließlich PLE, Pixel Motion Suite und Iconify stabil läuft. Vor der Aktivierung ein paar normale Home-Gesten, Übersicht, den PLE-Doppeltipp und Pinch mit unempfindlichem Bildschirminhalt vergleichen. Eigene Modulschalter dabei unverändert lassen.

## 2 · Nur die Diagnose-App installieren

1. Prüfsumme der APK mit SHA256SUMS.txt im Ausgabeordner vergleichen. `NativeIsland-0.3.1-diag-debug.apk` über Android öffnen und die Installation bewusst bestätigen. Alternativ bei genau einem angeschlossenen, autorisierten Gerät vom Rechner aus im Ausgabeordner den folgenden Befehl verwenden. Er aktualisiert die vorhandene Diagnose-App für Nutzer 0. Die gespeicherte Sperre bleibt dabei erhalten.

```bash
adb install -r --user 0 NativeIsland-0.3.1-diag-debug.apk
```

2. Bei Signaturkonflikt oder unerwarteter Paketwarnung abbrechen. **NativeIsland Diagnose** öffnen. Eine eventuell vorhandene Lab-App bleibt unberührt. Der Master steht auf Aus. Die Anzeige „Launcher 907 geprüft“ bestätigt die lokale Prüfung der Datei, noch keinen LSPosed-Kontakt.
3. Im Projektordner `bash check-recovery.sh` erneut ausführen. Nun muss das Diagnosepaket mit versionCode 4 erscheinen. Der eng begrenzte optionale Stopp-Test vor Aktivierung ist in [RECOVERY.md](RECOVERY.md) beschrieben. Bei „Falscher Build“ oder unbestätigtem Rückweg nicht fortfahren.

## 3 · LSPosed manuell einrichten

1. Im Manager unter **Module → NativeIsland Diagnose** ausschließlich **Pixel Launcher** mit Paket `com.google.android.apps.nexuslauncher` auswählen. Auch automatisch gesetzte Häkchen kontrollieren. Nur dieses Modul für genau dieses Ziel einschalten. Das Lab bleibt außerhalb des Scopes.
2. Wenn das Modul auf deinem API-102-Fork nicht erkannt wird oder als inkompatibel erscheint, aufhören. Es verwendet den klassischen Einstieg über `assets/xposed_init`. Keinen anderen Scope ausprobieren.
3. Mit ausgeschaltetem Master normal neu starten, damit der Launcher mit der neuen Modulzuordnung geladen wird. Vorherigen Zustand der anderen Module beibehalten. Erst nach vollständigem Start Verbindung, Home, Übersicht, PLE und Statusleiste erneut prüfen. Bei Auffälligkeiten sofort zum [Rückweg](RECOVERY.md).

## 4 · Verbindung und erste Messung

Nach dem Update und vollständigen Neustart des Pixels **Launcher-Verbindung prüfen** antippen. Dies ist auch bei der alten TIMEOUT-Sperre möglich. Bei LINK_OK und der bekannten Sperre aus 0.3.0 die Sperre manuell zurücksetzen, sofern der Launcher stabil ist. Bei NO_REPLY den Master aus lassen. Am Rechner im entpackten Projektordner mit `bash check-launcher.sh` nachsehen, ob der Empfänger registriert ist. Die Abfrage ändert nichts. Fehlende Registrierung trotz neuem Prozess erfordert als Nächstes das Modul-Ladeprotokoll des Managers. Bei registriertem Empfänger ohne Antwort die Absenderprüfung und IPC untersuchen. Den Scope nicht erweitern.

Vor jeder weiteren Sitzung die Verbindung erneut prüfen.

1. Zunächst beide optionalen Schalter aus lassen. Nach Prüfung des Rückwegs und des Scopes das Kästchen bestätigen, dann **Master** einschalten. Die Freigabe gilt nur für einen Durchlauf. Vor dem Wischen auf `SIGNATURES_OK` und `HOOK_READY` warten.
2. Aus der Diagnose-App zu Home wischen. Eine gewöhnliche App öffnen und erneut zu Home wischen. Mit einer abgebrochenen Geste und mit Übersicht vergleichen. Im unteren Bereich der Diagnose-App das **Sitzungsprotokoll** ablesen. Ein Treffer kann auch vom Verlassen der Diagnose-App selbst stammen.
3. Master ausschalten. `STOP` abwarten. Die Sitzung hat maximal zwölf Beobachtungen und ein Zeitfenster von 120 Sekunden ab dem Startwunsch. Bei Schlaf oder angehaltenem Prozess kann die UI sich später aktualisieren. Der Launcher prüft das Zeitfenster auch beim Treffer.
4. Überprüfe, ob die bisherige Home-Bewegung und die PLE-Funktionen unverändert erscheinen. Bei Rucklern, geänderter Bewegung, Hängern, ungewohnten Einträgen, `WARN` oder `LOCK` den Versuch beenden. Keine weiteren Module zum Vergleich abschalten.

## 5 · Spotify und Logcat bei Bedarf prüfen

- Für diese zweite Sitzung auf **Benachrichtigungszugriff** tippen und den Hinweis lesen. Android erteilt weitreichenden Zugriff für das separate Paket. Nur bei Zustimmung **NativeIsland Diagnose · Spotify** aktivieren. Wenn Android die Freigabe blockiert, den Test ohne Medien durchführen. Die Freigabe im Lab genügt hier nicht.
- Zurück in Diagnose **Spotify-Status** aktivieren. Optional **Zusätzlich in Logcat** vor dem Start einschalten und am Rechner folgenden Lesebefehl starten. Er löscht keine Logs. Mit Strg+C beenden.

```bash
adb logcat -v time -s NativeIslandDiag:I '*:S'
```

- Rechnerzeit und die neue `START`-Zeile beachten, weil ältere Zeilen im Android-Puffer stehen können. Ohne diesen Schalter genügt das Sitzungsprotokoll in der App. Die App hält maximal 24 Zeilen im Arbeitsspeicher. Logcat ist ein getrennter Systempuffer.
- Einen Titel in Spotify starten, zur Diagnose wechseln, die Sitzung freigeben, nach `HOOK_READY` Spotify erneut öffnen und zu Home wischen. Danach in Spotify pausieren und die Geste wiederholen. Optional bei laufender Musik eine andere App schließen. Ein `PLAYING` dort ist erwartbar. Die Probe bezieht sich auf die aktive Mediensitzung.
- Beim Vergleich die Abfolge deiner Gesten notieren. Es genügt, die betreffenden Diagnosezeilen und Beobachtungen zu teilen. Keine vollständigen Systemlogs, Titel, Nachrichten oder Seriennummern.

## Anzeigen verstehen

| Anzeige | Aussage |
|---|---|
| LINK_OK / NO_REPLY | Launcher antwortet auf die separate Probe / innerhalb von fünf Sekunden keine gültige Antwort. |
| REQUEST_OK | Eigentliche Startanfrage im Launcher angekommen. |
| START | Prüfung angefordert. Das Modul arbeitet noch nicht an einer Geste. |
| SIGNATURES_OK | Der Launcher konnte acht Methodendeklarationen in fünf Gruppen mit den erwarteten Typen auflösen. |
| HOOK_READY | Die Registrierung an der einen Basismethode hat einen Handle geliefert. |
| HOME_FACTORY #… · Icon / Widget / Standard / Andere Factory | Nach dem beobachteten Aufruf wurde dieser Factory-Typ erkannt. Kein Beweis für alle fünf Aufrufe, einen bestimmten Task oder eine beendete Animation. |
| Spotify PLAYING / PAUSED | Zugehörige Spotify-MediaSession meldet laufend bzw. pausiert. Android kann eine pausierte Session auch entfernen. |
| OFF / DENIED / ABSENT / OTHER / UNKNOWN | Prüfung aus / Zugriff fehlt / keine aktive Spotify-Sitzung / anderer Status, etwa Puffern / Status unklar. Die Angabe +… ms ist die Warte- und Abfragezeit im Diagnoseprozess. |
| STOP | Die Sitzung ist beendet. Beim Abbruch vor dem Handshake wurde keine Freigabe versendet. |
| WARN / LOCK | Fehler im Callback bzw. gesperrte Sitzung. Bei fehlender Bestätigung auch Scope, Legacy-Unterstützung, Build und Erreichbarkeit prüfen. Erst Ursache klären, dann ggf. „Sperre zurücksetzen“. Dies startet keinen Hook. |

Falls trotz HOOK_READY bei einer normalen Vollbild-App kein Treffer erscheint, sind unter anderem ein anderer Ausführungspfad, ein übersprungener Basisaufruf, Laufzeitoptimierungen oder eine andere Erweiterung möglich. Keine weiteren Hooks aktivieren. Ein einzelner Treffer belegt keine Konfliktfreiheit.

## 6 · Abschließen

Master ausschalten, optionalen Benachrichtigungszugriff für Diagnose wieder entziehen, im Manager NativeIsland Diagnose deaktivieren und den Scope entfernen. Normal neu starten, wenn der Modulcode vollständig aus dem Launcher verschwinden soll. Erst einmalige, reproduzierbare Ergebnisse rechtfertigen die Planung einer späteren Fensterübergabe. Diese Version enthält dafür keinen Schalter.

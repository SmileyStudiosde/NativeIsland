# Erster Spotify-Morph · 0.4.0-alpha

**Testumfang** · Home-Geste auf genau dem geprüften Pixel 7 Pro. Die Island erscheint nur im Fenster des Pixel Launchers. Die Alpha hat keinen SystemUI-Renderer, keine eigenen Touchflächen und keine Rückanimation beim Öffnen. Das System behält die Kontrolle über Statusleiste und Fenster. Eine Bewegung auf dem echten Gerät wurde mit dieser Version noch nicht geprüft.

## Update und Rückweg

1. [RECOVERY.md](RECOVERY.md) lesen. Prüfen, dass der autorisierte Rechner erreichbar und der LSPosed-Manager unabhängig vom Launcher zugänglich ist. Bei aktiver alter Sitzung zuerst den Master ausschalten. In der bisherigen Diagnose-App keine Sperre ungeklärt zurücksetzen.
2. **NativeIsland-0.4.0-alpha-debug.apk** als Update von NativeIsland Diagnose 0.3.1 installieren. Paket de.nativeisland.diag, versionCode 5. Alternativ über den Rechner bei genau einem Gerät im Ausgabeordner ausführen.

```bash
adb install -r --user 0 NativeIsland-0.4.0-alpha-debug.apk
```

3. In LSPosed nur **Pixel Launcher** (`com.google.android.apps.nexuslauncher`) für NativeIsland Diagnose auswählen. SystemUI, Android-System, Spotify und Lab bleiben draußen. Keine Einstellungen von Pixel Motion Suite, PLE oder Iconify ändern.
4. Über das Android-Powermenü das **gesamte Telefon neu starten**. In der entpackten Projektmappe die beiden lesenden Prüfungen ausführen. Die App verwendet neue Aktionsnamen. Dadurch kann der alte Prozess die neue Verbindungsprüfung nicht versehentlich bestehen.

```bash
bash check-recovery.sh
bash check-launcher.sh
```

5. NativeIsland Diagnose öffnen. Master und echter Morph müssen aus sein. **Launcher-Verbindung prüfen** antippen und LINK_OK abwarten. Bei NO_REPLY, ungeklärter Sperre, Hängern oder unerwartetem Scope hier stoppen. Bei Bedarf Modul im Manager deaktivieren und normal neu starten.

## Kontrolllauf ohne Fenstereingriff

- Im Hochformat Spotify abspielen. Android-Benachrichtigungszugriff für NativeIsland Diagnose prüfen. **Spotify-Status** aktivieren und **Echter Spotify-Morph** ausgeschaltet lassen. Den ADB-Rückweg und Scope bestätigen, Master einschalten.
- SIGNATURES_OK, HOOK_READY und Spotify PLAYING im Protokoll prüfen. Normale Home-Bewegung von Spotify und einer anderen App vergleichen. Auf OFF, DENIED, ABSENT oder UNKNOWN folgt kein aussagekräftiger Musiktest. Bei OFF ist der Spotify-Schalter aus.
- Master ausschalten und STOP abwarten. Falls gewünscht, kurze Vergleichsaufnahme ohne private Inhalte erstellen.

## Erster aktiver Lauf

1. Verbindung erneut prüfen. Spotify-Status und anschließend **Echter Spotify-Morph** bewusst einschalten. Das teilt den laufenden Status, die Spotify-App-UID und optional ein verkleinertes Cover mit dem Launcher. Keine Titel oder Nachrichten. Optional „Zusätzlich in Logcat“ wählen und vor dem Start am Rechner folgenden Lesebefehl ausführen.

```bash
adb logcat -v time -s NativeIslandDiag:I '*:S'
```

2. Erst jetzt das Kästchen zum Rückweg bestätigen und Master einschalten. Auf HOOK_READY sowie **MEDIA · PLAYING** warten. Dieser Eintrag bestätigt den Empfang durch den Launcher. „Ohne Cover“ verwendet ein Musikzeichen. Bei fehlendem MEDIA-Eintrag keinen Erfolg aus dem separaten Status-Schnappschuss ableiten.
3. **Zuerst eine andere App** wie Einstellungen öffnen und bei laufendem Spotify zu Home wischen. Es darf keine MORPH-Zeile für diese Geste und keine neue Island geben. Die gewohnte Animation inklusive Pixel Motion Suite vergleichen.
4. Spotify selbst im Vollbild öffnen, einen laufenden Titel anzeigen und normal nach Home wischen. Erwartet werden **MORPH · Spotify · HOME** und am Ende **ISLAND · Feder beendet**. Die Kapsel sollte am Kameraloch landen, ohne zweite Icon-Landung. Der Logtyp Standard ist bei dieser Umleitung beabsichtigt. Beobachte insbesondere ein schwarzes Zwischenbild, Verzerrung, Sprung, doppelte Kontur und Überdeckung durch die Statusleiste.
5. In Spotify pausieren und nach dem Statuswechsel erneut zu Home wischen. Jetzt muss der normale Pfad greifen. Übersicht und abgebrochene Geste separat prüfen. Bei einem Fehler in einer dieser Kontrollen sofort beenden. PLE-Doppeltipp und Pinch-In nur bei stabilem Launcher und unempfindlichem Bildschirminhalt vergleichen.
6. Master aus, STOP abwarten. Medienzugriff bei Bedarf wieder entziehen. Für vollständiges Entladen das Modul deaktivieren und das Telefon neu starten. Keine anderen Module deaktivieren.

## Grenzen und Fehler

- Maximal zwölf beobachtete Home-Aufrufe pro Sitzung. Auch das Verlassen der Diagnose-App zählt. Nach Treffer zwölf gibt es im Morph-Modus bis zu 1,5 s für den laufenden Abschluss. Das gesamte Zeitfenster beträgt höchstens 120 s ab Startanforderung, mit möglicher späterer Handler-Zustellung im Schlaf. Die Island ist nur innerhalb dieser Sitzung vorgesehen.
- STANDARD · Voraussetzungen fehlen bedeutet, dass die Zuordnung oder Geometrie nicht passt. STANDARD · Ziel nicht übernommen bedeutet, dass der erwartete Factory- bzw. Federpfad ausgeblieben ist. In diesem Fall den Lauf beenden. Die Alpha kann dann bereits die normale Ersatzanimation des Launchers gewählt haben.
- WARN · keine gezeichnete Übergabe bestätigt bedeutet, dass keine hinreichend deckende Kontur im Zeichenpfad bestätigt wurde. Auch ein erfolgreicher Zeichenaufruf beweist keine gleichzeitige Anzeige am Bildschirm. Bei WARN, LOCK oder Bildfehlern keine weiteren Versuche, bis die Ursache geklärt ist.
- **Sofortiger Rückweg bei erreichbarem ADB** nach Prüfung von Gerät und Nutzer. Der folgende Befehl stoppt nur die Diagnose-App. Geladener Modulcode kann bis zum Prozesswechsel verbleiben. Weitere Schritte stehen in [RECOVERY.md](RECOVERY.md).

```bash
adb shell am force-stop --user 0 de.nativeisland.diag
```

Für die Auswertung genügen die Einträge aus dem Sitzungsprotokoll mit der Reihenfolge der Gesten. Keine vollständigen Systemlogs oder sensiblen Bildschirminhalte.

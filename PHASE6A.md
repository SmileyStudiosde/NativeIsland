# NativeIsland 0.5.0-beta1 · Spotify auf dem Homescreen

## Update

1. Den alten Master ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) prüfen. Die neue APK als Update von NativeIsland Diagnose installieren. Die App heißt jetzt **NativeIsland**, das Paket bleibt de.nativeisland.diag, versionCode 6. Das Lab ist separat.
2. In LSPosed für NativeIsland nur den Pixel Launcher auswählen. Die Einstellungen von Pixel Motion Suite, PLE und Iconify unverändert lassen. Das Telefon vollständig neu starten. Die Beta benutzt neue Nachrichtenkennungen. Ein geladener Alpha-Prozess kann den Verbindungscheck nicht bestehen.
3. Am autorisierten Rechner optional im Projektordner `bash check-recovery.sh` und `bash check-launcher.sh` ausführen. Beide lesen nur den Status.
4. Im Dashboard **Verbindung prüfen** antippen. Erst bei LINK_OK fortfahren. Bei bestehender Fehlersperre nach Klärung der Ursache und erfolgreichem Verbindungscheck in Diagnose die Sperre zurücksetzen.
5. Spotify abspielen. **Spotify-Status** aktivieren und auf PLAYING achten. Bei fehlendem Zugriff die Erklärung unter „Zugriff einrichten“ lesen. Die Android-Freigabe ist weitreichend und bleibt bis zum Widerruf bestehen. Beim Morph werden Status, App-UID und optional ein kleines Cover an den Launcher übertragen.
6. **Spotify-Morph** einschalten, den geprüften ADB-Rückweg und Scope bestätigen und dann den **Master** einschalten. Ohne Spotify-Morph bleibt die reine Diagnose aktiv. Die zusätzliche Logcat-Ausgabe kann vor dem Start unter Diagnose gewählt werden.

## Abstimmen

- **Animation** · Bouncy startet mit 0,60×, Steifigkeit 390, Dämpfung 0,51, Überschwingen 1,00 und Dehnung 0,65. Die Steifigkeit der echten Feder ergibt sich aus dem eingestellten Wert mal Tempo zum Quadrat. Die Gestengeschwindigkeit bleibt beim Launcher. Das tatsächliche Zeitverhältnis hängt vom Wisch ab. Smooth und Extra Bouncy setzen nur die fünf Bewegungswerte neu.
- **Aussehen** · 150 × 36 dp, Y-Versatz −3 dp und 18 dp Radius sind voreingestellt. Der Abstand zur Oberkante und die halbe Höhe begrenzen Position und Radius. Der Farbregler wählt den Farbton der Balken und des Ersatzsymbols. „Farbe aus Cover“ kehrt zur automatischen Farbe zurück. Das Originalbild bleibt unverändert. Musikbalken bei 0 ausschalten. Die Grafik in den Einstellungen zeigt eine stilisierte Vorschau.
- **Live** · Änderungen werden lokal gespeichert. Bei aktivem Morph werden sie in kurzen Gruppen über die geprüfte Verbindung übertragen. SETTINGS_OK in Diagnose bestätigt den Empfang. Die nächste Geste übernimmt den gesamten Satz. Ein laufender Flug behält seine eigenen Werte. Kein Neustart zum Nachregeln.
- **Diagnose** · Die letzten 24 Zeilen einschließlich WARN und LOCK liegen im Arbeitsspeicher. „Regler zurücksetzen“ stellt die Beta-Standardwerte wieder her. „Protokoll leeren“ löscht nur die lokale Anzeige. Die Fehlersperre ist separat. Logcat bei Bedarf am Rechner mit `adb logcat -v time -s NativeIslandDiag:I '*:S'` lesen.

## Test und Abschalten

Erst Einstellungen bei laufender Musik schließen. Der normale Home-Pfad muss erhalten bleiben. Dann Spotify selbst im Hochformat zu Home wischen. 0,60× mit 0,87× bei ähnlicher Wischgeschwindigkeit vergleichen. Zum Schluss pausieren und prüfen, dass der normale Launcher-Pfad greift. Erneut nach mehr als zwei Minuten und nach mindestens 13 Home-Gesten testen.

Ein eingeschalteter Master endet nicht mehr nach Zeit oder Trefferzahl. Der 6-Sekunden-Wächter entfernt nur eine unvollendete Darstellung. Die Kurzfristen für die Verbindungsprüfung, Freigabe und Stoppbestätigung bleiben bestehen. Die Sitzung läuft, solange die Prozesse verbunden sind. Nach Neustart, Prozessverlust oder Update keine automatische Freigabe. Bei unerwartetem Abbruch kann die Fehlersperre greifen. Bei Bildfehlern Master aus, STOP abwarten und gegebenenfalls den [Rückweg](RECOVERY.md) verwenden. Kein Reverse Morph oder SystemUI-Scope.

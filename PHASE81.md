# NativeIsland 0.8.1-beta · Test auf dem Pixel 7 Pro

1. Master in der alten Version ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) bereithalten. Die APK als Update installieren.
2. In LSPosed nur `com.google.android.apps.nexuslauncher` und `com.android.systemui` aktiv lassen. Das Pixel vollständig neu starten, damit beide Prozesse V13 verwenden. Bei deaktiviertem Master die Statusleiste und die Schnelleinstellungen prüfen.
3. Im Dashboard Verbindung prüfen. Auf LINK_OK achten, Spotify-Status, Spotify-Morph und SystemUI-Island einschalten, Sicherheitsprüfung bestätigen und Master starten. SYSTEMUI_OK prüfen. Es gibt keine neuen Berechtigungen.
4. Bei laufendem Spotify Liquid Stream mit 100 % Sog wählen. Mehrmals langsam und schnell zu Home wischen. Erwartet werden TOP_FRAME für die obere Ansicht, OVERLAP_OK für zwei bestätigte Brückenbilder und BAR_FRAME für die kompakte Ansicht. Das früheste Startsignal ist die geprüfte Home-Animation. Die Reihenfolge im Log kann prozessbedingt abweichen. Bei fehlendem OVERLAP_OK bleibt die Untergrenze der Fensterdeckkraft bis zum Ende der nativen Animation aktiv.
5. Mit Smooth, Bouncy, Extra Bouncy, Liquid Jelly und Stream bei 0 % Sog wiederholen. TOP_FRAME soll bei jedem Profil kommen. OVERLAP_OK gehört ausschließlich zur Flüssigkeitsbrücke.
6. Bei vielen Benachrichtigungen die Island antippen, außen schließen und die Wiedergabe pausieren. Uhr und Statusgruppen sollen nach außen ausweichen, bei Platzmangel ausblenden und vollständig zurückkehren. Auch während der Bewegung den Master ausschalten. Bei bleibendem Versatz [Rückweg](RECOVERY.md) verwenden.
7. Für eine belastbare Messung die echte Präsentation bei 120 Hz in der FrameTimeline prüfen und die Übergabe nach Möglichkeit mit einer externen Zeitlupenaufnahme vergleichen. Ein Android-Frame-Commit bestätigt die Übergabe an den Renderer. Er belegt weder die tatsächliche Z-Reihenfolge noch lückenlose Ausgabe auf dem Display.

[Bestehende Events und Gesten](PHASE8.md) · [Architektur](ARCHITECTURE.md) · [Projektstatus](PROJECT_STATUS.md)

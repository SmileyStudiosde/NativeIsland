# NativeIsland 0.8.0-beta · Update und Gerätetest

Für Pixel 7 Pro, Android 17 CP2A.260605.016, Pixel Launcher 907 und den bisher verwendeten LSPosed-Fork. Das Modul hat versionCode 12 und denselben Debug-Schlüssel wie 0.7.1. Es wurde lokal geprüft. Eine Messung auf dem Pixel steht aus.

## Update von 0.7.1

1. [Rückweg](RECOVERY.md) bereithalten. Den Master ausschalten und STOP abwarten. Die Datei NativeIsland-0.8.0-beta-debug.apk als Update installieren. Einstellungen und Kameraposition bleiben erhalten.
2. In LSPosed nur **Pixel Launcher** (`com.google.android.apps.nexuslauncher`) und **System UI** (`com.android.systemui`) belassen. Die Evolution-X-Island ausgeschaltet lassen. Vollständig neu starten, damit beide Prozesse Protokoll V12 verwenden. Bei ausgeschaltetem Master Home, Sperre und Schnelleinstellungen prüfen.
3. Im Dashboard **Verbindung prüfen** und auf `LINK_OK` achten. Benachrichtigungszugriff einschließlich laufender Meldungen prüfen. **Spotify-Status**, **Spotify-Morph** und **SystemUI-Island** aktivieren. Nach Prüfung des Rückwegs die Checkbox bestätigen und den Master einschalten. In der Diagnose muss `SYSTEMUI_OK · Panel 2017` erscheinen.
4. Unter **Animation** das Profil **Liquid Stream (Referenz)** wählen. Startwerte sind 0,60× und je 100 % für Sog, Einfließ-Nachschwingen und Expand-Bounciness. Die drei Regler reichen bis 150 %. Bei Sog 0 entfällt der Stream. Unter **Aussehen** setzt **Kameraposition wiederherstellen** nur Höhe und Y-Offset auf 36 dp und −3 dp zurück.
5. Die neuen Funktionen unter **Events** einzeln zuschalten. Sie sind anfangs aus. Für diese Anzeigen muss die SystemUI-Sitzung aktiv sein. Die Wiedergabe darf pausieren. Nur für **Taschenlampe → Antippen zum Ausschalten** ist die zusätzliche Android-Kamerafreigabe vorgesehen. Das Modul öffnet keine Kamera.

## Abnahmetest

- Spotify abspielen, zurück zu Home wischen. Einen langsamen und einen schnellen Wisch filmen. In der Diagnose soll `TOP_FRAME · SystemUI zeichnet` bereits während des Flugs erscheinen, vor `BAR_FRAME`. Die Pille soll vor den Statussymbolen liegen. Auf sichtbare Lücken am Hals, doppelte Ränder, horizontale Sprünge und ein nachträgliches Auftauchen achten. Die Zeitstempel im Log allein beweisen die Schichtreihenfolge nicht.
- Während des Flugs die Benachrichtigungsleiste herunterziehen. Beim entsperrten Gerät bleibt die Stream-Ansicht passiv. Die Leiste soll bedienbar bleiben, Vorschauen bleiben verborgen. Nach dem Schließen wieder auf die Island tippen. Vor, Pause, Wiedergabe, Zurück und einen Tipp außerhalb testen. Lange drücken und den Übergang in Spotify prüfen. Pausiertes Spotify und andere Apps sollen ohne Stream schließen.
- Timer starten, Musik abspielen und zwei Downloads parallel starten. **Aktivitätsblasen** einschalten. In der unteren Reihe zwischen Einträgen wechseln. Die letzte Aktivität beenden und die Rückkehr zur Musikpille beobachten. Dann Laden, Klingelmodus, Bluetooth-Audio und Taschenlampe separat testen.
- Auf eine neue Testnachricht tippen. Nur als öffentlich markierte Meldungen zeigen Text. Eine angebotene Schnellaktion wirkt in der sendenden App. **Schließen** verwirft lediglich die Island-Anzeige. Bei aktivierter Sperrbildschirmoption sperren und aufwecken. Es dürfen nur anonyme Punkte erscheinen. Im Ruhezustand bleibt die Anzeige aus.
- Bei Auffälligkeiten Master ausschalten. Bei Eingabeproblemen oder wiederholten Fehlern [Wiederherstellung](RECOVERY.md) verwenden. Kein automatischer Neustart der Sitzung.

## Grenzen

Timer benötigen einen verwertbaren Zielzeitpunkt für den Countdown. Anrufe, Aufnahmen und Downloads hängen von den gelieferten Meldungen ab. Fortschrittsmeldungen können auch Uploads oder Installationen darstellen. Bluetooth erfasst Audiogeräte. Der Sperrbildschirm zeigt bewusst keine Bedienelemente. Das echte Fenster behält die native Android-Transformation. NativeIsland formt die überblendete Kontur, Android übernimmt den Abschluss beim Öffnen.

[Architektur und Referenzen](ARCHITECTURE.md) · [Leistung und Messverfahren](PERFORMANCE.md) · [Projektstand](PROJECT_STATUS.md)

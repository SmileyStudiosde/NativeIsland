# NativeIsland 0.7.1-beta · Kamera und Bewegung

## Update

1. In der alten Version den Master ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) bereithalten. NativeIsland-0.7.1-beta-debug.apk als Update installieren.
2. In LSPosed für die vollständige Funktion nur Pixel Launcher (`com.google.android.apps.nexuslauncher`) und System UI (`com.android.systemui`) belassen. Vollständig neu starten. Die Prozesse müssen die neuen V11-Nachrichten verwenden.
3. Im Dashboard **Verbindung prüfen** und auf LINK_OK achten. Spotify abspielen. Spotify-Status, Spotify-Morph und SystemUI-Island einschalten, Sicherheitsprüfung bestätigen und den Master aktivieren. SYSTEMUI_OK prüfen. Bei einem Fehler den Master ausschalten und die Diagnose prüfen.
4. Zum Vergleich unter **Appearance → Kameraposition wiederherstellen** wählen. Das setzt ausschließlich Höhe und Y-Offset auf 36 dp und −3 dp. Beim Update von 0.7.0 wird der alte Statusleistenabstand automatisch verworfen. Eine geänderte Höhe bleibt beim Update erhalten. Der Y-Offset lässt sich von −10 bis +64 dp in Schritten von 0,25 dp einstellen. Die Oberkante hat wie in 0.6.1 mindestens 2 dp Abstand zum Bildschirmrand.
5. Für die volle Bewegung unter **Animations** das Profil **Liquid Jelly** auswählen. Es setzt die Federparameter, 0,60× Tempo sowie jeweils 100 % für Liquid-Verformung und Tropfen-Sog.

## Test auf dem Pixel

- Spotify bei laufender Musik langsam und mit einem schnellen Wisch schließen. Die obere Spitze soll die Kamera erreichen. Die Island wird kurz breiter, zieht sich etwas zusammen und bleibt auf derselben Achse. Auf Doppelbilder und Bewegung beim Wechsel von ISLAND zu BAR_FRAME achten.
- Y-Offset z. B. auf +4 dp stellen. Bei laufender Wiedergabe Home und eine andere App vergleichen. Anschließend die Kameraposition wiederherstellen. Bei offener Spotify-App bleibt die Island verborgen.
- Die Island antippen. Breite und Höhe sollen versetzt wachsen, beim Einklappen soll sich die untere Kontur nach oben ziehen. Auch während des Aufklappens außerhalb tippen. Vor, Pause und Zurück prüfen.
- Die kompakte Island lange drücken. Auf eine kurze Quetschung, das Dehnen nach unten und den direkten Übergang ins Spotify-Fenster achten. Nach Rückkehr zu Home sollen Größe und Position wieder stimmen. Master ausschalten und prüfen, dass die Island verschwindet.

Die Form ist eine eigene Umsetzung anhand der beschriebenen Bewegung. Den Tropfen zeichnet NativeIsland in der vorhandenen Übergangsansicht. Die echte Spotify-Oberfläche behält den nativen skalierbaren Fensterausschnitt. Den letzten Teil des Öffnens steuert Android. Die tatsächliche Übergabe bei 120 Hz ist auf dem Gerät zu prüfen.

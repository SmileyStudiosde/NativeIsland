# NativeIsland 0.7.0-beta · Liquid Jelly

## Update auf dem Pixel 7 Pro

1. Den Master in 0.6.2 ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) bereithalten. NativeIsland-0.7.0-beta-debug.apk als Update installieren.
2. In LSPosed für die vollständige Funktion nur Pixel Launcher (`com.google.android.apps.nexuslauncher`) und System UI (`com.android.systemui`) belassen. Das Pixel vollständig neu starten. Beide Prozesse müssen das neue Nachrichtenformat V10 laden.
3. Im Dashboard **Verbindung prüfen** und LINK_OK kontrollieren. Spotify abspielen. **Spotify-Status**, **Spotify-Morph** und **SystemUI-Island** aktivieren. Sicherheitsprüfung bestätigen und Master einschalten. Auf SYSTEMUI_OK achten. Bei fehlender Verbindung oder einer Fehlersperre ausgeschaltet lassen und die Diagnose prüfen.
4. Zum Vergleich mit den Referenzen unter Animations **Liquid Jelly** auswählen. Das Profil setzt Tempo auf 0,60×, Verformung und Sog auf je 100 %. Es ersetzt die bisherigen Federwerte. Individuelle Einstellungen bleiben beim Update soweit möglich erhalten.
5. Unter Appearance mit **Liquid Glass**, 65 % Glanzrand, 40 % Cover-Glow und 3 dp Abstand beginnen. **Pure AMOLED Liquid** mit 0 % Cover-Glow ergibt eine vollständig schwarze Kontur. Die Vorschau lässt sich antippen.

## Was die Aufnahmen zeigen

Beide Dateien wurden mit 30 Bildern pro Sekunde in Einzelbilder zerlegt. Helligkeit und Bilddifferenzen im oberen Bereich dienten zum Auffinden der Bewegungen. Die folgenden Bereiche wurden als Bildfolgen verglichen. Die Zählung beginnt bei 0. Die Referenzen zeigen die Bewegungsphasen nur in Schritten von rund 33 ms. Kamerabewegung, Perspektive und Kompression begrenzen die Genauigkeit von Radius, Helligkeit und Zeitangaben.

| Datei und Bildfolge | Beobachtung | Umsetzung |
|---|---|---|
| 7716247960006298887 · 35–45 · 1,17–1,50 s | Die schmale Kapsel wird rasch breit. Die Ecken entspannen sich, die kleine Coverfläche bleibt zunächst sichtbar. Text und Tasten folgen. | Die Oberkante steht fest. Breite und Höhe wachsen unterschiedlich schnell, die große Ansicht blendet verzögert ein. |
| 7716247960006298887 · 60–69 · 2,00–2,30 s | Beim Schließen verschwinden die Bedienelemente vor der Kontur. Die Form zieht sich kurz zusammen und federt zurück. | Gegenläufige Seitenwelle, kürzere Rückbewegung und weicher Wechsel zum kompakten Inhalt. |
| 7716247960006298887 · 110–125 · 3,67–4,17 s | Die Formen verschmelzen seitlich. | Bei einem Titelwechsel reagiert die Kontur mit einem gerichteten Impuls. |
| 7592270173759933718 · 164–180 · 5,47–6,00 s | Zuerst wird der obere Teil schmal. Ab Bild 168 bildet sich eine kurze Verbindung nach oben. Der breitere untere Teil folgt, ab Bild 175 beruhigt sich die Kapsel. | Zunehmende Einschnürung, abgerundete Spitze und gedämpfte Seitenwelle. Die Geste steuert den Ablauf. |
| 7592270173759933718 · 198–208 · 6,60–6,93 s und 12,7–14,6 s | Erneutes Andocken. In der großen Ansicht ist unten ein warmer farbiger Reflex sichtbar. | Gefärbter Innenrand und ein optionaler, beweglicher heller Lichtsaum. Der Kern bleibt schwarz. |

Die erste Aufnahme umfasst 683 Bilder, die zweite 563. Beide dienen nur als Referenz. Die Implementierung enthält keine Ausschnitte daraus. Der Glaseffekt ist eine stilisierte Lichtreflexion. Das echte App-Fenster skaliert und rundet der Launcher weiter selbst. Die frei geformte Kontur entsteht im Launcher beim Übergang zur Island. Der Inhalt der Spotify-Oberfläche selbst wird nicht pixelweise verzerrt.

## Test auf dem Gerät

- Bei laufender Wiedergabe in Spotify langsam und schnell nach Home wischen. Auf die obere Spitze, das Nachfedern und die Position vor und nach BAR_FRAME achten. Die Kapsel soll ohne Doppelbild oder Sprung unter der Statusleiste bleiben. Bei geöffneter Spotify-App verschwindet sie.
- Den Abstand auf 1, 3 und 64 dp einstellen, die Breite ändern und die Übergabe wiederholen. Die Achse bleibt mittig. Eine große Einstellung überdeckt entsprechend mehr App-Inhalt. In einer anderen App mit ein- und ausgeblendeter Statusleiste vergleichen.
- Bei 0 und 150 % Verformung bzw. Sog getrennt prüfen. In beiden Stilen nach links und rechts wischen. Cover, Balken und Lichtkante auf Überstände prüfen. Der Sog betrifft das Andocken. Der Glanzregler ist nur bei Liquid Glass sichtbar.
- Tippen, Titel und Steuertasten kontrollieren, außerhalb tippen oder 6,5 Sekunden warten. Gedrückthalten öffnet Spotify. Eine externe Pause blendet die Island aus. Beim Pausieren in der Island bleibt Play kurz erreichbar.
- Master ausschalten. Die Island muss verschwinden, der normale Home-Wisch erhalten bleiben. Für den 120-Hz-Nachweis die [Messanleitung](PERFORMANCE.md) verwenden.

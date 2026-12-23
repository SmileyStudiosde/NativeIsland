# NativeIsland 0.8.2-beta · Update und Abnahme

## Installation auf dem Pixel 7 Pro

1. In 0.8.1 den Master ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) bereithalten. NativeIsland-0.8.2-beta-debug.apk als Update installieren.
2. In LSPosed ausschließlich **Pixel Launcher** (`com.google.android.apps.nexuslauncher`) und **System UI** (`com.android.systemui`) belassen. Die Evolution-X-Island bleibt aus. Wegen des neuen Protokolls V14 das Pixel **vollständig neu starten**.
3. Bei ausgeschaltetem Master Home, Statusleiste und Sperrbildschirm prüfen. Dann im Dashboard **Verbindung prüfen**. Nach LINK_OK den Benachrichtigungszugriff einschließlich laufender Meldungen prüfen. Spotify-Status, Spotify-Morph und SystemUI-Island einschalten, Sicherheitsprüfung bestätigen und den Master aktivieren. Auf SYSTEMUI_OK achten.
4. Zum Vergleich unter **Animation** das Profil **Liquid Stream (Referenz)** mit 0,60× und 100 % Sog wählen. Die Kameraeinstellung aus 0.8.1 bleibt erhalten. Unter **Events** nur die gewünschten Module aktivieren.

## Bewegung prüfen

Spotify abspielen und mit unterschiedlich schnellen Gesten zu Home wechseln. In der frühen Flugphase darf über dem Fenster keine fertige Pille erscheinen. Der obere Teil entsteht aus einer schmalen Spitze, der Fuß zieht sich ein, erst dann werden die Medieninhalte vollständig sichtbar. Die Uhr und die Statussymbole sollen wie bisher ausweichen. Lange drücken und den Rückweg prüfen. Während des Rückwegs einmal pausieren. Die App darf sich bei abgebrochener Wiedergabe nicht nachträglich öffnen.

| Diagnose | Bedeutung |
|---|---|
| TOP_FRAME | Das obere, zunächst transparente Panel ist bereit. |
| COORDS_OK | SystemUI hat für diesen Flug einen gültigen Datensatz aus dem Launcher gelesen. |
| OVERLAP_OK | Zwei separate Bildbestätigungen mit sichtbarer Brücke liegen vor. Nur bei Liquid Stream mit Sog. |
| BAR_FRAME | Die kompakte Anzeige hat die Landung bestätigt. |

Bei fehlendem COORDS_OK kann die gemeinsame Zeitbasis den Stream übernehmen. Beim nächsten Test bitte das lokale Sitzungsprotokoll mit dem gewählten Profil vergleichen. Die Reihenfolge von TOP_FRAME und COORDS_OK kann variieren. Nur ein Gerätetest mit FrameTimeline und möglichst externer Zeitlupenaufnahme kann die tatsächlich präsentierten Bilder bewerten.

## Karten und Berechtigungen

Die obere Musikfläche öffnet den Player. Die zweite Fläche öffnet ihre Ereigniskarte. Unter **Aktivitätsblasen** erscheinen weitere laufende Ereignisse einzeln antippbar. Das Kreuz oder ein Tipp außerhalb klappt die Karte ein. **Ausblenden** entfernt die lokale Anzeige, die Aktivität läuft weiter. Eine benannte Aktion wie **Stopp**, **Auflegen**, **Wecker aus** oder **Senden** kann dagegen eine echte Änderung auslösen.

| Karte | Test und Grenzen |
|---|---|
| Taschenlampe | Über die Schnelleinstellungen einschalten. **Lichtsteuerung erlauben** und Kamerazugriff sind für die Tasten erforderlich. Der Regler erscheint bei eingeschalteter Lampe und mehreren gemeldeten Stufen. Die Auswahl wird beim Loslassen übertragen. Nach dem Ausschalten bleibt die Karte kurz zum Wiedereinschalten erreichbar. |
| Timer | Mit einem kurzen Testtimer starten. Ein zukünftiger Zielzeitpunkt ermöglicht Countdown und Balken. Die Pause-, Fortsetzen- und Stopptasten hängen von den Aktionen der Uhr-App ab. |
| Wecker | Einen entbehrlichen Testwecker im eingestellten Vorlauf verwenden. **Wecker aus** prüft die Zeit erneut und fordert die zuständige Uhr-App auf, den nächsten Wecker zu verwerfen. Falls sie das nicht unterstützt, öffnet sich die Uhr. |
| Laden und niedriger Akku | Nach Start der Sitzung das Kabel anschließen. Prozent, Ladeart und verfügbare Restzeit prüfen. Schnellladen ist eine Schätzung aus der gemeldeten maximalen Leistung ab 15 W. Die wirkliche Ladeleistung kann geringer sein. |
| Bluetooth | Kopfhörer verbinden. **Geräteakku erlauben** ist freiwillig und nutzt die Android-Freigabe für Geräte in der Nähe. Eine Prozentzahl ist nur bei einer passenden Akkumeldung verfügbar. **Audioausgabe** öffnet die Systemauswahl oder das Lautstärkefeld. |
| Klingelmodus | Einmal über Android wechseln und die drei Tasten prüfen. Für Wechsel in oder aus Stumm kann Zugriff auf „Nicht stören“ erforderlich sein. Es wird keine automatische Freigabe erteilt. |
| Nachrichten und Anrufe | Nur öffentliche Meldungen liefern Namen und Text. Private Inhalte bleiben verdeckt. Das App-Icon hat ein neutrales Ersatzsymbol. Nur geeignete Aktionen der jeweiligen App erscheinen. Antworten erfordert eine freie Texteingabe und einen separaten Tipp auf Senden. Wechsel der Meldung und Sperren verwerfen den Entwurf. |
| Downloads und Aufnahme | Zwei parallele Fortschrittsmeldungen über ihre getrennten Blasen aufrufen. Dauer, Prozentwerte und angebotene Tasten hängen von den Systemmeldungen ab. Fortschrittsmeldungen können auch Uploads oder Installationen darstellen. |

Bei ausgezogener Leiste bleibt die Anzeige passiv. Die optionale Sperrbildschirmanzeige enthält keine Bedienelemente. Geöffnete Ereigniskarten verwenden FLAG_SECURE. Sie können in Screenshots oder Bildschirmaufnahmen fehlen. Die Kartenübersicht aus den lokalen Tests verwendet synthetische Daten.

## Vergleich mit der Vorlage

Die Datei snaptik_7592270173759933718_v3.mp4 wurde mit ffmpeg in 563 Bilder ab Bild 0 zerlegt. Bei 576 × 1024 Pixeln und 30 Bildern pro Sekunde zeigt sie ein schräg gehaltenes Telefon. Die Zeitwerte beziehen sich auf die Aufnahme. Der Test verwendet die Pixel-Kameraachse und die eingestellte Geschwindigkeit.

| Abschnitt der Aufnahme | Befund aus den Bildern und Vergleich mit 0.8.1 | Umsetzung in 0.8.2 |
|---|---|---|
| 160–163 · 5,33–5,43 s | Vollbild vor dem Wisch. In 0.8.1 erschien beim Start bereits der abgesetzte schwarze Kopf. | Das obere Panel startet transparent. |
| 164–167 · 5,47–5,57 s | Das Fenster wird schnell schmaler und rundet sich. Die Kamera bleibt zunächst frei. | Breite und Radius verändern sich früh. Die horizontale Abweichung klingt vor dem Kontakt aus. |
| 168–170 · 5,60–5,67 s | Die Spitze erreicht die Kamera. Im alten Rendertest war der Hals fadenförmig. | Kopf und langer, unten breiterer Körper verschmelzen über eine gemeinsame Kontur. |
| 171–174 · 5,70–5,80 s | Der Fuß zieht sich in die breiter werdende Pille zurück. | Der native Bildausschnitt bleibt während des Überblendens innerhalb des Halses. Die Medieninhalte erscheinen spät. |
| 175–182 · 5,83–6,07 s | Anschwellen und Beruhigung auf der Zielachse. | Eine gedämpfte Schwingung geht in die kompakte Ansicht über. |
| 198–208 · 6,60–6,93 s | Beim zweiten Wisch ist die Achse gerader und eine Pille bereits vorhanden. | Diese Sequenz dient dem Vergleich von Halsbreite und Einzug. Für die Sichtbarkeit gilt die ausdrücklich gewünschte späte Pillenbildung. |
| 378–385 · 12,60–12,83 s | Die Medienfläche klappt mit einer weichen Kontur auf. | Die Ereigniskarten wachsen in derselben Anzeige mit eigener Farbgebung und Federung. |
| 490–504 · 16,33–16,80 s | Die große Karte zieht sich zusammen, ein schmaler Strom löst sich nach unten und weitet sich zum Fenster. | Bei langem Druck läuft die Kontur aus der kompakten Pille zurück. Android übernimmt den letzten Teil der Öffnung. |

Die Aufnahme erlaubt keine exakte Rekonstruktion einer Kurve mit 120 Abtastungen pro Sekunde. Die Karten für die übrigen Ereignisse sind eigene Entwürfe. [Messwerte](PERFORMANCE.md) · [Architektur](ARCHITECTURE.md)

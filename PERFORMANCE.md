# v0.9.0-beta · Lokale Zeichenzeiten

Robolectric API 37 mit nativer Skia-Bitmap. Gleiches Messverfahren wie bei 0.8.2. Nach 120 Aufwärmdurchläufen wurden vier synthetische Flugfolgen mit je 120 Bildern geprüft. Die Konturtests messen jeweils 360 Bilder. Die Zahlen stammen aus dem letzten vollständigen Variantenlauf.

| Fläche | Median in ms | p95 | p99 | Maximum | Über 8,33 ms |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1440 × 3120 · Flug | 1,182 | 3,917 | 4,157 | 4,297 | 0/480 |
| 450 × 108 · Kontur | 0,486 | 0,530 | 0,572 | 0,747 | 0/360 |
| 1080 × 530 · Kontur | 1,183 | 1,487 | 1,541 | 1,567 | 0/360 |
| 1080 × 1500 · Strom | 1,840 | 2,428 | 2,546 | 2,955 | 0/360 |

Die Zeiten liegen in der Größenordnung der Vorgängerversion. Ein messbarer FPS-Gewinn auf dem Telefon lässt sich daraus nicht ableiten. Die Tests prüfen außerdem die Freigabe des Layers, GONE und das Ende der eigenen VSYNC-Anforderung. Sichtbare Musikbalken oder Countdown-Karten arbeiten weiterhin. Reale GPU-Speicherbelegung, Systemlast, Haptik, Displayrate und ausgelassene Frames müssen auf dem Pixel gemessen werden. Eine aussagekräftige FrameTimeline umfasst Launcher, SystemUI und SurfaceFlinger bei wiederholten Gesten, beiden Profilen und einer anschließenden Ruhephase.

---

# 0.8.2-beta · Lokaler Vollbildtest

Robolectric API 37 mit nativer Skia-Bitmap auf dem Entwicklungsrechner. Der große Test misst Geometrieberechnung, Schreiben und Lesen des gemeinsamen Speichers, Konturberechnung und Zeichnen der oberen Ansicht auf 1440 × 3120 Pixeln. Auf 120 Aufwärmdurchläufe folgen 480 Messungen in vier vollständigen Phasenfolgen. Die Phasen sind synthetisch und gleichmäßig abgetastet. Das Löschen der Testbitmap und der Aufbau der Vorschau liegen außerhalb des Messintervalls.

| Fläche | Median in ms | p95 | p99 | Maximum | Über 8,33 ms |
|---|---:|---:|---:|---:|---:|
| 1440 × 3120 · Vollbild | 1,207 | 3,909 | 4,199 | 4,307 | 0/480 |
| 450 × 108 · Kontur | 0,500 | 0,554 | 0,678 | 0,743 | 0/360 |
| 1080 × 530 · Kontur | 1,207 | 1,479 | 1,554 | 1,702 | 0/360 |
| 1080 × 1500 · Strom | 1,840 | 2,431 | 2,468 | 2,509 | 0/360 |

Diese CPU-Messungen umfassen keine echte Spotify-Surface, getrennten Prozesszeitpläne, Pixel-GPU, Tastatur, Statusleistenkomposition oder SurfaceFlinger. Die Ereigniskarten wurden zusätzlich als Bilder geprüft. Ihre vollständige Bedienung bei 120 Hz erfordert eine FrameTimeline auf dem Pixel. [Testablauf](PHASE82.md)

---

# 0.8.1-beta · Lokaler Konturtest

Gleiches Verfahren wie 0.8.0. 1.080 isolierte Zeichenoperationen, keine über 8,33 ms. p95 lag bei 0,666 ms für die Pille, 1,473 ms für die erweiterte Form und 2,139 ms für den Stream. Maximum 2,177 ms. Der Test umfasst weder den echten Launcher noch die gleichzeitige Komposition der Statusleiste und beider Fenster auf dem Pixel. [Prüfung auf dem Gerät](PHASE81.md)

---

# 0.8.0-beta · Stream im lokalen Zeichentest

Robolectric API 37 mit nativem Skia und Bitmap auf dem Entwicklungsrechner. Je Größe 90 Aufwärmdurchläufe und 360 Messungen mit System.nanoTime. Geprüft wurden Pfad, Füllung, Clip, einfache Testfläche und Glanzkanten. Die große Fläche enthält einen 450 × 108 px großen Kopf und eine Brücke mit wechselnder Länge.

| Fläche in px | Median in ms | p95 | p99 | Maximum | Über 8,33 ms |
|---|---:|---:|---:|---:|---:|
| 450 × 108 | 0,498 | 0,617 | 0,792 | 0,918 | 0/360 |
| 1080 × 530 | 1,196 | 1,502 | 1,609 | 1,931 | 0/360 |
| 1080 × 1500 | 1,582 | 2,175 | 2,329 | 2,773 | 0/360 |

Diese CPU-Zeiten gelten für das isolierte Zeichnen. Die große Testfläche unterscheidet sich von 0.7.1. Die Werte erfassen weder die Geräte-GPU noch SystemUI, Binder, echte Medieninhalte, Remote-Surface und SurfaceFlinger als Gesamtsystem. Der Aufbau einer transparenten, bildschirmgroßen Ebene kann auf dem Pixel zusätzliche Kosten verursachen.

Für einen belastbaren Vergleich bei aktiven 120 Hz in Perfetto die FrameTimeline von Launcher, SystemUI und SurfaceFlinger beim [Gerätetest](PHASE8.md) prüfen. Jeweils langsame und schnelle Gesten mit und ohne parallele Events, Expand und Reverse Morph vergleichen. Die Frist pro Bild beträgt rund 8,33 ms. Verspätete Frames und die tatsächliche Präsentation des ersten SystemUI-Bilds getrennt auswerten. TOP_FRAME bestätigt das Zeichnen im oberen Panel. BAR_FRAME misst nur das Intervall ab LANDED bis zur Rückmeldung für die kompakte Ansicht.

---

# 0.7.1-beta · Kontur, Andocken und Rückweg

Die Messung verwendet den unten beschriebenen lokalen Bitmap-Test mit Robolectric API 37. Die Tabelle zeigt die verstrichene Zeit für die isolierte Zeichenoperation. In 1.080 Messungen blieb sie unter 8,33 ms. Aussagen über die reale Bildrate erfordern die FrameTimeline des Pixel.

| Fläche in px | Median in ms | p95 | p99 | Maximum |
|---|---:|---:|---:|---:|
| 450 × 108 | 0,499 | 0,554 | 0,614 | 0,719 |
| 1080 × 530 | 1,209 | 1,482 | 1,513 | 1,521 |
| 1080 × 1500 | 2,843 | 3,462 | 3,500 | 3,551 |

Der native Grafiktest schreibt zusätzlich Dock.png mit der Kontur in acht Phasen. Der Kontaktzeitpunkt ist der Beginn der gedämpften Welle. Die Zeitwerte in der unteren Reihe sind vorgegebene Abtastpunkte. Die Grafik zeigt synthetische Formen ohne App-Inhalte. Der Maskentest für die nach unten gezogene Form prüft 43 Tiefen. Weitere Tests prüfen das Aufblähen und Zurückschwingen bei fester Mitte, die oberen und unteren Offset-Grenzen, die Einstellungsübernahme und den Abbruch beim Pausieren.

Falls die Launcher-Feder früh endet, läuft der Rest des Konturimpulses im Launcher weiter. Erst die ruhende Island wird an SystemUI übergeben. Die Zeit von LANDED bis BAR_FRAME erfasst deshalb weder die vorherige Federdauer noch die gesamte Zeit bis zur Bedienbarkeit. Bei einem Gerätetest auch unmittelbar nach dem Andocken tippen und einen schnellen App-Wechsel prüfen.

---

# 0.7.0-beta · Lokaler Rendertest

Die Messung verwendet den nativen Android-Grafikmodus von Robolectric auf API 37 mit einer Bitmap als Zeichenfläche. Pro Größe liefen 90 Aufwärmdurchläufe und 360 Messungen. Gemessen wurden Konturberechnung, Füllung, clipPath, eine einfache Inhaltsfläche und beide Lichtkanten des Glass-Stils. Die Werte stammen aus dem erfolgreichen Gesamtlauf. System.nanoTime misst die verstrichene Zeit beim CPU-Rendering auf dem Entwicklungsrechner. Der Test erfasst weder die Pixel-GPU noch vollständige Frames mit echter Remote-Surface, Medieninhalten, RenderThread und SurfaceFlinger.

| Fläche in px | Median in ms | p95 | p99 | Maximum | Über 8,33 ms |
|---|---:|---:|---:|---:|---:|
| 450 × 108 | 0,481 | 0,610 | 0,728 | 0,761 | 0/360 |
| 1080 × 530 | 1,213 | 1,452 | 1,552 | 1,665 | 0/360 |
| 1080 × 1500 | 2,810 | 3,429 | 3,445 | 3,614 | 0/360 |

**Clipping.** Ein vollflächig magentafarbenes Kind in LiquidContainer durchläuft 81 Kombinationen aus Größe, seitlicher Auslenkung und Welle. Der Test prüft alle zwei Pixel auf sichtbare magentafarbene Punkte außerhalb der Pfadregion. An der Rasterkante ist ein Pixel Toleranz erlaubt. Es gab keinen Treffer außerhalb dieser Toleranz. Weitere Tests prüfen schwarzen Kern, sichtbare Lichtkante, begrenzten Sog, gemeinsame Zielkoordinaten, Einstellungen, ein Testcover und Beschriftungen. Die Kontaktbögen sind synthetische Renderbilder. Sie belegen keine reale Übergabe am Display.

**Wiederholen.** Im Projektordner `./gradlew :diag:testDebugUnitTest --rerun-tasks` ausführen. In `diag/build/previews/` entstehen Liquid.png, Player.png und liquid-times.txt. Die Spalten von Liquid.png zeigen links AMOLED, rechts Glass. Die Zeilen zeigen Ruhe, Sog, Nachfedern, seitlichen Impuls und große Kontur. Oben links ist der Cover-Glow aus. Player.png zeigt kompakt, Wischen nach links und aufgeklappt mit Testmotiv.

**Auf dem Pixel.** Bei 120 Hz die tatsächliche Bildwiederholrate kontrollieren. Nach Aufwärmen je zehn langsame und schnelle Home-Gesten, Tap und Schließen sowie Titelwechsel aufzeichnen. In einem Systemtrace die FrameTimeline für Launcher, SystemUI und SurfaceFlinger prüfen. Für jeden Abschnitt erwartete und tatsächliche Ausgabe, verpasste Fristen, p95 und p99 getrennt dokumentieren. Auch mit Glow und Glanz bei 0 und 100 % vergleichen. Der Zeitraum zwischen LANDED und BAR_FRAME allein reicht für diese Bewertung nicht aus. Ein vollständiger Geräteframe hat bei 120 Hz rund 8,33 ms Zeit.

---

# 0.6.2-beta

Die Videoanalyse der Vorversion zeigt rund 268 ms zusätzliche Bewegung. Das ist keine Messung der Binder-Laufzeit. Das Panel erhält seine Zielgröße vor der Landung. Der animierte Umriss beim Aufklappen benötigt keine Fensteränderung je Frame. Die Wirkung unter 120 Hz ist am Gerät zu messen.

---

# Phase 6b

Keine Synchronisation pro Animationsframe über Prozessgrenzen. Nur Anfang, Abbruch und Ende gelangen direkt zum Statusfenster. BAR_FRAME umfasst das Intervall vom Senden der Landung bis zum bearbeiteten SystemUI-Frame-Callback, einschließlich Warteschlangen. Ein später Callback kann durch die stehenbleibende Launcher-Darstellung verdeckt werden. Eine Aussage über ausgelassene Frames erfordert Messungen am Display. [Vergleich und Grenzen](PHASE6B.md).

---

# Phase 6a

Kein Laufzeitlimit. Die Diagnose hält höchstens 24 Protokollzeilen. Einstellungen werden nur bei Änderungen übertragen. Musikbalken bei 0 beenden die laufende Zeichenanforderung der ruhenden Island. Die tatsächliche Laufzeit und Energiekosten sind offen.

---

# 0.4.0-alpha

Die folgenden Aussagen zum einzelnen Diagnose-Hook gelten nur ohne Morph. Die Alpha prüft pro Geste den Zieltask. Auf dem Frame-Pfad liegen zusätzliche Java-Hooks, Formberechnung, Invalidierung und der Crop-Pfad des Launchers. Die Launcher-Implementierung kann dabei Objekte anlegen. Medien und Farbprobe werden außerhalb des Frame-Pfads verarbeitet. Die Balken zeichnen während der sichtbaren Wiedergabe erneut. Es gibt keine Messung der 8,33 ms auf dem Pixel. Diagnose, aktive Alpha und Modul aus separat vergleichen.

---

# Phase 4 · Kosten der Diagnose und späterer Übergabepunkt

Bisher keine Messwerte für die Home-Geste mit dem Modul. Die Rückmeldung des Nutzers zu Lab 0.2.0 bestätigt die Abstimmung subjektiv. Das Lab läuft im eigenen Fenster.

Der einzige Hook sitzt nach dem Aufbau der Fensteranimation. Kein Hook an start oder onUpdate. In der Geste bleiben Zustands- und Typprüfungen, Zeitabfrage und eine Übergabe an eine Warteschlange. Die Registrierung selbst, der Framework-Aufruf, die Warteschlange und mögliche Änderungen an Laufzeitoptimierungen können trotzdem Zeit kosten. Den Launcher-Vergleich erst ab HOOK_READY beginnen.

Die Angabe +… ms im Protokoll beschreibt die asynchrone Medienabfrage einschließlich ihrer Warteschlange. Daraus lässt sich keine Framedauer ableiten. A ohne Modul, B mit ausgeschaltetem Master und C mit aktivem Master unter sonst gleichen Bedingungen prüfen. Bei mehr als zwölf Treffern getrennte Läufe protokollieren. Für C die ersten Messungen ohne Medien und Logcat durchführen.

Vor einer späteren Übergabe braucht es ein bereits gezeichnetes Ziel und eine gemeinsam präsentierte Änderung von App- und Zieloberfläche. [Analyse und Messkriterien](PHASE4_ANALYSE.md). Die 8,33 ms bei 120 Hz stehen dem gesamten Bild zur Verfügung. Die Diagnose synchronisiert keinen SystemUI-Renderer.

---

# Phase 3

0.2.0 nutzt Ereignisse für Medien und berechnet die Akzentfarbe beim Metadatenwechsel. Die Modellwerte unten gelten für 0.1.0. Keine Messung am Pixel. Der Nutzer empfand 0.1.0 als sehr flüssig.

---

## Archiv · 0.1.0

# Messplan

Bei 120 Hz liegen zwischen zwei Bildwechseln rund 8,33 ms, bei 90 Hz 11,11 ms und bei 60 Hz 16,67 ms. Das ist kein garantierter Zeitanteil für einen einzelnen Prozess. Bisher liegen keine Messwerte vom Pixel vor.

## Messung am Gerät nach Freigabe

1. Vergleich auf identischem Build mit denselben PLE- und Iconify-Einstellungen. A ist der unveränderte Launcher, B das spätere aktive Modul. App, Icon-Position, Medienzustand, Akkustand, Helligkeit und Temperatur angleichen. Nach Neustarts warmlaufen lassen. Lab separat messen, nie als Ersatz für B.
2. Je 5 Aufwärmgesten, dann mindestens 30 Gesten je Richtung und Konfiguration in wechselnden A/B-Blöcken. Langsame und schnelle Swipes, Abbruch und gewöhnliche Apps separat. 60 Hz und adaptiven Modus getrennt betrachten, reale Bildintervalle erfassen. Energiesparen gesondert testen. Ohne Bildschirmaufnahme messen. Aufnahmen nur zur optischen Analyse.
3. [Perfetto FrameTimeline](https://perfetto.dev/docs/data-sources/frametimeline) für erwartete und tatsächliche Frames, zugehörige Surface-Layer, verpasste Deadlines, App- und SurfaceFlinger-Anteile. Launcher, Player und gegebenenfalls SystemUI gemeinsam untersuchen. Initiale Latenz, p50/p95/p99 der Frame-Dauer, Anteil verspäteter Frames, längsten Aussetzer und Abbruchfehler erfassen. Refresh-Wechsel segmentieren. Keine pauschale 8,33-ms-Grenze für jede Spur.
4. [JankStats](https://developer.android.com/topic/performance/jankstats) oder [FrameMetrics](https://developer.android.com/reference/android/view/FrameMetrics) nur für das eigene Fenster. Androids gfxinfo framestats als ergänzende Stichprobe. [Android Studio Profiler](https://developer.android.com/studio/profile) für Allokationen, CPU, Speicher und Energie. GPU-Tracks soweit verfügbar. Debugger und aufwendige Aufzeichnungen können die Werte verfälschen. Später separaten messbaren Release-Build verwenden.
5. Regelmäßige Arbeit im Ruhezustand, Hintergrundzeit und Speicher nach 100 Wechseln prüfen. Bei Regression bestehende Funktionen auslassen und Ursache isolieren. Energie über längere gleiche Zeitfenster vergleichen. Keine seriösen Akkuwerte aus Einzelgesten.

| Variante | Modus | Stichprobe | p50 / p95 / p99 | verspätete Frames | Status |
|---|---|---|---|---|---|
| Lab | offen | 0 Geräteläufe | – | – | ausstehend |
| Original mit PLE | offen | 0 | – | – | ausstehend |
| Spätere native Integration | offen | 0 | – | – | noch nicht implementiert |

## Lokale Ergebnisse der Bewegungsberechnung

Mit den kompilierten Kotlin-Klassen Motion und Shape bei 1-ms-Schritten für 2 s ausgewertet. Start aus Ruhe per Schaltfläche, Vorschau 412 dp breit, Fenster 380 × 628 dp, Island 150 × 42 dp, Zentrum bei (206, 26) dp. „Erstes Erreichen“ bezeichnet den ersten Schritt mit Rohfortschritt ≥ 1. Die Extremwerte der Breite werden erst ab diesem Schritt ermittelt.

| Profil | k | ζ | Erstes Erreichen | Rohfortschritt über Ziel | Größte Breite | Kleinste Breite |
|---|---:|---:|---:|---:|---:|---:|
| Smooth | 360 | 0,78 | 208 ms | 1,99 % | 152,64 dp | 149,98 dp |
| Bouncy | 390 | 0,51 | 124 ms | 15,53 % | 178,14 dp | 145,83 dp |
| Extra Bouncy | 365 | 0,38 | 111 ms | 27,51 % | 198,18 dp | 142,98 dp |

Die Bewegung ist beim ersten Erreichen noch nicht abgeschlossen. Ein Wisch mit Anfangsgeschwindigkeit verändert den Verlauf. Die Testreihe für künstliche 60-, 120-Hz- und gemischte Intervalle vergleicht Position und Geschwindigkeit zu gleichen Modellzeitpunkten. Sie prüft ausschließlich die Mathematik. Renderkosten, Energieverbrauch, Jank, reale Bildrate und optische Abstimmung am Pixel sind ungemessen.

Zur Kostensenkung bleiben Paint, Pfade, Rechtecke, Schriftobjekte und das aktuelle Cover erhalten. Der Kurvenpfad wird nur nach Größen- oder Parameteränderung erneut berechnet. Fokusverlust stoppt den Frame-Callback. Die laufende Balkenanzeige löst derzeit ein Neuzeichnen der Vorschau aus. Ein kleinerer separater Zeichenbereich ist eine Option, falls Messungen dafür sprechen. Keine Behauptung vollständiger Allokationsfreiheit.

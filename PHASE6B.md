# 0.6.2-beta · Bedienung und Test

1. Den alten Master ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) prüfen. Die APK als Update installieren.
2. In LSPosed für NativeIsland nur Pixel Launcher (`com.google.android.apps.nexuslauncher`) und System UI (`com.android.systemui`) belassen. Das Pixel vollständig neu starten. Die V9-Nachrichten benötigen neue Zielprozesse.
3. Im Dashboard **Verbindung prüfen**, Spotify abspielen, **Spotify-Status**, **Spotify-Morph** und **SystemUI-Island** aktivieren. Sicherheitsprüfung bestätigen und den Master einschalten. LINK_OK und SYSTEMUI_OK prüfen.
4. Über einer anderen App auf die Island tippen. Dieselbe schwarze Fläche soll am oberen Rand aufgehen. Cover, Titel, Künstler und Tasten prüfen. Ein Tap außerhalb oder 6,5 Sekunden ohne Bedienung klappt sie wieder ein. Außerhalb bleibt die darunterliegende App bedienbar und kann den Tap ebenfalls erhalten. Bei Pause in der Island bleibt Play für bis zu fünf Sekunden erreichbar. Bei externer Pause oder Stopp verschwindet sie sofort.
5. Die kompakte Island lange drücken. Spotify soll sich aus der Island öffnen. Bei einem normalen Start über das App-Symbol soll die Island sanft verschwinden. Spotify darf keine zusätzliche Island über dem geöffneten Player haben. Beim Wechsel in eine andere App muss sie bei laufender Musik zurückkehren.
6. Langsam und schnell von Spotify nach Home wischen. Nach MORPH, ISLAND und BAR_FRAME auf doppelte Cover und seitliches Gleiten achten. Mit veränderter Breite wiederholen. Links und rechts wischen prüft weiterhin den Titelwechsel in der kompakten Ansicht. Master ausschalten und kontrollieren, dass die Anzeige verschwindet.

PANEL steht jetzt für die erweiterte Island im selben Fenster. OPEN bestätigt die Startanforderung. PANEL_FRAME und BAR_FRAME melden gezeichnete Frames. Für eine Bewertung der tatsächlichen Übergabe eine neue Aufnahme mit der alten Sequenz von 4,224 bis 4,524 s vergleichen. Frühere Abschnitte beschreiben die jeweilige Vorgängerversion.

---

# 0.6.1-beta · Test über anderen Apps

1. In der alten Version Master ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) prüfen. Die 0.6.1-beta als Update installieren.
2. In LSPosed für NativeIsland nur Pixel Launcher (`com.google.android.apps.nexuslauncher`) und System UI (`com.android.systemui`) wählen. Nach dem Update vollständig neu starten. Die Evolution-X-Island ausgeschaltet lassen.
3. Im Dashboard Verbindung prüfen. Bei LINK_OK Spotify abspielen, Spotify-Status, Spotify-Morph und SystemUI-Island einschalten, Sicherheitsprüfung bestätigen und Master aktivieren.
4. Schon in NativeIsland sollte die Island sichtbar sein. In Diagnose auf `SYSTEMUI_OK · Panel 2017` und `PANEL_FRAME` achten. Das zweite Ereignis bestätigt einen gezeichneten Frame und dessen Übergabe an die Grafikpipeline. Andere Fenster können weiterhin darüber liegen.
5. Aus Spotify nach Home wischen. Nach BAR_FRAME die Einstellungen und eine weitere App öffnen. Die Island soll am Cutout sichtbar bleiben. Außerhalb der Island Eingaben prüfen. Links wischen für den nächsten Titel, rechts für den vorherigen. Nur angebotene Aktionen sind verfügbar. Lange drücken für die Steuerung, kurz tippen für Spotify.
6. Bei externer Pause oder Stopp muss die Anzeige verschwinden. Nach Pause im Dialog bleibt dieser für maximal fünf Sekunden zum Fortsetzen offen. Sperren, Entsperren, Hochformat und Master aus prüfen. Bei Problemen Master aus und den Rückweg verwenden.

Ohne SystemUI-Island bleibt nur die Launcher-Ansicht. Sperrbildschirm, Doze, Nutzerwechsel, Querformat, geöffnete Benachrichtigungsleiste, aktive ROM-Island und Fehler bleiben Schutzfälle. Das Verhalten geschützter Systemfenster und der nativen Öffnungsanimation ist geräteabhängig. Die folgenden Abschnitte beschreiben den Vorgänger.

---

# Phase 6b · Einbindung in die Statusleiste

Die Launcher-Ansicht liegt unter Fremdfenstern und kann dort keine Taps empfangen. Deshalb ist für die optionale Leiste ein zweites Ziel nötig. Nur com.android.systemui, kein Android-System und kein system_server. [Rückweg](RECOVERY.md) vor dem Laden prüfen.

**Befund vor dem Einbau** · SystemUIGoogle 37, Android 17, CP2A.260605.016. Die extrahierte APK hat SHA-256 264fbf2811d612747f8cbea4fd1907455e0a105b3f90265c1d6f60fbdf0f785e, das Evolution-X-Zertifikat 40eb6862249866f458337278c8ec891b34b95692cf17ea9ed4cbba47a34135c1. StatusBarWindowView in classes2.dex ist ein FrameLayout. onApplyWindowInsets setzt obere und seitliche Kindränder. Deshalb eine eigene kleine View im vorhandenen Fenster positionieren. PhoneStatusBarView, cutout_space_view, Leistenhöhe und ROM-Chips bleiben unverändert. Iconify greift nach der bisherigen Analyse in die inneren Leistenansichten ein. Modifizierte Maße oder andere Erweiterungen können dennoch kollidieren.

**Öffnungspfad** · LaunchableFrameLayout implementiert das benötigte LaunchableView. ActivityTransitionAnimator.Companion.fromView$default erzeugt den GhostedViewTransitionAnimatorController. Über Dependency.sDependency.getDependencyInner lässt sich der vorhandene ActivityStarter beziehen. LegacyActivityStarterInternalImpl.wrapAnimationControllerForShadeOrStatusBar erkennt das Root-Fenster. StatusBarWindowControllerImpl.wrapAnimationControllerIfInStatusBar stellt den Launch-Container bereit und verwaltet dessen Höhe bis zum Abschluss. Die Systemanimation bleibt Besitzerin des Spotify-Fensters. Keine globale Änderung von App-Starts.

## Installation und erster Test

1. In 0.5.0-beta1 den Master ausschalten und STOP abwarten. [Rückweg](RECOVERY.md) lesen. Manager und den bereits autorisierten ADB-Rechner bereithalten. Bei Bedarf im Projektordner mit `bash check-recovery.sh` den Zugriff prüfen.
2. NativeIsland-0.6.0-beta-debug.apk als Update von NativeIsland installieren. Das Paket heißt `de.nativeisland.diag`, versionCode 7. Das separate Lab bleibt unberührt.
3. In LSPosed → Module → NativeIsland für den ersten Tempotest nur **Pixel Launcher** (`com.google.android.apps.nexuslauncher`) wählen. Für die vollständige Beta zusätzlich **System UI** (`com.android.systemui`) wählen. Wer beide direkt auswählt, kann zuerst mit ausgeschaltetem SystemUI-Schalter in der App testen. Keine weiteren Ziele. Spotify, Android-System, system_server und die anderen Module bleiben unberührt.
4. Nach dem Update und nach jeder Scope-Änderung das Pixel vollständig neu starten. Zuerst mit ausgeschaltetem Master Home, Sperrbildschirm, Benachrichtigungen und Schnelleinstellungen prüfen. Die Evolution-X-Island muss ausgeschaltet bleiben.
5. NativeIsland öffnen, **Verbindung prüfen** antippen und LINK_OK abwarten. Die Prüfung betrifft nur den Launcher. Spotify abspielen. **Spotify-Status** aktivieren und PLAYING prüfen, bei Bedarf den Benachrichtigungszugriff für NativeIsland erneut einrichten. **Spotify-Morph** einschalten. **SystemUI-Island** für den ersten Tempotest aus lassen. Erst danach die Sicherheitsprüfung bestätigen und den **Master** einschalten.
6. Unter **Animation** Bouncy, 0,60× und 45 % Wisch-Schwung-Einfluss wählen. Langsam und schnell aus Spotify nach Home wischen. Bei 0 % startet die Feder ohne Fingerimpuls. 100 % lässt den maximal begrenzten Impuls zu. Bei 0,40× und 1,00× wiederholen. Die nächste Geste übernimmt die Werte. Ein Profilwechsel lässt den Schwung-Regler stehen. Gespeicherte Einstellungen der Vorgängerversion bleiben erhalten.
7. Für den vollständigen Test den Master ausschalten, STOP abwarten und gegebenenfalls System UI im Scope ergänzen und neu starten. Schritt 5 wiederholen und diesmal **SystemUI-Island** vor der Sicherheitsbestätigung einschalten. Im Dashboard müssen LINK_OK und SYSTEMUI_OK erscheinen. Der aktive Medienkanal beginnt erst nach erfolgreicher Prüfung beider Ziele.
8. Bei laufender Wiedergabe von Spotify nach Home wischen. Auf doppelte Kontur, Flackern, Abweichungen zur Kamera oder einen seitlichen Sprung achten. In einer anderen App mit sichtbarer Statusleiste muss die Insel bleiben. Andere Home-Gesten, Übersicht, Screenshots und Pinch-In müssen normal funktionieren.
9. Kurz antippen. Die Insel federt kurz und fordert über SystemUI eine animierte Öffnung von Spotify an. Ein langer Druck öffnet die Medienansicht. Titelwechsel, Vor, Zurück und Pause prüfen. Nicht angebotene Befehle sind deaktiviert. Bei Pause verschwindet die Insel sofort. Nur nach Pause im eigenen Dialog bleibt dieser für bis zu fünf Sekunden zum Fortsetzen offen. Bei externer Pause schließt er direkt.
10. Mit pausierter Musik erneut aus Spotify wischen. Die normale Home-Animation soll erhalten bleiben. Sperren, Entsperren, Abbruch, Querformat und Master aus testen. Bei Störungen direkt [Rückweg](RECOVERY.md) verwenden. Keine Fehlersperre ohne Ursachenprüfung aufheben.

## Messung und Grenzen

Unter **Diagnose** stehen maximal 24 lokale Zeilen. Optional vor dem Start „Zusätzlich in Logcat“ aktivieren und am autorisierten Rechner `adb logcat -v time -s NativeIslandDiag:I '*:S'` aufrufen. Für den Vergleich reichen die Ereignisse der betroffenen Geste.

| Signal | Bedeutung |
|---|---|
| LINK_OK / HOOK_READY | Launcher erreichbar / Beobachtung installiert |
| SYSTEMUI_OK | SystemUI hat die Ansicht und die benötigten Methoden vorbereitet |
| MEDIA · PLAYING | Aktive Spotify-Sitzung erkannt |
| MORPH / ISLAND | Flug begonnen / Launcher-Feder abgeschlossen |
| BAR_FRAME | Dauer von der Landungsmeldung bis zur Verarbeitung des passenden SystemUI-Frame-Callbacks in Millisekunden |
| BAR_HIDDEN | Schutzbedingung, unpassende Geometrie oder zu wenig Platz in der Leiste |
| OPEN / PANEL | Start angefordert / Medienansicht geöffnet |
| LOCK | Sitzung abgeschaltet. Ursache und Rückweg prüfen |

Die gemeinsame Zielgeometrie wird auf physische Pixel der View gerundet. Bei einem zu großen Y-Versatz oder einer zu hohen Insel zuerst auf 150 × 36 dp und −3 dp zurückgehen. Die Systemleiste wird nicht vergrößert. Die Island ist für sichtbare Statusleisten im Hochformat auf dem entsperrten Hauptdisplay ausgelegt. Bei gesperrtem Gerät, Doze, geöffneter Benachrichtigungsleiste oder aktiver ROM-Island bleibt sie verborgen. Immersive Apps können die Leiste vollständig ausblenden. Bei Prozessverlust endet die Sitzung. Der Master startet nie automatisch.

[WindowInspector](https://developer.android.com/reference/android/view/inspector/WindowInspector) liefert die vorhandenen Wurzelansichten. Der [Frame-Commit-Callback](https://developer.android.com/reference/android/view/ViewTreeObserver#registerFrameCommitCallback(java.lang.Runnable)) bestätigt die Übergabe an die Grafikpipeline. Der sichtbare Displayzeitpunkt kann später liegen. Für die Beurteilung des 8,33-ms-Budgets zusätzlich eine FrameTimeline auf dem Pixel mit ausgeschaltetem Modul, Launcher allein und beiden Zielen vergleichen. Die Kurve der eigentlichen App-Öffnung bestimmt das ROM. Ein unterdrückter Systemübergang kann als normaler App-Start erscheinen.

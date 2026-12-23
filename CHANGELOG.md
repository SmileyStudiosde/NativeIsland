# 0.9.1-beta · VersionCode 16

Sprachwahl Deutsch oder Englisch beim ersten Start und jederzeit unter Info beziehungsweise About. Die Wahl bleibt lokal gespeichert. Die Dokumentation enthält die bestätigten Gerätetests bis 0.9.0-beta und die Kompatibilität mit Pixel Motion Suite und Pixel Launcher Enhanced (PLE).

---

# v0.9.0-beta · VersionCode 15

- Bouncy als Startprofil für neue Nutzer. Liquid Stream (Referenz) und alle übrigen Profile bleiben wählbar. Übernahme vorhandener Einstellungen aus 0.8.2.
- Angeheftete Statuskarte, interaktive Landschaftsvorschau, Design-, Bewegungs- und Ereignisbereiche. Technisches Protokoll unter Info. Abschaltbare Haptik für das Öffnen und Schließen.
- Hardware-Layer für Flug und Island. Abbau nach Flugende und weniger überflüssige Zeichenaufrufe. Unveränderte Übergabe und Kameraposition bei Standardwerten.
- Gemeinsame Ausrichtung per WindowInsets, X- und Y-Regler, experimenteller Launcher3- und Multi-Pixel-Pfad. Neue Protokollversion V15 erfordert einen Neustart.
- Englische README, GPLv3 und eine separat baubare Test-Beta. [Kompatibilität](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/COMPATIBILITY.md) · [Messwerte](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PERFORMANCE.md)

---

# 0.8.2-beta · VersionCode 14

- Eigene, aufklappbare Karten für Taschenlampe, Timer, Wecker, Laden, niedrigen Akku, Bluetooth, Klingelmodus, Nachrichten, Anrufe, Downloads und Bildschirmaufnahme. Lade- und Akkuzustände teilen sich die Batterieansicht.
- Direkte Auswahl der gestapelten Aktivitäten. Benachrichtigungsaktionen und Antworten mit Prüfung des aktuellen Eintrags. Optionale Zugriffe für Bluetooth und Stummmodus.
- Transparent vorbereitete Vollbildansicht, gemeinsame Fensterkoordinaten, breiterer Metaball-Hals und spätere Pillenbildung. Gleiche Kontur beim Öffnen bis zur Android-Übergabe.
- Diagnose COORDS_OK, Test der Fensterkontur und der Speicherdaten sowie [Vollbildmessung](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PERFORMANCE.md). [Update und Referenzvergleich](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE82.md).

---

# 0.8.1-beta · VersionCode 13

Früher SystemUI-Start für alle Profile, getrennte Bestätigung zweier Brückenbilder und elastische Statusleistenabstände. [Test und Neustart](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE81.md)

---

# 0.8.0-beta · VersionCode 12

- Das SystemUI-Panel zeichnet Liquid Stream bereits ab dem Start der geprüften Home-Animation und meldet den ersten Frame. Bei heruntergezogener Leiste ist die Darstellung passiv.
- Neues Standardprofil Liquid Stream (Referenz) mit zusammenhängender Bézierbrücke, Rückwärtsbewegung und Reglern für Sog, Nachschwingen und Expand-Bounciness. Die Kameraausrichtung aus 0.7.1 bleibt erhalten.
- Neue Glas-Tasten mit haptischer Rückmeldung. Neuer Bereich Events für Timer, Wecker, Anruf, Bildschirmaufnahme, Downloads, Laden, niedrigen Akku, Bluetooth-Audio, Klingelmodus, Taschenlampe, Nachrichten, Aktivitätsblasen und Sperrbildschirm.
- Alle Event-Optionen starten ausgeschaltet. Neue optionale Kamerafreigabe für das Ausschalten der Taschenlampe. Geschützte Nachrichtenvorschau mit ausgewählten Schnellaktionen.
- [Update auf Protokoll V12](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE8.md) mit vollständigem Neustart. [Messwerte](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PERFORMANCE.md) und [Projektstand](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PROJECT_STATUS.md).

---

# 0.7.1-beta · VersionCode 11

- Standardhöhe 36 dp und Kameramitte −3 dp wie bei 0.6.1. Y-Offset von −10 bis +64 dp, Viertel-dp-Schritte und gezielter Reset der Kameraposition.
- Stärkerer vertikaler Sog, früher schmaler werdendes Fenster und ein gedämpfter Impuls um die feste Zielmitte. Der Launcher übergibt die ruhende Kontur an SystemUI.
- Langer Druck dehnt die Island vor dem nativen App-Start nach unten. Beim Tippen erreichen Breite und Höhe ihr Ziel zeitversetzt.
- Neue V11-Nachrichtennamen trennen alte und neue Y-Koordinaten. [Anleitung und Test](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE71.md).

---

# 0.7.0-beta · Phase 7 · VersionCode 10

- Die Island sitzt standardmäßig 3 dp unter der Statusleiste. Der Abstand lässt sich in Viertel-dp-Schritten von 1 bis 64 dp einstellen.
- Liquid Jelly ergänzt die drei bisherigen Profile und startet bei 0,60×. Verformung und Tropfen-Sog sind getrennt regelbar.
- Gemeinsame Bézier-Kontur beim Andocken, Öffnen, Schließen und Wischen. Clip für die gesamte Medienansicht.
- Pure AMOLED Liquid und Liquid Glass mit getrennten Reglern für Glanzrand und Cover-Glow, gewichteter Coverfarbe und animierter Vorschau.
- V10 für die erweiterten Einstellungen. Bestehende Geräteprüfungen, Schalter, automatische Fehlerabschaltung und Scope bleiben bestehen.
- Lokale Pixeltests und Zeitmessungen sind in [PERFORMANCE.md](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PERFORMANCE.md) dokumentiert. [Update und Referenzanalyse](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE7.md).

---

# 0.6.2-beta

- Die Übergabe verwendet eine gemeinsame Pixelachse und ein vorpositioniertes Fenster ohne automatische Bewegung.
- Spotify im Vordergrund blendet die Island aus. Der Medienstatus bleibt erhalten.
- Tap erweitert die Island am Cutout. Langer Druck öffnet Spotify. Außerhalb tippen oder 6,5 Sekunden warten klappt die Island wieder ein.
- VersionCode 9 und V9-Protokoll. Nach dem Update vollständig neu starten.

---

# 0.6.1-beta

- Eigenes SystemUI-Panel für aktive Spotify-Wiedergabe über Apps. PANEL_FRAME ergänzt den Verbindungsstatus.
- Horizontale Gesten für Titelwechsel. Tap und langer Druck bleiben aktiv.
- V8-Nachrichten und versionCode 8. Nach dem Update neu starten.

---

# 0.6.0-beta · Phase 6b

- Wisch-Schwung-Einfluss von 0 bis 100 % mit 45 % als Startwert. Das Tempo begrenzt jetzt auch den Impuls schneller Spotify-Gesten.
- Optionaler zweiter LSPosed-Scope für die vorhandene Systemleiste. Eigene Freigabe, geprüfter Start, Abschaltung und Rückweg. Keine Änderung an PLE, Pixel Motion Suite oder Iconify.
- Direkte Flugmeldungen mit Seriennummer und Frame-Bestätigung. SYSTEMUI_OK und BAR_FRAME ergänzen das Protokoll.
- Kurzer Tap startet Spotify mit der Systemanimation aus der Island. Langer Druck öffnet Cover, Songinfos und die verfügbaren Transporttasten. Bei Pause verschwindet die kompakte Ansicht.
- VersionCode 7, V7-Nachrichten. Nach dem Update vollständig neu starten. [Anleitung](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE6B.md).

---

# 0.5.0-beta1 · Phase 6a

- Standardtempo im Launcher für Bouncy auf 0,60× gesenkt. Smooth und Extra Bouncy sowie fünf Animationsregler hinzugefügt.
- Material 3 mit dynamischen Systemfarben, vier Bereichen, Spotify-Anzeige, lokaler Formvorschau, sechs Darstellungsreglern, Protokoll und getrennten Reset-Funktionen.
- Validierte, gespeicherte Reglerwerte per Messenger an den aktiven Launcher. SETTINGS_OK bestätigt die Übernahme für den nächsten Wisch.
- Zeit- und Trefferschranke für aktive Sitzungen entfernt. Verbindungsfristen, Fehlerabschaltung, Master und feste Launcher-Prüfung beibehalten.
- Gleicher Paketname und LSPosed-Scope. Die neuen V6-Aktionen benötigen nach dem Update einen neu gestarteten Launcher.

---

# 0.4.0-alpha · Phase 5

- Update von NativeIsland Diagnose, versionCode 5. Separate, standardmäßig deaktivierte Freigabe für echte Spotify-Fenster. Neue Verbindungsaktionen für den Prozesswechsel.
- Task- und Medienzuordnung vor Erstellung der FloatingIconView. Cutout-Ziel und eigene Federparameter pro bestätigter Geste.
- Gemeinsame Form für den echten Fensterpfad und die Launcher-Island. Bedingte Überblendung, Cover, Akzent und animierte Balken.
- Auf Home beschränkt. Keine weiteren LSPosed-Zielpakete. [Test und Grenzen](https://github.com/SmileyStudiosde/NativeIsland/blob/v0.9.1-beta/PHASE5.md).

---

# 0.3.1-diag · Verbindung vor Start prüfen

- Manueller Verbindungstest auch bei bestehender Sperre. Keine automatische Aktivierung.
- Separate Logmeldungen LINK_OK und REQUEST_OK. Fehler vor dem Start erzeugen keine neue dauerhafte Sitzungssperre.
- Lesende Kontrolle des Empfängers mit check-launcher.sh. Gleicher Scope, versionCode 4.

---

# 0.3.0-diag · Begrenzte Home-Diagnose

- Separate, standardmäßig ausgeschaltete APK mit klassischem LSPosed-Einstieg, nur einem empfohlenen Paket im Scope und strenger Laufzeitprüfung.
- Launcher 907, SystemUI 37, PLE 2.1.4, Iconify 8.0.0 und aktive Pixel Motion Suite 2.6 statisch verglichen. Acht Deklarationen aus fünf Gruppen vor Freigabe prüfen. Ein nachgelagerter Callback in der Basisklasse. Keine Fensteränderung.
- Master, Einmalfreigabe, Listener für Binder-Tod, automatische Beendigung, Fehlersperre, begrenztes Protokoll, optionale Logcat-Ausgabe und Spotify-Zustandsprobe.
- Rückweg mit lesender ADB-Vorprüfung vor der Hook-Implementierung dokumentiert. Geräteaktivierung und Notfalltest offen.
- Lab 0.2.0 bleibt unverändert. Positives Feedback zu 0,87× und der Cutout-Position gesichert.

---

# 0.2.0 · Medien

- Simulierte Titel und Cover durch aktive Android-Mediensitzungen ersetzt. Bei gleicher Priorität hat Spotify Vorrang.
- Zugriffsdialog, lokale Coverfarbe, Status und unterstützte Transportaktionen in drei Ansichten.
- Langsameres Bouncy-Profil und kleinere, höhere Kapsel. Bestehende individuelle Werte werden migriert.
- Debug-Update und lesender ADB-Export für Phase 4.

---

## Archiv · 0.1.0

# Änderungen

## 0.1.0 · 22.12.2026 · Entwicklungsprototyp

- AOSP-Referenzpfade für Home und App-Start, Grenzen der Fenster-APIs und Überschneidungen mit Launcher-Modulen dokumentiert.
- Eigenständige Android-App mit Kotlin, Compose Material 3, eigener Zeichenfläche, drei gezeichneten Covern und lokaler Vorschau.
- Unterbrechbare, analytisch berechnete Federbewegung mit Smooth, Bouncy als Standard und Extra Bouncy. Zehn Regler, Live-Vorschau, Rückrichtung und Mini-Player.
- Kopfzeile und Coverübergang nach Sichtprüfung angepasst. Lokale Modell- und UI-Tests ergänzt.
- Optimierte Lab-APK und stumme Videovorschau erzeugt. Keine Systemintegration.

# Nach 0.6.0-beta

- [ ] Tempo bei identischen schnellen Flicks mit 0 %, 45 % und 100 % Impuls vergleichen.
- [ ] Übergabe und Rückweg über anderen Apps, Sperren, Rotation, Pause, Titelwechsel und Koexistenz mit Iconify am Gerät prüfen.
- [ ] BAR_FRAME mit FrameTimeline abgleichen. Reale Startanimation bei warmem Spotify-Task prüfen.

---

# Nach 0.4.0-alpha

- [ ] Negativkontrollen bei laufender Musik in anderen Apps und bei pausiertem Spotify. Logs mit tatsächlicher Gestenfolge abgleichen.
- [ ] Sichtbare Kontur bis zur Landung, Cutout, Cover, Abbruch, Pausenwechsel und PLE sowie Pixel Motion am Gerät bewerten. Bei Problemen zurück zum reinen Diagnosemodus.
- [ ] FrameTimeline mit und ohne Alpha messen. Keine Scope-Erweiterung ohne begründete neue Freigabe.

## Archiv

---

# Nächste Schritte nach 0.3.0-diag

- [x] Feedback zu Bouncy 0,87× und Kameraposition aus Lab 0.2.0 sichern.
- [x] Launcher und SystemUI mit den drei Erweiterungen statisch vergleichen. Effektive Alpha-Schwellen und die Überschneidung mit Pixel Motion dokumentieren.
- [x] Vor der Implementierung ADB-Zugang und Syntax am Gerät lesen, Rückweg und Abschaltgrenzen festhalten.
- [x] Separate, ausgeschaltete Diagnose bauen, lokal testen, APK und Scope prüfen.
- [ ] Nur nach manueller Freigabe den [Testablauf](DIAGNOSE.md) auf dem Pixel durchführen. Zuerst Erreichbarkeit, Scope und unabhängigen Abschaltweg bestätigen. Tatsächliche Wiederherstellung weiterhin offen.
- [ ] Einmalige Basistreffer mit normaler Home-Geste, Abbruch, Übersicht und PLE vergleichen. Kein zweiter Hook bei fehlenden Treffern. Pixel Motion und Iconify unverändert lassen.
- [ ] Spotify-Zustand gegen laufende und pausierte Wiedergabe sowie andere Tasks prüfen. Im Lab zusätzlich Coverwechsel, Mediensteuerung und Widerruf prüfen.
- [ ] Vor späterem Morph erst Task-Zuordnung, Übergabe vor dem Alpha-Ende, Rückfall bei Abbruch und gemeinsame Präsentation nachweisen. Keine SystemUI-Aktivierung und kein Fenstereingriff im aktuellen Umfang.

---

## Archiv · 0.1.0

# Priorisierte nächste Schritte

- [x] AOSP-Pfade und öffentlich zugängliche Module für Android 17 vergleichen.
- [x] Isolierte Android-App mit drei Profilen, Live-Reglern, simulierter Musikansicht, Swipe, Abbruch und Rückweg bauen.
- [x] Physik, UI und Manifest lokal prüfen. APK und Videovorschau bereitstellen.
- [ ] Freiwilliges Feedback zum Bouncy-Profil und zur Kameraposition auf dem Pixel auswerten. Während laufender Bewegung Rotation, Energiesparen und Pause/Fortsetzen prüfen. Zugänglichkeit der Canvas-Tasten verbessern.
- [ ] Phase 3 separat planen. Nur nach bewusster Freigabe aktive Mediensitzungen lesen, zunächst nur Spotify. Keine Medienberechtigung im heutigen Lab.
- [ ] Für Phase 4 reale APK oder passenden lokalen Signaturbericht beschaffen, aktiven Quickstep-Prozess, Extension-Versionen und Konflikte prüfen. Rückweg vor Erstversuch bestätigen. Falls ein belastbarer Nachweis ausbleibt, keine Hooks aktivieren.
- [ ] Frühestens danach getrennten, standardmäßig inaktiven Diagnoseadapter ausschließlich für den Launcher entwerfen. Schalter, Prozess- und Versionssperre, Fehlerzähler, deaktivierbare Logs und funktionierenden Rückfall vor jeglicher Veränderung einer Geste testen.
- [ ] Phase 5 nur mit gesichertem Besitz der realen Surface, gemeinsamer Geometrie, später Übergabe ohne Icon und getesteten Abbrüchen. Phase 6 für den separaten Öffnungspfad.
- [ ] Phasen 7 und 8 erfordern A/B-Messungen, vollständige Testmatrix, unabhängige Wiederherstellung und eigene Release-Signatur. Timer, Navigation, Anrufe, Farben, Unschärfe und weitere Effekte zurückstellen.

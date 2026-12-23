# Phase 6b

[Kontrollierte Reihenfolge und erwartete Ereignisse](PHASE6B.md). Beim ersten Gerätetest Launcher allein und beide Ziele getrennt beurteilen. Geschwindigkeitsvergleich, Wechsel zwischen Apps, unterbrochene Gesten, Fokuswechsel, Sperre und manuelles Abschalten einbeziehen.

---

# Phase 6a

[Beta-Prüfung](PHASE6A.md) einschließlich Wiederholung nach mehr als zwei Minuten und über zwölf Gesten. Die früheren Timer-Tests gelten nur für die historischen Versionen.

---

# 0.4.0-alpha

Den [Phase-5-Testplan](PHASE5.md) verwenden. Die 25 Modultests und 18 Lab-Tests sind lokale Prüfungen. Freigabe am Gerät und Vergleich des Morphs mit dem ungeänderten Launcher bleiben offen.

---

# Phase 4 · Diagnose kontrollieren

[Schrittfolge und Logbegriffe](DIAGNOSE.md) · [Sofortiger Rückweg](RECOVERY.md)

| Fall | Erwartung | Status |
|---|---|---|
| Ungeprüfte Version, falscher Nutzer oder Prozess | Keine Beobachtung | Geräte- und Prozessbedingungen lokal geprüft, Nutzerprüfung im Code |
| Unvollständige letzte Sitzung, keine Antwort, fehlender Stopp, Fehler des Hosts | Gesperrt, kein automatisches Wiederanlaufen | Lokal mit gesteuerten Nachrichten und Testzuständen |
| Zu spätes HELLO nach Abbruch, falsche UID oder Sitzungsnummer | Keine Freigabe | Lokal |
| Zwölf Treffer und sofortiger Abschluss | Letzter Treffer im Protokoll, keine dreizehnte Probe | Lokal mit simuliertem Empfänger |
| Beobachtungsfenster, konkurrierende Aufrufe, zweiter Callback-Fehler | Kein Überschreiten des Budgets | Lokaler Test von WindowBudget |
| Hook-Aufruf, Legacy-Fork, tatsächlicher Binder-Tod und Entfernen | Nur ein Beobachtungspunkt, kein erneuter Start | Gerät offen |
| A ohne Modul, B mit Modul und Master aus, C mit laufender Diagnose | Home, Abbruch, Übersicht, Statusleiste und PLE-Doppeltipp sowie Pinch-In vergleichen. Gleiche Pixel-Motion-Einstellungen | Gerät offen |
| Spotify läuft, pausiert, andere App im Vordergrund | Zustände separat vom Fenstertyp auswerten. Kein Task-Nachweis | Gerätevergleich offen |
| Rückweg | App stoppen, Zuordnung entfernen, Originalzustand prüfen | ADB-Bereitschaft geprüft, zustandsändernde Befehle und Ausfallfall offen |

Bei Instabilität die Prüfung beenden. Kein absichtlich herbeigeführter Home- oder SystemUI-Absturz auf dem Alltagsgerät.

---

# Phase 3

0.2.0 lokal mit Sitzungspriorität, Farbprobe, Testtoken und Tastenweitergabe prüfen. Auf dem Pixel zusätzlich echte Spotify-Befehle, fehlendes Cover, pausierte Sitzung, Widerruf, Rotation und konkurrierende Player prüfen.

---

## Archiv · 0.1.0

# Testmatrix

**Lokal** bedeutet hier JVM oder Robolectric mit synthetischen Eingaben. **Offen** bedeutet, dass ein realer Gerätetest oder eine spätere Implementierung nötig ist. Die Matrix gibt keine Freigabe zur Installation oder zu Änderungen am Pixel.

| Fall | Sollverhalten | Nachweis |
|---|---|---|
| Player → Island → Player | Wischrichtung, eine Form, direkter Rückweg per Tap | Lab lokal mit Touch-Ereignissen und Bildfolgen |
| Langer Druck und Pause | Mini-Player öffnet, Tasten funktionieren, Balken stoppen | Öffnen und Pause lokal geprüft, Titeltasten manuell prüfen |
| Schneller und langsamer Wisch | Weg und Endgeschwindigkeit entscheiden, endliche Grenzen | Modell lokal, Handgefühl offen |
| Abgebrochene Geste | Zum vorherigen Ziel zurück, keine hängenbleibende Bewegung | Modell und ACTION_CANCEL lokal |
| Sofortiges Wiederöffnen | Position und Geschwindigkeit bleiben beim Umkehren erhalten | Modell lokal, echter Task offen |
| Profilwechsel, Regler, Vorschau | Profil, Federwert und Ziel im Bedienfeld veränderbar | Robolectric lokal |
| Rotation, Cutout, DPI | Neu berechnen, kein Abschneiden, bei Seitenausschnitt sinnvoller Ersatz | Zwei Ausrichtungen separat und synthetischer oberer Ausschnitt lokal. Rotation im Lauf und echte Kamera offen |
| Wechsel 60/120 Hz | Gleicher physikalischer Verlauf bei gleicher Zeit | Modell lokal, Rendering und variable Rate am Pixel offen |
| Android-Kompatibilität | Lab startet ab API 31. Unbekannte native Adapter bleiben aus | Simulation API 31, 35 und 37. Geräte und native Sperre offen |
| Spotify spielt und wird geschlossen | Nur der passende Task darf direkt zur Kamera fliegen. Kein Weg zum Icon | Offen ab Phase 3 und 5 |
| Spotify pausiert oder Sitzung fehlt | Originalablauf | Offen |
| Wiedergabe endet während Morph | Übergabe sauber abschließen, Anzeige ausblenden | Offen |
| Andere Apps, Schnellwechsel und Übersicht | Bestehende Gesten, kein fremder Task und keine Island-Umleitung | Offen |
| Öffnen aus Benachrichtigung oder Icon | Originaler Startpfad | Offen |
| Öffnen aus nativer Island | Warmer und kalter Start, richtige App, keine konkurrierende Animation | Offen ab Phase 6 |
| Sperren, Entsperren, Energiesparen | Keine Hintergrundanimation, keine Anzeige geschützter Inhalte, Systemvorgaben beachten | Offen |
| Launcher-, SystemUI- oder Geräteneustart | Veraltete Sitzungen verwerfen, keinen Experimentstatus automatisch freigeben | Offen, nur mit vorheriger Freigabe |
| Deaktivieren oder inkompatibler Launcher | Keine neuen Eingriffe, sichere Rückkehr zum Original | Offen vor erstem Hook |
| Fehlende Rechte, unpassendes Android, fehlende Methode oder Mehrfach-Hook | Keine aktive Integration | Offen vor erstem Hook |

## Erste freiwillige Prüfung auf dem Pixel

1. Im Lab je einen langsamen und schnellen Wisch aus der Mitte des Players ausprobieren. Einen kurzen Wisch zurückziehen. Bei laufender Bewegung direkt die untere Richtungstaste nutzen.
2. Island tippen und lange drücken. Mini-Player pausieren, Titel wechseln und außerhalb tippen. Prüfen, ob Cover und Balken die echte Kamera freilassen.
3. Alle Profile vergleichen, dann unter Abstimmen einzelne Werte ändern. Zwischen Hoch- und Querformat wechseln. Die echte Home-Geste muss das Lab verlassen.
4. Bei Bedarf nur Profil, Eindruck der Stärke, Geschwindigkeit und eventuell einen zugeschnittenen Screenshot ohne private Daten zurückmelden. Bei Problemen Lab schließen. Kein Root oder Logcat für diesen ersten Durchgang erforderlich.

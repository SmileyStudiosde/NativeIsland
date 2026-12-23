# 0.9.1-beta · Sprache und Teststand

VersionCode 16, Protokoll V15. Der Nutzer bestätigt eigene Gerätetests aller bisherigen Builds bis einschließlich 0.9.0-beta auf dem Pixel 7 Pro. Pixel Motion Suite und Pixel Launcher Enhanced (PLE) wurden gemeinsam erfolgreich verwendet. Die neue Sprachversion hat einen eigenen Teststand.

---

# NativeIsland v0.9.0-beta · Lokaler Testkandidat

Alle Builds bis einschließlich 0.9.0-beta wurden auf dem Pixel 7 Pro getestet, auch mit Pixel Motion Suite und Pixel Launcher Enhanced (PLE). VersionCode 15, Protokoll V15. Der Nutzer hat die ursprüngliche Idee zum Abschalten von Liquid Stream präzisiert. Der vollständige Strom bleibt wählbar. Neuinstallationen starten mit Bouncy, 0,60×, 36 dp Höhe, X 0 und Y −3 dp. Nach dem Update müssen beide Zielprozesse vollständig neu starten. Die Beta ist veröffentlicht.

## Änderungen

- Der angepinnte Master bleibt auf allen fünf Seiten erreichbar. Eine interaktive Vorschau zeigt Form, Farbe und Profil. Unter Info → Developer & Diagnostics liegen die technischen Meldungen und die Fehlersperre. Der Verbindungscheck allein aktiviert keine Hooks.
- Die Flugansicht wird nach dem Morph unmittelbar ausgeblendet. Die separate Medienansicht übernimmt wie bisher. Haptisches Feedback für direktes Öffnen und Schließen ist unter Start abschaltbar. Beim automatischen Einklappen bleibt das Gerät ruhig.
- Die Zielberechnung verwendet dieselben Display-Inset-Daten in beiden Prozessen. NexusLauncher und Launcher3 sind alternative Ziele. Weitere Pixel und AOSP-ROMs bleiben experimentell. [Prüfregeln](COMPATIBILITY.md) und [Architektur](ARCHITECTURE.md).
- Englische [Anleitung](README.md), GPLv3 und separate lokale Beta-Variante. Für den Test ist die APK nicht debuggable und mit dem bisherigen Entwicklungsschlüssel signiert. Vor einem öffentlichen Release die langfristige Signierung festlegen. Andere Signierer sind nicht als direktes Update installierbar.

## Prüfstand

100 Modultests je Debug, Beta und Release sowie 18 Lab-Tests je Debug, Lab und Release bestanden. Lint je Variante mit 0 Fehlern, 30 Warnungen im Modul und 7 im Lab. Dazu gehören die intern verwendeten Android-Schnittstellen, programmgesteuerte Views und Hinweise zur Barrierefreiheit. APK-Paket, Version, Signatur v2, identisches Zertifikat zu 0.8.2, Ausrichtung, Scope und Einstieg geprüft. [Lokale Messungen und Grenzen](PERFORMANCE.md).

Beim ersten UI-Build war die Vorschauzeile außerhalb ihres Box-Scopes. Nach Korrektur zeigten die Vorschaubilder außerdem zwei verschobene Navigationssymbole. Beide verwenden jetzt explizite Mittelpunkte. Eine frühe Optimierung wertete den Rückgabewert von clipRect als Abbruchsignal. Das verhinderte im simulierten Canvas die zweite Brückenbestätigung. Der Clip begrenzt jetzt nur die Zeichenfläche, die bestehende Prüfung der sichtbaren Kopfform bleibt erhalten. Der Versuch mit einem angehängten nativen Robolectric-Testfenster blockierte in HardwareRenderer.syncAndDrawFrame. Der lokale Testworker wurde gezielt beendet. Die Bestätigungen werden jetzt mit dem simulierten Fenster und die zwei sichtbaren Brückenbilder zusätzlich auf einer separaten nativen Skia-Bitmap geprüft.

## Gerätetest

Master ausschalten, APK aktualisieren, in LSPosed für das Referenzgerät nur Pixel Launcher und System UI wählen, vollständig neu starten. Android-Benachrichtigungszugriff und Verbindung prüfen, gewünschte Funktionen und Rückweg bestätigen. Bouncy und Liquid Stream mit langsamer und schneller Geste vergleichen. Kameraachse, Übernahme über anderen Apps, langes Drücken, Haptik ein und aus sowie automatische Rückkehr prüfen. Weitere Hinweise im [Rückweg](RECOVERY.md). Eine FrameTimeline steht weiterhin aus.

---

# NativeIsland 0.8.2-beta · Interaktive Karten und Vollbild-Morph

Der Nutzer bestätigte die Stabilität von 0.8.1. Die vorzeitig sichtbare Pille entstand in IslandView.stage bereits beim Vorbereiten des oberen Panels. Das Panel beginnt jetzt transparent. Die tatsächliche Form folgt dem vom Launcher gezeichneten Rechteck. Die Kameraachse, das Ausweichen der Symbole und der SystemUI-Fenstertyp bleiben bestehen. Die Form wächst aus einem breiten Strom mit spätem Medieninhalt. Der Rückweg verwendet denselben Konturverlauf bis zur Android-Öffnung.

**VersionCode 14, Protokoll V14.** Nach der Installation vollständig neu starten. Elf Ereignisarten verwenden zehn Kartenlayouts. Die zusätzlichen Blasen wählen den zugehörigen Eintrag. Neue optionale Zugriffe betreffen Bluetooth und den Klingelmodus. [Installation, Referenzvergleich und Test](PHASE82.md) · [Architektur](ARCHITECTURE.md) · [Leistung](PERFORMANCE.md) · [Rückweg](RECOVERY.md)

**Prüfstand.** 95 Modultests und 18 Lab-Tests bestanden. Lint meldet null Fehler und 30 Warnungen zu internen APIs, Bedienhilfen, View-Konstruktoren, SwitchIntDef und Kotlin-Empfehlungen. APK v2, gleicher Debug-Signierer wie 0.8.1, Paket, Version, Einstieg, Scope und Ausrichtung geprüft. Das Telefon wurde weder geändert noch zur Messung verwendet.

Im ersten Test konnte Robolectric unter Java 21 den Dateideskriptor beim Schließen des gemeinsamen Speichers nicht behandeln. Der dafür benötigte JDK-Export gilt nur in der Test-JVM. Der erfolgreiche Test überträgt den Speicher per Parcel und prüft gültige und fremde Flugnummern. Die Nutzerprüfung für Aktionen verwendet die Ersteller-UID, da die Testumgebung die alternative Nutzerabfrage unvollständig simuliert. Beim Bildvergleich ragte das synthetische Fenster seitlich über den Hals hinaus. Die Außenkontur besitzt jetzt einen eigenen Durchmesser. Ein zusätzlicher Test kontrolliert den inneren Fensterrand während der Überblendung.

Offen bleiben die echte Binder-Übertragung zwischen den Zielprozessen, die vom Pixel tatsächlich gelieferten Aktionen, die Tastatur in SystemUI, die visuelle Übergabe und 120 Hz im Zusammenspiel mit den übrigen Modulen. Erwartete Diagnose bei Liquid Stream mit Sog ist TOP_FRAME, COORDS_OK, OVERLAP_OK und BAR_FRAME. Die ersten beiden Meldungen können ihre Reihenfolge tauschen.

---

# NativeIsland 0.8.1-beta · Übergabe und Statusleiste

Der Nutzer bestätigte Events, Tasten und Expand in 0.8.0. Gemeldet wurden eine Lücke vor dem Andocken, das verspätete Erscheinen anderer Profile und überlappende Symbole. In 0.8.1 beginnen alle fünf Profile im SystemUI-Panel ab der bestätigten Home-Animation. Die erste Bestätigung des Kerns reicht zum Ausblenden des Fensters nicht mehr aus. Zwei getrennte Brückenbilder geben die Überblendung frei. Die seitlichen Statusgruppen weichen aus und blenden bei zu wenig Platz aus. Kamera, Scope, Signaturprüfungen, Master und Fehlerabschaltung bleiben erhalten.

VersionCode 13 und Protokoll V13 erfordern nach dem Update einen vollständigen Neustart. [Anleitung und Test](PHASE81.md) · [Architektur](ARCHITECTURE.md) · [Rückweg](RECOVERY.md)

84 Modultests und 18 Lab-Tests bestanden. Der erste Lauf scheiterte am Laden der Xposed-Klasse im Alpha-Test und an der Lint-Zuordnung externer Ressourcen. Die Alpha-Funktion liegt jetzt in Geometry. Die drei IDs wurden im extrahierten SystemUI-Layout geprüft und die externe Ressourcenzuordnung lokal von dieser Lint-Regel ausgenommen. Endstand 0 Fehler und 29 Warnungen. APK v2, Signierer wie 0.8.0, zipalign, Version, Einstieg und beide Paketziele geprüft.

Die lokalen Tests simulieren Frame-Callbacks. Die genaue erste Präsentation, lückenlose Ausgabe, Zusammenarbeit mit Iconify und 120 Hz bleiben auf dem Pixel zu prüfen. Keine Installation oder Geräteänderung.

---

# NativeIsland 0.8.0-beta · Liquid Stream und Events

0.7.1 lief laut Nutzer stabil mit korrekter Kameraausrichtung. Beim Hochwischen war die Übergangsansicht zunächst hinter der Statusleiste. Ursache im bisherigen Code war das unsichtbar geparkte SystemUI-Fenster bis nach dem Nachschwingen. Das Stream-Profil bereitet das Panel vor und zeichnet ab dem bestätigten Beginn der Schließanimation darin. Es wartet dafür nicht auf die Landung. Die Kameraachse und 36 dp Höhe bei −3 dp bleiben erhalten. Bei ausgezogener Leiste läuft die Darstellung passiv, solange das Gerät entsperrt ist.

**Lieferstand** · VersionCode 12, Protokoll V12, Profil Liquid Stream (Referenz), Reverse Morph, drei Regler, Glas-Tasten sowie 13 einzeln zuschaltbare Optionen unter Events. Keine neuen Hook-Ziele. [Update und Abnahmetest](PHASE8.md) · [Entwurf und Quellen](ARCHITECTURE.md) · [Messung](PERFORMANCE.md) · [Rückweg](RECOVERY.md)

**Lokal geprüft** · 81 Modultests und 18 Lab-Tests bestanden. Lint meldet 0 Fehler und 29 Warnungen, u. a. zu internen APIs, Bedienhilfen und View-Konstruktoren. Bei der Entwicklung fiel in einer späten Verformungsphase eine Lücke auf der Mittelachse auf. Ein Mindestradius am Hals und ein Maskentest sichern diese Stelle. Die Zuordnung der Reglerbeschriftungen wurde korrigiert und die Einstellungsseiten wurden gerendert. Tests decken auch die Übergabe, veraltete Nachrichten, die passive Leiste, das Sperren während des Flugs und den Schutz von Vorschauen ab. Der Softwaretest löst die Frame-Callbacks kontrolliert aus.

APK v2, gleicher Signierer wie 0.7.1, Paket, Scope, Einstieg und 16-KiB-Zip-Ausrichtung geprüft. Kein Eingriff am Gerät. Offen bleiben der erste tatsächlich sichtbare Frame über der Statusleiste, die reale Ebenenfolge auf diesem ROM, Rückwärtsübergang, gerätespezifische Ereignisse und 120 Hz unter Last.

---

# NativeIsland 0.7.1-beta · Kameraposition und Morph

**Rückmeldung zu 0.7.0.** Auf dem Pixel 7 Pro war die Platzierung unter der Benachrichtigungsleiste falsch. Die bestätigte Referenz ist wieder die Kameraausrichtung aus 0.6.1.

**VersionCode 11.** Launcher und SystemUI verwenden dieselbe Kameramitte, standardmäßig −3 dp vertikalen Versatz und 36 dp Höhe. Der alte Statusleistenabstand wird verworfen. Die Animation zieht das Fenster stärker zur Kamera, verbreitert die Kontur kurz und schwingt auf der Zielachse aus. Ein langer Druck dehnt die Startansicht nach unten. Tap und Schließen verformen die untere Kontur. Keine neuen Hooks, Freigaben oder Paketziele. [Update und Test](PHASE71.md) · [Architektur](ARCHITECTURE.md) · [Messung](PERFORMANCE.md) · [Rückweg](RECOVERY.md)

**Prüfungen.** 64 Modultests und 18 Lab-Tests bestanden. Der erste Gradle-Start scheiterte an der lokalen Netzwerkschnittstelle der Sandbox. Der anschließende Offline-Build mit freigegebenem lokalem Zugriff gelang. Der Test zu einer Pause während der Öffnung lief zuerst mit automatisch fortschreitender Testzeit und erreichte das Animationsende zu früh. Mit gesteuerten 8-ms-Schritten ist der Abbruch geprüft. Der lokale Software-Host lieferte beim Wechsel des Offsets zunächst keine Frame-Bestätigung. Der Test zeichnet das Bild und löst die registrierten Rückmeldungen ausdrücklich aus. Alle fünf Übergaben bestätigen RETIRE und behalten das Zielrechteck. Der Test ersetzt keine Gerätemessung.

APK v2, gleiches Zertifikat wie 0.7.0, Paket, Version, Scope, Einstieg und zipalign geprüft. Lint meldet null Fehler und 22 Warnungen zu internen APIs, Touch-Barrierefreiheit, View-Konstruktoren und einer Kotlin-Empfehlung. Keine Installation oder Geräteänderung. Die tatsächliche Kameraposition, Bildausgabe bei 120 Hz, Bedienbarkeit während des Nachfederns und der Übergang in die native Spotify-Öffnung bleiben auf dem Pixel zu prüfen.

---

# NativeIsland 0.7.0-beta · Phase 7

**Bestätigter Ausgangspunkt.** Auf dem Pixel 7 Pro unter Android 17 lief 0.6.2 laut Nutzer stabil. Kein seitlicher Versatz, sauberes Ausblenden in Spotify, Tap zum Aufklappen und langer Druck zum Öffnen.

**VersionCode 10.** Gemeinsames Ziel unter der Statusleiste, Liquid Jelly mit 0,60×, Tropfen-Sog, seitliche Wellen, dynamischer Cover-Rand und zwei Oberflächen. Der Launcher behält die native Fenstertransformation, die frei verformbare Kontur entsteht bei der Überblendung. Hook-Punkte, Signaturprüfungen, Fehlerabschaltung und Scope bleiben bestehen. [Videoanalyse, Update und Test](PHASE7.md) · [Architektur](ARCHITECTURE.md) · [Rückweg](RECOVERY.md)

**Lokal geprüft.** 58 Modultests und 18 Lab-Tests bestanden. Der zusätzliche native Test mit laufendem simuliertem Activity-Fenster blieb im HardwareRenderer hängen. Er wurde beendet und durch das direkte Zeichnen des Player-Inhalts auf eine Bitmap ersetzt. Das erste Ergebnis zeigte unbeschriftete Tasten. Zentrierte Beschriftungen ohne horizontales Scrollen sowie ein eigener Cover-Clip sind jetzt im Renderbild geprüft. Der Test prüft auch den Textkontrast auf jeder Taste. Die Kontur wurde nach Sichtprüfung an den Seiten geglättet. [Messwerte und Grenzen](PERFORMANCE.md)

Lint meldet 0 Fehler und 22 Warnungen, davon 14 für interne APIs, fünf für Touch-Barrierefreiheit, zwei für View-Konstruktoren und eine Kotlin-Erweiterungsempfehlung. Paket, Version, beide Scope-Einträge, Xposed-Einstieg, zipalign, APK-Signatur v2 und identisches Zertifikat zu 0.6.2 wurden geprüft.

**Offen.** Keine Installation und keine Geräteänderung. Die tatsächliche 120-Hz-Bildausgabe, die neue Y-Position und der Übergang beider Prozesse brauchen noch einen Test auf dem Pixel. Nur Spotify ist für den echten Morph freigegeben.

---

# NativeIsland 0.6.2-beta · Übergabe und Bedienung

Der Nutzer bestätigt die Anzeige über anderen Apps in 0.6.1. Seine Bildschirmaufnahme zeigt bei 4,256 s zwei Cover. Die rechte Kante der Musikbalken springt von x ≈ 493 auf x ≈ 616 und kehrt bis 4,524 s zurück. Das sind rund 123 Pixel in der 720 Pixel breiten Aufnahme. Die bereits gelandete Island bleibt dabei kurz stehen. Das Muster passt zu einer zweiten Fensterbewegung beim Wechsel von der versteckten 1 × 1-Fläche auf die volle Breite. Ein WindowManager-Trace liegt nicht vor.

**VersionCode 9** · Der Launcher zentriert die Endphase auf dem Cutout. SystemUI übernimmt das gerundete Flugziel im unsichtbaren Zustand und schaltet die automatische Fensterbewegung ab. Der gemeinsame Mittelpunkt bleibt auch bei halben Pixeln erhalten. Die Task-Wechselmeldungen der ROM steuern das Ausblenden bei Spotify. Ein Tap öffnet die Steuerung innerhalb der Island, ein langer Druck startet Spotify. [Update und Test](PHASE6B.md) · [Rückweg](RECOVERY.md)

**Lokal geprüft** · 51 Modultests und 18 Lab-Tests bestanden. Der alte Pausentest setzte das separate Dialogfenster voraus und schlug zunächst fehl. Die neue Prüfung kontrolliert die unsichtbare Kompaktansicht, die verbleibende Play-Taste und das Schließen nach Ablauf der Frist. Die neuen Task-Methoden und Felder wurden in classes2.dex der extrahierten SystemUI geprüft. Lint meldet null Fehler sowie 20 Warnungen zu internen APIs, Touch-Barrierefreiheit und View-Konstruktion. Paket, Scope, Einstieg, zipalign, APK-Signatur v2 und identisches Zertifikat zu 0.6.1 geprüft.

**Offen** · Die Aufnahme zeigt 0.6.1. Es gab keine Installation und keinen Gerätetest mit 0.6.2. Die Übergabe, die Task-Ereignisse und die native App-Öffnung auf dem Pixel bleiben praktisch zu überprüfen. Derzeit ist ausschließlich Spotify freigegeben.

---

# NativeIsland 0.6.1-beta · SystemUI-Panel

44 Modul- und 18 Lab-Tests bestanden. Lint meldet null Fehler und 15 Warnungen zu internen APIs, Touch-Barrierefreiheit und View-Konstruktion. Paket, Scope, zipalign und Signatur v2 geprüft. Das Zertifikat ist identisch zu 0.6.0.

Der Nutzer beobachtete auf dem Pixel 7 Pro unter 0.6.0 trotz SYSTEMUI_OK nur auf Home eine Island. Dieses Signal bestätigte den Aufbau. Ob die Leiste selbst verdeckt wurde, ist ohne Gerätetrace offen. Der alte Code verwarf unter anderem Ziele außerhalb der Leistenhöhe oder bei abweichenden Koordinaten. Die Launcher-Ansicht konnte auf Home weiterhin sichtbar sein.

VersionCode 8 verwendet ein eigenes WindowManager-Fenster vom Typ 2017 in SystemUI. Seine Position stammt aus den Displaymaßen und dem Kameracutout. Das Verlassen von Home ändert die Sichtbarkeit nicht. Beim Spotify-Start wird der Animationsbereich kurz erweitert und für Berührungen gesperrt. Wischen nach links fordert den nächsten Titel an, nach rechts den vorherigen. Master, getrennte Freigabe, Nutzer-, APK-, Signatur- und Sitzungsprüfungen bleiben aktiv. [Testablauf](PHASE6B.md) · [Rückweg](RECOVERY.md).

Der Hintergrundtest unter Robolectric API 37 bestand nach Korrektur des Testaufbaus. Das Display kommt aus der angehängten Ansicht, da die Test-Activity selbst keinen Displaykontext lieferte. Der erste Lint-Lauf beanstandete die nicht öffentliche Konstante 2017. Nach Abgleich mit Android 17 und der extrahierten SystemUI ist die Ausnahme auf die eine Kontext-Erstellung begrenzt. Kein Test am Pixel. Reale Fensterfreigabe, Z-Reihenfolge, Berührung am Cutout und Spotify-Start bleiben dort zu prüfen.

---

# Phase 6b · NativeIsland 0.6.0-beta

**Ausgangslage** · Der Nutzer bestätigt auf dem Pixel 7 Pro stabilen Dauerbetrieb und Einstellungen in 0.5.0-beta1. Bei schnellem Wischen dominierte der Fingerimpuls. Die bisherige Island endete auf dem Homescreen und hatte keinen Rückweg per Tap.

**Stand** · Paket de.nativeisland.diag, Code 7. Der Schwung-Regler startet bei 45 %. Bouncy bleibt bei 0,60×. Der Launcher kann allein weiterlaufen. Die optionale SystemUI-Island benötigt zusätzlich com.android.systemui und die ausdrückliche Auswahl in der App. Sie empfängt Flugereignisse direkt vom Launcher. Der kurze Tap nutzt nach einer elastischen Reaktion den ROM-Übergang in Spotify. Langes Drücken öffnet die Medienansicht. [Installation, Test und Logbegriffe](PHASE6B.md) · [Rückweg](RECOVERY.md).

**Lokal geprüft** · 40 Modultests und 18 Lab-Tests erfolgreich, darunter Geschwindigkeitsgrenzen, Abbruch, Nachrichtenfilter, fünf Tests mit nachgebildeter Statusleiste und Android 17, einfacher Tap, langer Druck, Pause und Entsperren. Zusätzlich wurden Launcher-Signaturen mit lokalen Methodengerüsten und die SystemUI-Methoden direkt in den beiden DEX-Dateien geprüft. Lint meldet null Fehler und 13 Warnungen, davon zwölf für interne Zugriffe und eine zur View-Konstruktion. Paket, Version, beide Scope-Einträge, Xposed-Einstieg, zipalign und APK-Signatur v2 geprüft. Das Debug-Zertifikat stimmt mit 0.5.0-beta1 überein.

**Am Gerät offen** · Kein automatisches Installieren, Aktivieren oder Neustarten. Statusfenster, Binder-Verbindung, tatsächliche ROM-Öffnung, Verhalten bei schneller Folge von Gesten, Iconify und Frametiming sind auf diesem Build noch praktisch zu prüfen. Unter 8,33 ms und eine lückenlose Darstellung sind Messziele. Die Protokollzeit BAR_FRAME misst einen Callback und kann die Displaymessung ergänzen. Ältere Versionsabschnitte dokumentieren den damaligen Stand.

---

# Phase 6a · NativeIsland 0.5.0-beta1

Der Nutzer bestätigt für 0.4.0-alpha auf dem Pixel 7 Pro den echten Spotify-Morph, die Position, den Übergang und die Koexistenz mit Pixel Motion Suite und PLE. Das Tempo war im Alltag deutlich zu hoch. Damit ersetzt das Feedback zur realen Geste die frühere Tempowahl aus der Lab-Vorschau.

**Beta** · de.nativeisland.diag, versionCode 6, App-Name NativeIsland. Der reale Launcher-Morph verwendet bei Bouncy 0,60×, 390 und 0,51. Die effektive Federsteifigkeit ist 140,4. Profil und Formwerte werden gespeichert und über den geprüften Messenger übertragen. Jeder Wisch verwendet seinen eigenen unveränderlichen Satz. Das getrennte Lab bleibt unverändert. [Update und Bedienung](PHASE6A.md).

Master ohne Laufzeit- oder Treffergrenze, weiterhin ohne automatische Aktivierung nach einem Prozesswechsel. Signatur-, Geräte-, Sitzungs-, Task- und Fehlerprüfungen bleiben aktiv. Der Scope enthält ausschließlich den Pixel Launcher. Kein Reverse Morph. Logcat bleibt freiwillig.

**Lokale Prüfung** · 26 Modultests und 18 Lab-Tests bestanden. Der Test mit simulierter Zeit prüft Aktivität nach 181 Sekunden und verarbeitet 13 Treffer. Weitere Tests prüfen Speicherung, Übermittlung an einen lokalen Messenger-Empfänger, Bündelung von Regleränderungen, ungültige Werte, Fehlerabschaltung und Geometrie. Das Dashboard wurde mit Robolectric API 37 gerendert. Lint meldet null Fehler und die zwei bekannten Hinweise zu internem API-Zugriff und zur programmatisch erzeugten IslandView. Signatur v2, identisches Zertifikat zur Alpha, zipalign und Scope geprüft. Die zusätzliche Compose-Oberfläche vergrößert das Debug-Paket auf rund 25 MiB.

Kein automatischer Gerätetest, keine Installation. Live-Übertragung im realen Launcher, subjektive Dauer, Prozesslebensdauer unter Speicherdruck und Langzeitverbrauch sind auf dieser Beta offen. Bei getrennter Verbindung beendet sich die Sitzung sicher. Vor einem Update den Master ausschalten.

## Archiv · Phase 5

---

# NativeIsland 0.4.0-alpha · Phase 5

**Geräterückmeldung zu 0.3.1** · Laut Nutzer waren Hook und Spotify-Checks auf cheetah, Android 17, Launcher 907 und LSPosed API 102 erfolgreich. Der mitgelieferte Screenshot belegt LINK_OK, REQUEST_OK, acht aufgelöste Deklarationen, HOOK_READY, einen Standard- und elf Icon-Treffer sowie STOP. In diesem konkreten Lauf war Spotify OFF. Der neue Eingriff hängt deshalb von einer zusätzlichen positiven MediaSession-Meldung und der Identität des echten Tasks ab.

**Entwicklungsstand** · Signiertes Update von de.nativeisland.diag mit versionCode 5, unverändertem Debugzertifikat und nur dem Pixel Launcher im Scope. Die neue Funktion benötigt eine eigene Freigabe bei jedem Start. Die reine Beobachtung bleibt separat nutzbar. Keine Installation oder Geräteänderung in Phase 5. [Sichere Testreihenfolge](PHASE5.md) und [Rückweg](RECOVERY.md).

**Lokal geprüft** · 25 Modultests und 18 Lab-Tests bestanden. Getestet wurden u. a. die getrennte Einwilligung, falsche Task-ID, UID, Profil, Bildschirm, Pausenzustand, Übersicht, Zielform, Radius, Abdeckung bei 1.351 Zwischenständen und Zeichnen sowie Entfernen der Island. Ein zusätzlicher lokaler Test konnte die Reflexionsabfragen des Adapters mit leeren, aus DEX-Deklarationen abgeleiteten Typen und Robolectric API 37 auflösen. Das erste Testklassenverzeichnis war für den Test-ClassLoader unsichtbar und wurde als Test-JAR eingebunden. Die Radiusgrenze wurde nach einem Rundungsfehler auf die endgültigen RectF-Abmessungen bezogen. Diese Fremdtypen sind weder im Projekt noch in der APK enthalten.

APK v2, zipalign, Paket, Scope und Gleichheit des Zertifikats mit 0.3.1 geprüft. Lint ohne Fehler mit zwei Hinweisen zu internen Android-Typen und der ausschließlich programmatisch gebauten View. Android kann den internen Zugriff verweigern. Dann muss die Sitzung abbrechen.

**Offen** · Der native Eingriff ist experimentell. Tatsächlicher Spotify-Task, Medienereignisse, visuelle Deckung, Abbruch, Konflikte mit Pixel Motion, Systemleisten und Framezeiten müssen auf dem Pixel geprüft werden. Keine Garantie für originalgetreue Rückkehr nach einer bereits begonnenen Umleitung oder für 120 Hz. Die Alpha endet auf Home. Keine Anzeige über fremden Apps.

## Archiv · Phase 4

---

# NativeIsland 0.3.1-diag · Launcher-Verbindung vor dem Master

Am 22.12.2026 meldete der Nutzer für 0.3.0 erteilten Benachrichtigungszugriff, Scope ausschließlich Pixel Launcher und TIMEOUT bei 0/12. Die Spotify-Statusprobe selbst war noch nicht erreicht.

## ADB-Befund am Pixel 7 Pro

Um 21:12:28 CET lief lspd seit 2 h 51 min und der aktuelle Launcher seit 54 min 48 s, also seit etwa 20:17:40. Erstinstallation und letzte Aktualisierung von de.nativeisland.diag Version 3 laut Paketmanager um 21:05:34. Der Launcher war also knapp 48 Minuten älter als das Paket. Die dynamischen Empfänger des Launchers enthielten den Check von PLE, aber kein de.nativeisland.diag.REQUEST_V3. Die Signaturberechtigung CONTROL war der Diagnose-App erteilt. Im verfügbaren gefilterten Logcat gab es keine eindeutige Ladeausnahme oder IPC-Ablehnung. Private LSPosed-Logs und interne Scope-Daten wurden nicht mit Root ausgelesen.

Die ausschließlich an registrierte Empfänger gerichtete Anfrage hatte damit im beobachteten Prozess keinen Empfänger. Ein Neustart dieses Launcher-Prozesses nach der Installation war zum Messzeitpunkt nicht erfolgt. Welche Neustartfunktion zuvor verwendet wurde, ist offen. Kein Nachweis einer API-Inkompatibilität oder einer Android-17-Sperre. Der klassische Einstieg bleibt erhalten. Ein neuer Prozess nach dem Update ist erforderlich. Das Modul kann sich nicht selbst in einen alten Launcher laden.

## Änderungen und Prüfung

VersionCode 4, gleiches Paket und gleiches Debugzertifikat. [Verbindungsprüfung](DIAGNOSE.md) mit eigenem PROBE_V4-Empfängerfilter und UID- sowie sitzungsgeprüfter Antwort vor der Master-Freigabe. Auch im gesperrten Zustand verfügbar. Keine automatische Entsperrung. Separates REQUEST_OK bei Startempfang, danach Signaturprüfung und Hook-Bestätigung. Ein Beobachtungspunkt, kein SystemUI-Scope und keine Fensteränderung.

19 Diagnosetests bestanden, darunter fehlende, falsche und verspätete Antworten sowie Fortbestand der Sperre. Lint ohne Befund. APK v2-Signatur, gleiche Zertifikate, Ausrichtung, Scope und einzelne Hook-Registrierung geprüft. [check-launcher.sh](check-launcher.sh) erkannte am Pixel mit 0.3.0 wie erwartet keinen 0.3.1-Empfänger. Kein Update und kein Neustart durch den Assistenten. Positive Prüfung am Gerät und Spotify-Sitzung weiterhin offen.

## Archiv 0.3.0

---

# NativeIsland · Phase 4 · 0.3.0-diag

**Stand 22.12.2026** · Separate Diagnose-APK gebaut und lokal geprüft. Nichts auf dem Telefon installiert, aktiviert, gestoppt oder neu gestartet. [Anleitung](DIAGNOSE.md) und [Rückweg](RECOVERY.md) gelten vor einem freiwilligen Test. Die APK verändert keine Fenster. Der native Morph bleibt offen.

## Bestätigt

- **Nutzerfeedback zu Lab 0.2.0** · Bouncy mit 0,87× und die neue Cutout-Position fühlen sich auf dem Pixel 7 Pro richtig gut an. 36 dp Höhe und die um 3 dp angehobene Zielmitte bleiben erhalten. Keine Änderung des Lab-Pakets oder seiner Daten.
- **Gerät** · Lesende Abfragen bestätigen cheetah, Nutzer 0, Android 17, Build CP2A.260605.016, Pixel Launcher als Home und abgeschaltete ROM-Island. Der Rechner hatte ADB-Zugriff. Die Befehlsfamilien sind in der Gerätehilfe vorhanden. Kein Wiederherstellungstest unter Ausfallbedingungen.
- **Erweiterungen** · Der Nutzer bestätigt JingMatrix bzw. neueren LSPosed-Fork mit API 102, Pixel Motion Suite im Launcher aktiv, bei PLE nur Performance, Screenshot per Doppeltipp und Taschenlampe per Pinch-In. Die [Analyse der installierten Builds](PHASE4_ANALYSE.md) zeigt Überschneidungen vor allem mit Pixel Motion. Für die Beobachtung ist allein der nachgelagerte Basisaufruf in SwipeUpAnimationLogic ausgewählt.
- **Grenzen** · Der Lab-Test bestätigt das Gefühl der Bewegung. Aktive Spotify-Erkennung auf dem Gerät, tatsächlicher Hook-Aufruf, PLE-Verhalten, Boot-Rückweg, 120-Hz-Framezeiten und eine übergreifende Übergabe sind nicht bestätigt.

## Lokale Ergebnisse

| Prüfung | Ergebnis |
|---|---|
| Debug-APK | de.nativeisland.diag, versionCode 3, 0.3.0-diag, signiert mit Debugzertifikat, apksigner v2 und zipalign mit 16-KiB-Prüfung bestanden |
| Paketinhalt | assets/xposed_init, ein Scope-Eintrag, eine Registrierung im DEX, keine verpackten Xposed-API-Klassen, keine Netzwerk- oder Overlay-Berechtigung |
| GuardTest | 9 Tests bestanden, darunter Version, Signaturbedingung, Host, Sitzungs-ID, Zeitgrenze, parallele Zugriffe, zweiter Fehler und Spotify-Priorität |
| DashboardTest | 8 Tests mit Robolectric API 37 bestanden. Geräteablehnung, Master aus, Sperre nach unvollständiger Sitzung, Timeout, Abbruch, ausstehender Stopp, letzte Medienprobe und Host-Fehler. Oberfläche zusätzlich lokal gerendert und betrachtet |
| Signaturprobe | Methodentypen und Vererbung aus der konkreten classes.dex als leere JVM-Testtypen nachgebildet. Der produktive Signatures-Code löste alle acht Deklarationen auf und ordnete fünf Testfälle korrekt zu. Kein ART-, Xposed- oder Live-Test |
| Regression | 18 Lab-Tests bestanden. Offline-Lint für Diagnose ohne Befund, Lab ohne Fehler und mit 7 bestehenden Hinweisen |

Die erste Diagnose-Lintprüfung meldete feste UI-Texte und einen PrivateApi-Hinweis auf DeviceProfile. Die markierten Texte liegen jetzt in Android-Ressourcen. Der Hinweis ist lokal am Signaturabgleich begründet ausgenommen, weil der Typ aus der geprüften Launcher-APK stammt. Der letzte Treffer konnte anfangs durch das nachfolgende Sitzungsende verloren gehen. Der geordnete Abschluss wartet nun auf bereits eingereihte Ergebnisse. Ein manueller Stopp verwirft ausstehende Medienproben. Kein automatischer Neuversuch.

## Kontrollbuild

Das entpackte Quellarchiv wurde offline mit dem Wrapper und lokalem Abhängigkeitscache erneut gebaut. Alle 92 Gradle-Aufgaben liefen, alle 35 Tests bestanden erneut. Die acht entpackten Dateien der Diagnose-APK waren in beiden Builds bytegleich, darunter beide DEX-Dateien und das Manifest. Das inkrementelle und das frisch erstellte Paket haben unterschiedliche ZIP-Anordnung und Gesamtprüfsummen. Ausgeliefert wird der frisch erstellte Build mit 65 465 Bytes. Sein SHA-256-Wert ist `70eca856e1500455e3341af77cde233a285d1e922f280ca4ba655f28720f4dc2`. Signatur und Ausrichtung dieses Pakets wurden separat geprüft. Der Kontrollbuild wurde vor diesem Dokumentationsnachtrag ausgeführt.

## Nächster Prüfpunkt

Erst einen Lauf ohne Medien, danach bei Bedarf mit freiwilliger Spotify-Freigabe vergleichen. Die drei Nachweise sind Methodentypen, tatsächlicher Basisaufruf und separat abgetasteter Medienstatus. Keine Freigabe zur Veränderung echter Fenster oder zur Aktivierung in SystemUI.

## Archiv · Phase 3

---

# NativeIsland Lab 0.2.0 · Phase 3

Lokal wurden 18 Tests bestanden. Lint meldete 0 Fehler und 7 Hinweise. Tests mit Testdaten prüfen die Tastenweitergabe, keine realen Spotify-Befehle. Signatur und Paket-Ausrichtung wurden geprüft.

Echte Medienanbindung implementiert. Die Bewegung bleibt eine Vorschau im eigenen Fenster. Das Feedback zu 0.1.0 auf dem Pixel 7 Pro war subjektiv sehr flüssig, die Kapsel war zu hoch und lag zu tief. Die neuen Werte sind eine erste Korrektur ohne neue Messdaten.

Bouncy 0,87×, Höhe 36 dp, Mittelpunkt 3 dp höher, bei fehlenden Cutout-Daten 22 dp ab Oberkante. Test-APK mit versionCode 2 und bisherigem Signierschlüssel. Kein Zugriff auf das Telefon. Spotify mit echter Freigabe, fehlende Cover, Geräteperformance und der native Übergang sind offen. Die ADB-Anleitung und das Skript für Launcher 907 und SystemUI sind vorbereitet. Der Test mit einem simulierten adb prüfte zwei APKs je Paket und den Abbruch bei Version 908.

---

## Archiv · 0.1.0

# NativeIsland · Projektstand 22.12.2026

**Phase 1 recherchiert, lokale Phase 2 gebaut und automatisiert geprüft.** Die native Integration bleibt offen. Der Auftrag für diese Etappe endet beim isolierten Prototyp. Keine Verbindung zum Pixel, keine Installation, keine ADB-Befehle, keine Root-Anfrage, kein Auslesen der Launcher-APK, keine Änderung an bestehenden Modulen.

## Lieferumfang und Grenzen

- NativeIsland Lab 0.1.0, Paket de.nativeisland.lab. Die schwarze Island und der Musikplayer existieren ausschließlich im eigenen Fenster. Der Simulator kann auch ohne aktive Wiedergabe morphieren, damit die Bewegung unabhängig von Medienberechtigungen getestet werden kann. Das spätere native Modul muss in diesem Fall zum Originalpfad zurückkehren.
- Eine optimierte Test-APK mit lokaler Android-Debugsignatur, eine stumme 6,9-s-MP4-Vorschau und das Gradle-Projekt. Die MP4 enthält 414 berechnete Bilder bei 60 Bildern/s und 824 × 1784 Pixeln. Keine Messung am Telefon.
- Keine Spotify- oder MediaSession-Anbindung, keine SystemUI-Integration, keine Hooks oder experimentellen Modulschalter. Die native Machbarkeit für genau diesen Build und die Koexistenz mit PLE bleiben unbestätigt.
- Schwerpunkte für Feedback sind Stärke der Landung, Fingerführung, Umschalten zwischen den Richtungen und Kameraposition. Auf der echten Hardware wurden weder Touch noch Cutout, thermische Last, Bildrate oder Kompatibilität gemessen.

## Lokale Prüfung

| Prüfung | Ergebnis |
|---|---|
| Build | Gradle 8.13 mit SHA-256 im Wrapper, AGP 8.13.2, Kotlin 2.2.21, Temurin 21, compileSdk/targetSdk 36, Build Tools 35.0.0. R8-Variante lab erfolgreich erzeugt |
| MotionTest | 8 von 8 bestanden. Profile, verschiedene Zeitintervalle, Richtungswechsel, Abbruch, Geschwindigkeit, Grenzen, Rückfederung und ungültige Werte |
| LabViewTest | 8 von 8 bestanden. Robolectric 4.18.1 mit nativer Grafik. API 37 für Wischgeste, Rückweg, langer Druck, Pause, vollständige Sequenz, Querformat, künstlichen Cutout und Bedienfeld. Zusätzliche Starttests auf API 31 und 35 |
| Lint für lab | 0 Fehler und 10 Hinweise. Drei neuere Bibliotheks- oder Gradle-Versionen und sieben optionale Kotlin-Hilfsfunktionen |
| Paket | apksigner verify erfolgreich, Schema v2. zipalign -c -P 16 4 erfolgreich. Im fertigen Manifest keine angeforderten Berechtigungen, keine Dienste, keine Receiver und kein debuggable-Flag. Ein nicht exportierter AndroidX-Initializer ist enthalten |
| Visuelle Prüfung | Ausgewählte gerenderte Bilder für Player, Wischbewegung, Island, Regler, Mini-Player und Querformat betrachtet. Videodatei dekodiert und Stichproben kontrolliert |

Die UI-Tests verwenden die unminifizierten App-Klassen in Robolectric. Die verkleinerte APK selbst wurde statisch geprüft und nicht auf einem Gerät ausgeführt. Die Testlaufzeit kennt weder Evolution X noch den tatsächlichen Pixel Launcher. Die Modellwerte stehen in PERFORMANCE.md.

## Beobachtete Probleme und Korrekturen

1. Im Arbeitsbereich fehlten SDK, Compiler und Gradle. Die vorhandene Java-Laufzeit allein genügte nicht. Herstellerpakete mit Prüfsummen lokal bereitgestellt. Gradle benötigte einen lokalen Socket zur Dateisperre. Die Netzwerkbeschränkung betraf Werkzeuge, die APK selbst benötigt keinen Netzwerkzugriff.
2. Beim ersten Long-Press-Test fehlte ein explizit gezeichneter Ausgangsframe. Das Testziel wurde vor der konkreten Geometrie abgefragt. Der Test zeichnet nun beide Ausgangszustände, prüft den Drag vor Abbruch und trifft danach die sichtbare Form. Er besteht. Im Testprotokoll meldet Robolectric bei der Activity-Erstellung „Invalid ID 0x00000000“ ohne Ausnahme. Die Ursache ist noch ungeklärt.
3. Beim ersten Rendering ragte die Kopfzeile hinter dem Mini-Player hervor. Die Kopfzeile blendet nun beim Durchgang aus. Das Cover hat eine gemeinsame kontinuierliche Geometrie anstelle einer zwischenzeitlich doppelten Darstellung.
4. Lint meldete nach Entfernen des nicht benötigten Profil-Receivers dessen Klassennamen als unbekannt. Die AndroidX-Profilbibliothek ist nun explizit als Build-Abhängigkeit vorhanden und der Eintrag bleibt aus dem fertigen Manifest entfernt. Lint erneut erfolgreich.
5. Für die neuere Testlaufzeit auf API 37 war JDK 21 erforderlich. Der frühere Durchlauf auf API 35 mit JDK 17 reichte für die Zielumgebung nicht. Die Plattformwerkzeuge einschließlich ADB und ein optionales NDK zum Entfernen von Symbolen waren hier nicht eingerichtet. Der Build gelang ohne sie. Die AndroidX-Pfadbibliothek wurde ohne zusätzliches Strippen verpackt.

Nächster freigegebener Schritt ist die freiwillige Sichtprüfung durch den Nutzer. Siehe TESTPLAN.md und TODO.md. Vor einer nativen Diagnose sind die konkreten Nachweise aus COMPATIBILITY.md und die Wiederherstellung aus RECOVERY.md erforderlich.

## Kontrollbuild

Das entpackte Quellarchiv ließ sich mit dem mitgelieferten Wrapper und lokalen Abhängigkeitscache erneut bauen. Alle 83 Gradle-Aufgaben wurden ausgeführt, alle 16 Tests bestanden. Offline meldete Lint 0 Fehler und 7 Hinweise zu Kotlin-Hilfsfunktionen. Die Versionshinweise des Online-Laufs entfielen. Der Vergleich der beiden APKs ergab identische interne Dateinamen und identische entpackte Inhalte, einschließlich DEX, Ressourcen und Manifest. Beide Signaturen wurden erfolgreich geprüft. Die SHA-256-Prüfsummen der vollständigen APK-Dateien unterscheiden sich. Ein bitidentischer Paketbuild ist damit auch lokal noch offen. Die ausgelieferte Datei hat SHA-256 85c62229a7abd3272f45a6156b75b1f9dc080ecf44211ca720445c80ee840de1.

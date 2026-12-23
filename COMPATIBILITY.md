# Bestätigte Gerätetests bis v0.9.0-beta

Der Nutzer hat alle bisherigen Builds einschließlich 0.9.0-beta auf dem Pixel 7 Pro getestet. **Pixel Motion Suite und Pixel Launcher Enhanced (PLE)** liefen gemeinsam mit NativeIsland. Aktiv waren in PLE die Performance-Optimierung, Doppeltipp für Screenshots und Zusammenziehen zweier Finger für die Taschenlampe. PLE änderte weder Fenster- noch Home-Wisch-Animationen. Diese Bestätigung gilt für dieses Setup.

---

# v0.9.0-beta · Geräte- und Scope-Auswahl

| Umgebung | Status |
| --- | --- |
| Pixel 7 Pro, Android 17 CP2A.260605.016, Pixel Launcher 907, LSPosed API 102 mit Legacy-Einstieg | Referenz. Nutzerbestätigung bis 0.9.0-beta. Die bekannte Launcher- und SystemUI-Kombination verlangt weiter die exakten SHA-256-Werte, Signierer und Versionen. |
| Pixel 6 bis 10 einschließlich Pro und a | Experimentell, keine Hardwarebestätigung. Gemeinsame Cutout-Mathematik für mehrere Auflösungen lokal geprüft. |
| AOSP mit Launcher3 und passendem Quickstep | Experimentell. Plattformsignatur und Systeminstallation vorausgesetzt. Abweichende ROM-Schnittstellen können die Aktivierung verhindern. |

Nur der aktuelle Standard-Launcher im Hauptprozess ist zulässig. Im LSPosed-Manager entweder com.google.android.apps.nexuslauncher oder com.android.launcher3 wählen. Für die dauerhafte Island zusätzlich com.android.systemui. Kein system_server. Neustart nach dem Update auf V15. Protokoll, Nutzer 0, normale Hochformatansicht und das eindeutig zugeordnete laufende Spotify-Fenster bleiben verpflichtend. Der Master startet aus.

Außerhalb des Referenzbuilds verlangt NativeIsland ein aktiviertes Systempaket beziehungsweise dessen Systemupdate und die Plattformsignatur des ROMs. Bei NexusLauncher ist auch das bekannte Launcher-Zertifikat zulässig. Diese Prüfung bindet nicht jedes Systemupdate an einen vorab bekannten APK-Hash. Die Einstellung ist daher als experimentell gekennzeichnet. Die Reflection prüft Quickstep-Hierarchie, benannte oder nummerierte Factory-Klassen und die exakten Methodentypen. Fehlende Klassen oder inkompatible Felder stoppen die Einrichtung. Eine Antwort auf die Verbindungsprüfung ist kein Kompatibilitätsnachweis. Das Modul unterstützt keinen beliebigen Drittanbieter-Launcher.

Bei fehlerhafter oder fehlender Ausschnittinformation kann eine manuelle Korrektur nötig sein. Standardwerte unter Design über Kameraposition wiederherstellen. [Installation](README.md) und [Rückweg](RECOVERY.md).

---

# 0.8.2-beta · Protokoll V14

Pixel 7 Pro, Android 17 CP2A.260605.016, Pixel Launcher 907. Beide bisherigen Scope-Pakete benötigen nach dem Update einen vollständigen Neustart. Keine weiteren Hooks oder Zielpakete. BLUETOOTH_CONNECT ist optional für Geräteakkudaten. MODIFY_AUDIO_SETTINGS dient dem Klingelmodus. ACCESS_NOTIFICATION_POLICY ermöglicht eine freiwillige Freigabe für Stumm. CAMERA bleibt auf die optionale Lichtsteuerung beschränkt. [Test und Einschränkungen](PHASE82.md).

---

# 0.8.1-beta · Protokoll V13

Unveränderter Scope und Gerätebindung. Vollständiger Neustart erforderlich. Die frühe Darstellung gilt jetzt für alle Profile. Die Statusgruppen sind an das geprüfte Pixel-Layout gebunden. [Testablauf](PHASE81.md)

---

# 0.8.0-beta · Voraussetzungen

Ziel bleibt das bisherige Pixel 7 Pro unter Android 17 CP2A.260605.016, Pixel Launcher 907, LSPosed API 102 mit Legacy-Einstieg. Launcher und SystemUI benötigen nach dem Update einen vollständigen Neustart auf V12. Beide Scope-Pakete, die Signatur- und Pfadprüfungen, Master und Fehlersperre bleiben erhalten. Keine Änderungen an PLE, Pixel Motion Suite, Iconify oder system_server. Die Evolution-X-Island muss deaktiviert bleiben. Der bisherige Gerätetest betrifft die Vorgängerversion.

Die obere Stream-Ansicht setzt SystemUI-Island und aktiven Sog voraus. Das ROM bestimmt die endgültige Schichtung des Panels. Die kompakte Anzeige bleibt bei geöffneter Leiste für Liquid Stream rein visuell. Nachrichten benötigen Benachrichtigungszugriff. Die optionale Taschenlampenaktion erfordert CAMERA. Keine zusätzlichen LSPosed-Zielpakete. [Update und Einschränkungen](PHASE8.md)

---

# 0.7.1-beta · VersionCode 11

Das Nutzerfeedback für 0.7.0 korrigiert die Position unter der Statusleiste. Die Referenz für Y ist wieder der Kameraausschnitt. Bestehende Bindung an Pixel Launcher 907 und SystemUIGoogle 37. Der LSPosed-Scope für den vollen Funktionsumfang bleibt `com.google.android.apps.nexuslauncher` und `com.android.systemui`. Spotify ist die einzige freigegebene Medien-App. Nach dem Update müssen beide Zielprozesse V11 verwenden. Vollständiger Neustart erforderlich. Der neue Ablauf ist lokal getestet. Die praktische Prüfung auf dem Pixel steht aus.

---

# 0.7.0-beta · Gleicher Scope

Der Nutzer bestätigt für 0.6.2-beta die Übergabe ohne seitlichen Versatz, das Ausblenden in Spotify, Tap und langen Druck auf dem Pixel 7 Pro. 0.7.0-beta verwendet dieselben geprüften Artefakte von Pixel Launcher 907 und SystemUIGoogle 37. Nur `com.google.android.apps.nexuslauncher` und für die dauerhafte Island `com.android.systemui`. Spotify bleibt die einzige freigegebene Medien-App. Keine neuen System-Hooks oder Berechtigungen. Die Nachrichtennamen mit V10 verhindern, dass alte Prozesse die erweiterte Konfiguration als V9 verarbeiten. Nach dem Update vollständig neu starten. Der Gerätetest des neuen Renderers steht aus.

---

# 0.6.2-beta

Gleicher Scope und gleiche Bindung an Pixel Launcher 907 und SystemUIGoogle 37. Die dauerhafte Anzeige über Apps ist durch den Nutzer für 0.6.1 bestätigt. Die neue Vordergrunderkennung verwendet die oberste Activity der ROM und unterstützt aktuell Spotify auf dem entsperrten Hauptdisplay im Hochformat. Mehrfenster und zusätzliche Displays sind nicht validiert. Sperrbildschirm, Doze und Fehlerabschaltung bleiben geschützt.

---

# 0.6.1-beta

Gleiche Geräte- und Paketbindung wie 0.6.0. Der optionale SystemUI-Scope verwendet nun ein eigenes Panel vom Typ 2017. Die Leistenhöhe begrenzt die Island nicht mehr. Es gibt keine Garantie für Vorrang vor geschützten Fenstern. Der Betrieb ist für entsperrtes Hochformat vorgesehen. [Test](PHASE6B.md).

---

# 0.6.0-beta · Gültiger Stand

| Voraussetzung | Verhalten |
|---|---|
| Pixel 7 Pro cheetah, Nutzer 0, Android 17 SDK 37, CP2A.260605.016 | Jede Abweichung sperrt den Adapter |
| Pixel Launcher 907, com.google.android.apps.nexuslauncher | Immer erforderlich, zusätzlich exakte APK, Signierer und Methodenprüfung |
| SystemUIGoogle 37, com.android.systemui | Nur bei gewählter SystemUI-Island. Eigenes Zertifikat, SHA-256, Hauptprozess und unveränderte Klassen erforderlich. [Befund](PHASE6B.md) |
| LSPosed API 102, bisheriger Legacy-Einstieg | Beide Pakete sind als Scope vorgeschlagen. Für den Geschwindigkeitstest reicht der Launcher. Die Wahl der Zusatzfunktion bei fehlendem SystemUI-Scope führt zum sicheren Stopp |
| Spotify | Eindeutige MediaSession im Zustand PLAYING, Benachrichtigungszugriff, für den Hinweg zusätzlich passender Spotify-Task nach Home |
| Pixel Motion Suite und PLE | Nutzer bestätigt das Zusammenspiel in Phase 5. Der neue Eingriff bei Federstart ist auf die ausgewählte Instanz beschränkt. Keine erneute Bestätigung für die Beta |
| Iconify und Evolution-X | Keine Änderung der Cutout-View, des ROM-Schalters oder der Leistenhöhe. Die ROM-Island muss aus sein. Abweichende Maße, mittige Uhr oder zusätzliche Chips können stören |
| Sichtbarkeit | Entsperrtes Hauptdisplay in natürlichem Hochformat, genügend Höhe in der sichtbaren Systemleiste. Kein Erzwingen über Vollbild oder Sperrbildschirm |

Die Settings-App setzt System UI und Master bei einer neuen Sitzung nicht automatisch. Ohne Zusatzfunktion bleibt die Insel ausschließlich im Launcher und hat keine interaktiven Bedienelemente. Der native Start über ActivityStarter kann je nach Zustand von Spotify und ROM ohne sichtbaren Morph erfolgen. Bei Änderungen des ROM oder Launchers neu prüfen. Keine pauschale Freigabe über Versionsnummern.

---

# Phase 6a

Die Alpha wurde laut Nutzer mit Pixel Motion Suite und PLE erfolgreich eingesetzt. Die Beta verwendet denselben Launcher-Adapter und Scope. Die Einstellungen erweitern das APK um Compose. Neuer Verbindungscheck und vollständiger Neustart nach dem Update erforderlich. Die Beta ist noch nicht auf dem Pixel getestet.

---

# 0.4.0-alpha · Kompatibilitätsgrenzen

0.3.1 hat den Legacy-Einstieg und das beobachtete Basisziel auf dem Gerät bestätigt. Die neue Variante benötigt zusätzliche interne Methoden und Felder. Bei unerwartetem Typ oder verweigertem Zugriff wird der Morph nicht aktiviert. Der Modul-Scope ist weiterhin nur com.google.android.apps.nexuslauncher.

- Pixel Motion Suite kann den übergeordneten Aufruf umschließen und Arbeiten in RectFSpringAnim.start, cancel und onUpdate ausführen. Die Alpha hookt keine dieser drei Federmethoden. Der neue onUpdate-Punkt gehört zu SpringAnimationRunner. Die veränderte Zielgeometrie und Feder sind für andere Module sichtbar. Ein Konflikt ist damit möglich.
- Keine direkte PLE- oder Iconify-Integration. Die Performance-Option und die Gesten des Nutzers bleiben konfiguriert. Iconify oder SystemUI können die Oberkante verdecken. Die ROM-Island bleibt aus.
- Die Änderungen gelten ausschließlich für die konkret zugeordnete Spotify-App. Kein Anspruch auf andere Player, Zweitprofile, Desktop, freie Fenster, andere Displays oder Querformat. Der Medienzustand allein genügt nie. Kein Nachweis einer vollständig identischen Laufzeit oder Frame-Ausgabe für andere Apps.
- Launcher 907, Nutzer 0, CP2A.260605.016, cheetah und das bisherige signierte Artefakt bleiben verbindlich. Die zusätzlichen Reflexionsziele sind statisch und in einer lokalen Typnachbildung geprüft. Ein ART- oder Gerätestart der Alpha steht aus.

---

# Phase 4 · Geprüfte Kombination für 0.3.1-diag

| Bereich | Geprüft oder mitgeteilt | Konsequenz |
|---|---|---|
| Pixel 7 Pro | cheetah, Nutzer 0, SDK 37, Build CP2A.260605.016. Home bei der Abfrage NexusLauncherActivity | Die Diagnose prüft Gerät, Nutzer und Build. Bei einem Wechsel des Standard-Launchers nicht starten. |
| NexusLauncher | Version 907, eine APK. [Dateihash und DEX](PIXEL_907.md). SHA-256 des Signaturzertifikats a86bdb059f28f265162d64ce6c8d9772901d227e741581d1f04a5ed132a574d0 | Nur dieses Artefakt im Hauptprozess. Bei anderem Hash, Splits oder fehlendem Zugriff keine Diagnose. |
| LSPosed | Nutzerangabe API 102, neuerer Fork / JingMatrix. Genaue Revision nicht verifiziert. Pixel Motion und Iconify haben einen klassischen Einstieg. PLE verwendet die moderne API. | Klassisches xposed_init, keine zweite Modulregistrierung. Legacy-Unterstützung bleibt am Gerät zu prüfen. |
| PLE 2.1.4 (12) | Performance, Double Tap für Screenshot und Pinch-In für Taschenlampe laut Nutzer aktiv. Keine Home- oder Fensteranpassungen eingestellt. onGestureEnded im Code vorhanden. | Nicht dort registrieren. Die drei Funktionen mit gleichem Setup vor und nach der Diagnose vergleichen. |
| Pixel Motion Suite 2.6 (176) | Als aktiv bestätigt. Mehrere potenzielle Berührungspunkte mit Gesten, Fensteraufbau und Federn. | Nur die separat deklarierte Basismethode nach der Ausführung beobachten. Keine Annahme über Reihenfolge oder aktuell aktive Teiloptionen. |
| Iconify 8.0.0 (26) | Cutout und Höhe der Statusleiste können verändert sein. Kein direkter Verweis auf die ausgewählte Methode gefunden. | Für künftige Geometrie reale Insets neu prüfen. Keine Option oder Ressource verändern. |
| SystemUIGoogle 37 | ROM-Island bei der Abfrage auf 0, Observer im Code vorhanden | Kein SystemUI-Scope, keine Synchronisierungs- oder Darstellungsänderung. |
| Spotify | Zusätzlicher Android-Zugriff für die Diagnose freiwillig. Spotify bleibt außerhalb des Scopes. | Nur Status der Sitzung. Keine Zuordnung zum gerade geschlossenen Fenster. |

[Detailanalyse der fünf APKs](PHASE4_ANALYSE.md) · [Testablauf](DIAGNOSE.md) · [Wiederherstellung](RECOVERY.md)

Die statische Prüfung kann dynamisch aufgelöste Ziele, laufende Callbacks oder Inlining nicht ausschließen. Keine pauschale Kompatibilitätszusage. Nach einem ROM-, Launcher- oder Modulupdate vor dem nächsten Versuch neu vergleichen.

## Lab 0.2.0

Nutzerfeedback auf dem Pixel 7 Pro bestätigt Bouncy 0,87× und die neue Kameraposition. Lab und Diagnose haben getrennte Paketnamen und Berechtigungen.

---

## Archiv · 0.1.0

# Kompatibilität und Beleglage

Stand 22.12.2026. Keine Geräteverbindung, keine Untersuchung der installierten APK und keine Laufzeitfreigabe. Die Angaben aus AUFTRAG.md sind der Ausgangspunkt.

| Bereich | Öffentlich oder lokal geprüft | Grenze |
|---|---|---|
| Pixel 7 Pro / cheetah | [Evolution X](https://evolution-x.org/device/cheetah) führt das Modell und Android 17. [Android 17](https://developer.android.com/about/versions/17/setup-sdk) entspricht API 37. [AOSP build](https://android.googlesource.com/platform/build/+/refs/heads/android17-release) nennt CP2A.260605.016. | Keine Bestätigung der konkret geflashten Evolution-X-Version 12.4, des Patchstands oder der Launcher-Binärdatei. |
| Google Pixel Launcher | Für 907 gibt es [Fremdcode mit Versionsprüfung](https://github.com/PoweredBySaintDiana/PixelMotionSuite/blob/2b80581432f8af9ed84dfc97a20f8bbc8779187d/pixel-suite/src/dev/pixelmotion/a11/motion/Motion.java#L80). | com.google.android.apps.nexuslauncher und 907 laut Nutzer. Kein lokal geprüfter DEX. Andere Builds, Signaturen, Feature-Flags und Obfuskation bleiben möglich. AOSP ist Referenz. |
| Magisk 31.1 / Zygisk / LSPosed | [Magisk-v31.1-Dokumentation](https://github.com/topjohnwu/Magisk/blob/v31.1/docs/faq.md), [LSPosed-Änderungen](https://github.com/LSPosed/LSPosed/blob/docs/CHANGELOG.md). | Zygisk und LSPosed laut Nutzer aktiv. Fork, Version, Framework-API und Safe Mode unbestätigt. Für Lab irrelevant. |
| Lab | Android ab API 31, compileSdk und targetSdk 36. [AGP 8.13.2](https://developer.android.com/build/releases/agp-8-13-0-release-notes) mit Gradle 8.13, Build Tools 35.0.0, Build-JDK 21, Bytecode 17. | Öffentliche APIs, keine Funktionen abhängig von API 37. Das ist kein Test auf Android 17. |
| Native Integration | Keine Hooks eingebaut oder freigegeben. | Selbst bei passender Version erst Beobachtung und manuelle Freigabe. |

## Statischer Abgleich der veröffentlichten Projekte

Die Revisionen bezeichnen die untersuchten öffentlichen Quellen. Sie sagen nichts darüber aus, welcher Code auf deinem Pixel aktiv ist. Es wurde kein Code aus diesen Modulen in Lab übernommen.

- [Pixel Launcher Enhanced](https://github.com/Mahmud0808/PixelLauncherEnhanced) · GPL-3.0 · d1f923b. [FreeformMod](https://github.com/Mahmud0808/PixelLauncherEnhanced/blob/d1f923bf0046d4f269cd3b98b0dcba47dbed3993/app/src/main/java/com/drdisagree/pixellauncherenhanced/xposed/mods/FreeformMod.kt#L68) adressiert unter anderem onGestureEnded und updateFinalShift. [TaskbarHandle](https://github.com/Mahmud0808/PixelLauncherEnhanced/blob/d1f923bf0046d4f269cd3b98b0dcba47dbed3993/app/src/main/java/com/drdisagree/pixellauncherenhanced/xposed/mods/TaskbarHandle.kt#L96) adressiert onRecentsAnimationStart und Navigationsleisten-Ziele. [AppLaunchBlur](https://github.com/Mahmud0808/PixelLauncherEnhanced/blob/d1f923bf0046d4f269cd3b98b0dcba47dbed3993/app/src/main/java/com/drdisagree/pixellauncherenhanced/xposed/mods/AppLaunchBlur.kt#L72) berührt QuickstepTransitionManager. In den durchsuchten Mod-Dateien keine direkte Zeichenfolge getWindowTargetRect oder RectFSpringAnim gefunden. Indirekte Zugriffe und andere Revisionen bleiben offen.
- In der PLE-Revision gehört ein als Performance-Option benannter Schalter zum [Glaseffekt](https://github.com/Mahmud0808/PixelLauncherEnhanced/blob/d1f923bf0046d4f269cd3b98b0dcba47dbed3993/app/src/main/java/com/drdisagree/pixellauncherenhanced/xposed/mods/IconGlass.kt#L128). [WallpaperGlass](https://github.com/Mahmud0808/PixelLauncherEnhanced/blob/d1f923bf0046d4f269cd3b98b0dcba47dbed3993/app/src/main/java/com/drdisagree/pixellauncherenhanced/xposed/mods/toolkit/WallpaperGlass.kt) verschiebt Teile der Aktualisierung. Ohne Versionsnummer und Screenshot ist unklar, ob dies deine Option ist. Einstellung behalten.
- [Pixel Motion Suite](https://github.com/PoweredBySaintDiana/PixelMotionSuite) · eigener Code Apache-2.0 mit [NOTICE](https://github.com/PoweredBySaintDiana/PixelMotionSuite/blob/2b80581432f8af9ed84dfc97a20f8bbc8779187d/NOTICE) · 2b80581. Der [Motion-Code](https://github.com/PoweredBySaintDiana/PixelMotionSuite/blob/2b80581432f8af9ed84dfc97a20f8bbc8779187d/pixel-suite/src/dev/pixelmotion/a11/motion/Motion.java#L151-L295) kann Federstart, Update, Abbruch, Icon-Factory sowie Zielführung beeinflussen. Bei gleichzeitiger Aktivität drohen zwei Änderungen derselben Bewegung. Dann bleibt NativeIsland auf dem Standardpfad. „Schon ausprobiert“ sagt nichts über aktuelle Aktivierung.
- [Iconify](https://github.com/Mahmud0808/Iconify) · GPL-3.0 · 57d2248. [DualStatusbar](https://github.com/Mahmud0808/Iconify/blob/57d2248595d45fcc7577fc37faebe1d8d0f8b142/app/src/main/java/com/drdisagree/iconify/xposed/modules/statusbar/DualStatusbar.kt#L215) behandelt den Cutout-Platz und überschreibt optional Statusleistenhöhen. Auswirkungen auf Zielposition, Sichtbarkeit und Berührungsbereich prüfen. Kein Nachweis eines direkten Eingriffs in dieselbe Launcher-Feder.
- [AOSPIsland](https://github.com/FaroqueTech0/AOSPisland) · GPL-3.0. Das Projekt beschreibt unter anderem Medienanzeige und optionale SystemUI-Integration. Die Beschreibung belegt keine Übernahme des echten schließenden Fensters. Die berichteten Ruckler wurden hier nicht reproduziert.
- [Launcher3](https://android.googlesource.com/platform/packages/apps/Launcher3/+/refs/heads/android17-release/) und Framework · untersuchte Java-Dateien mit Apache-2.0-Kopf. Weitere Projekte nur als technische Referenz. Keine Wiederverteilung von Google-Launcher, Spotify-Bildern oder Modulen.

## Noch benötigt

Erst für die Gerätephase, in dieser Reihenfolge. Die erste Runde kann ohne Root, ADB und Systemänderungen stattfinden.

1. Screenshots von Build/Android-Sicherheitsupdate und Launcher-App-Info, PLE-Version samt aktivierten Optionen, Iconify-Statusleistenoptionen, LSPosed-Variante und Versionsseite. Ist Pixel Motion Suite für den Launcher noch aktiv? Ist die ROM-Island weiterhin aus? Sind freier Fenstermodus oder andere Gestenmodule aktiv?
2. Für den Abgleich von DEX-Signaturen eine rechtmäßig zugängliche lokale Kopie genau der installierten Basis-APK und eventueller Splits oder lokal erstellte, bereinigte Methodensignaturen. Paket, versionName, longVersionCode, Prüfsummen, Zertifikat, Pfad, aktiven Home-/Recents-Anbieter und Prozess prüfen. Kein beliebiger Download mit gleicher Nummer. Keine fremden Binärdateien ins Projekt übernehmen.
3. Displayauflösung, Dichte, Bildwiederholmodus, Gestennavigation, gemeldete Cutout-Rechtecke und Statusleisten-Inset im Hoch- und Querformat. Optional kurze Aufnahme der unveränderten Home-Geste mit und ohne Spotify-Icon auf dem Homescreen.
4. Vor Hooks den externen Zugang zur Deaktivierung und die installierte Safe-Mode-Variante klären. Keine IMEI, Seriennummer, Konten, Musikdaten, privaten Benachrichtigungen oder kompletten Logcat-Ausgaben weitergeben.

Keine vorhandene Erweiterung wird für diese Prüfung automatisch verändert. Eine spätere Diagnosesitzung erfordert eine neue Freigabe.

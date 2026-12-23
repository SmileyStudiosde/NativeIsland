# Phase 4 · Erster statischer Abgleich am Pixel 7 Pro

Über autorisiertes ADB wurden vom Gerät cheetah Build CP2A.260605.016, API 37 und die beiden Paketversionen gelesen. Launcher versionCode 907, SystemUI versionCode 37, beide versionName 17. Pro Paket wurde eine APK gemeldet und lokal kopiert. Archivprüfung und Signaturprüfung erfolgreich. Die Dateien bleiben im privaten Arbeitsordner work/NativeIsland-Pixel.C7KO4O und sind nicht im Quellarchiv enthalten.

## Ergebnis des ersten Abgleichs

Im Pixel Launcher sind Methoden für die Zielauswahl, die Fensteranimation, die Übergabe der Geschwindigkeit und die Aktualisierung der Feder direkt implementiert. Auch zwei spezifische Factory-Klassen überschreiben getWindowTargetRect. Ein Eingriff ausschließlich in der Basisklasse könnte deshalb wirkungslos bleiben. Welche Implementierung auf deinem Gerät bei einer konkreten Home-Geste ausgeführt wird und wie PLE eingreift, bleibt offen. Der SystemUI-Fund belegt nur die Verarbeitung der Insets.

**Fortschreibung 0.3.0-diag** · [Aufrufpfade und Konfliktanalyse](PHASE4_ANALYSE.md) sind erfolgt. Für die Beobachtung wird die Basismethode createWindowAnimationToHome ausgewählt, die der Override per invoke-super erreicht. Die Zielrechteck-Overrides werden nur aufgelöst. Die Signaturprobe gegen aus dem DEX abgeleitete Testtypen war erfolgreich. Keine Installation oder Aktivierung am Gerät. [Anleitung](DIAGNOSE.md).

## Lokale APK-Prüfsummen (SHA-256)

- 0-NexusLauncherRelease.apk · 19a140dff8a22fdbeb53126f0824c4dff95975311370888b6352e48fe44d323f
- 0-SystemUIGoogle.apk · 264fbf2811d612747f8cbea4fd1907455e0a105b3f90265c1d6f60fbdf0f785e

## Ausgewählte DEX-Methoden

Aus den Klassen- und Methodendefinitionen gelesen. Code bedeutet vorhandener Methodenrumpf. Die letzte Zeile gehört zu SystemUI.

```text
Code classes.dex Lcom/android/launcher3/QuickstepTransitionManager; getActivityLaunchOptions(Landroid/view/View;Lcom/android/launcher3/model/data/ItemInfo;)Lcom/android/launcher3/util/ActivityOptionsWrapper;
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic; createWindowAnimationToHome(FLcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory;)[Lcom/android/quickstep/util/RectFSpringAnim;
Deklaration classes.dex Lcom/android/quickstep/AbsSwipeUpHandler; createHomeAnimationFactory(Ljava/util/List;JZZLandroid/view/RemoteAnimationTarget;Lcom/android/quickstep/views/TaskView;)Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory;
Code classes.dex Lcom/android/quickstep/AbsSwipeUpHandler; createWindowAnimationToHome(FLcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory;)[Lcom/android/quickstep/util/RectFSpringAnim;
Code classes.dex Lcom/android/quickstep/AbsSwipeUpHandler; onApplyWindowInsets(Landroid/view/View;Landroid/view/WindowInsets;)Landroid/view/WindowInsets;
Code classes.dex Lcom/android/quickstep/AbsSwipeUpHandler; onGestureEnded(FLandroid/graphics/PointF;Z)V
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory; getEndRadius(Landroid/graphics/RectF;)F
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory; getWindowAlpha(F)F
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory; getWindowTargetRect()Landroid/graphics/RectF;
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory; onCancel()V
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory; setAnimation(Lcom/android/quickstep/util/RectFSpringAnim;)V
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory; update(Landroid/graphics/RectF;FFI)V
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$3; getWindowTargetRect()Landroid/graphics/RectF;
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$3; setAnimation(Lcom/android/quickstep/util/RectFSpringAnim;)V
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$3; update(Landroid/graphics/RectF;FFI)V
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$4; getEndRadius(Landroid/graphics/RectF;)F
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$4; getWindowAlpha(F)F
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$4; getWindowTargetRect()Landroid/graphics/RectF;
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$4; setAnimation(Lcom/android/quickstep/util/RectFSpringAnim;)V
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2$4; update(Landroid/graphics/RectF;FFI)V
Code classes.dex Lcom/android/quickstep/LauncherSwipeHandlerV2; createHomeAnimationFactory(Ljava/util/List;JZZLandroid/view/RemoteAnimationTarget;Lcom/android/quickstep/views/TaskView;)Lcom/android/quickstep/SwipeUpAnimationLogic$HomeAnimationFactory;
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$SpringAnimationRunner; onCancel()V
Code classes.dex Lcom/android/quickstep/SwipeUpAnimationLogic$SpringAnimationRunner; onUpdate(Landroid/graphics/RectF;F)V
Code classes.dex Lcom/android/quickstep/util/RectFSpringAnim; onUpdate()V
Code classes.dex Lcom/android/quickstep/util/RectFSpringAnim; cancel()V
Code classes.dex Lcom/android/quickstep/util/RectFSpringAnim; start(Landroid/content/Context;Lcom/android/launcher3/DeviceProfile;Landroid/graphics/PointF;)V
Code classes2.dex Lcom/android/systemui/statusbar/phone/PhoneStatusBarView; onApplyWindowInsets(Landroid/view/WindowInsets;)Landroid/view/WindowInsets;
```

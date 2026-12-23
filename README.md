# NativeIsland

**v0.9.1-beta** · Android · LSPosed · [GPL-3.0-only](LICENSE)

[Project website](https://smileystudiosde.github.io/NativeIsland/) · [Pre-releases](https://github.com/Smileystudiosde/NativeIsland/releases) · [Changelog](CHANGELOG.md) · [Recovery](RECOVERY.md)

NativeIsland is a **Dynamic Island for Android**. Control Spotify and see timers, calls and other live events at a glance.

> **Beta warning** — NativeIsland runs inside your launcher and, if enabled, System UI. A ROM update can change their internal interfaces. Check your recovery options before enabling the module. The master switch starts off. The signed test build uses the same local development certificate as the 0.8.2 beta for in-place upgrades.

<img src="artwork/start.png" width="320" alt="NativeIsland settings with the master switch off and a live Bouncy preview">

## Language

Choose **English** or **Deutsch** on first launch. Change it at any time under **About / Info**. The settings app remembers your choice on this device.

## What you can do

- Swipe home during Spotify playback. Tap the island for controls, swipe horizontally for the next or previous track, or hold to return to Spotify.
- Try **Bouncy** on a fresh install or select **Liquid Stream (Referenz)** for the connected drop, elastic landing and reverse motion. Smooth, Extra Bouncy and Liquid Jelly are also available. Existing settings carry over.
- Preview a style, change spring response and swipe influence, tune the cover glow, or adjust the camera alignment in quarter-dp steps. The initial height is 36 dp with a −3 dp vertical offset.
- Turn on individual cards for timers, alarms, calls, recording, transfers, charging, low battery, Bluetooth audio, ringer mode, flashlight and supported public notifications. Available controls depend on the originating app, ROM and hardware.
- Choose tactile feedback for opening and closing cards. Android's system haptic preferences still apply. Lock-screen indicators are optional and have no interactive controls.

## Compatibility

| Environment | Current evidence |
| --- | --- |
| Pixel 7 Pro, Android 17 CP2A.260605.016, Pixel Launcher 907, LSPosed API 102 with legacy support | Reference setup. The owner tested every previous build through v0.9.0-beta on this device. |
| Pixel 6, 7, 8, 9 and 10 families, including Pro and a variants | Experimental. Automatic positioning uses actual display insets. Each launcher and System UI build must pass the runtime checks. |
| AOSP ROMs with platform-signed Launcher3 and Quickstep | Experimental. A matching package name alone is insufficient. Required classes, methods, fields and signing identity must be present. |
| Other home apps, secondary users, external displays, landscape and multi-window gestures | Outside this beta's supported morph path. |

### Tested alongside other modules

The Pixel 7 Pro owner confirmed that NativeIsland works with **Pixel Motion Suite** and **Pixel Launcher Enhanced (PLE)** enabled together. The tested PLE setup used performance optimization, double-tap for screenshots and pinch-in for the flashlight. PLE window and swipe-home animation overrides were off. Other module combinations and ROMs remain unverified.

The APK requires Android 14 or newer. The module currently limits activation to Android 14–17 and the primary user. Only Spotify playback can trigger a real home morph. A centered status-bar estimate is used when Android supplies no top cutout. The app cannot infer a hidden camera's physical position precisely. Use **Design** to calibrate it.

## Install and connect

1. Make sure your LSPosed manager is accessible and supports the legacy Xposed entry point. Check that you can disable the module and that your recovery computer is already authorized for ADB. Turn off any competing built-in island.
2. Turn off NativeIsland before updating. Install `NativeIsland-0.9.1-beta.apk` over the matching signed beta. The module package is `de.nativeisland.diag`. The separate Lab app is unnecessary.
3. Enable NativeIsland in LSPosed. Select **only your current default launcher**, then add System UI for the persistent island and cards.

| LSPosed package | When to select it |
| --- | --- |
| `com.google.android.apps.nexuslauncher` | Pixel Launcher, including compatible Evolution X builds |
| `com.android.launcher3` | AOSP Launcher3 instead of Pixel Launcher |
| `com.android.systemui` | Persistent island, touch controls, event cards and reverse morph |

4. Reboot fully so both hosts load protocol V15. Do not select Android Framework, system_server, Spotify or other modules. First check normal home gestures, the shade and lock screen with the master switch off.
5. Open **NativeIsland → Home / Start** and choose **Check connection / Verbindung prüfen**. Grant notification access via **Set up access / Zugriff einrichten** if you want playback and live events. Select **Spotify-Status**, **Spotify-Morph** and optionally **SystemUI-Island**. Confirm that you checked recovery and scope, then switch on the master.
6. Start a track in Spotify and swipe home. Compare a slow swipe and a fast flick. Open another app, tap the player and tap outside it. Check the haptic setting, then repeat with Liquid Stream. Pause playback and verify that the media island clears.

If the connection fails, look under **About / Info → Developer & Diagnostics**. A successful connection only establishes communication. Later checks can still reject the host. A process restart or safety lock requires manual reconnection.

## Permissions and privacy

Android notification access is broad. Enable only the cards you need. The controller handles media sessions and supported notification actions locally. Enabling the island shares a small cover and track information with System UI. Public message previews require an opt-in. The module does not request internet access. Optional permissions include camera access for torch controls, Bluetooth access for device information and notification policy access for silent mode. The in-app log is bounded and Logcat mirroring is optional.

## Recovery

Turn the master off. Disable NativeIsland in LSPosed, remove its scopes and reboot. If the interface is unavailable and an authorized ADB connection still works, verify user 0 and the installed module before acting.

```sh
adb shell am get-current-user
adb shell pm path --user 0 de.nativeisland.diag
```

For user 0 with the correct package, stop and disable **only NativeIsland**.

```sh
adb shell am force-stop --user 0 de.nativeisland.diag
adb shell pm disable-user --user 0 de.nativeisland.diag
```

Disable the module in the manager when reachable and restart normally. A package stop alone cannot unload code already loaded by LSPosed. Leave launcher and System UI data intact. See [recovery notes](RECOVERY.md) for limitations and the reference device checklist. No recovery procedure has been validated in an actual boot failure.

## Build and test

Use JDK 21, the Android SDK with platform 36 and Build Tools 35.0.0, and the checked-in Gradle 8.13 wrapper. Set `ANDROID_HOME` locally. The first build needs access to the dependency repositories.

```sh
./gradlew :diag:assembleBeta test lint :diag:lintBeta :diag:lintRelease :app:lintLab :app:lintRelease
```

The non-debuggable local beta is written to `diag/build/outputs/apk/beta/diag-beta.apk`. Gradle signs it with your local debug key. A rebuild with a different key cannot update an existing installation. No signing keys are included. The separate release variant is reserved for distribution signing.

[Architecture](ARCHITECTURE.md) · [Rendering measurements](PERFORMANCE.md) · [Compatibility notes](COMPATIBILITY.md)

The local renderer benchmarks measure CPU work in Robolectric. A 120 Hz device has about 8.33 ms per frame. Sustained frame delivery needs an on-device trace with the launcher, System UI and compositor running together.

## License and credits

NativeIsland is licensed under the [GNU General Public License, version 3](LICENSE). The Gradle wrapper and third-party dependencies retain their respective licenses. The Xposed API is compile-only. [AOSPisland](https://github.com/FaroqueTech0/AOSPisland) informed the event design. NativeIsland is an independent project with no affiliation to Google or Spotify.

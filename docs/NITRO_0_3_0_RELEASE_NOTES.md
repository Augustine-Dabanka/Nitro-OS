# NITRO 0.3.0-remaster — Release Notes

> **Superseded by 0.3.1 — do not install 0.3.0.** On Android 11+ this build closed immediately on launch: `applyBarIcons()` touched `window.insetsController` before the window had a decor view, and the framework dereferenced the null decor. Use the 0.3.1 builds instead — see [NITRO_0_3_1_RELEASE_NOTES.md](NITRO_0_3_1_RELEASE_NOTES.md). This page is kept as a historical record.

**Artifact:** `NITRO-Mobile-0.3.0-remaster-release.apk`
**Size:** 826,841 bytes
**SHA-256:** `2265C1391406053534FC2F405EB0CE5C5979F0F213AE0E17EC425D1C70A2EF54`
**Package:** `dev.nitroos` — versionCode 4, versionName `0.3.0-remaster`, minSdk 26, targetSdk 35
**Signing:** APK Signature Scheme v2; certificate `CN=NITRO OS, OU=Release, O=NITRO, L=Lagos, C=NG`; same release key as 0.2.1 (in-place update supported from 0.2.1 only).
**Status:** release-signed local build; 47/47 JVM unit tests pass; not yet installed on physical phone/tablet/TV hardware.

## What is in this build

### Phone / tablet
- Glass-led Home with wallpaper-tinted glass, parallax backdrop, touch-reactive ambient aura and staggered entrances.
- Dynamic Island-style capsule with five swipeable pages (Now, Weather, Power, Timer, Portal): live clock, weather, battery, working stopwatch and shortcuts to Library, Widget editor, Dialer and Settings. Supports tap, horizontal swipes, pinch-to-resize and collapses on Back.
- Six persisted colour families applied across the app (Setup, Home, Library, Settings, overlays, dialer, weather picker, call screen), including status/navigation bar contrast.
- Magic Portal in the library: hold an app, drag it onto the glowing action pods, drop on Pin/Unpin, Hide, Info or Open.
- Native Kotlin motion engine (`NitroMotion`, `NitroAuraView`, `NitroIslandView`) with spring/ease curves, press-scale + haptics, staggered grids and sheets. No Flutter runtime is included.
- Real device integrations kept honest: Open-Meteo live weather for a chosen city (no location permission), real torch via CameraManager, DND via notification access, system panels for Wi-Fi/Bluetooth/battery/network, optional default-dialer/InCallService, CALL_PHONE only after permission.

### Android TV / Google TV / TV boxes
- New `NitroTvActivity` landscape launcher with `LEANBACK_LAUNCHER` entry and 320×180 glass banner.
- Large live clock card with day-progress meter, live weather card (OK refreshes or opens city picker), horizontally scrolling TV apps row sorted by launch frequency, six real quick-control tiles, and a five-item dock: Apps, Weather, Controls, Browser, Settings.
- D-pad focus graph with focus zoom, depth lift, aura/backdrop panning and automatic scrolling of focused app tiles.
- TV devices auto-route from `MainActivity` / `NitroHomeActivity` to `NitroTvActivity` and skip the touch onboarding.
- Manifest declares `android.software.leanback`, `android.hardware.touchscreen` and `android.hardware.telephony` as `required="false"` so one APK installs on phones, Wi-Fi tablets, TVs and boxes.

## Not included / limitations
- PC installer/executable is not available. The Tauri 2.13.1 Rust build script crashes with `STATUS_ACCESS_VIOLATION` on the build host; see `docs/INSTALL_AND_DEVICE_GUIDE.md`.
- No Flutter: the requested visual language (iPhone × HarmonyOS × ColorOS blend) is implemented natively in Kotlin; Flutter SDK is not installed and no Flutter module was added. Moving shared UI to Flutter would be a separate project decision.
- TV layout, Dynamic Island gestures and Magic Portal drag-and-drop have not been exercised on physical devices yet.
- TV settings and weather-city picker reuse the touch-optimised activities; typing a city with a TV remote works via the system keyboard but is not specifically redesigned for TV.
- Do Not Disturb needs notification access; Wi-Fi/Bluetooth are opened in system UI rather than toggled directly; TV boxes without a flash show “No flash”.

## Install in short
- **Phone/tablet:** uninstall any differently-signed older NITRO, open the APK on Android 8.0+, allow unknown sources for the file manager, install, open Nitro OS, then set it as Home app if desired.
- **TV/box:** sideload the same APK (Downloader, Send files to TV or `adb install -r`), open Nitro OS from the TV apps row, and optionally set it as the default Home. D-pad moves focus, OK activates, Back stays on Home when NITRO is the default home.
- Full instructions, remote map and verification table: `docs/INSTALL_AND_DEVICE_GUIDE.md`.

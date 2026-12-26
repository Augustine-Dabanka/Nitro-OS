# NITRO Glass Remaster — Install & Device Guide

**Version:** 0.3.0-remaster (`dev.nitroos`, versionCode 4)
**Minimum Android version:** Android 8.0 (API 26) — phones, tablets, Android TV / Google TV and TV boxes
**Build status:** release-signed APK compiled locally on 2026-12-26; unit tests passing; **not yet installed on a physical phone, tablet or TV** because no Android device was attached to the build machine. Treat 0.3.0 as a release-candidate build that needs real-device verification.

---

## 1. What is NITRO?

### NITRO is a launcher and device-experience app — not an operating system

NITRO is an Android application (`dev.nitroos`) that runs **on top of Android**, plus a PC companion app (`nitro-desktop`) being built for Windows, macOS and Linux. It does **not** contain a kernel, bootloader, drivers, system services or a ROM image. Installing the APK does not erase, replace or boot over Android.

On Android, NITRO uses the same public app APIs as any other launcher:

| What NITRO does | How it is real | What it cannot do |
|---|---|---|
| Home screen (widgets, dock, Dynamic Island-style capsule) | Android `HOME` intent category; device-dependent | Cannot replace the kernel, system UI or OEM services |
| App library, search, pinned/hidden apps, Magic Portal | `PackageManager` app queries and normal `startActivity` | Cannot uninstall or force-stop apps without the system UI |
| Calls and dialer screen | Optional `ROLE_DIALER` + `InCallService`; `CALL_PHONE` only after the user grants Phone permission | Without the Phone role/permission it cannot place calls; no telephony on tablets/TV boxes |
| Flashlight | `CameraManager` torch API when the device has a flash unit | Unavailable on TV boxes and devices without a flash |
| Do Not Disturb | `NotificationManager` after the user grants notification access | Cannot toggle DND without that access; it opens the settings screen instead |
| Wi-Fi, Bluetooth, battery, network tiles | Opens the real Android settings/panel for that item | Third-party apps cannot silently toggle Wi-Fi/Bluetooth on modern Android |
| Live weather + clock | Open-Meteo forecast for a city you pick; no location permission requested | Needs internet; falls back to cached data offline |
| TV experience | Same APK with `LEANBACK_LAUNCHER` activity, D-pad focus, TV banner | Not a TV OS; set-top box firmware and OEM launchers stay in place |

So the honest description is: **NITRO is a glass-led launcher, app suite and PC companion.** “OS” is the product/brand name and design language (one consistent experience across devices), not a claim that NITRO is a standalone operating system. A true NITRO OS would require its own system image (for example an AOSP-based ROM or a Linux distribution) with kernel, drivers, updates and security maintenance — that is a separate, much larger programme and none of it is in this APK.

The PC app is likewise a launcher over the host OS: it will never simulate Wi-Fi, brightness or other privileged controls that it cannot really change. As of this build the PC installer is **not available** — see section 5.

---

## 2. What is new in 0.3.0-remaster

**Phone / tablet**
- **Glass Home** with live wallpaper-derived tint, ambient aura and parallax backdrop.
- **Dynamic Island-style capsule** at the top of Home: tap to expand, swipe between pages (Now, Weather, Power, Timer, Portal), pinch/scroll to collapse. It shows the clock, weather, battery, a working stopwatch, and quick jumps to Library, Widget editor, Dialer and Settings. All values are real Android/Open-Meteo data; nothing is simulated except cosmetic glow.
- **Six colour families** (persisted, applied through every remastered screen) in Setup and Settings.
- **Magic Portal** in the app library: long-press an app, drag it onto the glowing action pod and drop it on **Pin / Unpin**, **Hide**, **Info** or **Open**.
- **Native motion engine** (`NitroMotion`, `NitroAuraView`, `NitroIslandView`): spring/ease entrances, press-scale feedback with haptics, staggered grids and widget rows, touch-reactive aura.
- Rebuilt glass styling across onboarding, Home, library, settings, controls panel, widget editor, dialer, call screen and weather city picker.

**Android TV / Google TV / TV boxes**
- New **NITRO TV** activity (landscape) with a **D-pad-first dock**: Apps, Weather, Controls, Browser, Settings.
- Live clock card with day-progress meter, live weather card (press OK to refresh or pick a city), a horizontally scrolling row of installed TV apps with focus-zoom and spring animation, and real quick-control tiles (Flashlight, Do Not Disturb, Wi-Fi, Bluetooth, Battery, Network).
- Focused tile nudges the aura and parallax backdrop for a console-like feel.
- TV devices skip the touch onboarding automatically; the phone launcher (`MainActivity` / `NitroHomeActivity`) redirects to NITRO TV when the device reports Leanback/TV UI mode.

**Not changed / still limited**
- Flutter is **not** used: the animation engine is native Kotlin. The Flutter SDK is not installed on the build machine and no Flutter module exists. Adding Flutter would mean installing the SDK, keeping the Kotlin launcher shell, and moving only shared UI into Flutter — a separate decision and build effort, not something this APK silently ships.
- PC app is **not** buildable yet (see section 5).
- Weather city picker and full Settings screen are touch-optimised; on TV they work with a D-pad/touchpad remote but typing a city uses the remote keyboard and may feel slow.
- NITRO TV does not include the phone's Dynamic Island gesture surface; it has its own live capsule in the top bar.

---

## 3. Phone and tablet installation

**File:** `NITRO-Mobile-0.3.0-remaster-release.apk` (Downloads folder and `C:\Users\gameh\nitro-work\deliverables\`)

1. **Uninstall any older NITRO build first** if it was installed from a different signing key (for example an earlier debug APK or a CI build). Android refuses to update an app when signatures differ (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` / “App not installed”). Uninstalling the old NITRO removes only NITRO's own preferences — no other app data is touched.
2. Copy the APK to the phone or tablet (USB, cloud drive, or `adb install -r NITRO-Mobile-0.3.0-remaster-release.apk`).
3. Open it with the device's Files app. If prompted, allow **Install unknown apps** for that Files app.
4. Tap **Install**. The APK is release-signed (not debuggable), targets Android 15 (API 35) and runs on Android 8.0+.
5. Open **Nitro OS**. On first run choose light/dark/system, colour family, icon style and layout.
6. To use it as the home screen: **Settings → Apps → Default apps → Home app → Nitro OS**, or press Home and pick NITRO. You can switch back at any time.
7. Optional extras:
   - **Phone role / dialer:** prompted inside NITRO or in Android Settings → Default apps → Phone app. Grant Phone permission only if you want NITRO to place calls.
   - **Do Not Disturb tile:** NITRO sends you to Notification access; enable it there, then return. Without it the tile opens the settings screen instead of pretending to toggle.
   - **Flashlight:** works only on devices with a camera flash.
   - **Weather:** open the capsule or the weather card and pick a city. No location permission is ever requested.

**Permissions declared:** INTERNET (weather only) and CALL_PHONE. Telephony is declared as an optional feature, so Wi-Fi-only tablets can install NITRO too. No location, storage, contacts or SMS permissions are requested.

---

## 4. Android TV / Google TV / TV box installation

The same APK contains NITRO TV. Minimum Android 8.0 (API 26), landscape, D-pad remote.

1. Put the APK on the TV/box with **Send files to TV**, a USB stick, or `adb connect <tv-ip>:5555` followed by `adb install -r NITRO-Mobile-0.3.0-remaster-release.apk`.
2. On the TV, enable **Developer options → USB debugging** (for ADB) or allow installing unknown apps for your file manager / Downloader app.
3. Launch **Nitro OS** from the TV's apps row. Its banner is the purple-blue NITRO glass tile.
4. Optional — make NITRO the TV home screen: **Settings → Apps → Default apps → Home app → Nitro OS**, or from ADB:
   ```
   adb shell cmd package set-home-activity dev.nitroos/.NitroHomeActivity
   ```
   To go back: `adb shell cmd package set-home-activity` with the stock launcher, or clear NITRO's default home in Settings.

**Remote controls**

| Screen | Remote |
|---|---|
| Anywhere | D-pad moves focus; focused tiles scale up, lift and nudge the glow |
| Apps row | Left/Right scrolls through your installed TV apps; **OK** launches the app |
| Quick controls | Down from the apps row; Left/Right across Flashlight, DND, Wi-Fi, Bluetooth, Battery, Network; **OK** runs the real action |
| Dock | Down from controls; **OK** on Apps jumps focus to the app row, Weather refreshes or opens the city picker, Controls jumps to the quick controls, Browser opens the default browser (error toast if none), Settings opens NITRO Settings |
| Back | Does not exit Home while NITRO is the default home; if launched as an ordinary app, Back returns to the TV launcher |

**TV limitations to know**
- Android TV boxes rarely have a flashlight; the Flashlight tile reports “No flash”.
- Wi-Fi/Bluetooth tiles open the system panels rather than toggling directly.
- DND requires granting notification access first; the tile opens that screen and explains what to do.
- Phone-only pieces (dialer, Dynamic Island gestures, PIN patterns) are not part of the TV layout.
- The TV UI has not yet been run on physical TV hardware; focus order was implemented with explicit next-focus links but real-remote behaviour still needs verification.

---

## 5. PC (Windows / macOS / Linux) — not available yet

The NITRO PC glass UI exists as Tauri 2 + TypeScript/Vite source under `desktop/`, with a Rust host layer. **There is no PC installer or executable to download yet.**

Current blocker: compiling the `tauri v2.13.1` Rust crate fails while running its build script on this build machine with `STATUS_ACCESS_VIOLATION` (exit code `0xc0000005`), even with a single cargo job and incremental/debug info disabled. Until that is resolved (or Tauri is pinned to a working release and rebuilt) there is no honest PC download. Do not use an unverified installer or a web-only preview as if it were the PC app.

When a PC build works, the intended experience is a glass desktop launcher over Windows/macOS/Linux (not remote screen capture of a phone): app discovery and launching, home widgets, quick links to real OS settings, and clear labels wherever the host OS does not allow a control.

---

## 6. Building from source

**Android** (from `repo/`, after loading `nitro-work\env.ps1`):

```powershell
$env:GRADLE_OPTS='-Dorg.gradle.jvmargs=-Xmx768m -Dkotlin.daemon.jvm.options=-Xmx512m'
gradle testDebugUnitTest assembleRelease --no-daemon --console=plain
```

Release signing reads `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD` from the environment. Output: `app/build/outputs/apk/release/app-release.apk`.

**PC** (once the Tauri build-script issue is fixed): `npm install` in `desktop/`, then `npm run tauri build` with the GNU Rust toolchain and `windres` on `PATH`.

---

## 7. Verification record for 0.3.0

Verified on the build machine on 2026-12-26:

| Check | Result |
|---|---|
| Release APK | `NITRO-Mobile-0.3.0-remaster-release.apk`, 826,841 bytes |
| SHA-256 | `2265C1391406053534FC2F405EB0CE5C5979F0F213AE0E17EC425D1C70A2EF54` |
| Package | `dev.nitroos`, versionCode `4`, versionName `0.3.0-remaster`, minSdk 26 (Android 8.0), targetSdk 35 (Android 15) |
| Signing | APK Signature Scheme v2 verified; release key `CN=NITRO OS, OU=Release, O=NITRO, L=Lagos, C=NG`, certificate SHA-256 `0e7a8b29a8bd55e1cd73aa936a0f99f119454d7eea9f974a9c30ebf33e39b5a8` (same key as 0.2.1, so 0.2.1 users can update in place); `zipalign -c -p 4` passed; not debuggable |
| Manifest features | `telephony`, `touchscreen` and `leanback` all declared `uses-feature-not-required`; permissions limited to INTERNET and CALL_PHONE |
| Phone entry | `launchable-activity: MainActivity` (LAUNCHER + HOME via `NitroHomeActivity`) |
| TV entry | `leanback-launchable-activity: NitroTvActivity` with banner `res/Av.xml` (`nitro_tv_banner`) |
| Unit tests | 47 / 47 passed, 0 failed, 0 skipped (`DeviceLayoutPolicyTest` 5, `LauncherModelTest` 35, `NitroSetupPreferencesTest` 7) |
| Physical device install | **Not verified** — no phone, tablet or TV was attached (`adb devices` empty) |
| TV focus / remote behaviour | **Not verified on hardware** |
| PC build | **Not available** — Tauri `build_script_build.exe` crashes with `STATUS_ACCESS_VIOLATION` |

Previous baseline: 0.2.1-remaster (`F821AC8DDBA16E4E20492C8D372873BFFDF746CF5B3964F94F1A292BABD7FB2A`, 762,125 bytes) was the manifest/install fix; 0.3.0 adds all the glass UI, Dynamic Island, Magic Portal, motion and TV features on top of it.


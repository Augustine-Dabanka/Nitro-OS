# NITRO Glass Remaster — Install & Device Guide

**Version:** 0.3.1 (versionCode 5) — three Android editions: `0.3.1-remaster` (mobile), `0.3.1-remaster-tvlauncher`, `0.3.1-remaster-tv-os-preview`
**Package:** `dev.nitroos` (all editions) · **Minimum Android version:** Android 8.0 (API 26) · target Android 15 (API 35)
**Build status:** release-signed APKs compiled locally on 2026-12-28; mobile and TV startup screens pass Robolectric API 35 tests; **not yet installed on a physical phone, tablet or TV** because no Android device was attached to the build machine. Treat 0.3.1 as a release-candidate build that fixes the 0.3.0 instant close and needs real-device confirmation.

---

## 1. What is NITRO?

### NITRO is a launcher and device-experience app suite — not an operating system

NITRO is an Android application (`dev.nitroos`) that runs **on top of Android**, plus a PC companion app (`nitro-desktop`) being built for Windows, macOS and Linux. It does **not** contain a kernel, bootloader, drivers, system services or a ROM image. Installing an APK does not erase, replace or boot over Android.

On Android, NITRO uses the same public app APIs as any other launcher:

| What NITRO does | How it is real | What it cannot do |
|---|---|---|
| Home screen (widgets, dock, Dynamic Island-style capsule) | Android `HOME` intent category; device-dependent | Cannot replace the kernel, system UI or OEM services |
| App library, search, pinned/hidden apps, Magic Portal | `PackageManager` app queries and normal `startActivity` | Cannot uninstall or force-stop apps without the system UI |
| Calls and dialer screen | Optional `ROLE_DIALER` + `InCallService`; `CALL_PHONE` only after the user grants Phone permission (mobile edition only) | Without the Phone role/permission it cannot place calls; no telephony on tablets/TV boxes |
| Flashlight | `CameraManager` torch API when the device has a flash unit | Unavailable on TV boxes and devices without a flash — the tile says "No flash" |
| Do Not Disturb | `NotificationManager` after the user grants notification access | Cannot toggle DND without that access; it opens the settings screen instead |
| Wi-Fi, Bluetooth, battery, network tiles | Opens the real Android/Android TV settings surface for that item | Third-party apps cannot silently toggle Wi-Fi/Bluetooth on modern Android |
| Live weather + clock | Open-Meteo forecast for a city you pick; no location permission requested | Needs internet; falls back to cached data offline |
| TV experience | Dedicated TV-only editions with `LEANBACK_LAUNCHER` + `HOME` activity, D-pad focus, TV banner | Not a TV OS, ROM or firmware; Android TV and its apps stay underneath |

So the honest description is: **NITRO is a glass-led launcher, app suite and PC companion.** "OS" is the product and design name (one consistent experience across devices), not a claim that NITRO is a standalone operating system. A true NITRO OS would need its own system image (for example an AOSP-based ROM or a Linux distribution) with kernel, drivers, updates and security maintenance — a separate, much larger programme that is not in any APK here. The TV edition called **NITRO TV OS Experience** is an OS-*style shell preview* that runs as an app on Android TV; see the [TV guide](TV_INSTALL_DEBLOAT_GUIDE.md).

---

## 2. Which download goes where

| Your device | File | Notes |
|---|---|---|
| Android phone or tablet | `NITRO-Mobile-0.3.1-remaster-release.apk` | Full remaster. Also detects televisions and opens NITRO TV automatically. |
| Android TV, Google TV, TV box | `NITRO-TV-Launcher-0.3.1-release.apk` | Everyday TV launcher. No phone/dialer code or permissions. |
| Android TV, Google TV, TV box | `NITRO-TV-OS-Experience-0.3.1-preview.apk` | Immersive OS-style shell preview with one-time welcome. Still an app on Android TV. |
| Windows / macOS / Linux PC | — | **No PC download yet.** See section 7. |

You can also run the local download center: from `repo/`, `node site/server.cjs`, then open `http://127.0.0.1:8791`. It lists the files, computes their SHA-256 from disk and serves them as attachments.

All three APKs share `dev.nitroos` and the same signing key, so installing one edition replaces the other NITRO edition already on that device. Saved NITRO preferences are kept.

---

## 3. What is new in 0.3.1

- **Fixed the instant close reported on 0.3.0.** `applyBarIcons()` read `window.insetsController` before the window had a decor view; on Android 11+ the framework dereferenced a null decor and crashed every screen during `onCreate()`. It now touches `window.decorView` first. Details and evidence are in the [0.3.1 release notes](NITRO_0_3_1_RELEASE_NOTES.md).
- **Three separately built editions** (`mobile`, `tvlauncher`, `tvos`) with their own app labels, manifests and `BuildConfig.EDITION`. TV builds remove phone/dialer components and the `CALL_PHONE` permission, and require Leanback.
- **NITRO TV OS Experience preview** adds a one-time welcome overlay and immersive system-bar hiding after dismissal; Settings is edition-aware and shows a TV library section instead of phone widgets.
- **Startup tests that actually render each screen** (Robolectric API 35) now run on every edition, so a startup crash like 0.3.0's is caught without a device.
- **Download center** in `site/`: per-platform cards, live checksums, guides viewer and an interactive browser preview.

Phone/tablet features from 0.3.0 are unchanged: glass Home, Dynamic Island-style capsule (clock, weather, battery, timer, quick jumps), Magic Portal, native Kotlin motion engine, six colour families, widgets and dialer. Flutter is still not used — the animation system is native Kotlin.

---

## 4. Phone and tablet installation (NITRO Mobile)

**File:** `NITRO-Mobile-0.3.1-remaster-release.apk` (Downloads folder and `C:\Users\gameh\nitro-work\deliverables\`)

1. **Uninstall any older NITRO build signed with a different key** (for example an earlier debug APK or a CI build). Android refuses to update an app when signatures differ (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` / "App not installed"). Updating from 0.2.1 or 0.3.0 release builds does **not** need an uninstall.
2. Copy the APK to the phone or tablet (USB, cloud drive, or `adb install -r NITRO-Mobile-0.3.1-remaster-release.apk`).
3. Open it with the device's Files app. If prompted, allow **Install unknown apps** for that Files app.
4. Tap **Install**. The APK is release-signed (not debuggable) and runs on Android 8.0+.
5. Open **Nitro OS**. On first run choose light/dark/system, colour family, icon style and layout.
6. To use it as the home screen: **Settings → Apps → Default apps → Home app → Nitro OS**, or press Home and pick NITRO. You can switch back at any time.
7. Optional extras:
   - **Phone role / dialer:** prompted inside NITRO or in Android Settings → Default apps → Phone app. Grant Phone permission only if you want NITRO to place calls.
   - **Do Not Disturb tile:** NITRO sends you to Notification access; enable it there, then return. Without it the tile opens the settings screen instead of pretending to toggle.
   - **Flashlight:** works only on devices with a camera flash.
   - **Weather:** open the capsule or the weather card and pick a city. No location permission is ever requested.

**Permissions declared (mobile):** `INTERNET` (weather only) and `CALL_PHONE`. Telephony is declared as an optional feature, so Wi-Fi-only tablets can install NITRO too. No location, storage, contacts or SMS permissions are requested.

**If NITRO closes immediately:** capture the crash log and share it — `adb logcat -d -b crash > nitro-crash.txt` (enable Developer options → USB debugging first, install, reproduce, run the command). 0.3.1 fixes the 0.3.0 crash; a new log is the fastest way to find anything else.

---

## 5. Android TV / Google TV / TV box installation

Minimum Android 8.0 (API 26), landscape, D-pad remote. The full walkthrough — including making NITRO the Home app, the remote map, safe debloating and moving on from LG webOS — is in the [TV Install, Debloat & webOS Guide](TV_INSTALL_DEBLOAT_GUIDE.md). The short version:

1. Pick one TV file:
   - `NITRO-TV-Launcher-0.3.1-release.apk` for everyday use, or
   - `NITRO-TV-OS-Experience-0.3.1-preview.apk` for the immersive OS-style shell preview.
2. Put it on the TV with **Downloader** (enter the short link), **Send files to TV**, a USB stick, or `adb connect <tv-ip>:5555` then `adb install -r <file>`.
3. Open it once from the TV's app list.
4. Make it Home: accept the Home prompt when Android TV asks, choose it in Android TV Settings → Apps → Default apps → Home app, or from ADB:
   ```
   adb shell cmd package set-home-activity dev.nitroos/.NitroTvActivity
   ```
   To go back, pick the stock launcher in Settings, or run `adb shell cmd package set-home-activity <stock-launcher-component>`.
5. **TV OS preview only:** read the one-time welcome and press **OK** on **Start exploring** (or Back). The preview then hides the system bars where Android TV allows it.

**Remote controls**

| Screen | Remote |
|---|---|
| Anywhere | D-pad moves focus; focused tiles scale up, lift and nudge the glow |
| Apps row | Left/Right scrolls through installed TV apps; **OK** launches the app |
| Quick controls | Down from the apps row; Left/Right across Flashlight, DND, Wi-Fi, Bluetooth, Battery, Network; **OK** runs the real action |
| Dock | **OK** on Apps jumps focus to the app row; Weather refreshes or opens the city picker; Controls jumps to quick controls; Browser opens the default browser (error toast if none); Settings opens NITRO Settings |
| Back | On TV OS preview the first Back dismisses the welcome; as Home, Back does not exit the launcher; launched as a normal app, Back returns to Android TV |

**TV limitations to know**

- Android TV boxes rarely have a flashlight; the Flashlight tile reports "No flash".
- Wi-Fi, Bluetooth, Battery and Network tiles open Android TV's own settings surfaces rather than toggling directly.
- DND requires granting notification access first; the tile opens that screen and explains what to do.
- Phone-only pieces (dialer, Dynamic Island gestures, PIN patterns) are not part of the TV editions.
- TV builds have **not** been run on physical TV hardware yet; focus order is implemented with explicit next-focus links and covered by Robolectric rendering, but real-remote behaviour still needs verification.

---

## 6. Updating, switching editions and going back

- **Update in place:** install the newer APK of the same edition; signatures and package match.
- **Switch editions:** install the other NITRO APK over the current one. Phone edition → TV edition on a TV box replaces the phone app; TV Launcher ↔ TV OS preview replaces the shell. Preferences are kept.
- **Uninstall:** Android Settings → Apps → NITRO → Uninstall. If NITRO was the Home app, Android falls back to the stock launcher.

---

## 7. PC (Windows / macOS / Linux) — not available yet

The NITRO PC glass UI exists as Tauri 2 + TypeScript/Vite source under `desktop/`, with a Rust host layer. **There is no PC installer or executable to download yet.**

Current blocker: compiling the Rust/Tauri host fails on this build machine — `rustc` crashes with `STATUS_ACCESS_VIOLATION` while building `tauri-build` 2.8.1, and no MSVC linker is installed (only the GNU toolchain). Until a PC build compiles and is verified, no PC file or SHA-256 is published. Do not treat the web preview or an unverified installer as the PC app.

When a PC build works, the intended experience is a glass desktop launcher over Windows/macOS/Linux (not remote screen capture of a phone): app discovery and launching, home widgets, quick links to real OS settings, and clear labels wherever the host OS does not allow a control.

---

## 8. Building from source

**Android** (from `repo/`, after loading `nitro-work\env.ps1`):

```powershell
$env:GRADLE_OPTS='-Dorg.gradle.jvmargs=-Xmx1024m -Dkotlin.daemon.jvm.options=-Xmx512m'
gradle testMobileDebugUnitTest testTvlauncherDebugUnitTest testTvosDebugUnitTest --no-daemon --console=plain
gradle assembleMobileRelease assembleTvlauncherRelease assembleTvosRelease --no-daemon --console=plain
```

Release signing reads `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD` from the environment. Outputs: `app/build/outputs/apk/mobile/release/`, `app/build/outputs/apk/tvlauncher/release/`, `app/build/outputs/apk/tvos/release/`.

Offline Robolectric runs: set `NITRO_ROBOLECTRIC_DEPS` to a folder containing `android-all-instrumented-15-robolectric-13954326-i7.jar`.

**Download center:** `node site/server.cjs` (zero dependencies), then `http://127.0.0.1:8791`.

**PC** (once the Tauri build-script issue is fixed): `npm install` in `desktop/`, then `npm run tauri build` with a working Rust toolchain and linker.

---

## 9. Verification record for 0.3.1

Verified on the build machine on 2026-12-28:

| Check | Result |
|---|---|
| Mobile APK | `NITRO-Mobile-0.3.1-remaster-release.apk` — 830,449 bytes |
| Mobile SHA-256 | `6D2D5907EE7C96B17754815AE3BD04FAA0F10219F2A975874E59302902F01D47` |
| TV Launcher APK | `NITRO-TV-Launcher-0.3.1-release.apk` — 830,013 bytes |
| TV Launcher SHA-256 | `36355EA79502FBDD8626A2B848528ED2CFE614F3C4AA7E3B6A41100E9BCD795C` |
| TV OS Experience preview APK | `NITRO-TV-OS-Experience-0.3.1-preview.apk` — 830,021 bytes |
| TV OS preview SHA-256 | `D2D011112BDB04ED36DDBC3D90887A4F31D27FA52828C96825E913F2EF5DB36A` |
| Package | `dev.nitroos`, versionCode `5`; version names `0.3.1-remaster`, `0.3.1-remaster-tvlauncher`, `0.3.1-remaster-tv-os-preview`; minSdk 26, targetSdk 35 |
| Signing | APK Signature Scheme v2 verified on all three; signer `CN=NITRO OS, OU=Release, O=NITRO, L=Lagos, C=NG`, certificate SHA-256 `0e7a8b29a8bd55e1cd73aa936a0f99f119454d7eea9f974a9c30ebf33e39b5a8` (same key as 0.2.1 and 0.3.0); `zipalign -c -p 4` passed; not debuggable |
| Mobile manifest | `INTERNET` + `CALL_PHONE`; `telephony`, `touchscreen`, `leanback` all `uses-feature-not-required`; launcher `MainActivity`, Home `NitroHomeActivity`, TV entry `NitroTvActivity` (Leanback) |
| TV manifests | No `CALL_PHONE`; no `MainActivity`, `NitroHomeActivity`, `NitroDialerActivity`, `NitroCallActivity` or `NitroInCallService`; `NitroTvActivity` has `HOME` + `DEFAULT` + `LEANBACK_LAUNCHER`; `leanback` required; labels "NITRO TV Launcher" / "NITRO TV OS Preview" |
| Unit tests, mobile | 53 / 53 passed, 0 failed, 1 skipped (54 total; `TvStartupRenderTest` is TV-only) |
| Unit tests, TV Launcher | 48 / 48 passed, 0 failed, 0 skipped |
| Unit tests, TV OS preview | 48 / 48 passed, 0 failed, 0 skipped |
| Startup rendering (Robolectric API 35) | All entry screens of all three editions inflate and lay out without crashing; fixes the `NullPointerException` that failed 6/6 before the `NitroUi.kt` fix |
| Physical device install | **Not verified** — no phone, tablet or TV was attached (`adb devices` empty) |
| TV focus / remote behaviour | **Not verified on hardware** |
| PC build | **Not available** — `tauri-build` 2.8.1 crashes with `STATUS_ACCESS_VIOLATION`; no MSVC linker |

Previous baseline: 0.3.0-remaster (`2265C1391406053534FC2F405EB0CE5C5979F0F213AE0E17EC425D1C70A2EF54`, 826,841 bytes) shipped the glass UI and TV screen but closed immediately on Android 11+ before the shared `applyBarIcons()` fix.

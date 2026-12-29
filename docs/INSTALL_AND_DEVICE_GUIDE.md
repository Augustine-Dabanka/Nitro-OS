# NITRO 0.4.0 "Smart Home" — Install & Device Guide

**Version:** 0.4.0 (versionCode 6) — three Android editions: `0.4.0-remaster` (mobile), `0.4.0-remaster-tvlauncher`, `0.4.0-remaster-tv-os-preview` — plus NITRO PC `0.4.0` (`NITRO-PC-0.4.0-windows-x64.msi`, Windows x64, unsigned)
**Package:** `dev.nitroos` (all editions) · **Minimum Android version:** Android 8.0 (API 26) · target Android 15 (API 35)
**Build status:** release-signed APKs compiled locally on 2026-12-28; unit + Robolectric API 35 startup tests pass on the mobile, TV Launcher and TV OS preview editions; **not yet installed on a physical phone, tablet or TV** because no Android device was attached to the build machine. The Windows PC MSI was built by GitHub Actions CI on 2026-12-29 and smoke-launched for 10 seconds from its extracted files; the full MSI wizard was not completed on a clean machine. 0.4.0 is a verified build in the sense of tests, signatures, alignment, hashes and that smoke launch — not physical-device or clean-machine testing.

---

## 1. What is NITRO?

### NITRO is a launcher and device-experience app suite — not an operating system

NITRO is an Android application (`dev.nitroos`) that runs **on top of Android**, plus a Windows PC companion (`desktop/`, Tauri 2, unsigned x64 MSI) and an experimental Linux distribution scaffold (`os/linux/`, no ISO yet). No APK contains a kernel, bootloader, drivers, system services or a ROM image. Installing an APK does not erase, replace or boot over Android, and NITRO PC runs on top of Windows rather than replacing it.

On Android, NITRO uses the same public app APIs as any other launcher:

| What NITRO does | How it is real | What it cannot do |
|---|---|---|
| Smart Home (wallpaper-first hero, 4-column grid, Search pill, dock) | Android `HOME` intent category; wallpaper read through `WallpaperManager` | Cannot replace the kernel, system UI or OEM services; cannot set a new wallpaper itself (opens Android's wallpaper picker) |
| Classic Home widgets + Dynamic Island-style capsule | Same `HOME` role, Android `AlarmManager` for the next alarm, Open-Meteo for weather | Weather needs internet; alarm display needs an alarm app that publishes next-alarm info |
| App library, search, categories, pinned/hidden apps | `PackageManager` app queries and normal `startActivity` | Cannot uninstall or force-stop other apps silently |
| Calls and dialer screen | Optional `ROLE_DIALER` + `InCallService`; `CALL_PHONE` only after the user grants Phone permission (mobile edition only) | Without the Phone role/permission it cannot place calls; no telephony on tablets/TV boxes |
| Control centre: large Wi-Fi / Bluetooth cards, 8 round toggles | Wi-Fi, Bluetooth, Battery, Network, Alarm and Wallpaper open Android's own surfaces; Flashlight uses `CameraManager` torch; DND uses `NotificationManager` after access is granted | Third-party apps cannot silently toggle Wi-Fi/Bluetooth on modern Android; no public API for a power menu, screenshot or Smart View — none of those are faked |
| Brightness slider | `Settings.System` after the user grants "Modify system settings" | Without that access the slider is locked and explains how to grant it |
| Media-volume slider | `AudioManager` media stream | On TVs and some devices volume is fixed/device-controlled; the slider then reads "Fixed" and disables itself |
| Direct update centre | `Settings → Updates & security`; reads `update/manifest.json` over HTTPS, downloads this edition's APK, verifies SHA-256, opens Android's package installer | Updates NITRO only. It **cannot** install Android OS security patches or OEM firmware — those still come from your device maker |
| TV experience | Dedicated TV-only editions with `LEANBACK_LAUNCHER` + `HOME` activity, D-pad focus, TV banner | Not a TV OS, ROM or firmware; Android TV and its apps stay underneath |

So the honest description is: **NITRO is a glass-led launcher and app suite for Android and Android TV, with a Windows PC companion that runs on top of Windows.** "OS" is the product and design name (one consistent experience across devices), not a claim that NITRO is a standalone operating system. See [PC & NITRO Linux status](NITRO_LINUX_AND_PC_OS.md) for what exists on PC and for the experimental Linux scaffold. The TV edition called **NITRO TV OS Experience** is an OS-*style shell preview* that runs as an app on Android TV; see the [TV guide](TV_INSTALL_DEBLOAT_GUIDE.md).

---

## 2. Which download goes where

| Your device | File | Notes |
|---|---|---|
| Android phone or tablet | `NITRO-Mobile-0.4.0-remaster-release.apk` | Full remaster with Smart Home, control centre and update centre. Also detects televisions and opens NITRO TV automatically. |
| Android TV, Google TV, TV box | `NITRO-TV-Launcher-0.4.0-release.apk` | Everyday TV launcher. No phone/dialer code or permissions. |
| Android TV, Google TV, TV box | `NITRO-TV-OS-Experience-0.4.0-preview.apk` | Immersive OS-style shell preview with one-time welcome. Still an app on Android TV. |
| Windows 10/11 x64 PC | `NITRO-PC-0.4.0-windows-x64.msi` | **PC companion 0.4.0 — unsigned, CI-built MSI.** Runs on top of Windows; see [PC & NITRO Linux status](NITRO_LINUX_AND_PC_OS.md) and [section 7](#7-pc-companion-windows-x64-and-nitro-linux--what-is-available). |
| macOS / Linux PC companion | — | **No macOS/Linux PC bundle yet.** Source is in `desktop/`; see [PC & NITRO Linux status](NITRO_LINUX_AND_PC_OS.md). |
| Bare-metal x86-64 PC | — | **No NITRO Linux ISO yet.** Arch + archiso + Calamares scaffold only; see `os/linux/README.md`. |

You can also run the local download center: from `repo/`, `node site/server.cjs`, then open `http://127.0.0.1:8791`. It lists the files, computes their SHA-256 from disk and serves them as attachments.

All three APKs share `dev.nitroos`, versionCode 6 and the same signing key, so installing one edition replaces the other NITRO edition already on that device. Saved NITRO preferences are kept.

**No app stores:** NITRO is distributed by direct download only — there are no Play Store, App Store, Galaxy Store, Amazon or TV store listings.

---

## 3. What is new in 0.4.0

- **Smart Home is the new default home style.** It keeps your wallpaper crisp (with a lighter scrim) instead of blurring everything, and replaces the stack of separate cards with one hero: large clock, date, live weather and your **next alarm** from `AlarmManager.getNextAlarmClock()`. Below it: a 4-column app grid (suggested starter apps until you pin your own; long-press any icon for actions) and a **Smart search** pill that opens the library and its category-aware search.
- **Classic Home is still there.** Settings → Home & app library → Home screen style switches between **Smart** and **Classic** (separate glass clock, weather and controls widgets plus a pinned row). The choice is saved and takes effect immediately.
- **Metropolis typeface bundled.** Four weights (Light, Regular, Medium, SemiBold) of the public-domain Metropolis geometric sans are bundled in the APK (`third_party/Metropolis/UNLICENSE.txt`). Pick **Metropolis** or **System** in Settings → Home & app library → Typeface. Applies across NITRO's own screens; system font stays the default.
- **Glass icon style.** Settings → Home & app library → App icon style now offers **Adaptive**, **Circular** and **Glass** (frosted rounded mask behind each app's own icon). NITRO never redraws third-party app logos.
- **Control centre rebuilt.** Live clock/date header, large Wi-Fi and Bluetooth cards, **eight round quick toggles** (Flashlight, Do Not Disturb, Battery, Network, Alarm, Wallpaper, Edit widgets, Settings), a real **brightness** slider and a real **media-volume** slider. Every control calls a real Android API or opens the Android surface that owns that setting; TV builds report "Fixed" volume honestly when the device controls it.
- **Transitions and motion across the app.** Shared rise-and-fade window transitions for screens (used by Home, Library, Settings, weather picker, dialer), staggered card/tile/list entrances, springy press feedback in the control centre and picker sheets. Animations go through standard Android animators, so the system "Remove animations" accessibility setting is respected. Changing the wallpaper triggers a Home refresh the moment you come back.
- **Change wallpaper from Settings** opens Android's own wallpaper picker.
- **In-app update centre (direct channel).** Settings → **Updates & security** shows the installed version, checks the signed `update/manifest.json` for this edition, downloads the APK over HTTPS with progress, computes SHA-256 while streaming, refuses any mismatch and hands the verified file to Android's package installer through NITRO's own read-only content provider. Requires the one-time "Install unknown apps" permission on Android 8+.
- **A UI copy bug fixed:** the app library search now also matches category names (e.g. typing "media" or "games"), which the Smart search pill advertises.
- **PC companion, built by CI:** the Tauri 2 desktop app in `desktop/` (glass UI, Files workspace, Start Menu app launch, launch at login, 106 vitest tests) now ships as a Windows x64 MSI, `NITRO-PC-0.4.0-windows-x64.msi`. It is **unsigned** (SmartScreen may warn) and runs **on top of Windows** — not a replacement OS. A new `os/linux/` scaffold (Arch + archiso + Calamares + Openbox/Chromium live session) documents how a NITRO Linux image could be built, but **no ISO has been built or booted**.

Phone/tablet features from 0.3.x remain: Dynamic Island-style capsule, Magic Portal, native Kotlin motion engine, six colour families, widgets and widget editor, dialer, weather city picker. Flutter is still not used — the animation system is native Kotlin.

---

## 4. Phone and tablet installation (NITRO Mobile)

**File:** `NITRO-Mobile-0.4.0-remaster-release.apk` (Downloads folder and `C:\Users\gameh\nitro-work\deliverables\`)

1. **Uninstall any older NITRO build signed with a different key** (for example an earlier debug APK or a CI build). Android refuses to update an app when signatures differ (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` / "App not installed"). Updating from 0.2.1, 0.3.0 or 0.3.1 release builds does **not** need an uninstall.
2. Copy the APK to the phone or tablet (USB, cloud drive, or `adb install -r NITRO-Mobile-0.4.0-remaster-release.apk`).
3. Open it with the device's Files app. If prompted, allow **Install unknown apps** for that Files app.
4. Tap **Install**. The APK is release-signed (not debuggable) and runs on Android 8.0+.
5. Open **Nitro OS**. On first run choose theme, layout, icon style (Adaptive / Circular / Glass) and optional live weather city, then finish setup.
6. To use it as the home screen: **Settings → Apps → Default apps → Home app → Nitro OS**, or press Home and pick NITRO. You can switch back at any time.
7. After setup you land on **Smart Home**. Useful places:
   - **Settings → Home & app library:** switch Smart ↔ Classic, choose System or Metropolis typeface, pick the icon style, change the grid density, open the wallpaper picker, restore hidden apps.
   - **App library (Smart search pill):** search apps, packages or categories; long-press an app to pin/unpin, hide or open app info.
   - **Control centre (top-right home button):** Wi-Fi, Bluetooth, battery, network, alarm and wallpaper cards/toggles open the matching system surface; Flashlight and Do Not Disturb act directly when the device supports them and permission is granted; brightness and media volume slide for real.
8. Optional extras:
   - **Phone role / dialer:** prompted inside NITRO or in Android Settings → Default apps → Phone app. Grant Phone permission only if you want NITRO to place calls.
   - **Do Not Disturb toggle:** NITRO sends you to Notification access; enable it there, then return. Without it the toggle explains and opens the settings screen instead of pretending to toggle.
   - **Brightness slider:** tap it once to grant "Modify system settings"; until then it reads "Locked".
   - **Flashlight:** works only on devices with a camera flash.
   - **Weather:** tap the weather block in the Smart Home hero (or the Classic weather widget) and pick a city. No location permission is ever requested.

**Permissions declared (mobile):** `INTERNET` (weather and update checks/downloads), `CALL_PHONE` (optional dialer) and `REQUEST_INSTALL_PACKAGES` (so Android's package installer can accept a downloaded NITRO update after you allow "Install unknown apps"). Telephony is declared as an optional feature, so Wi-Fi-only tablets can install NITRO too. No location, storage, contacts or SMS permissions are requested. `NitroUpdateProvider` is private to the app (`dev.nitroos.updates`, not exported) and only exposes the verified update APK to the system installer via a one-time URI grant.

**If NITRO closes immediately:** capture the crash log and share it — `adb logcat -d -b crash > nitro-crash.txt` (enable Developer options → USB debugging first, install, reproduce, run the command).

---

## 5. Android TV / Google TV / TV box installation

Minimum Android 8.0 (API 26), landscape, D-pad remote. The full walkthrough — including making NITRO the Home app, the remote map, safe debloating and moving on from LG webOS — is in the [TV Install, Debloat & webOS Guide](TV_INSTALL_DEBLOAT_GUIDE.md). The short version:

1. Pick one TV file:
   - `NITRO-TV-Launcher-0.4.0-release.apk` for everyday use, or
   - `NITRO-TV-OS-Experience-0.4.0-preview.apk` for the immersive OS-style shell preview.
2. Put it on the TV with **Downloader** (enter the short link), **Send files to TV**, a USB stick, or `adb connect <tv-ip>:5555` then `adb install -r <file>`.
3. Open it once from the TV's app list.
4. Make it Home: accept the Home prompt when Android TV asks, choose it in Android TV Settings → Apps → Default apps → Home app, or from ADB:
   ```
   adb shell cmd package set-home-activity dev.nitroos/.NitroTvActivity
   ```
   To go back, pick the stock launcher in Settings, or run `adb shell cmd package set-home-activity <stock-launcher-component>`.
5. **TV OS preview only:** read the one-time welcome and press **OK** on **Start exploring** (or Back). The preview then hides the system bars where Android TV allows it.
6. **Updates on TV:** open **Settings → Updates & security** and run *Check for updates*. If Android blocks the in-app installer on your TV box, install the new APK with Downloader or ADB instead (same package, same key — it updates in place).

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
- The media-volume slider usually reads "Fixed" on TV because the remote/HDMI device owns volume; this is shown honestly instead of pretending to change it.
- The in-app update centre on TV uses Android's package installer; some TV boxes restrict unknown-source installs. Downloader or `adb install -r` always work.
- Phone-only pieces (dialer, Dynamic Island gestures, PIN patterns) are not part of the TV editions.
- TV builds have **not** been run on physical TV hardware yet; focus order is implemented with explicit next-focus links and covered by Robolectric rendering, but real-remote behaviour still needs verification.

---

## 6. Updating, switching editions and going back

- **In-app direct update (new in 0.4.0):** open **Settings → Updates & security**.
  1. **Check for updates** fetches `https://raw.githubusercontent.com/Augustine-Dabanka/Nitro-OS/main/update/manifest.json` (the channel lives on the repository's `main` branch) and compares the versionCode for this exact edition (`mobile`, `tvlauncher` or `tvos`).
  2. If a newer versionCode exists, NITRO shows the version, notes, size, the first 16 characters of its SHA-256 and a **Download & verify** button.
  3. The APK streams from the GitHub release URL over HTTPS into the app cache; SHA-256 is computed during download and the file is discarded if the digest or size does not match. Progress is shown in the status box.
  4. **Install update** hands the verified file to Android's own package installer via `dev.nitroos.updates`. The first time, Android asks you to allow **Install unknown apps → NITRO** (NITRO opens that exact settings page and explains it). Confirm the install in the system dialog.
  5. If GitHub is unreachable from your network, or the manifest is not published yet, the card explains the error and offers **Open download page** to fetch the APK manually in a browser.
  - **What it updates:** the NITRO app (and NITRO's own security hardening) only.
  - **What it never updates:** Android itself, the kernel, vendor partitions, firmware or your device maker's monthly security patches. Those still arrive through your phone or TV maker's system update mechanism.
  - The app checks whenever you tap *Check for updates*; no background service or silent install runs.
- **Manual update in place:** install the newer APK of the same edition; signatures and package match.
- **Switch editions:** install the other NITRO APK over the current one. Phone edition → TV edition on a TV box replaces the phone app; TV Launcher ↔ TV OS preview replaces the shell. Preferences are kept.
- **Uninstall:** Android Settings → Apps → NITRO → Uninstall. If NITRO was the Home app, Android falls back to the stock launcher.

---

## 7. PC companion (Windows x64) and NITRO Linux — what is available

**PC companion — Windows 10/11 x64, available as an unsigned MSI:** `NITRO-PC-0.4.0-windows-x64.msi` — **2,977,792 bytes**, SHA-256 `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1`. It is a Tauri 2 + Rust + TypeScript/Vite glass launcher built from `desktop/`, with a Home surface, app library, Files workspace limited to your home folder, onboarding, settings, and real Windows host bridges (Start Menu app discovery and launch, HKCU Run launch at login, allowlisted Windows Settings links). The MSI was built by GitHub Actions CI (`NITRO Desktop CI`, `windows-latest`, MSVC) and downloaded from the CI artifact.

1. Download the MSI and compare its SHA-256 with the hash above (PowerShell: `Get-FileHash .\NITRO-PC-0.4.0-windows-x64.msi -Algorithm SHA256`).
2. Run the MSI. **It is not code-signed** (no certificate; `Get-AuthenticodeSignature` = `NotSigned`), so Windows SmartScreen may warn — choose **More info → Run anyway** only if the hash matches.
3. Windows 11 includes Microsoft Edge WebView2; on Windows 10 the installer can fetch the WebView2 Evergreen runtime if it is missing (needs internet).
4. Launch **NITRO PC** from the Start menu and finish onboarding. The weather card needs internet and a chosen city.

**What was verified:** the downloaded release MSI matches the hash and size; MSI property table reads `ProductName=NITRO PC`, `ProductVersion=0.4.0`, `ALLUSERS=1`; `msiexec /a` administrative extraction succeeded and unpacked `nitro-desktop.exe` (8,642,048 bytes, FileVersion/ProductVersion `0.4.0`); a 10-second smoke launch of that extracted `.exe` on the release machine opened a window titled "NITRO PC", started WebView2 processes and stayed running with no crash event. **What was not verified:** the full MSI wizard (shortcuts, uninstall entry, WebView2 bootstrapper) was not completed on a clean machine, and there is no PC in-app updater yet. Only Windows x64 is built — **no macOS or Linux PC bundle is published**.

**NITRO PC is a companion, not an OS:** it runs on top of Windows, does not replace `explorer.exe` or the Windows shell, and does not deliver Windows security patches.

**NITRO Linux (bare-metal PC):** 0.4.0 adds an experimental scaffold in `os/linux/` — an Arch Linux + `archiso` overlay with an Openbox/Chromium live session that opens a static NITRO glass start page, a Calamares installer **template** and a `build-iso.sh` script that can only run on an Arch Linux host. **No ISO has been built, booted or verified**, and it cannot run Windows `.exe` software out of the box. It is not a Windows replacement yet.

Read the full, honest status and roadmap in [PC & NITRO Linux status](NITRO_LINUX_AND_PC_OS.md).

---

## 8. Building from source

**Android** (from `repo/`, after loading `nitro-work\env.ps1`):

```powershell
$env:GRADLE_OPTS='-Dorg.gradle.jvmargs=-Xmx1024m -Dkotlin.daemon.jvm.options=-Xmx512m'
$env:NITRO_ROBOLECTRIC_DEPS='C:\Users\gameh\nitro-work\tools\robolectric-deps'
gradle testMobileDebugUnitTest testTvlauncherDebugUnitTest testTvosDebugUnitTest --no-daemon --console=plain
gradle assembleMobileRelease assembleTvlauncherRelease assembleTvosRelease --no-daemon --console=plain
```

Release signing reads `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, `VERSION_CODE` and `VERSION_NAME` from the environment. Outputs: `app/build/outputs/apk/mobile/release/`, `app/build/outputs/apk/tvlauncher/release/`, `app/build/outputs/apk/tvos/release/`. Without the keystore variables the release variant is unsigned and is not distributable.

**Download center:** `node site/server.cjs` (zero dependencies), then `http://127.0.0.1:8791`.

**PC:** CI builds the Windows MSI through [`.github/workflows/desktop.yml`](../.github/workflows/desktop.yml) (`workflow_dispatch`, `windows-latest` + MSVC, then `tauri-apps/tauri-action@v0` with `--bundles msi`). Locally, with a working Rust + MSVC linker: `npm install` in `desktop/`, then `npm run tauri build -- --bundles msi`. The release machine's GNU `rustc` crashes inside Tauri's build script, so CI is the supported path here.

**NITRO Linux** (on Arch Linux, as root): `pacman -S archiso calamares`, then `cd os/linux && ./build-iso.sh`. Unverified — see `os/linux/README.md`.

---

## 9. Verification record for 0.4.0

Verified on the build machine on 2026-12-28:

| Check | Result |
|---|---|
| Mobile APK | `NITRO-Mobile-0.4.0-remaster-release.apk` — 1,041,321 bytes |
| Mobile SHA-256 | `AAEE2FB827FCD4CC17DEF24FEF765D0BA83D1D634FE92934D71F956CA1C3F33D` |
| TV Launcher APK | `NITRO-TV-Launcher-0.4.0-release.apk` — 1,040,761 bytes |
| TV Launcher SHA-256 | `F6A011A7C3A0FBE759E277031AD7A73237EDD2C56B0B777CD556806585C37F0B` |
| TV OS Experience preview APK | `NITRO-TV-OS-Experience-0.4.0-preview.apk` — 1,040,801 bytes |
| TV OS preview SHA-256 | `3392CF78C4A58E708CE11C2660E544AD766787491F81674C4C2AF22C5E2DBDA1` |
| Package | `dev.nitroos`, versionCode `6`; version names `0.4.0-remaster`, `0.4.0-remaster-tvlauncher`, `0.4.0-remaster-tv-os-preview`; minSdk 26, targetSdk 35 |
| Signing | APK Signature Scheme v2 verified on all three; signer `CN=NITRO OS, OU=Release, O=NITRO, L=Lagos, C=NG`, certificate SHA-256 `0e7a8b29a8bd55e1cd73aa936a0f99f119454d7eea9f974a9c30ebf33e39b5a8` (same key as 0.2.1, 0.3.0 and 0.3.1); `zipalign -c -p 4` passed; not debuggable |
| Mobile manifest | `INTERNET`, `CALL_PHONE`, `REQUEST_INSTALL_PACKAGES`; `NitroUpdateProvider` (`dev.nitroos.updates`, exported=false, grantUriPermissions=true); telephony/touchscreen/leanback not required; launcher `MainActivity`, Home `NitroHomeActivity`, TV entry `NitroTvActivity` |
| TV manifests | No `CALL_PHONE`; no phone/dialer components; `NitroTvActivity` has `HOME` + `DEFAULT` + `LEANBACK_LAUNCHER`; `leanback` required; labels "NITRO TV Launcher" / "NITRO TV OS Preview"; update provider present |
| Unit tests, mobile | 64 passed, 1 TV-only test skipped (65 total), 0 failed |
| Unit tests, TV Launcher | 57 passed, 0 skipped, 0 failed |
| Unit tests, TV OS preview | 57 passed, 0 skipped, 0 failed |
| New 0.4.0 tests | Smart/Classic home, Glass icons and Metropolis render in Robolectric; manifest parser rejects unknown edition, HTTP URLs and bad hashes; version comparison only offers newer versionCodes; SHA-256 verification detects tampering; published `update/manifest.json` validates for all three editions and keeps PC/Linux blocks link-free |
| Update manifest | `update/manifest.json` published on `main`; entry per Android edition with versionCode 6, HTTPS release URL, SHA-256 and size; PC and Linux exist only as honest status blocks with no download URL |
| Physical device install | **Not verified** — no phone, tablet or TV was attached (`adb devices` empty) |
| In-app update on hardware | **Not verified on a device** — parser, version check and hash verification are unit-tested; the full download → installer handoff needs a real phone/TV |
| TV focus / remote behaviour | **Not verified on hardware** |
| PC build | **Not available** — `tauri-build` 2.8.1 crashes with `STATUS_ACCESS_VIOLATION`; no MSVC linker; `desktop` web build only |
| NITRO Linux ISO | **Not built / not booted** — scaffold files only (`os/linux/`) |

Previous releases: 0.3.1 (versionCode 5) fixed the 0.3.0 instant close and added the TV-only editions; see [0.3.1 release notes](NITRO_0_3_1_RELEASE_NOTES.md) and [0.4.0 release notes](NITRO_0_4_0_RELEASE_NOTES.md).

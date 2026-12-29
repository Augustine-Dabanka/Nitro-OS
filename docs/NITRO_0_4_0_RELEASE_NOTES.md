# NITRO 0.4.0 "Smart Home" — Release Notes

**Release date:** 2026-12-28
**Version:** `0.4.0` (versionCode `6`)
**Editions:** `0.4.0-remaster` (mobile) · `0.4.0-remaster-tvlauncher` · `0.4.0-remaster-tv-os-preview`
**Package:** `dev.nitroos` · **Signing key:** unchanged since 0.2.1 (SHA-256 `0e7a8b29a8bd55e1cd73aa936a0f99f119454d7eea9f974a9c30ebf33e39b5a8`)
**Distribution:** direct downloads only — no Play Store, App Store, Galaxy Store, Amazon Appstore or TV store listings.

---

## Downloads

| Edition | File | Size | SHA-256 |
|---|---|---|---|
| Phone & tablet | `NITRO-Mobile-0.4.0-remaster-release.apk` | 1,041,321 bytes | `AAEE2FB827FCD4CC17DEF24FEF765D0BA83D1D634FE92934D71F956CA1C3F33D` |
| Android TV launcher | `NITRO-TV-Launcher-0.4.0-release.apk` | 1,040,761 bytes | `F6A011A7C3A0FBE759E277031AD7A73237EDD2C56B0B777CD556806585C37F0B` |
| Android TV OS preview | `NITRO-TV-OS-Experience-0.4.0-preview.apk` | 1,040,801 bytes | `3392CF78C4A58E708CE11C2660E544AD766787491F81674C4C2AF22C5E2DBDA1` |
| Windows x64 PC companion (**unsigned**) | `NITRO-PC-0.4.0-windows-x64.msi` | 2,977,792 bytes | `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1` |

macOS and Linux PC bundles are **not published**. The NITRO Linux ISO is scaffold-only and has not been built.

GitHub Release: `https://github.com/Augustine-Dabanka/Nitro-OS/releases/tag/v0.4.0`
Update manifest: `https://raw.githubusercontent.com/Augustine-Dabanka/Nitro-OS/main/update/manifest.json`

---

## Headline changes

### 1. Smart Home is now the default home style

Smart Home rebuilds the phone/tablet home screen around three ideas: **wallpaper first, fewer boxes, real information**.

- **Crisp wallpaper backdrop.** Smart style loads a sharp copy of your current system wallpaper (up to 1440 px on the long edge) with a lighter scrim (58% of the Classic scrim), instead of blurring everything behind glass. Glass cards still sit on top.
- **One hero instead of three cards.** The large clock (72sp, light), date, live weather (temperature, condition, icon, loading state) and your **next alarm** are combined in a single layout. Next alarm comes from `AlarmManager.getNextAlarmClock()`; tapping either the clock or the alarm row opens the system alarm clock (`AlarmClock.ACTION_SHOW_ALARMS`) where one exists. Weather still uses Open-Meteo for a city you choose — no location permission.
- **4-column app grid.** Pinned apps appear in a 4-column grid on Home. Until you pin your own, NITRO suggests up to eight apps (most-launched first from local launch counts, then alphabetical). Long-press any tile for the existing app actions (pin/unpin, hide, app info). Each tile has a springy press scale and a staggered pop-in.
- **Smart search pill.** The Home search pill opens the app library with the search field focused. Library search now matches app names, package names **and category labels** (e.g. "media", "games", "work").
- **Classic style stays.** Settings → Home & app library → Home screen style switches back to **Classic**: separate glass clock / weather / controls widgets, a widget editor and a horizontal pinned row. The preference is saved; Home recreates itself when you return.
- **Wallpaper changes are picked up.** Home tracks `WallpaperManager.getWallpaperId(FLAG_SYSTEM)` in `onResume` and recreates when the wallpaper changes. Settings → Home & app library → **Change wallpaper** opens Android's own wallpaper picker (`ACTION_SET_WALLPAPER`, with live-wallpaper chooser fallback).

### 2. Metropolis typography (bundled, public domain)

- Four weights of **Metropolis** (Light, Regular, Medium, SemiBold) are bundled as Android font resources (`app/src/main/res/font/metropolis_*.ttf`), sourced from `sitapix/metropolis` under the **UNLICENSE** (public domain). The licence text ships in `third_party/Metropolis/UNLICENSE.txt`.
- Settings → Home & app library → **Typeface** offers **System** (default) and **Metropolis**. `NitroFonts` routes all NITRO text helpers (`NitroUi.text`, pill buttons, chips, island page buttons) through the selected family and safely falls back to the platform sans-serif if a font resource cannot load.
- Changing the typeface updates the theme signature and recreates screens with the new typography.

### 3. Glass icon style

- Settings → Home & app library → **App icon style** now offers **Adaptive**, **Circular** and **Glass**.
- Glass puts each app's own icon on a frosted, rounded-square glass mask with a thin highlight stroke and inner padding. NITRO never redraws third-party icons; Adaptive keeps the app's launcher icon untouched.
- The choice applies on Home (Classic pinned row and Smart grid), the app library and app actions.

### 4. Control centre rebuilt

The expandable panel behind the Home controls button is now a proper control centre:

- **Live clock header** (date + time, 12/24h from system setting) that ticks while open.
- **Large Wi-Fi and Bluetooth cards.** On Android 10+ Wi-Fi opens the system Wi-Fi panel via `Settings.Panel`; Bluetooth opens the system panel on Android 13+; older versions open the relevant settings screen. Third-party apps cannot silently toggle radios on modern Android, so NITRO opens the surface that owns the switch.
- **Eight round quick toggles** in two rows of four, each with active-state glass:
  - **Flashlight** — real `CameraManager` torch toggle, reports "Unavailable on this device" when no flash exists.
  - **Do Not Disturb** — real `NotificationManager` DND toggle after notification-access grant; otherwise explains and opens that settings page.
  - **Battery** — opens system battery settings.
  - **Network** — opens system network/wireless settings.
  - **Alarm** — opens the system alarm clock (explains if no alarm app exists).
  - **Wallpaper** — opens the system wallpaper picker (explains if unavailable).
  - **Edit widgets** — opens the NITRO widget editor.
  - **Settings** — opens NITRO Settings.
- **Brightness slider** — real `Settings.System` brightness after "Modify system settings" is granted; locked state explains how to grant it.
- **Media-volume slider** — real `AudioManager` media-stream volume. When the device reports fixed volume (common on TVs), the slider disables itself and reads **"Fixed"** instead of pretending.
- **Entrance motion** — connectivity cards, toggles, sliders stagger in with `NitroMotion.pop` when the panel attaches.
- Deliberately **not** included: power menu, screenshot, Smart View/cast and notification-shade replacement. Android offers no public third-party API for those; rather than fake switches, NITRO leaves them out.

### 5. Transitions and motion across the app

- New shared window animations (`res/anim/nitro_enter.xml`, `nitro_exit.xml`, `nitro_pop_enter.xml`, `nitro_pop_exit.xml`) give screens a rise + fade + subtle scale transition. `NitroBaseActivity.openScreen` / `openScreenForResult` and `finish()` apply them on Android 14+ via `overrideActivityTransition` and on older versions via `overridePendingTransition`.
- Applied to Home → Settings, Library, weather picker, dialer and external links.
- Home top bar, search pill, widget cards and smart-grid tiles enter with staggered `NitroMotion.enter` / `NitroMotion.pop`; the control centre sheet and widget editor already animate with the shared easing vocabulary.
- Because these are standard Android animators/window transitions, the system **Remove animations** accessibility setting is respected automatically.

### 6. In-app update centre (direct APK channel, no store)

Settings → **Updates & security** (shared by phone and TV editions) now checks for NITRO updates directly:

- Shows the installed `BuildConfig.VERSION_NAME` / `VERSION_CODE` and the current edition's product name.
- **Check for updates** fetches `update/manifest.json` over HTTPS (`raw.githubusercontent.com`, `main` branch), parses the `android.<edition>` entry (`mobile`, `tvlauncher` or `tvos`) and only offers an update when its `versionCode` is greater than the installed one.
- **Download & verify** streams the edition's APK from the GitHub Release URL into the app cache, computing SHA-256 while writing. The download is rejected if the server response is non-200, exceeds 80 MB, is shorter than expected or its digest does not match the manifest.
- **Install update** re-verifies SHA-256, then hands the file to Android's package installer through `NitroUpdateProvider` — a private, non-exported `ContentProvider` (`dev.nitroos.updates`) that only serves `.apk` files from the cache `updates/` directory and only via a temporary read grant.
- Android 8+ requires the one-time **Install unknown apps** permission for NITRO. The app declares `REQUEST_INSTALL_PACKAGES`; when the permission is missing it opens `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` for NITRO and explains what to do.
- **Open download page** button opens the GitHub Releases page for manual installs when the network blocks GitHub or the manifest is not yet published.
- **Honest scope:** this updates the NITRO app (and NITRO's own hardening) only. It **cannot and does not** update Android, the kernel, vendor partitions, firmware or OEM security patches. Those stay with the device maker's system updater. The update centre says this in the UI.
- No background update service, no silent installs: every step is user-initiated.

### 7. Fixes and polish

- Library search now matches category labels, matching the Smart search description.
- App icon helper `appIconView` takes an icon-style string instead of a boolean, so Circular and Glass render consistently everywhere (Home, Library, TV app row).
- `NitroTheme.signature` now includes the typeface and home style, so pref changes recreate open screens reliably.
- Fonts and widget/controls code share `NitroFonts`; `NitroIcon` gained ALARM, WALLPAPER and VOLUME glyphs.
- `NitroBackdrop.load(context, dark, crisp)` keeps the blurred copy for tint extraction and glass screens while producing a separate crisp copy for Smart Home.

---

## PC & NITRO Linux — honest status in 0.4.0

- **NITRO PC — Windows x64 MSI (unsigned):** the Tauri 2 + Rust + TypeScript companion in `desktop/` (glass Home, app library, Home-scoped Files workspace, onboarding, settings; Start Menu app discovery/launch, HKCU Run launch at login and allowlisted Windows Settings shortcuts; 106 `vitest` tests) now ships as `NITRO-PC-0.4.0-windows-x64.msi` — 2,977,792 bytes, SHA-256 `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1`. It was built by GitHub Actions CI (`windows-latest`, MSVC, `tauri-action`, from commit `c89e75f`) because the release machine's GNU `rustc` crashes inside Tauri's build script. The installer is **not code-signed**, so SmartScreen may warn. Verified: download matches hash, MSI metadata reads `NITRO PC` `0.4.0`, `msiexec /a` extraction succeeded, and a 10-second smoke launch of the extracted `nitro-desktop.exe` opened a "NITRO PC" window and started WebView2 with no crash. **Not verified:** the full MSI wizard on a clean machine; there is no PC auto-updater yet; macOS/Linux PC bundles are not published. NITRO PC runs on top of Windows and does not replace Windows or deliver Windows updates.
- **NITRO Linux:** new experimental scaffold in `os/linux/` — Arch Linux + `archiso` profile overlay, Openbox + Chromium live session with a static NITRO glass start page, a Calamares installer **template**, and `build-iso.sh` that only runs on an Arch Linux host. **No ISO has been built, booted in a VM or installed on hardware.** It is an Arch remix, cannot run Windows `.exe` apps out of the box, and is not a Windows replacement yet.
- Full status and roadmap: [NITRO_LINUX_AND_PC_OS.md](NITRO_LINUX_AND_PC_OS.md).

---

## Build and test record

| Check | Result |
|---|---|
| Mobile APK | 1,041,321 bytes · SHA-256 `AAEE2FB827FCD4CC17DEF24FEF765D0BA83D1D634FE92934D71F956CA1C3F33D` |
| TV Launcher APK | 1,040,761 bytes · SHA-256 `F6A011A7C3A0FBE759E277031AD7A73237EDD2C56B0B777CD556806585C37F0B` |
| TV OS preview APK | 1,040,801 bytes · SHA-256 `3392CF78C4A58E708CE11C2660E544AD766787491F81674C4C2AF22C5E2DBDA1` |
| Version / SDK | versionCode 6 · minSdk 26 · targetSdk 35 · versionNames `0.4.0-remaster`, `0.4.0-remaster-tvlauncher`, `0.4.0-remaster-tv-os-preview` |
| Signing & alignment | APK Signature Scheme v2 verified on all three (same certificate as 0.2.1–0.3.1) · `zipalign -c -p 4` passed · not debuggable |
| Unit tests, mobile | 64 passed, 1 TV-only test skipped (65 total), 0 failed |
| Unit tests, TV Launcher | 57 passed, 0 skipped, 0 failed |
| Unit tests, TV OS preview | 57 passed, 0 skipped, 0 failed |
| Physical device testing | **Not done** — no phone, tablet or TV attached to the build machine (`adb devices` empty) |
| In-app update end-to-end on hardware | **Not done** — manifest parsing, version comparison, SHA-256 verification and provider path are covered by JVM/Robolectric tests; the real download + installer handoff still needs a device |
| PC Windows MSI | 2,977,792 bytes · SHA-256 `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1` · built by CI on `windows-latest` · **unsigned** (`NotSigned`) |
| PC other checks | desktop `vitest` 106/106 passed · MSI properties `ProductName=NITRO PC`, `ProductVersion=0.4.0` · `msiexec /a` extraction succeeded · extracted `nitro-desktop.exe` smoke-launched for 10 s and opened a window · full MSI wizard on a clean machine **not tested** |
| macOS / Linux PC bundles | **Not published** |
| NITRO Linux ISO | **Not built / not booted** - scaffold files only |

---

## Upgrade notes

- **From any 0.2.1–0.3.1 release build:** install 0.4.0 directly; same package and signing key, preferences kept. The new Smart Home default applies to fresh installs; existing installs have no stored `home_style` yet and will also open in Smart — switch to Classic in Settings if you prefer the old Home layout.
- **From a debug or CI-signed build:** uninstall first (signature mismatch).
- **First in-app update:** after downloading, Android asks you to allow **Install unknown apps** for NITRO. This is Android's requirement for any app that installs an APK; NITRO never installs anything silently.
- If the in-app check fails (no GitHub access, manifest not yet live), use **Open download page** or download from the Releases page and install manually.

---

## Known limitations

- **No physical-device verification.** Everything here was verified by compilation, unit tests, Robolectric API 35 rendering tests, APK signature verification, zip alignment and manifest badging. That is not the same as using it on a phone, tablet or TV.
- **Android stays underneath.** NITRO cannot replace Android, the kernel or OEM services, and does not deliver Android security patches.
- **TV OS Experience is an app shell**, not a ROM, firmware or kernel.
- **Control centre scope:** no fake toggles for things Android does not expose publicly. Wi-Fi, Bluetooth, battery, network, alarm and wallpaper open system surfaces; brightness and DND need the user grants described above; media volume is fixed on many TVs.
- **Smart Home depends on system pieces:** next-alarm needs an alarm app that reports it; weather needs internet and a chosen city; wallpaper backdrop needs a system wallpaper (it falls back to a glass gradient otherwise).
- **No app stores** — direct downloads only.
- **PC MSI is unsigned and clean-machine install is untested; NITRO Linux ISO not built.** NITRO PC runs on top of Windows as a companion and does not replace Windows. See [NITRO_LINUX_AND_PC_OS.md](NITRO_LINUX_AND_PC_OS.md).
- **Update manifest lives on `main`.** The in-app checker reads `main/update/manifest.json`; publishing a new version requires updating that manifest and the release assets. A failed check never affects the installed app.

---

## Files in the release

- `NITRO-Mobile-0.4.0-remaster-release.apk` + `.sha256`
- `NITRO-TV-Launcher-0.4.0-release.apk` + `.sha256`
- `NITRO-TV-OS-Experience-0.4.0-preview.apk` + `.sha256`
- `NITRO-PC-0.4.0-windows-x64.msi` + `.sha256` (**unsigned** Windows x64 PC companion)
- `NITRO-0.4.0-INSTALL-AND-DEVICE-GUIDE.md`, `NITRO-0.4.0-RELEASE-NOTES.md`, `NITRO-TV-INSTALL-DEBLOAT-WEBOS-GUIDE.md`, `NITRO-LINUX-AND-PC-STATUS.md`
- `update/manifest.json` (`NITRO-0.4.0-update-manifest.json` on the release) published on `main` for the in-app update centre; its `pc` block now points at the Windows MSI with size and SHA-256, while `linux` stays a status block with no download URL

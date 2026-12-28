# NITRO 0.3.1 "Glass Remaster" — release notes

**Released:** 28 December 2026
**Versions:** `0.3.1-remaster` (mobile), `0.3.1-remaster-tvlauncher`, `0.3.1-remaster-tv-os-preview` · versionCode `5`
**Package:** `dev.nitroos` · minimum Android 8.0 (API 26) · target Android 15 (API 35)
**Signing key:** same release key as 0.2.1 and 0.3.0 (`CN=NITRO OS, OU=Release, O=NITRO, L=Lagos, C=NG`, certificate SHA-256 `0e7a8b29a8bd55e1cd73aa936a0f99f119454d7eea9f974a9c30ebf33e39b5a8`)

> **What this release is:** NITRO 0.3.1 is a glass-led **launcher, app suite and TV shell for Android**, plus a PC companion that is still in development. It is **not** a ROM, firmware, kernel or standalone operating system. Android stays underneath every edition.

---

## Downloads in 0.3.1

| Platform | File | What it actually is |
|---|---|---|
| Phones & tablets | `NITRO-Mobile-0.3.1-remaster-release.apk` | Full remaster: glass Home, Dynamic Island-style capsule, Magic Portal, dialer, widgets, settings. Automatically opens NITRO TV on television devices. |
| Android TV / Google TV | `NITRO-TV-Launcher-0.3.1-release.apk` | TV-only launcher: D-pad focus, floating dock, live capsule, weather, quick controls, app row. **No phone, dialer or telephony permission/components.** |
| Android TV / Google TV | `NITRO-TV-OS-Experience-0.3.1-preview.apk` | TV-only OS-style shell **preview**: immersive presentation and a one-time welcome that says exactly what it is. Still an app on Android TV. |
| PC (Windows/macOS/Linux) | — | **Not available.** There is no verified PC build yet, so no file or hash is published. |

All three APKs share the package name `dev.nitroos` and the same signing key. Installing one edition **replaces** whichever NITRO edition is already on that device; saved NITRO preferences are kept.

---

## 1. The instant-close fix (0.3.0 → 0.3.1)

**Reported:** the 0.3.0 APK opened and closed immediately.

**Cause found and fixed:** every remastered screen inherits `NitroBaseActivity`. In `onCreate()` — before `setContentView()` — it calls `configureWindow()`, which ends with `applyBarIcons()`. On Android 11+ (API 30+) that called `window.insetsController`. The Android 15 framework implementation of `PhoneWindow.getInsetsController()` dereferences the window's decor view (`mDecor`) without a null check:

```
PhoneWindow.getInsetsController():
    aload_0
    getfield  mDecor:Lcom/android/internal/policy/DecorView;
    invokevirtual  DecorView.getWindowInsetsController()
```

When `applyBarIcons()` runs that early, the decor view has not been installed yet, so `mDecor` is `null` and the call throws `NullPointerException` on the main thread during activity creation. Android shows this as the app opening and instantly closing. (The neighbouring `setStatusBarContrastEnforced` / `setNavigationBarContrastEnforced` calls in the same method do check for a null decor — the bytecode confirms those were never the problem.)

**Fix** (`app/src/main/java/dev/nitroos/NitroUi.kt`, `applyBarIcons()`): access `window.decorView` once before asking for `window.insetsController`. That installs the decor view, so the controller exists and the appearance flags are applied normally. The fix is one line in shared code, so it covers onboarding, Home, library, settings, dialer, weather city picker and both TV editions.

**How it was verified:**
- New Robolectric startup tests (`StartupRenderTest` in `src/testMobile`, `TvStartupRenderTest` in `src/test`) actually build and lay out every entry screen with real Android resources on API 35.
- Before the fix: all 6 mobile startup tests failed with `NullPointerException` while launching the activities. After the fix: all 6 pass. TV Launcher and TV OS preview each pass their TV shell startup test on API 35.
- The spring interpolator (`NitroMotion.SPRING`) was also checked against the AOSP `PathInterpolator` contract and ruled out as a cause.

**Honest limit:** this was proven on the JVM with Robolectric (real framework code, simulated device), **not on a physical phone** — no Android device is attached to the build machine. If 0.3.1 still closes on your phone, capture the crash log and share it:

```
adb logcat -d -b crash > nitro-crash.txt
```

(Enable **Developer options → USB debugging** first, install the APK, reproduce the close, then run the command.)

---

## 2. New in 0.3.1

### Three separately built Android editions

The build now has a `platform` flavor dimension so each audience gets its own file, label and manifest instead of one APK pretending to be everything:

| | NITRO Mobile | NITRO TV Launcher | NITRO TV OS Experience |
|---|---|---|---|
| Edition id | `mobile` | `tvlauncher` | `tvos` |
| App label | Nitro OS | NITRO TV Launcher | NITRO TV OS Preview |
| Version name | `0.3.1-remaster` | `0.3.1-remaster-tvlauncher` | `0.3.1-remaster-tv-os-preview` |
| Phone / tablet screens | Yes | Removed | Removed |
| Dialer, call screen, InCallService | Yes | Removed | Removed |
| `CALL_PHONE` permission | Yes (optional telephony feature) | Removed | Removed |
| Home role | `NitroHomeActivity` | `NitroTvActivity` | `NitroTvActivity` |
| Leanback launch icon | Yes | Yes | Yes |
| Immersive shell + one-time welcome | No | No | Yes |

TV builds require `android.software.leanback` and do not request telephony. Mobile still installs on Wi-Fi-only tablets and TV boxes because telephony remains declared optional.

### NITRO TV OS Experience (preview) in the launcher

- **One-time shell welcome** shown on first launch (stored in app preferences): explains that this is an OS-style shell app on Android TV, not a ROM or firmware, and that apps, Play Store and the remote keep working. Press **OK / Select** on **Start exploring** or **Back** to dismiss. The root screen is blocked while the welcome is open, so stray D-pad focus cannot land behind it.
- **Immersive presentation** after the welcome: the shell asks Android TV to hide the system bars (API 30+ `WindowInsetsController` path, with the legacy path for Android 8–10) so the Home surface is chrome-free where the platform allows it.
- **Edition-aware Settings:** header and About show the exact edition, TV builds get a TV library section instead of phone Home/widget editing, the default-apps list is titled "Roles on this TV" and the dialer row is omitted.

### Smaller changes

- `NitroEdition` helper exposes edition id, label and TV badge from `BuildConfig.EDITION`.
- Robolectric test dependencies are wired so local runs can use a pre-downloaded Android 15 runtime jar via `NITRO_ROBOLECTRIC_DEPS`; CI installs normally.
- CI workflow now runs unit tests for all three flavors (`testMobileDebugUnitTest`, `testTvlauncherDebugUnitTest`, `testTvosDebugUnitTest`), builds all three debug APKs, and publishes them together to the rolling `android-latest` prerelease.
- New download center in `site/` (landing page, guides viewer, interactive phone/TV preview, real checksum API, zero-dependency Node server).

### Unchanged from 0.3.0

Glass Home with Dynamic Island-style capsule, Magic Portal in the app library, native Kotlin motion engine (`NitroMotion`, `NitroAuraView`, `NitroIslandView`), six colour families, glass widgets with live Open-Meteo weather (no location permission), phone/tablet dialer, and the TV screen's D-pad dock, focus choreography, live clock/weather and real quick-control tiles.

Flutter is still **not** used: the motion system is native Kotlin. No Flutter SDK or module exists in this repository.

---

## 3. What is verified — and what is not

| Check | Result |
|---|---|
| Unit tests, mobile flavor | 53 / 53 passed, 0 failed, 1 skipped (54 total: `DeviceLayoutPolicyTest` 5, `LauncherModelTest` 35, `NitroSetupPreferencesTest` 7, `StartupRenderTest` 6; `TvStartupRenderTest` is TV-only and skipped on mobile) |
| Unit tests, TV Launcher flavor | 48 / 48 passed, 0 failed, 0 skipped (`DeviceLayoutPolicyTest` 5, `LauncherModelTest` 35, `NitroSetupPreferencesTest` 7, `TvStartupRenderTest` 1) |
| Unit tests, TV OS preview flavor | 48 / 48 passed, 0 failed, 0 skipped (same four classes) |
| Startup tests | Every entry screen inflated and laid out on Robolectric API 35 (mobile: onboarding, routing on fresh install, companion hub, Home, library, settings, weather city picker, dialer; TV editions: `NitroTvActivity`) |
| APK builds | All three release APKs built from source; `zipalign -c -p 4` passed; `apksigner verify` reports APK Signature Scheme v2 valid with the 0.2.1/0.3.0 release certificate; manifests inspected with `aapt dump badging` and `dump xmltree` |
| Physical phone / tablet | **Not verified** — no device attached to the build machine |
| Physical Android TV / Google TV | **Not verified** — no TV or box attached; D-pad focus order is implemented explicitly but real-remote behaviour needs a device |
| PC installer | **Not available** — see section 6 |

### Verification record

| Artifact | Size | SHA-256 |
|---|---|---|
| `NITRO-Mobile-0.3.1-remaster-release.apk` | 830,449 bytes | `6D2D5907EE7C96B17754815AE3BD04FAA0F10219F2A975874E59302902F01D47` |
| `NITRO-TV-Launcher-0.3.1-release.apk` | 830,013 bytes | `36355EA79502FBDD8626A2B848528ED2CFE614F3C4AA7E3B6A41100E9BCD795C` |
| `NITRO-TV-OS-Experience-0.3.1-preview.apk` | 830,021 bytes | `D2D011112BDB04ED36DDBC3D90887A4F31D27FA52828C96825E913F2EF5DB36A` |

All three APKs:

- Package `dev.nitroos`, versionCode `5`, minSdk 26, targetSdk 35, release build (not debuggable).
- APK Signature Scheme v2 verified; signer `CN=NITRO OS, OU=Release, O=NITRO, L=Lagos, C=NG`, certificate SHA-256 `0e7a8b29a8bd55e1cd73aa936a0f99f119454d7eea9f974a9c30ebf33e39b5a8` — same key as 0.2.1 and 0.3.0.
- `zipalign -c -p 4` passed.
- Compare each downloaded file's SHA-256 against the table above before installing; if it does not match, do not install.

Manifest details (from `aapt dump badging` / `aapt dump xmltree AndroidManifest.xml`):

| | Mobile | TV Launcher | TV OS Preview |
|---|---|---|---|
| App label | Nitro OS | NITRO TV Launcher | NITRO TV OS Preview |
| Version name | `0.3.1-remaster` | `0.3.1-remaster-tvlauncher` | `0.3.1-remaster-tv-os-preview` |
| Permissions | `INTERNET`, `CALL_PHONE` | `INTERNET` | `INTERNET` |
| `android.software.leanback` | not required | **required** | **required** |
| `touchscreen` / `telephony` | not required | not required | not required |
| Launch entries | `MainActivity` (LAUNCHER), `NitroTvActivity` (LEANBACK) | `NitroTvActivity` (LEANBACK + HOME + DEFAULT) | `NitroTvActivity` (LEANBACK + HOME + DEFAULT) |
| Phone components | `NitroHomeActivity` (HOME), dialer, call screen, `NitroInCallService` | absent | absent |

---

## 4. Known limitations

- **APK cannot install an OS.** NITRO TV OS Experience is an app that owns the Home role and draws a chrome-free shell. It does not replace Android TV, the kernel, tuner drivers or the bootloader, and it is labelled **Preview** because it has not been run on real TV hardware yet.
- **TV remote behaviour is untested on hardware.** Focus links and the welcome layer are covered by Robolectric rendering, not by a physical remote.
- **Weather needs internet; no location permission is requested.** You pick the city; Open-Meteo supplies the forecast and cached data is used offline.
- **Quick controls are honest.** Flashlight reports "No flash" on devices without a flash unit; Wi-Fi, Bluetooth, Battery and Network tiles open Android TV's own settings surfaces; Do Not Disturb needs notification access.
- **Phone and TV editions replace each other** on the same device because they share `dev.nitroos`.
- **Site preview is a sketch.** The interactive preview in `site/` is an HTML/JS illustration of the remaster for the browser; it is not the APK.

---

## 5. Upgrading

- **From 0.3.0 or 0.2.1 (mobile):** install `NITRO-Mobile-0.3.1-remaster-release.apk` directly. Same signing key and higher versionCode, so it updates in place.
- **From a debug or CI-signed build:** uninstall the old copy first (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` means signatures differ). Uninstalling removes only NITRO's own preferences.
- **Switching TV editions:** install the other TV APK over the current one. Preferences and the one-time welcome flag are shared.
- **Back to stock:** Android Settings → Apps → NITRO → uninstall, or choose the stock launcher as Home app.

---

## 6. PC status (Windows / macOS / Linux)

There is **no PC download in 0.3.1**. The desktop source under `desktop/` is a Tauri 2 + TypeScript/Vite shell; its Rust build script still crashes on the build machine (`STATUS_ACCESS_VIOLATION`), and there is no MSVC linker available locally. Rather than publish an unverified `.exe` or `.msi`, the download center shows the PC card as *In development* with no file and no hash. The card will carry a real, hashed artifact the moment a verified build exists.

---

## 7. Direction: launcher today, OS only as a separate programme

- **Today:** NITRO is a launcher + app suite on Android and Android TV, with a PC launcher in development. "OS" is the brand and the design language, not a claim about the kernel.
- **NITRO TV OS Experience:** an OS-*style* shell that runs on Android TV and replaces the Home experience where the user grants the role.
- **A real standalone NITRO OS** would need its own system image, kernel and driver support, update system, security model and hardware matrix. That is separately scoped future work and is not in any APK or installer in this release.

The download center's framing (browser preview, per-platform downloads, honest labels) borrows clarity from open projects such as [Luma](https://simplyluma.com/) while staying explicit that NITRO is not an OS today.

---

## 8. Files and guides

- [Install & Device Guide](INSTALL_AND_DEVICE_GUIDE.md) — phone, tablet, TV and PC steps, verification record.
- [TV Install, Debloat & webOS Guide](TV_INSTALL_DEBLOAT_GUIDE.md) — both TV editions, remote map, debloating Android TV safely, and what to do about LG webOS.
- Local download center: run `node site/server.cjs` and open `http://127.0.0.1:8791`.

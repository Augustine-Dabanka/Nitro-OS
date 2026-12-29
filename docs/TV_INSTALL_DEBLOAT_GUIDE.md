# NITRO TV guide: install, launcher vs OS shell, debloat, and moving on from webOS

This guide goes with NITRO 0.4.0. It covers the two Android TV downloads, how to install them with a remote or ADB, how to safely remove bloat from Android TV / Google TV, what is (and is not) possible on LG webOS, and how to move from webOS to Android TV without bricking your TV.

> **The short truth:** NITRO TV is an Android app (APK), not firmware. It can replace your TV's **Home app / launcher** after you grant that role. It cannot replace the TV's operating system, kernel, tuner drivers or bootloader. "Install as an OS" on a stock TV is not something an APK can do; the realistic route is NITRO TV as the Home shell, or a real custom ROM built for your exact TV hardware (NITRO does not ship one).

---

## 1. The two TV editions

| | NITRO TV Launcher | NITRO TV OS Experience (Preview) |
|---|---|---|
| File | `NITRO-TV-Launcher-0.4.0-release.apk` | `NITRO-TV-OS-Experience-0.4.0-preview.apk` |
| What it is | A D-pad-first glass launcher for Android TV, Google TV and TV boxes: Home with live clock, weather, app row, real quick controls and floating dock. | The same engine packaged as a TV-only, immersive "OS-style" shell: first-run shell welcome, OS-shell branding, TV-only manifest. |
| What it is not | Not a ROM, firmware or system replacement. | **Still not a ROM, firmware or system replacement.** The "OS Experience" is an app-shell preview, clearly labelled inside the UI. |
| Package | `dev.nitroos` | `dev.nitroos` |
| Minimum | Android 8.0 (API 26)+, Android TV / Google TV / Android TV box | Same, TV devices only |
| Phone/dialer parts | Removed in the TV build | Removed in the TV build |
| `CALL_PHONE` permission | Not requested | Not requested |

Both TV editions share the package name `dev.nitroos`, so installing one replaces the other (and replaces NITRO Mobile if you installed it on the same device). You can switch editions later without losing setup data.

The **mobile** download (`NITRO-Mobile-0.4.0-remaster-release.apk`) still works on phones and tablets and still contains the TV screen, but the two TV editions above are the TV-optimised packages.

### What NITRO TV does that is real

- Becomes your **Home app** on Android TV / Google TV after you set it as the default Home.
- Launches installed TV apps (leanback and regular launcher apps) with the remote.
- Shows a live clock/date and live Open-Meteo weather for a city you choose.
- Quick controls wired to real Android APIs: flashlight (only if the device actually reports a camera flash; TVs without one say "No flash"), Do Not Disturb (needs Notification access), and Wi-Fi, Bluetooth, Battery and Network tiles that open Android TV's own settings surfaces. Unsupported controls say so instead of pretending.
- D-pad focus choreography: focused tiles scale, the wallpaper and ambient light follow focus, the dock has a real focus graph.

### What it does not do

- It does not flash or replace Android TV, webOS, Tizen or any firmware.
- It does not provide fake "power off", "volume", "HDMI input" or "Wi-Fi toggle" switches.
- It is not a PC installer: the separate NITRO PC companion for Windows x64 is described in section 7.

---

## 2. Install NITRO TV on Android TV / Google TV / a TV box

You need: the APK, an Android TV / Google TV device or Android TV box on Android 8.0+, and a remote (or USB mouse).

### Method A: Downloader app (no PC needed)

1. On the TV, install **Downloader** (by AFTVnews) from the Play Store, or use the browser/file manager already on the box.
2. Enable installing unknown apps: **Settings → Apps → Security & restrictions → Unknown sources → Downloader → Allow** (wording varies by brand; on Google TV it is usually under **Settings → Apps → Security & restrictions**).
3. Open Downloader and enter the download link for the APK (the link shown on your NITRO download page / delivered to you).
4. Let it download, then choose **Install**. If Play Protect asks, choose to install anyway only if you trust where the file came from, and check the SHA-256 shown on the download page.
5. Open **NITRO TV Launcher** (or **NITRO TV OS Preview** for the preview edition) from the TV's app list.

### Method B: USB drive

1. Copy the APK to a FAT32 USB drive.
2. Plug it into the TV / box and open it with a file manager app (install one from the Play Store if needed, e.g. a TV file manager).
3. Allow unknown sources for that file manager, then install and open NITRO TV.

### Method C: ADB from a PC

```powershell
adb devices
adb install -r "NITRO-TV-Launcher-0.4.0-release.apk"
# or:
adb install -r "NITRO-TV-OS-Experience-0.4.0-preview.apk"
adb shell monkey -p dev.nitroos -c android.intent.category.LEANBACK_LAUNCHER 1
```

If ADB says `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, a build signed with a different key is already installed. Uninstall the old `dev.nitroos` first (`adb uninstall dev.nitroos`), which removes its local settings.

### Set NITRO TV as your Home app

1. Open NITRO TV once so Android registers it.
2. Open **Settings → Apps → Default apps → Home app** (some brands call this **Home screen** or **Launcher**; on Google TV look under Settings → System / Apps).
3. Choose **NITRO TV Launcher** or **NITRO TV OS Preview**.
4. Press Home on the remote. NITRO TV should open.

If the UI entry is hidden on your box, this ADB command works on most builds (a permission error means your build blocks it — use the UI):

```powershell
adb shell cmd role add-role-holder --user 0 android.app.role.HOME dev.nitroos
```

To go back to the stock launcher, choose the stock Home app in the same Settings screen.

### Remote map

| Button | Action |
|---|---|
| D-pad arrows | Move focus between top bar, apps, quick controls and dock |
| OK / Select / Enter / D-pad centre | Activate the focused item |
| Back | Closes overlays; in the stable launcher it never exits when NITRO is your default Home. If you launched NITRO TV as an app from another launcher, Back returns there. |
| Home | Goes to your default Home app (NITRO if you set it) |

The OS Preview edition shows a one-time "shell welcome" panel on first launch (stored in app preferences, so it appears once). Press OK / Select on **Start exploring** — or Back — to enter the shell. That welcome is an in-app screen, not a boot animation. The preview edition also asks Android TV to hide the system bars for an immersive, chrome-free shell on launch and whenever it resumes, where the platform allows it; the welcome sits above that shell. The TV Launcher edition skips the welcome and keeps the normal Android TV frame.

---

## 3. Unbloat Android TV / Google TV

Debloating means removing or disabling preinstalled apps and promotional services you do not use. On Android TV this is done with the package manager, either from Settings (for apps you installed) or from a PC over ADB.

### 3.1 The zero-risk option first

- **Google TV:** turn on **Apps only mode** (found in the profile/account or system area of Settings; the exact menu name varies by Google TV version). This hides recommendation rows and sponsored content without touching packages. Also turn off personalised ads under **Settings → Privacy → Ads** where available.
- Remove or disable apps *you* installed from **Settings → Apps → See all apps → [app] → Uninstall / Disable**.
- In NITRO TV, the apps row only shows apps that still exist; disabling a vendor app does not break NITRO.

### 3.2 Prepare ADB

1. Enable Developer options: **Settings → Device Preferences → About → tap Build 7 times** (Google TV: **Settings → System → About → tap Android TV OS build 7 times**).
2. Enable **USB debugging** and/or **Network debugging** (Google TV: Developer options → USB debugging / Wireless debugging).
3. Connect from a PC with platform-tools installed:

```powershell
# USB (some boxes need a USB-A to USB-A cable)
adb devices

# Wireless debugging (Google TV / Android 11+): pair once, then connect
adb pair 192.168.1.50:37011 123456
adb connect 192.168.1.50:5555

# Older Android TV builds expose port 5555 directly:
adb connect 192.168.1.50:5555

adb devices
adb shell getprop ro.product.model
adb shell getprop ro.build.version.release
```

Accept the debugging prompt on the TV. If `adb connect` times out, check that the TV and PC are on the same network and that network debugging is on (Google TV may show a different port; use the port shown on screen).

### 3.3 Find out what is installed

```powershell
# Third-party apps
adb shell pm list packages -3

# Enabled system packages
adb shell pm list packages -s -e

# Disabled packages (so you can undo your own changes)
adb shell pm list packages -d

# Everything, including packages already uninstalled for user 0
adb shell pm list packages -u

# Look for vendor promo / ad packages (names vary by brand)
adb shell pm list packages | findstr /i "promo ad shop store recommend vendor"
```

Before touching a package, find out what it is:

```powershell
adb shell dumpsys package com.example.vendor.promo | findstr /i "versionName enabled"
```

Or check its app label in **Settings → Apps → See all apps** on the TV, which shows the label for each package.

### 3.4 Disable vs uninstall for user 0

Both actions are **per-user (user 0)** on a stock TV, so they do not delete the system copy and can be undone. Prefer **disable** first.

| Goal | Command | Undo |
|---|---|---|
| Temporarily disable an app | `adb shell pm disable-user --user 0 <package>` | `adb shell pm enable --user 0 <package>` (or `adb shell pm enable <package>`) |
| Remove an app for the main user | `adb shell pm uninstall --user 0 <package>` | `adb shell cmd package install-existing --user 0 <package>` |
| Reinstall a system package for all users | — | `adb shell cmd package install-existing <package>` |
| Check state | `adb shell pm list packages -d` | |

Verify after each change that the Home screen, remote, sound and Play Store still work. If something breaks, run the undo command from your PC. Keep a text file with every package you changed.

Worked pattern (replace the placeholder with a package you identified and do **not** need; this example assumes a vendor promo app named `com.vendor.promo` — it will not exist on most TVs):

```powershell
adb shell pm disable-user --user 0 com.vendor.promo
# test the TV for a day, then either keep it disabled or remove it for user 0:
adb shell pm uninstall --user 0 com.vendor.promo
# undo:
adb shell cmd package install-existing --user 0 com.vendor.promo
```

### 3.5 Never disable these unless you have a recovery plan

Disabling the wrong package can leave the TV without a usable Home screen, remote, keyboard or network. Keep at least one launcher and ADB access working.

- The **framework and UI**: `android`, `com.android.systemui`, `com.android.tv.settings` / `com.android.settings`, `com.android.providers.*` (settings, media, downloads, TV input), `com.android.shell`.
- **Launchers**: your stock launcher (`com.google.android.tvlauncher`, `com.google.android.apps.tv.launcherx`, or the vendor launcher). Leave it installed as a fallback even when NITRO is your default Home.
- **Google services**: `com.google.android.gms`, `com.google.android.gsf`, `com.android.vending` (Play Store) — many TV apps and DRM checks depend on these.
- **Remote, keyboard and casting**: `com.google.android.tv.remote.service`, leanback keyboard/IME packages (`com.google.android.leanback.ime`, `com.google.android.inputmethod.latin`), Chromecast built-in (`com.google.android.apps.mediashell`), Bluetooth/Wi-Fi services.
- **Setup and OTA**: `com.google.android.tungsten.setupwraith`, `com.google.android.tv.frameworkpackagestubs` and vendor update packages — disabling them can block updates and account setup.
- **Anything you cannot identify.** Search the package name and your TV model first; package names differ between Google TV, Android TV and brands (Xiaomi, TCL, Hisense, onn., Sony, Philips, Nvidia Shield, etc.).

General advice:

- Do not run random "universal debloat" scripts copied from forums; they are written for another model and firmware.
- System updates may re-enable packages. Re-check `pm list packages -d` after big updates.
- If you get locked out and cannot use ADB, a factory reset from recovery restores the TV.
- If the only launcher is broken, you can often still recover via `adb shell pm enable --user 0 <launcher-package>` or `adb shell cmd package install-existing --user 0 <launcher-package>`.

---

## 4. LG webOS TVs: what you can do safely

If your TV runs **LG webOS**, it cannot install Android APKs. webOS apps are packaged as `.ipk` web apps, not Android packages. There is no supported way to install NITRO's APK on webOS.

### Safe webOS cleanup (no hacking)

Menu names vary by webOS version and region. Look for these in **Home → Settings** or the **Home Dashboard / Edit** screen:

- Remove preinstalled app shortcuts you do not use (Home → Edit / Edit App List).
- Turn off promotion/personalised advertising options and reset the advertising ID in the relevant Privacy/Ads screens if your model offers them.
- Turn off **Live Plus** (LG's automatic content recognition) under Settings → General → Live Plus where available.
- Turn off recommendation/promotional banners in Home settings where offered.
- Uninstall apps you installed; uninstall updates for apps that allow it.

These are normal toggles. webOS does not expose Android-style `pm disable-user` package control, and hidden service menus are firmware-specific — do not change values you do not understand.

### webOS Developer Mode (for webOS `.ipk` apps only)

LG's official Developer Mode app lets developers install and test **webOS** apps on a TV:

1. Register an LG Developer account and install the **Developer Mode** app from the LG Content Store on the TV.
2. Sign in and turn Developer Mode on; the TV restarts. Developer sessions are time-limited (LG's current terms are typically 1,000 hours) and must be renewed with the Developer Mode app when they expire.
3. On a PC, install LG's webOS CLI (`@webos-tools/cli`; older guides use `@webosose/ares-cli`), add the TV with `ares-setup-device`, and install a `.ipk` with `ares-install --device <name> <file>.ipk`.

This does **not** let you install an APK or Android TV, and it cannot launch NITRO. NITRO does not currently ship a webOS `.ipk`.

### Never do this

- Do not flash firmware for another model or region, and do not try to install an Android TV firmware on a webOS TV. Panel, tuner and remote drivers are device-specific; a wrong image bricks the TV.
- Do not swap the mainboard to "convert" a TV unless you treat it as a hardware project with a compatible board, panel connector and power supply. It is not a normal upgrade path and is not recommended.
- Installing NITRO on the TV's panel is not required: the safe route is an external Android TV box (next section).

---

## 5. Switching from webOS to Android TV

### Recommended: keep the LG TV and add an Android TV / Google TV box

This is the safe, reversible way to move your TV experience to Android TV and NITRO TV:

1. Choose an Android TV or Google TV device: e.g. Chromecast with Google TV (HD or 4K), onn. Google TV box, Nvidia Shield TV, Xiaomi TV Box S, or another current Google TV / Android TV box. Make sure it runs Android 8.0+ and has the apps you use.
2. Connect it to an HDMI input on the LG TV and power it from USB or its adapter. Select that HDMI input.
3. Finish the box setup, sign in, and update it. Do not debloat yet.
4. Install NITRO TV Launcher or OS Experience from this release, open it, and set it as the box's Home app.
5. Optional: enable HDMI-CEC on the TV and the box so the TV remote or the box remote can control both where supported.
6. Optional: debloat the box using section 3, one package at a time.
7. Keep the LG's own webOS Home on its TV input for the tuner and any webOS apps you still need. Press the TV's Input/Source button to switch between the built-in TV and the Android TV box.

Benefits: nothing on the LG TV is modified, no warranty/brick risk, and you can unplug the box at any time. The LG remote may control the box over CEC, or you can use the box remote.

### The other routes

- **Buy a Google TV / Android TV TV next:** the same NITRO TV APK installs directly and can be set as Home.
- **Screen mirroring / casting:** lets you view a phone or PC on the TV, but it is not an installation and does not replace webOS.
- **Flashing Android TV onto the LG TV:** not supported, not safe, not supplied. Do not attempt it.

### "Install it as an OS" — what that means here

If by "install it as an OS" you mean "make my TV boot straight into NITRO and feel like a NITRO TV": install NITRO TV (preferably the OS Experience edition) on an Android TV / Google TV device and set it as the default Home. That gives you NITRO from the moment the box reaches its Home screen.

A real OS replacement needs a device-specific Android TV / AOSP ROM, bootloader access, panel/tuner/remote drivers and a recovery path. NITRO does not ship a TV ROM or firmware image. The OS Experience APK is a **shell preview**, not that ROM.

---

## 6. Troubleshooting

| Problem | What to try |
|---|---|
| "App not installed" / blocked by Play Protect | Allow unknown sources for the app doing the install (Downloader / file manager); verify the APK hash matches the download page; make sure the device is Android 8.0+. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | An older NITRO signed with a different key is installed. `adb uninstall dev.nitroos`, then install again. |
| NITRO cannot be selected as Home | Open NITRO once; check Settings → Apps → Default apps → Home app; or run the `cmd role add-role-holder` ADB command in section 2. |
| Remote D-pad does not move | Make sure the TV's own focus navigation works in Settings; third-party air-mouse remotes sometimes send touch events instead of D-pad keys — use the stock/leanback remote or pair a gamepad/remote with D-pad. |
| Weather shows "Choose a city" | Press OK on the weather chip/card, search for a city, select it. The box needs internet access to fetch live weather. |
| Flashlight tile says "No flash" | The TV or box has no camera flash unit — normal for televisions. The tile reports it honestly instead of pretending to toggle anything. |
| Wi-Fi/Bluetooth changes needed | Use the Android TV Settings app from NITRO's dock/Settings or the quick settings; NITRO opens the real system panels rather than toggling radios itself. |
| TV is stuck after disabling a package | Reconnect ADB and run the undo command from section 3.4; if ADB is unavailable, factory reset from recovery and restore your notes. |

---

## 7. PC status

NITRO 0.4.0 ships a separate **Windows x64 PC companion**, not a TV/PC hybrid: `NITRO-PC-0.4.0-windows-x64.msi` (2,977,792 bytes, SHA-256 `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1`). It is a Tauri 2 + Rust + TypeScript glass launcher built by GitHub Actions CI from `desktop/`, and it is **unsigned** (SmartScreen may warn). Verified on the release machine: hash and size, MSI metadata (`NITRO PC` `0.4.0`), `msiexec /a` administrative extraction, and a 10-second smoke launch of the extracted `nitro-desktop.exe` with WebView2 started. Not verified: the full MSI wizard on a clean machine, and there is no PC auto-updater yet. **NITRO PC runs on top of Windows** as a companion; it does not replace Windows, does not deliver Windows updates, and is not a TV launcher. macOS/Linux PC bundles are not published. See [PC & NITRO Linux status](NITRO_LINUX_AND_PC_OS.md) and the [install & device guide](INSTALL_AND_DEVICE_GUIDE.md#7-pc-companion-windows-x64-and-nitro-linux--what-is-available).

---

## 8. Quick safety checklist for your TV

- [ ] I downloaded the right file: Mobile for phones/tablets, TV Launcher or TV OS Experience for Android TV.
- [ ] I checked the SHA-256 on the download page.
- [ ] I left the stock launcher installed as a fallback.
- [ ] I wrote down every package I disabled or uninstalled for user 0.
- [ ] I did not disable Play services, Play Store, remote/keyboard services, system UI or settings.
- [ ] I did not flash or modify webOS firmware.
- [ ] On an LG webOS TV, I am using an external Android TV / Google TV box instead of trying to install an APK on webOS.

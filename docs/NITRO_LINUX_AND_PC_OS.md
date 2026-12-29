# NITRO on PC and the NITRO Linux direction — honest status (0.4.0)

Last updated: 2026-12-29 · Applies to NITRO 0.4.0

NITRO started as a glass-led Android launcher. Two PC-related questions keep coming up:

1. "Where is the PC app?" — a NITRO desktop surface for Windows, macOS and Linux.
2. "Can NITRO replace Windows with its own Linux distribution?" — a NITRO OS you can install on a PC.

This page states exactly what exists in 0.4.0, what does not, and why. The Windows PC companion
MSI is real, hash-published, CI-built and smoke-launched. The NITRO Linux ISO does not exist
because the scaffold has never been built, booted or verified.

## 1. NITRO PC (desktop companion app) — Windows x64 MSI (unsigned)

**What exists**

- Source code in [`desktop/`](../desktop): a Tauri 2 + Rust + TypeScript/Vite glass launcher
  with a Home surface, app library, Files workspace, onboarding, settings, scenes and domain
  logic, covered by 106 `vitest` tests.
- Windows host commands in `desktop/src-tauri/src/lib.rs`:
  - Start Menu app discovery (PowerShell `Get-StartApps`, falling back to Start Menu `.lnk`
    files) and launching through `explorer.exe`.
  - A Files workspace restricted to the signed-in user's home folder (path-traversal checked).
  - Launch at login through the per-user `HKCU\...\Run` key (no administrator rights).
  - Opening allowlisted Windows Settings pages instead of faking Wi-Fi/Bluetooth toggles.
  - Config-folder shortcut; weather uses Open-Meteo over HTTPS (internet required).
- A **Windows x64 MSI**: `NITRO-PC-0.4.0-windows-x64.msi` — **2,977,792 bytes**, SHA-256
  `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1`. It is attached to the
  [v0.4.0 release](https://github.com/Augustine-Dabanka/Nitro-OS/releases/tag/v0.4.0) and listed
  on the download centre.

**How it was built**

- GitHub Actions CI workflow [`.github/workflows/desktop.yml`](../.github/workflows/desktop.yml)
  built the frontend on `ubuntu-latest` and the MSI on `windows-latest` (MSVC Rust toolchain,
  `tauri-apps/tauri-action@v0`, `--bundles msi`) from commit `c89e75f`.
- The local build machine's GNU `rustc` toolchain crashes with `STATUS_ACCESS_VIOLATION` inside
  Tauri's own build script, so CI is the supported build path for now. The MSI in the release
  is the downloaded CI artifact, re-hashed and verified locally.

**What was actually verified on the release machine**

- The public release asset downloads with the same size and SHA-256 shown above.
- MSI property table: `ProductName=NITRO PC`, `ProductVersion=0.4.0`, `ProductLanguage=1033`,
  `ALLUSERS=1`, `UpgradeCode={6EE8418D-5986-5ACE-9B06-5287574AEF8C}`.
- `msiexec /a` (administrative extraction) succeeded and unpacked
  `PFiles\NITRO PC\nitro-desktop.exe` (8,642,048 bytes, FileVersion/ProductVersion `0.4.0`).
- A 10-second smoke launch of that extracted `nitro-desktop.exe` opened a window titled
  "NITRO PC", started WebView2 processes, stayed running and was then closed by hand; no crash
  event was recorded. The test machine already had Microsoft Edge WebView2 Runtime 159.

**What is not verified / the honest limits**

- **The installer is not code-signed.** `Get-AuthenticodeSignature` reports `NotSigned`; there
  is no code-signing certificate. Windows SmartScreen may warn when the MSI is run. Compare the
  SHA-256 before choosing "More info → Run anyway".
- The **full MSI wizard was not completed** on a clean Windows machine, so Start Menu
  shortcuts, the uninstall entry and the WebView2 bootstrapper download have not been observed
  end-to-end. The smoke test ran the extracted `.exe` directly.
- Only **Windows 10/11 x64** is built. macOS and Linux PC bundles are not published.
- There is **no PC auto-updater** yet; a newer build must be downloaded and installed manually.
- NITRO PC **runs on top of Windows** as a companion launcher. It does not replace
  `explorer.exe`, the Windows shell, the kernel or Windows Update, and it does not deliver
  Windows security patches. It has no tray icon or native notifications yet.

**What it is meant to be**

- A native-feeling glass launcher that runs **on top of** Windows, macOS or Linux: a device-like
  home surface, app discovery and honest host controls. It is not a replacement OS and never
  claims to be one.

## 2. NITRO Linux (experimental distribution scaffold) — no ISO

**What exists in 0.4.0**

- [`os/linux/`](../os/linux): an Arch Linux + `archiso` profile overlay, an Openbox/Chromium
  live session that opens a NITRO glass start page, a Calamares installer **template**, and a
  `build-iso.sh` script that refuses to run on non-Arch hosts.
- This document.

**What does not exist**

- No ISO, no `.img`, no download link, no checksum. Nothing here has been built, booted in a
  VM, or installed on real hardware. The release machine is Windows-only with no WSL, Docker
  or QEMU workflow for an Arch build, so claiming a "NITRO Linux ISO" would be dishonest.

**What NITRO Linux is**

- An Arch Linux remix: stock kernel, stock packages, Openbox session, Chromium-hosted start
  page. The installed system would be stock LightDM + Openbox.
- Experimental. The Calamares config is a template that mirrors Calamares' standard sequence;
  it has never been executed and should expect fixes on the first real build.

**What NITRO Linux is not (yet)**

- **Not a Windows replacement.** It cannot run Windows `.exe` software out of the box
  (Wine/Proton is not bundled), it does not migrate Windows apps or settings, and it does not
  dual-boot for you.
- **Not a finished NITRO OS.** The NITRO desktop shell has not been built for Linux. The live
  session shows a static glass start page, not the Android launcher and not the Tauri UI.
- **Not a custom OS stack.** No custom kernel, init system, installer backend or update
  service. It would be an Arch-based distro with a NITRO face.
- **Not compatible with Android apps or NITRO APKs.**

**Why build on Arch + archiso first**

- `archiso` is a well-understood way to produce a bootable image; Calamares is a proven
  installer. Starting from stock Arch keeps the honest parts (kernel, packages, security
  updates) auditable and lets effort go into the shell and installer experience later.

**Roadmap to something real**

| Step | Status in 0.4.0 |
| --- | --- |
| 1. Build the overlay into an ISO on an Arch host | ❌ not done |
| 2. Boot it in QEMU (BIOS + UEFI) and fix the session/Calamares failures | ❌ not done |
| 3. Replace the Chromium start page with a native NITRO desktop shell | ❌ not done |
| 4. Publish a signed ISO + SHA-256 + verification guide | ❌ not done |
| 5. Hardware test on at least one UEFI PC and one BIOS/legacy PC | ❌ not done |
| 6. Talk about "installing NITRO instead of Windows" in public copy | ❌ not yet earned |

## 3. How to build/test the scaffold yourself (Linux builders)

```bash
# On Arch Linux, as root, in a clone of the repository:
pacman -S archiso calamares
cd os/linux
./build-iso.sh            # writes ./out/nitro-linux-0.4.0-x86_64.iso (unverified)
```

Then boot the image in QEMU or a spare machine. Never install it over a disk with data you
care about. See [`os/linux/README.md`](../os/linux/README.md) for details and expected
troubleshooting.

## 4. Honest comparison

| Platform | Artifact in 0.4.0 | Can it replace the OS? | Verified with a physical device? |
| --- | --- | --- | --- |
| Android phone / tablet | Release-signed APK (`dev.nitroos`, 0.4.0) | No. It is a launcher/app; Android stays underneath. It cannot replace Android or deliver OEM security patches. | No physical device attached; Robolectric/unit tests and APK signature/alignment checks only. |
| Android TV / Google TV | TV-only Launcher APK + TV OS preview APK | No. Needs an Android TV / Google TV box. TV OS is an app shell, not firmware/ROM. | No physical TV/box attached. |
| Windows 10/11 x64 PC | Unsigned MSI `NITRO-PC-0.4.0-windows-x64.msi` (2,977,792 bytes) + source in `desktop/` | No. Runs on top of Windows as a companion launcher; it cannot replace Windows or deliver Windows updates. | No clean-machine MSI install; verified SHA-256, MSI metadata, administrative extraction and a 10-second smoke launch of the extracted `nitro-desktop.exe`. macOS/Linux PC bundles: not published. |
| Bare-metal PC (NITRO Linux) | `os/linux/` scaffold only | Not yet. Arch Linux remix scaffold, no ISO, cannot run Windows apps out of the box. | No ISO built or booted. |

## 5. Update channels (so nobody is misled)

- **Android (phones, tablets, TV boxes):** the in-app update centre reads
  `update/manifest.json` from the repository's `main` branch, downloads the APK for its own
  edition over HTTPS, verifies SHA-256 and hands it to Android's package installer. NITRO
  updates the NITRO app only.
- **Windows PC companion:** no in-app updater yet. New builds will be published as release
  MSIs with a SHA-256 in `update/manifest.json` (`pc` block); for now you re-download and run
  the newer MSI over the old install. The Android update centre never touches the PC app.
- **NITRO Linux:** no build and no update channel.
- **No app stores:** NITRO is distributed by direct download only. No Play Store, App Store,
  Samsung Galaxy Store, Amazon Appstore or TV store listings exist.

## 6. Related

- [0.4.0 release notes](NITRO_0_4_0_RELEASE_NOTES.md)
- [Install & device guide](INSTALL_AND_DEVICE_GUIDE.md)
- [TV install & debloat guide](TV_INSTALL_DEBLOAT_GUIDE.md)
- [`os/linux/README.md`](../os/linux/README.md)

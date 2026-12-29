# NITRO on PC and the NITRO Linux direction — honest status (0.4.0)

Last updated: 2026-12-28 · Applies to NITRO 0.4.0

NITRO started as a glass-led Android launcher. Two PC-related questions keep coming up:

1. "Where is the PC app?" — a NITRO desktop surface for Windows, macOS and Linux.
2. "Can NITRO replace Windows with its own Linux distribution?" — a NITRO OS you can install on a PC.

This page states exactly what exists in 0.4.0, what does not, and why. No download link on the
site points to a PC installer or an ISO, because neither has been built and verified.

## 1. NITRO PC (desktop companion app) — source only, no installer

**What exists**

- Source code in [`desktop/`](../desktop): a Tauri 2 + TypeScript launcher with a glass UI,
  scenes, host bridge, domain logic and tests (`vitest` suite).
- A Vite web build of the UI that runs in a browser for development.

**What does not exist**

- No signed `.exe`, `.msi`, `.dmg`, `.deb`, `.rpm` or AppImage.
- No public PC download. The download centre shows a **"PC build not available yet"** card.

**Why**

- The release machine is a Windows host without an MSVC linker, and `rustc` crashes while
  compiling `tauri-build 2.8.1` with `STATUS_ACCESS_VIOLATION`. Building a Tauri host here
  produces untrusted or no output, so nothing is published.
- The browser web build is **not** a PC app: it has no native host APIs, no tray/start menu
  integration and no installer. It is not offered as a substitute download.

**What it is meant to be**

- A native-feeling glass launcher that runs **on top of** Windows, macOS or Linux: a device-like
  home surface, app discovery and honest host controls. It is not a replacement OS and never
  claims to be one.

**What would unblock it**

- A working Rust + MSVC (or cross-compilation) toolchain, `npm run tauri build` succeeding, a
  smoke test on a clean VM, then a SHA-256 hash published next to the installer.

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
| Windows / macOS / Linux PC | Desktop source only (`desktop/`), unbuilt | No. Companion launcher when built. | No PC installer built. |
| Bare-metal PC (NITRO Linux) | `os/linux/` scaffold only | Not yet. Arch Linux remix scaffold, no ISO, cannot run Windows apps out of the box. | No ISO built or booted. |

## 5. Update channels (so nobody is misled)

- **Android (phones, tablets, TV boxes):** the in-app update centre reads
  `update/manifest.json` from the repository's `main` branch, downloads the APK for its own
  edition over HTTPS, verifies SHA-256 and hands it to Android's package installer. NITRO
  updates the NITRO app only.
- **PC and Linux:** no update channel exists yet because no build exists. When builds exist,
  they will get their own signed manifest entries and hashes.
- **No app stores:** NITRO is distributed by direct download only. No Play Store, App Store,
  Samsung Galaxy Store, Amazon Appstore or TV store listings exist.

## 6. Related

- [0.4.0 release notes](NITRO_0_4_0_RELEASE_NOTES.md)
- [Install & device guide](INSTALL_AND_DEVICE_GUIDE.md)
- [TV install & debloat guide](TV_INSTALL_DEBLOAT_GUIDE.md)
- [`os/linux/README.md`](../os/linux/README.md)

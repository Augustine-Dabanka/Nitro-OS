# NITRO Linux — experimental distribution scaffold

> **Status: scaffold only. No ISO has been built, booted or verified.**
> There is no `NITRO-Linux-0.4.0.iso` download, because building and testing an
> installable image needs an Arch Linux build host with `archiso`, a VM/UEFI
> target and several GB of disk — none of which the release machine provided.

NITRO Linux is the long-term direction for "NITRO as a PC system that can replace
Windows on a PC you own". This folder is the first honest piece of that work: a
reproducible Arch Linux + `archiso` profile overlay and a Calamares installer
template that a Linux builder can run to produce a **test image**.

## What is actually here

| Path | Purpose |
| --- | --- |
| `build-iso.sh` | Copies Arch's stock `releng` archiso profile, overlays the files below, appends packages and runs `mkarchiso`. Refuses to run anywhere without `archiso`. |
| `profile/packages.x86_64` | Extra packages: Xorg, Openbox, Chromium (kiosk shell), NetworkManager, Calamares, fonts, tools. |
| `profile/airootfs/` | Live-session overlay: auto-login → `startx` → Openbox → `nitro-session`, plus the self-contained NITRO glass start page (`/opt/nitro/index.html`) and Openbox menu/keybindings. |
| `calamares/` | Calamares settings, NITRO branding and module configs used to install the live system to disk. |
| `shell/` | Source for the static `/opt/nitro` glass shell page. |

## What NITRO Linux is — and is not

- It is an **Arch Linux remix**: stock Linux kernel, stock Arch packages, an
  Openbox session and a Chromium-hosted NITRO start page. No custom kernel, no
  custom init, no Android runtime and no proprietary blobs are included.
- It **cannot run Windows `.exe` programs** out of the box. Wine/Proton is not
  bundled; "replacing Windows" today means a Linux desktop that runs Linux apps
  and the web, with a NITRO-style shell on top.
- The installed system uses stock LightDM + Openbox. A native NITRO desktop
  shell for Linux is not written yet; the desktop Tauri shell in `desktop/`
  targets Windows/macOS/Linux hosts but has not been compiled or packaged.
- The Calamares configuration is a **template**. It mirrors Calamares' standard
  sequence, but it has never been executed; expect to debug it on the first real
  build.
- Nothing here flashes firmware, modifies a TV, or touches an existing Windows
  installation. You can only lose data if you point the installer at the wrong
  disk — test in a virtual machine first.

## Building a test image (on Arch Linux)

```bash
sudo pacman -S archiso calamares
sudo ./build-iso.sh
# image(s) land in ./out/
```

`build-iso.sh` needs roughly:

- Arch Linux (or an Arch-based host) with `archiso` installed
- root (for `mkarchiso` and loop mounts)
- ~12 GB free disk space, 4 GB+ RAM recommended
- `qemu-desktop` / `qemu-full` (or real UEFI hardware) to boot the result

Smoke-test the result in QEMU before writing it to any USB stick:

```bash
qemu-system-x86_64 -enable-kvm -m 4096 -smp 2 \
  -drive file=out/nitro-linux-0.4.0-x86_64.iso,format=raw,if=virtio \
  -boot d
```

(Use UEFI/OVMF firmware for an EFI test; the stock `releng` profile builds
BIOS + UEFI images.)

## Roadmap (not shipped)

1. Build and boot the image in QEMU; fix packaging and Calamares issues. ✅ *not started*
2. Add a real NITRO Linux desktop shell instead of the Chromium start page. ✅ *not started*
3. Publish a signed ISO with SHA-256 next to the Android downloads. ✅ *not started*
4. Only then talk about "installing NITRO instead of Windows" in public copy.

See `docs/NITRO_LINUX_AND_PC_OS.md` for the product-level honest status.

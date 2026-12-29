# NITRO

## Latest: NITRO 0.4.0 "Smart Home"

Three separately built, release-signed Android editions — one file per platform — plus a Windows PC companion built by CI, a rebuilt control centre, an in-app direct update channel, and honest Linux status. All three Android editions share package `dev.nitroos`, versionCode `6`, and the same release signing key, so installing one replaces whichever NITRO edition is already on that device (preferences are kept). **No app stores** — direct downloads only.

| Platform | Download | Edition | SHA-256 |
|---|---|---|---|
| Android phones & tablets | `NITRO-Mobile-0.4.0-remaster-release.apk` (1,041,321 bytes) | `0.4.0-remaster` | `AAEE2FB827FCD4CC17DEF24FEF765D0BA83D1D634FE92934D71F956CA1C3F33D` |
| Android TV / Google TV | `NITRO-TV-Launcher-0.4.0-release.apk` (1,040,761 bytes) | `0.4.0-remaster-tvlauncher` | `F6A011A7C3A0FBE759E277031AD7A73237EDD2C56B0B777CD556806585C37F0B` |
| Android TV / Google TV (preview) | `NITRO-TV-OS-Experience-0.4.0-preview.apk` (1,040,801 bytes) | `0.4.0-remaster-tv-os-preview` | `3392CF78C4A58E708CE11C2660E544AD766787491F81674C4C2AF22C5E2DBDA1` |
| Windows 10/11 x64 PC | `NITRO-PC-0.4.0-windows-x64.msi` (2,977,792 bytes, **unsigned**) | PC companion `0.4.0` (Tauri 2 + Rust + TypeScript) | `FD54A928321D6D8AD2B3A7A40A8C650789E5E1086FAD123F455B69B60F5A8BA1` |
| macOS / Linux PC companion | — | Source in `desktop/`; no macOS/Linux bundle published yet | — |
| Bare-metal x86-64 PC | — | NITRO Linux: Arch + archiso + Calamares **scaffold only** | no ISO built |

**Downloads:** [GitHub Releases v0.4.0](https://github.com/Augustine-Dabanka/Nitro-OS/releases/tag/v0.4.0) · **Update manifest (in-app):** [`update/manifest.json`](update/manifest.json) on `main`

- **0.4.0 highlights:**
  - **Smart Home (new default):** wallpaper-first home with a crisp backdrop, one hero combining large clock, date, live weather and your **next alarm**, a 4-column app grid (suggested apps until you pin your own) and a **Smart search** pill that opens the library with category-aware search. Classic Home (separate glass widgets + pinned row) stays one switch away in Settings → Home & app library.
  - **Metropolis typeface & Glass icons:** public-domain Metropolis (Light/Regular/Medium/SemiBold) is bundled and selectable (System stays default). A new **Glass** icon style joins Adaptive and Circular — NITRO never redraws third-party logos.
  - **Control centre rebuilt:** live clock header, large Wi-Fi and Bluetooth cards, eight round quick toggles (Flashlight, Do Not Disturb, Battery, Network, Alarm, Wallpaper, Edit widgets, Settings), and real **brightness** (`Settings.System`, needs "Modify system settings") and **media-volume** (`AudioManager`; reads "Fixed" where the device controls volume) sliders. Every control calls a real Android API or opens the system surface that owns it — no fake toggles.
  - **Transitions & motion:** shared rise/fade/pop window transitions between screens, staggered card/tile entrances, springy press feedback; respects Android's reduce-motion setting. Wallpaper changes are picked up when you return home.
  - **In-app update centre (direct channel, no store):** Settings → **Updates & security** reads `update/manifest.json` over HTTPS, offers an update only when the edition's `versionCode` is newer, streams the APK, verifies **SHA-256** against the manifest, and hands the verified file to Android's package installer through NITRO's own private `NitroUpdateProvider`. It updates **NITRO only** — never Android itself, the kernel or your device maker's security patches.
- **Guides:** [Install & Device Guide](docs/INSTALL_AND_DEVICE_GUIDE.md) · [TV Install, Debloat & webOS Guide](docs/TV_INSTALL_DEBLOAT_GUIDE.md) · [PC & NITRO Linux Status](docs/NITRO_LINUX_AND_PC_OS.md) · [0.4.0 Release Notes](docs/NITRO_0_4_0_RELEASE_NOTES.md) · [0.3.1 Release Notes](docs/NITRO_0_3_1_RELEASE_NOTES.md)
- **Download center:** run `node site/server.cjs` from the repo root and open `http://127.0.0.1:8791` for per-platform cards (five: mobile, TV launcher, TV OS preview, PC, NITRO Linux), SHA-256 checks computed from the files on disk, a guides viewer and an interactive browser preview.
- **Build status:** unit + Robolectric API 35 tests pass on all three editions (mobile 64 passed + 1 TV-only skipped, TV Launcher 57 passed, TV OS preview 57 passed); APK Signature Scheme v2, `zipalign -c -p 4` and manifest badging verified. **Not tested on physical hardware** — no phone, tablet or TV was attached to the build machine, and the in-app download → installer handoff still needs a real device.
- **Launcher or OS?** Today NITRO is a glass-led **launcher and app suite** on Android, a **Windows PC companion that runs on top of Windows**, and an experimental Linux scaffold. "OS" is the brand and design language. An Android APK cannot replace Android, the kernel or OEM services, and it does not install Android security patches. The TV edition called **NITRO TV OS Experience** is an OS-*style* app shell on Android TV — never a ROM, firmware or kernel.
- **PC (Windows x64; macOS/Linux later):** `desktop/` holds the Tauri 2 + TypeScript/Vite companion (106 vitest tests; Rust host for Start Menu app discovery/launch, home-scoped Files, launch at login and Windows Settings links). The **Windows x64 MSI** (`NITRO-PC-0.4.0-windows-x64.msi`, 2,977,792 bytes, SHA-256 `FD54A928…8BA1`) is built by GitHub Actions CI on `windows-latest` and is **unsigned**, so SmartScreen may warn. Verified so far: SHA-256, MSI metadata (NITRO PC 0.4.0), administrative extraction, and a 10-second smoke launch of `nitro-desktop.exe` (window opened, WebView2 started). Not yet installed through the full MSI wizard on a clean machine; macOS/Linux bundles are not published. The local GNU `rustc` toolchain here crashes in Tauri's build script, so CI is the supported build path.
- **NITRO Linux (experimental):** `os/linux/` holds an Arch Linux + `archiso` profile overlay, an Openbox/Chromium live session with a static NITRO glass start page, a Calamares installer **template** and `build-iso.sh` (Arch hosts only). **No ISO has been built, booted or verified**, and it cannot run Windows `.exe` apps out of the box. It is not a Windows replacement yet.

## Android APK downloads

**Releases:** [View NITRO releases](https://github.com/Augustine-Dabanka/Nitro-OS/releases)

The Android CI pipeline ([`android-build.yml`](.github/workflows/android-build.yml)) runs unit tests, compiles the three debug APKs and publishes a rolling **CI prerelease** of debug-signed debug APKs when checks pass. CI prereleases are debug-signed and are not the release builds listed above; the release-signed 0.4.0 files are attached to `v0.4.0`. API 35 emulator startup runs independently: if the hosted emulator cannot boot within the timeout, that infrastructure limitation is recorded and the APK build can still be published. If the emulator boots and instrumentation tests fail, publication is blocked.


**NITRO is evolving into a cross-device launcher experience.** The immediate desktop milestone is a native-feeling PC launcher that runs on top of an existing host operating system. It is an application, not a Linux distribution, replacement OS, or firmware image. The longer-term bare-metal direction is the separately scoped NITRO Linux scaffold in [`os/linux/`](os/linux/README.md).

The Android experience remains part of the project. The longer-term ambition is to build a broader NITRO platform and, only after the launcher products are mature and the engineering, security, hardware and distribution requirements are proven, explore a standalone NITRO OS that organisations could deploy.

## Product direction

NITRO should feel like a cohesive device experience rather than a reskinned Windows desktop or a generic Linux desktop environment. The PC launcher will provide its own home surface, app discovery, navigation and system-facing controls while respecting the host operating system's security boundaries.

**Current milestone: NITRO PC launcher**
- Runs as a desktop application over Windows, macOS and Linux.
- Does not replace, boot instead of, or claim to be the host operating system.
- Provides a device-like home screen and an optional desktop workspace.
- Opens applications adaptively: full-screen-first on smaller displays and resizable windows on larger displays, with user override.
- Keeps host OS integration honest: unsupported privileged actions must be unavailable or clearly explained, never represented by fake working controls.

**Longer-term direction**
- Bring a consistent NITRO identity and selected shared experiences to Android and PC.
- Consider shared accounts, preferences, themes and sync after the local experiences are stable.
- Explore a standalone, enterprise-capable NITRO OS only as a later, separately scoped programme. It is not part of the current PC launcher deliverable.

## Confirmed NITRO PC design decisions

These are decisions confirmed during product clarification and are the current design baseline:

| Area | Decision |
|---|---|
| Overall experience | Hybrid: device-like home by default, applications in adaptive windows, optional desktop workspace |
| Home-screen layout | Spacious and minimal: large app icons, generous spacing, restrained dock, few useful widgets |
| Application opening | Adaptive: full-screen by default on smaller displays; resizable windows on larger displays; user can switch modes |
| Navigation | Hybrid: bottom dock on the home screen; compact side rail within the workspace |
| App launcher | Hybrid library: spacious icon grid by default, optional categories, pinned/frequent apps and integrated search |

**Still being decided:** Quick Settings / Control Centre presentation, detailed system surfaces, widget scope, window-management behaviour, app-launch integration and platform-specific capabilities. Do not treat undecided items as approved specifications.

## Experience principles

1. **Launcher first.** Build a complete, reliable launcher over the host OS before considering an operating-system replacement.
2. **Own product identity.** NITRO must not look like Windows with a wallpaper change or a generic Linux desktop theme.
3. **Spacious by default.** Use intentional negative space, clear hierarchy, large legible app targets and restrained information density.
4. **Adaptive interaction.** Support mouse, keyboard and touch; respond to screen size, orientation, scaling and multi-display setups.
5. **Consistent navigation.** The home dock and workspace side rail should feel like parts of one coherent system.
6. **Real functionality.** Every control must work, be explicitly unavailable, or be clearly labelled as planned. No fake toggles or simulated system privileges.
7. **Performance and accessibility.** Respect host resources, keyboard navigation, focus visibility, reduced motion, scaling and assistive technologies.
8. **TFTW.** Test → Fail → Fix → Test again. A successful compile is not proof of a complete experience.

## Current desktop implementation

The NITRO PC companion is built with **Tauri 2, Vite and TypeScript** from `desktop/`. It is a glass-led launcher/foundation that runs on top of the host OS, not a finished desktop environment.

The 0.4.0 companion includes a glass Home surface, app library, Files workspace, onboarding and settings in `desktop/` (106 `vitest` tests for domain/state logic), plus a Rust host for Windows Start Menu app discovery and launch, home-folder-scoped Files browsing/opening, HKCU Run launch at login and Windows Settings links. A **Windows x64 MSI** is built by GitHub Actions CI (`desktop.yml`, `windows-latest`, MSVC) and published on the v0.4.0 release. The installer is **unsigned**; the MSI wizard has not been completed on a clean machine, and only a 10-second smoke launch of the extracted `nitro-desktop.exe` was performed on the release machine. macOS and Linux bundles are not published yet.

Not yet complete or verified:
- Real window lifecycle, focus, resizing, snapping and multi-window behaviour.
- File management beyond the home-folder allowlist.
- Native notifications and system tray/menu-bar integration.
- Direct quick-settings control for Wi-Fi, Bluetooth, sound and brightness (the app opens the relevant Windows Settings pages instead of faking toggles).
- Accounts, cross-device sync and shared Android/PC preferences.
- Multi-monitor, touch, keyboard-only and accessibility QA.
- Signed installers, update flow, uninstall flow and clean-machine install validation.

The future bootable USB / standalone OS ambition is explicitly separate from this desktop application milestone; the first scaffold for it lives in [`os/linux/`](os/linux/README.md) and has never been built or booted.

## Android project context

The repository also contains an Android/Kotlin codebase and ongoing launcher work. Android remains an important NITRO client, but Android-specific system privileges and APIs must not be confused with desktop host integration. A normal Android application cannot silently replace protected system components or the kernel. Deeper integration may require supported roles, permissions, device-owner provisioning, OEM/system privileges or a separately engineered firmware programme.

The existing Android prototype must be audited and tested before any feature is described as stable. The desktop launcher does not automatically make the Android build complete or device-verified.

## Platform and engineering reality

- Desktop application host targets: Windows, macOS and Linux.
- Desktop foundation: Tauri 2, Vite and TypeScript; Rust is used for the Tauri host layer.
- Android codebase: Kotlin, native Android APIs and Gradle Kotlin DSL.
- The host OS remains responsible for protected services, application security, drivers, updates and system policy.
- System controls must use supported host APIs and permissions. Where an API is unavailable, explain the limitation and provide a legitimate route to the host settings.
- Future enterprise/standalone OS work requires its own architecture, security model, hardware support matrix, deployment and update strategy, management controls, support model and compliance review.

## Design workflow

1. Audit the actual repository and classify code as reusable, refactorable or legacy.
2. Maintain a clear product decision record and mark each item as confirmed, open or superseded.
3. Define user flows, information architecture and low-fidelity wireframes before implementation.
4. Produce high-fidelity screen designs and review the complete flows before major UI builds.
5. Implement one complete vertical slice at a time, with realistic content and functional interactions.
6. Validate laptop, desktop, tablet/touch and multi-monitor layouts.
7. Capture screenshots and perform visual QA; iterate until hierarchy, spacing, typography and responsive behaviour are correct.
8. Run automated checks and test packaged builds on real host platforms and devices.

## Status and release language

Use these labels consistently:
- Planned
- Design in progress
- Designed
- In implementation
- Implemented
- CI verified
- Host/device verified (name the exact platform, device and OS version)
- Stable

A GitHub Actions build proves only the checks that actually ran. Do not distribute installers or APKs as stable releases until required CI jobs pass, artifacts are verified, installation/update flows are tested, and target-platform verification is documented. Distinguish emulator testing from physical-device testing.

## License

Apache-2.0. See [LICENSE](LICENSE). Bundled Metropolis fonts are public domain (UNLICENSE); see [`third_party/Metropolis/UNLICENSE.txt`](third_party/Metropolis/UNLICENSE.txt).

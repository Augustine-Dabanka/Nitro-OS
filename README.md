# NITRO

## Latest: NITRO Glass Remaster 0.3.1

Three separately built, release-signed Android editions — one file per platform — plus an honest PC status. All three share package `dev.nitroos`, versionCode `5`, and the same release signing key, so installing one replaces whichever NITRO edition is already on that device (preferences are kept).

| Platform | Download | Edition | SHA-256 |
|---|---|---|---|
| Android phones & tablets | `NITRO-Mobile-0.3.1-remaster-release.apk` (830,449 bytes) | `0.3.1-remaster` | `6D2D5907EE7C96B17754815AE3BD04FAA0F10219F2A975874E59302902F01D47` |
| Android TV / Google TV | `NITRO-TV-Launcher-0.3.1-release.apk` (830,013 bytes) | `0.3.1-remaster-tvlauncher` | `36355EA79502FBDD8626A2B848528ED2CFE614F3C4AA7E3B6A41100E9BCD795C` |
| Android TV / Google TV (preview) | `NITRO-TV-OS-Experience-0.3.1-preview.apk` (830,021 bytes) | `0.3.1-remaster-tv-os-preview` | `D2D011112BDB04ED36DDBC3D90887A4F31D27FA52828C96825E913F2EF5DB36A` |
| Windows / macOS / Linux | — | PC companion in development | no build published |

- **What 0.3.1 fixes:** the instant close reported on 0.3.0. `applyBarIcons()` read `window.insetsController` before the window had a decor view; on Android 11+ `PhoneWindow.getInsetsController()` then dereferenced a null decor during `onCreate()`. Fixed in `app/src/main/java/dev/nitroos/NitroUi.kt`; Robolectric API 35 startup tests now render every entry screen and pass on all three editions.
- **TV editions:** **NITRO TV Launcher** is the everyday D-pad launcher. **NITRO TV OS Experience** is an OS-style shell **preview** with a one-time welcome and immersive presentation — still an Android app on Android TV, not a ROM, firmware or kernel. Both TV APKs are TV-only: no phone/dialer components and no `CALL_PHONE` permission.
- **Download center:** run `node site/server.cjs` from the repo root and open `http://127.0.0.1:8791` for per-platform cards, SHA-256 checks computed from the files on disk, a guides viewer and an interactive browser preview.
- **Guides:** [Install & Device Guide](docs/INSTALL_AND_DEVICE_GUIDE.md) · [TV Install, Debloat & webOS Guide](docs/TV_INSTALL_DEBLOAT_GUIDE.md) · [0.3.1 Release Notes](docs/NITRO_0_3_1_RELEASE_NOTES.md)
- **Build status:** unit tests — mobile 53/53 passed (1 TV-only test skipped), TV Launcher 48/48, TV OS preview 48/48; v2 signature, zipalign and manifest badging verified; **not yet tested on physical hardware** (no phone, tablet or TV attached to the build machine).
- **Launcher or OS?** Today NITRO is a glass-led **launcher and app suite** on Android plus a PC companion in development — "OS" is the brand and design language. A real standalone NITRO OS (own kernel/system image, drivers, updater, security model) is a separate, later programme; see [docs/NITRO_0_3_1_RELEASE_NOTES.md](docs/NITRO_0_3_1_RELEASE_NOTES.md).
- **PC (Windows/macOS/Linux):** source and glass UI are in `desktop/`, but there is **no PC installer yet** — the Tauri Rust build script crashes with `STATUS_ACCESS_VIOLATION` on the build machine and no MSVC linker is installed. No unverified PC download is offered.

## Android APK downloads

**CI builds:** [View NITRO Android APK releases](https://github.com/Augustine-Dabanka/Nitro-OS/releases)

The Android CI pipeline publishes a downloadable prerelease of three debug APKs (mobile, tvlauncher, tvos) when unit tests and APK compilation pass. API 35 emulator startup (mobile variant) runs independently: if the hosted emulator cannot boot within the timeout, that infrastructure limitation is recorded and the APK build can still be published. If the emulator boots and instrumentation tests fail, publication is blocked. CI prereleases are debug-signed and not stable or physical-device-verified releases.


**NITRO is evolving into a cross-device launcher experience.** The immediate desktop milestone is a native-feeling PC launcher that runs on top of an existing host operating system. It is an application, not a Linux distribution, replacement OS, or firmware image.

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

The desktop foundation is being developed on the `feature/nitro-desktop-foundation` branch using **Tauri 2, Vite and TypeScript**. It is an early shell/foundation, not a finished launcher.

The current foundation includes a custom monochrome workspace shell, navigation and mode-switching concepts, search and responsive layout work, plus CI workflows intended to package Windows, macOS and Linux builds. These capabilities must be verified by CI and real platform testing before they are described as ready.

Not yet complete or verified:
- Native app discovery and reliable application launching on each host OS.
- Real window lifecycle, focus, resizing, snapping and multi-window behaviour.
- File-management integration and permissions.
- Native notifications and system tray/menu-bar integration.
- Quick Settings integrations for Wi-Fi, Bluetooth, sound, brightness and battery where host APIs permit.
- Accounts, cross-device sync and shared Android/PC preferences.
- Multi-monitor, touch, keyboard-only and accessibility QA.
- Signed installers, update flow, uninstall flow and platform-specific release validation.

The future bootable USB / standalone OS ambition is explicitly separate from this desktop application milestone.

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

Apache-2.0. See [LICENSE](LICENSE).

# Nitro OS

## Android APK downloads

**[View NITRO Android APK releases](https://github.com/Augustine-Dabanka/Nitro-OS/releases)**

The Android CI pipeline publishes a downloadable APK prerelease when unit tests and APK compilation pass. API 35 emulator startup is run separately: if the hosted emulator cannot boot, the build can still be published with that limitation clearly recorded. If the emulator boots and instrumentation tests fail, publication is blocked. CI prereleases are not stable or physical-device-verified releases.


**NITRO begins as a complete native Android launcher and companion app.** The first milestone is a polished, daily-usable home-screen experience. The longer-term ambition is to expand into a broader device environment and, subject to hardware and platform feasibility, a complete Android-based OS.

The first release is intentionally launcher-first: One UI-inspired home and app drawer, system-following light/dark appearance, search, categories, favourites, dock, and configurable launcher gestures. Companion features such as device insight and app review are integrated alongside it. OS-level surfaces are a later phase.

## Product definition

A user should be able to enter Nitro and feel that they have moved into a different operating environment — not merely opened another app grid. The environment should feel complete, responsive, consistent, and intentional across phone and tablet form factors.

The host operating system remains installed and in control of the device's protected services. Nitro runs as an experience layer on top of that host. This distinction is fundamental:

- **Product identity:** an alternate operating environment / OS experience layer.
- **Initial technical host:** Android devices.
- **Not the product:** an Android launcher marketed as a new OS.
- **Not currently claimed:** a replacement firmware, custom ROM, kernel, hypervisor, virtual machine, or native iOS runtime.

Nitro can only control or replace system-level surfaces where the host platform exposes supported APIs, permissions, roles, or device-owner/system privileges. Where the host prevents an operation, Nitro must provide an honest alternative rather than simulate a working control.

## Experience principles

1. **A complete launcher, not a mock screen.** Deliver a coherent, daily-usable launcher and companion experience before expanding the platform scope.
2. **One coherent Nitro identity.** Study useful interaction principles from One UI, ColorOS and iOS, but do not copy their screens, icons, assets, typography or branding.
3. **Context before decoration.** Every surface has a clear purpose, hierarchy, state model and navigation relationship.
4. **Motion with meaning.** Transitions should communicate spatial relationships and state changes; 3D depth is used selectively, not as a performance-heavy gimmick.
5. **Adaptive by design.** Phone, tablet, foldable, portrait, landscape, large text and accessibility settings are first-class constraints.
6. **Honest capability boundaries.** Every control must be implemented, explicitly unavailable, or clearly marked as a concept. No fake toggles.
7. **TFTW.** Test → Fail → Fix → Test again. A successful compile is not proof of a complete experience.

## Core experience surfaces

The following is the intended product scope, not a claim that these surfaces are implemented:

- **Environment Home:** a spatial, glanceable starting point and navigation hub.
- **Lock / Entry Experience:** a Nitro-branded entry surface, subject to host lock-screen restrictions.
- **Notification Centre:** notification grouping, prioritisation, history and actions where host APIs permit.
- **Control Centre:** device controls, brightness, volume, connectivity shortcuts and contextual controls where supported.
- **App Space:** app discovery, organisation, search, favourites and task entry.
- **Personalisation Studio:** layout, appearance, motion, depth, widgets and interaction preferences.
- **Device Context:** device status, supported capabilities, performance-aware presentation and diagnostics.
- **Environment Switching:** a clear way to enter and leave Nitro without pretending the host OS has been replaced.

## Current implementation status

The repository currently contains an older Android application prototype, including a launcher-style home activity, a device companion dashboard, app inventory/cleanup handoff, and experimental interface modules. **That implementation does not yet represent the product defined above.**

The current source is being treated as a legacy technical base to audit and selectively reuse. It must not be described as a finished Nitro environment. The next work is product architecture, reference-led design, interaction specification, and a deliberate rebuild of the experience layer.

Use the status labels below consistently:
- Planned
- Design in progress
- Designed
- In implementation
- Implemented
- CI verified
- Device verified (name the exact device and host OS version)
- Stable

## Platform and engineering reality

- Initial host platform: Android.
- Existing codebase: Kotlin, native Android APIs, Gradle Kotlin DSL.
- Current prototype baseline: minSdk 26, target SDK 35; this is a property of the legacy codebase, not a final product compatibility promise.
- A normal application cannot silently replace Android's protected lock screen, system notification shade, system settings, package installer, security model, or kernel.
- Deeper integration may require platform-signed/system privileges, device-owner provisioning, OEM partnerships, or a separately engineered firmware build. Each route requires feasibility and security review.
- Nitro does not claim to boot Apple iOS, run IPA applications, or replace the host OS.

## Design workflow

1. Audit the actual repository and classify code as reusable, refactorable, or legacy.
2. Confirm the target device matrix and host-platform capability boundaries.
3. Review the user's supplied screenshots and videos as primary design references.
4. Define the Nitro visual system, spatial model, surfaces, states and motion rules.
5. Create low-fidelity flows and high-fidelity Figma screens before rebuilding UI code.
6. Validate phone and tablet layouts, including interaction and accessibility states.
7. Implement one complete vertical slice at a time and verify it on devices.

## Quality and release

A GitHub Actions build proves only the checks that ran. It does not prove that Nitro behaves like a coherent environment or that system-level integrations work. Device verification and documented capability tests are required before any feature is called stable.

The repository's release pipeline is separate from product readiness. Do not publish an APK as a stable Nitro OS release until the new product direction has been implemented and verified.

## License

Apache-2.0. See [LICENSE](LICENSE).

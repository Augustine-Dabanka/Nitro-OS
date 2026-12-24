# NITRO Cross-Device Product Baseline

**Status:** Approved product direction; implementation audit and screen-level design are the next delivery activities.
**Applies to:** NITRO Mobile (Android/Kotlin) and NITRO PC (Tauri 2, Rust, Vite, TypeScript).
**Authority:** This decision record supersedes conflicting older visual-direction notes where explicitly stated below. It does not claim that any listed capability is already implemented.

## Product commitment

NITRO is an actual product under active development. Do not treat the main deliverable as a throwaway prototype, mock UI, debug APK, or simulated system environment. Internal debug artifacts may be used for engineering diagnosis only and must never be represented as release builds. Features must be implemented against real platform APIs, or clearly reported as unsupported/planned. Preserve working repository foundations; redesign does not authorize destructive deletion of useful engineering.

NITRO PC in the current milestone is a desktop application hosted by Windows, macOS or Linux. It is not a replacement operating system, firmware image, Linux distribution or bootable environment. NITRO Mobile is an Android application/environment; privileged system integration is conditional on documented platform, OEM, device-owner or firmware capabilities.

## Approved cross-device design decisions

| # | Area | Approved direction | Requirements |
|---|---|---|---|
| 01 | Visual identity | Hybrid NITRO identity | Combine desktop refinement, mobile usability, polished interaction and expressive visual language without cloning a vendor OS. |
| 02 | Cross-device relationship | Shared identity, native experiences | Share brand, tokens, typography roles, icon principles and motion philosophy; design separate mobile and PC layouts for their inputs and form factors. |
| 03 | Surface materials | Adaptive glass and depth | Persistent surfaces use readable opaque/tinted material; temporary surfaces may use restrained translucency; provide solid fallbacks and avoid excessive blur. |
| 04 | Colour and personalisation | Intelligent adaptive colour with manual overrides | Wallpaper-derived semantic palettes plus user accent override; maintain contrast and coherent light/dark palettes. |
| 05 | Light/dark mode | Intelligent automatic mode | Follow system preference or user schedule, with manual override and smooth, non-flashing transitions. |
| 06 | Typography | Adaptive native typography | Use platform-native typography and rendering (Android-native on Mobile; Segoe UI Variable on Windows where appropriate on PC) with shared hierarchy and accessibility scaling. |
| 07 | Iconography | Highly expressive iconography | Distinctive NITRO icon family, selective layered symbols and meaningful animation; retain small-size clarity and accessibility. |
| 08 | Motion | Adaptive hybrid motion | Quiet/fast everyday feedback; expressive major transitions; adapt to hardware, input mode, power and reduced-motion settings. |
| 09 | Sound and haptics | Adaptive sensory feedback | Subtle routine feedback, stronger meaningful confirmations, original NITRO sounds, hardware-aware haptics and independent user controls. |
| 10 | Notifications | Intelligent adaptive notifications | Smart grouping, priority-aware interruptions, supported inline actions, quiet periods, user controls and no silent loss of essential alerts. |
| 11 | Quick Settings / Control Centre | Adaptive hybrid control centre | Essential controls first, expandable advanced controls, customisable supported tiles and device-specific layouts; every control must invoke a real supported capability. |
| 12 | Personalisation | Adaptive personalisation | Intelligent defaults, wallpaper-aware appearance, flexible layouts, built-in themes and governed extension/theme support. |
| 13 | Home and desktop content | Spacious adaptive workspace | Clean, spacious defaults; carefully selected useful information; optional widgets, pinned apps and contextual shortcuts; reveal more content when display space supports it. Avoid clutter. |

## Existing product decisions retained

- NITRO PC: customisable startup; spacious home; adaptive application opening (full-screen-first on smaller displays, resizable on larger displays); hybrid navigation (home dock plus workspace side rail); hybrid app launcher (spacious grid, optional categories, pinned/frequent apps and integrated search).
- NITRO Mobile: preserve the intended One UI-inspired separation between notification access and Quick Settings where Android navigation/gesture constraints permit; support phone, tablet and foldable layouts.
- No generic greeting copy, fake widgets, fake controls, placeholder system data or simulated privileged actions.
- No emoji in product UI; use a coherent icon system.
- Use screenshot-based visual QA and the TFTW loop: test, fail, fix, test again.

## Engineering and release rules

1. Audit current Android and desktop code before replacing or extending it. Classify existing code as retain, refactor or replace with reasons.
2. Maintain separate platform implementations behind clear capability boundaries. Do not move Android privileged functionality into Flutter or a web layer merely for convenience.
3. Use documented public platform APIs by default. Privileged Android features require a specific capability assessment and documented signing/OEM/device-owner/firmware prerequisites.
4. NITRO PC native integrations must respect the host OS and Tauri 2 permission/capability boundaries.
5. Every control must be functional, clearly unavailable, or explicitly planned. Never fake system toggles or host privileges.
6. Build complete vertical slices with loading, empty, error, permission-denied and unsupported states.
7. Require unit tests, relevant integration tests, CI, packaged-install verification and named physical-device/host verification before claiming release readiness.
8. Clearly label debug, CI prerelease, signed release candidate and stable release artifacts. A debug APK is not a production release.
9. Never claim a feature is implemented, stable, secure, performant or device-verified without evidence.
10. Do not merge destructive or broad redesign work to main without review and passing checks.

## Next delivery sequence

1. Complete source audit for Android and desktop: entry points, architecture, UI composition, persistence, native integrations, tests, CI and current limitations.
2. Resolve conflicting legacy design documents by referencing this approved baseline.
3. Produce the full navigation map and low-fidelity wireframes for the first end-to-end flow, followed by high-fidelity screen designs and responsive states.
4. Implement the first real vertical slice in the existing repository, prioritising NITRO Home → App Library/Search → real application launch on each supported platform.
5. Add platform-native notifications and control surfaces only after capability discovery and permission flows are implemented.
6. Run TFTW QA: automated tests, build, install, runtime checks, screenshots, accessibility and performance.
7. Publish only artifacts whose build type, signing, test evidence and limitations are accurately described.

## Current verification snapshot

At the time this document was added, Android CI run #199 on `main` completed successfully (unit tests, debug APK compilation, API 35 emulator job and CI prerelease publication). This is CI evidence only. The workflow publishes a debug APK CI prerelease; it is not evidence of a signed stable production release or physical-device verification. See [run #199](https://github.com/Augustine-Dabanka/Nitro-OS/actions/runs/51556676885).

The repository README describes the desktop implementation as an early Tauri/Vite/TypeScript shell/foundation and explicitly lists native app discovery/launching, real window lifecycle, file integration, notifications, system tray, host controls and release validation as incomplete or unverified. Treat those statements as the current baseline until a fresh code audit proves otherwise.


## Brand architecture update — PSI DUCK

**Parent brand:** PSI DUCK (spelled as two words: PSI + DUCK; not PSY, and not Psyduck as one word).
**Product name:** NITRO OS.
**Recommended presentation:** PSI DUCK / NITRO OS.

PSI DUCK is the umbrella brand and NITRO OS is one product within that brand. Preserve the NITRO OS product name, repository identity and technical identifiers unless a separately approved migration explicitly changes them. Apply PSI DUCK to the parent-brand layer: brand lockups, about/legal surfaces, product documentation, future website and brand assets. Do not mechanically rename package IDs, application IDs, repository paths, signing identities, update channels or existing user data as part of a visual brand update. Audit trademark, domain, social-handle and naming availability before public commercial launch; an initial web search is not legal clearance.

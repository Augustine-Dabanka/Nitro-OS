# Nitro OS Official Product Roadmap and Release Cadence

## Product status

Nitro OS is the official product under active development. The primary Android application is not treated as a throwaway prototype. Every product surface is expected to meet the official standards in [NITRO_OFFICIAL_PRODUCT_STANDARDS.md](NITRO_OFFICIAL_PRODUCT_STANDARDS.md).

The product roadmap describes intended scope. It does not imply that all listed capabilities are already implemented or available.

## Product surfaces and delivery status

### 1. Nitro Home
**Status: Implemented foundation; ongoing product development.**

- Native Android home launcher and app discovery
- App search and smart category grouping
- Pinned favourites, hide/restore, dock shortcuts
- Responsive app grid, icon-size and label controls
- Wallpaper-aware backplate and light/dark semantic resources
- Next: persistent layout editing, folders, widget hosting, gestures, and expanded theme controls

### 2. Nitro Live Hub
**Status: In progress.**

- Expandable in-launcher activity surface
- Persistent countdown timer with 1, 5, 10 and 25-minute presets
- Opt-in third-party media-session discovery and playback controls using Android MediaSessionManager
- Explicit notification-listener permission explanation and settings handoff
- Media metadata and transport controls only; no notification-body or message-content reading
- Optional ongoing activity cards for supported notification categories; app name and category only, in-memory, disabled by default
- Next: call-state, navigation, downloads, charging and timer/alarm integrations
- Cross-app overlay remains a separate permission, policy, lifecycle, battery and OEM-compatibility review; it is not implied by the in-launcher feature

### 3. Nitro Glass Control Centre
**Status: Planned.**

- Nitro-owned quick-control surface
- Links and controls backed by supported Android APIs
- Clear distinction between direct controls and shortcuts into Android Settings
- Theme-aware, accessible and performance-aware glass materials

### 4. Nitro App Library
**Status: Implemented foundation; ongoing product development.**

- Installed-app discovery, search and categories
- Favourites and hide/restore
- Next: folders, custom sorting, richer category rules and library layout options

### 5. Nitro Personalisation Studio
**Status: Partially implemented.**

- Grid density, icon size and app-label preferences
- Light/dark semantic resource foundations
- Next: theme editor, icon packs where supported, wallpapers, gestures, motion controls, profile presets and backup/restore

### 6. Nitro Intelligence
**Status: Planned.**

- Optional user-invoked assistance and contextual actions
- Privacy-first design and explicit user control
- No hidden collection of messages, notification content, location or personal files

### 7. Nitro Device Insights
**Status: Initial read-only implementation.**

- Android version, manufacturer/model, CPU ABI, RAM, storage and display metrics where public APIs expose them
- Next: capability checks, build diagnostics, battery/thermal reporting only where reliable APIs exist, and clear unavailable states

### 8. Nitro Automation
**Status: Planned.**

- User-created routines and triggers
- Explicit permissions and visible execution history
- Android background execution and battery restrictions respected
- No silent system-setting changes or permission bypass

## Official implementation and release workflow

- Work from current `main` using focused feature branches.
- Inspect existing code and documentation before making changes.
- Keep pull requests cohesive and reviewable.
- Run Android CI after each coherent implementation stage.
- Fix failures before requesting merge.
- Do not force-push or merge without repository-owner approval.
- After merge, verify the main-branch build and update feature status.

## Status vocabulary

- **Planned** — not implemented.
- **In progress** — implementation is underway.
- **Implemented** — code exists; CI may still be pending.
- **CI verified** — relevant GitHub Actions build passed.
- **Device verified** — tested on a named device and Android version.
- **Stable release** — shipped in a tagged release after the official release gate.

A passing CI build does not establish real-device behavior. A debug APK artifact is not a stable public release.

## Weekly build schedule

GitHub Actions is configured to run the Android CI build every Friday and Saturday at 18:00 UTC (18:00 Ghana time):
- Install stable Android SDK components
- Build the debug APK
- Upload the APK as a GitHub Actions artifact
- Keep each artifact for 14 days
- Also run on pushes to main/work/feature branches and pull requests to main

Scheduled builds can be delayed or skipped by GitHub scheduling limits. Check the Actions page for the actual run status.

## Stable release gate

A stable public release requires:
1. CI build succeeds on the release commit.
2. APK artifact is present and downloadable.
3. Installation and first launch are verified on a physical device or emulator.
4. Primary launcher flows and lifecycle behavior are tested.
5. Permission grants, denials, revocation and recovery are tested.
6. No known release-blocking crashes or regressions remain.
7. Version code/name, changelog, README and release notes match the delivered build.
8. APK package identity and signing configuration are reviewed.
9. Release is tagged and published with supported-device and known-limitation notes.

## TFTW quality rule

**Test, Fail, Fix, Test Until It Works.** A successful compile is necessary, not sufficient. Each feature must be tested at the appropriate level and documented honestly.

## iDroid-inspired compatibility runtime requirements

This is a research checklist, not a claim that Nitro implements iOS execution. The current Nitro app remains a native Android environment shell. A genuine iDroid guest-runtime compatibility effort must be a separate, isolated native project.

### Host Android app and setup flow
- Capability preflight: ARM64 ABI, Android/Linux kernel capability, memory/storage budget, process limits and graphics feature checks
- Clear compatibility report with pass / fail / unknown and explanation
- Setup state machine: prerequisites, user-supplied or legally obtained firmware source, preparation, validation, boot, stop and recovery
- Firmware remains in app-private storage; never bundle Apple firmware, keys, proprietary frameworks or extracted system assets
- Pause/cancel/resume for long setup tasks, low-storage warnings and cleanup of temporary files
- No root, no bootloader unlock, no silent system changes and no promise that Android can remove OS process restrictions

### Native runtime modules to research and prototype
- ARM64 guest execution and ABI checks
- Mach-O executable and dynamic-library loader feasibility
- Guest address-space and memory mapping model
- Guest process/thread lifecycle
- BSD syscall compatibility dispatch
- Mach traps, Mach ports/rights/messages/port sets and MIG kernel-object request handling
- Shared guest state for process tables, IPC, memory entries and IOSurface-like resources
- Thread-local state, signal handling and guest/host context transitions
- kqueue/kevent, work queues, semaphores and timers
- dyld shared-cache and commpage compatibility research
- ARM instruction feature detection and any lawful, independently developed compatibility fallback
- IOKit registry and user-client abstraction
- Code-signing behavior research without bypassing Apple security for protected apps or services

### Host service bridges
- Display and framebuffer / surface lifecycle
- Touch, keyboard, volume and gesture event translation
- Android sensor access, only when user permission and OS rules allow
- Audio output and volume integration
- Battery state reporting using public Android APIs
- Network sockets and DNS bridge with explicit network policy
- Storage bridge with a guest-private directory and no broad access to user files
- GPU backend feasibility, Vulkan capability checks, CPU renderer fallback
- Haptics bridge only where supported and permitted
- Camera integration only with explicit permission and a documented guest API

### Compatibility, security and quality gates
- Host unit tests for every native module
- Guest test binaries before attempting system firmware boot
- Syscall, IPC, memory, loader and graphics conformance tests
- Fuzzing and malformed-input tests for firmware and guest executables
- Runtime crash isolation, watchdog, clean stop and recovery
- Resource caps, storage quotas, networking controls and process isolation review
- Compatibility matrix by Android version, CPU, kernel, RAM, GPU and device
- Benchmark CPU renderer and GPU paths; document battery and thermal impact
- Legal review of all upstream code, source tables, firmware workflow, app-install path and trademarks
- No App Store DRM circumvention, private Apple-service impersonation, activation bypass or unsupported claims

### iDroid-inspired host experience features
- Guided device compatibility check with transparent result
- Boot progress with actual measured stages, not fake percentages
- Guest status dashboard: stopped / preparing / booting / running / failed
- Guest display rotation and scaling controls
- Host/guest input mapping and accessibility controls
- Audio and haptics controls
- Resource usage and log viewer
- Export diagnostics only after user review/consent
- Backup/restore of Nitro settings and guest data, with storage warnings
- One-tap clean shutdown and recoverable crash state
- Feature capability flags and honest “not supported on this device” states

### Non-goals until a legally reviewed, tested runtime exists
- Claiming full iOS, iPhone or App Store compatibility
- Bundling Apple firmware or proprietary frameworks
- Unlocking or bypassing encrypted App Store IPAs
- Rooting the host phone or changing its system partition
- Hiding runtime activity from Android security controls
- Advertising GPU acceleration or hardware support before device tests confirm it

### Completion criteria for the runtime track
1. Architecture and legal review approved.
2. Host preflight works and accurately rejects unsupported hardware.
3. Native modules build reproducibly with documented toolchains.
4. Host unit tests and guest test harness pass.
5. Display/input/audio/network/storage bridges have independently verified behavior.
6. A user-provided, legally usable test guest boots in a controlled environment.
7. Compatibility is demonstrated on specific listed devices and builds.
8. Crash, isolation, privacy, battery and thermal behavior are reviewed.
9. Release notes list exactly what works and what does not.

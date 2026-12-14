# Nitro OS Differentiators and Weekly Build Cadence

## Purpose

Nitro OS should deliver a useful Android-hosted multi-environment experience now, while keeping the iDroid-inspired iOS compatibility runtime as a separate long-term research track.

The features below are Nitro product differentiators. They are not claims that iDroid lacks these capabilities in every form; iDroid primarily focuses on low-level iOS user-space compatibility, while Nitro can focus on host-device experience, usability, diagnostics, profile management and safe updates.

## Product features to build

### 1. Nitro Focus Deck
Task-oriented profiles such as Work, Study, Gaming, Travel and Minimal:
- User-selected apps, shortcuts and widget slots per profile
- Fast profile switching
- Optional user-controlled notification and display preferences
- No hidden changes to Android system settings

### 2. Nitro Profile Memory
- Persist each environment's wallpaper, layout, icon presentation and favorites
- Restore profile state when switching environments
- Provide reset-to-default and export/import settings
- Store settings locally by default

### 3. Nitro App Bridge
- Search installed launchable apps across profiles
- Launch apps using Android's supported intents
- Recent and favorite app shortcuts
- Show unavailable apps and explain why they cannot launch
- Never promise that Android apps or iOS apps run inside a compatibility guest unless actually supported

### 4. Nitro Device Insight
A read-only device capability panel:
- Android version and API level
- CPU architecture / ABI
- RAM and storage availability using public Android APIs
- Display size and density
- Supported feature flags and runtime prerequisites
- Build version and diagnostics status

Avoid inaccurate battery-health, thermal, GPU or chipset claims where Android does not expose reliable public data.

### 5. Nitro Privacy Compass
- Explain app permission categories in plain language
- Link to Android's supported permission and app-info settings
- Provide a local checklist for reviewing sensitive permissions
- Do not collect app usage, messages, location or personal files
- No permission bypass or silent revocation

### 6. Nitro Safe Cleanup
- Identify user-installed apps and system apps distinctly
- Search and filter app inventory
- Explain storage-cleanup limitations
- Launch Android App Info or uninstall confirmation for user apps
- Never silently delete system apps, bulk-uninstall, root, or claim to clear other apps' private caches without permission

### 7. Nitro Feature Lab
- Clearly mark experimental features
- Per-feature enable/disable controls
- Display prerequisites and known limitations
- Keep experimental runtime isolated from the main launcher
- Capture local diagnostics only with user consent
- Allow the user to reset experimental settings

### 8. Nitro Update Channels
- Stable: tested builds only
- Preview: early features, clearly marked as potentially unstable
- Build details: version, commit, build time and test status
- User-initiated APK installation through Android's normal package installer
- No silent install, no bypass of Android package security

### 9. Runtime Research Dashboard
For the future native compatibility project:
- Module status: planned, prototype, tested, unsupported
- Device/ABI compatibility matrix
- Runtime logs and crash diagnostics
- Guest image/firmware setup status only after legal review
- Never show fake progress or claim iOS guest boot/app compatibility before tests prove it

## Implementation order

1. Keep the Android app buildable and get a verified APK.
2. Add profile persistence and Focus Deck.
3. Add Device Insight and Privacy Compass using public Android APIs.
4. Improve App Bridge and Safe Cleanup.
5. Add Feature Lab and diagnostics.
6. Add update channels and release notes.
7. Build native runtime feasibility separately, with test harnesses before Android integration.
8. Attempt genuine iOS user-space compatibility only after architecture, licensing, isolation and device tests are ready.

## Weekly build schedule

GitHub Actions is configured to run the Android CI build every Friday and Saturday at 18:00 UTC (18:00 Ghana time):
- Install stable Android SDK components
- Build the debug APK
- Upload the APK as a GitHub Actions artifact
- Keep each artifact for 14 days
- Also run on pushes to main/work branches, pull requests to main, and manual workflow dispatch

A scheduled CI build is a build/test artifact, not automatically a public stable release. Nitro OS should publish a named release only after build success and device testing. Scheduled runs can be delayed or skipped by GitHub scheduling limits, so check the Actions page.

## Release gate

A build is eligible for a public release only after:
- CI build succeeds
- App launches on a real Android device or emulator
- Environment navigation and app launching are tested
- Permission behavior is reviewed
- Crash and log output is checked
- README and release notes accurately describe implemented features
- APK artifact is downloaded and verified

## Honest status labels

Use these labels consistently:
- Planned
- In progress
- Builds
- Tested on emulator
- Tested on named device
- Experimental
- Unsupported

Never use “complete”, “stable”, “iOS compatible” or “production ready” without evidence.

## iDroid-inspired compatibility runtime requirements

This is a research checklist, not a claim that Nitro implements iOS execution. The current Nitro app remains a native Android environment shell. A genuine iOS user-space compatibility effort must be a separate, isolated native project.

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

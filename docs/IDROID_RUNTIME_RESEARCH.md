# iDroid Runtime Research Strategy

## Goal
Nitro OS is focused on a native Android launcher. The iDroid compatibility effort is a separate, experimental research project. Do not turn runtime research into a fake launcher skin or claim guest execution before it is demonstrated.

## Reference study: tiann/iDroid
Public project: https://github.com/tiann/iDroid
Architecture notes: https://github.com/tiann/iDroid/blob/main/docs/architecture.md
Build notes: https://github.com/tiann/iDroid/blob/main/docs/building.md

The public iDroid project describes a highly advanced compatibility stack:
- Runs Apple's ARM64 user-space binaries on the Android device CPU rather than translating CPU instructions.
- Provides an independently implemented `ikernel` compatibility layer for XNU expectations.
- Intercepts guest system-call behavior and implements BSD calls, Mach traps, Mach IPC/MIG, event queues, process/workqueue behavior and selected IOKit services.
- Starts guest processes as Linux processes and coordinates shared guest kernel state in a shared memory arena.
- Prepares firmware images and dyld shared cache with a separate host-side preparation tool.
- Bridges hardware signals such as display, touch, audio, battery, sensors and networking into guest expectations.
- Translates Metal graphics work to Vulkan on supported Android GPUs, with software rendering fallback.
- Includes an Android host app for display/input/audio, setup, firmware staging and app installation.

This is not a normal launcher project. It is an operating-system compatibility implementation with a very large, device-sensitive surface area.

## Clean-room and licensing boundaries
- Nitro OS must not copy Apple's proprietary firmware, private frameworks, UI assets, or code.
- Firmware must not be bundled in Nitro OS. A future runtime must only support user-obtained firmware through a legally reviewed flow and respect Apple's licensing and distribution rules.
- Study public architecture and independently implement generic compatibility interfaces; do not copy third-party source without a deliberate license review and attribution.
- Do not promise App Store compatibility. Encryption, signing, private services, hardware assumptions and version changes can block apps.
- Do not claim a runtime works until it boots and is tested on specific supported devices.

## Nitro OS delivery phases

### Phase 1 — Nitro Home stability (current priority)
- Native Android launcher with a complete app library and user-customizable home surface.
- Original launcher design: home pages, favourites, categorized app library, search, widgets, folders and customization.
- Use Android public APIs for app discovery, launch, widgets, settings and permissions. Keep Android system security and lifecycle in control.
- Label each feature as implemented, limited by Android permissions, experimental or planned.

### Phase 2 — Modular host services
- Separate UI profiles from system integration.
- Add app inventory, app launch, profile persistence, capability checks and accessibility-conscious navigation.
- Use Android public APIs only; no silent privileged actions or hidden data collection.

### Phase 3 — Guest-runtime feasibility prototype
- Build a standalone ARM64 native research module, not a pretend toggle inside the launcher.
- Establish reproducible toolchain, unit tests and a guest syscall compatibility matrix.
- Start with a tiny independently authored ARM64 test guest and minimal process/memory/file abstractions.
- Add a Linux-hosted test harness before Android device integration.
- Document security isolation, resource limits, crash containment and device-specific requirements.

### Phase 4 — Firmware preparation and user-controlled setup
- Only after legal review, support an explicit user-provided firmware workflow.
- Validate image type, version, integrity, free storage and hardware compatibility before staging.
- Never silently fetch, bundle, decrypt or redistribute Apple firmware.
- Provide clear storage estimates, progress, cancellation, cleanup and diagnostic logs.

### Phase 5 — Graphics and hardware bridges
- Start with CPU framebuffer presentation and input mapping.
- Evaluate Vulkan interop and graphics translation independently; only claim acceleration on tested GPU/driver combinations.
- Add audio, battery, touch, sensors and networking as separate opt-in host bridges with strict permissions and tests.

### Phase 6 — Compatibility, testing and release
- Maintain a device matrix: Android version, ABI, chipset/GPU, RAM, storage, kernel features and known issues.
- Run unit tests, native tests, Android instrumentation, boot tests, suspend/resume, app lifecycle and stress tests.
- Publish only verified APKs and report failures honestly.

## Reality check
The full iDroid-like route involves low-level C/C++ and native toolchains, syscall and Mach IPC compatibility, firmware format work, graphics translation, hardware-specific debugging, extensive testing and legal review. A standard Kotlin app cannot deliver that by adding a few screens. Nitro OS's immediate iOS module is an original Android-hosted experience; guest iOS execution remains research until these phases are genuinely complete.

## Expanded implementation checklist (Nitro research track)

### Host experience features to implement
- Device preflight screen with measured Android ABI, kernel/API capability, RAM/storage and Vulkan availability
- Explain each requirement and show pass/fail/unknown rather than a fake compatibility score
- Setup wizard with clear steps, cancellable tasks, resume support and cleanup
- Status dashboard for preparation, boot, running, stopped, crash and unsupported states
- Guest display scaling/rotation, input mapping and accessibility options
- Separate controls for audio, network and sensor bridges
- Local diagnostic log viewer and user-reviewed export
- Backup/restore for Nitro settings and guest data, with storage and privacy warnings
- Runtime feature flags and safe fallback when a bridge is unavailable

### Native compatibility research modules
- ARM64 feature probe and host ABI validation
- Mach-O loader and dynamic library loading feasibility
- Guest address space, memory map and shared memory model
- Guest process and thread lifecycle
- BSD syscall dispatch and documented compatibility coverage
- Mach trap dispatch and Mach IPC primitive model
- MIG kernel-object request compatibility research
- kqueue/kevent, workqueue, timers, semaphores and thread-local state
- dyld shared cache and commpage preparation feasibility
- IOKit registry model and limited user-client interfaces
- Guest executable and library integrity checks
- ARM instruction compatibility research and safe unsupported-instruction behavior
- Native crash containment, resource limits and guest/host separation

### Host bridges
- Display/framebuffer surface and refresh lifecycle
- Touch, keyboard, Android back/edge gesture and volume mapping
- Audio playback and volume
- Battery reporting using Android public APIs
- Network and DNS bridge with clear outbound policy and no LAN exposure by default
- Guest-private storage; never grant broad host-file access by default
- Sensors only with permission and clear on/off state
- Camera only after explicit permission and API review
- Vulkan feature/driver preflight and tested CPU-renderer fallback
- Haptics only where hardware and public APIs support it

### Test and release gate
- Native unit tests and repeatable CI toolchain
- Host tests for memory, IPC, process lifecycle, loader and syscall dispatcher
- Small independently authored guest test programs before firmware boot work
- Fuzz malformed guest binaries, messages and setup inputs
- Test cancellation, low storage, app process death, suspend/resume, rotation, audio focus and clean shutdown
- Validate resource caps, networking policy, private storage, logs and diagnostics privacy
- Publish per-device support matrix and known issues
- Legal review of upstream dependencies, code, firmware, installation and branding
- Only claim iOS user-space boot or app support after reproducible tests on named device configurations

This checklist is deliberately staged. It does not authorize bundling Apple firmware, copying proprietary frameworks, bypassing App Store encryption/DRM, activation controls or Android security boundaries.

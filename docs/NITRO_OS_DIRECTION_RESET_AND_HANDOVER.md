# NITRO OS — Product Direction Reset & Account Handover

**Status:** Planning decision / architecture exploration  
**Date:** 2026-12-22  
**Repository:** `Augustine-Dabanka/Nitro-OS`  
**Default branch at time of writing:** `main`

> This document records the user's latest product direction. It does not claim that the repository implementation already matches this direction. The existing README and older product documents still describe the previous launcher-focused scope and must be reconciled in a separately reviewed planning/documentation pass before implementation work begins.

## 1. Product direction

The user wants to reset the previous launcher-only direction and plan NITRO OS as a complete Android-based operating system with privileged management, initially targeting Samsung devices and expanding to other manufacturers later.

This is a substantial product and architecture change. It is **not** a claim that a complete ROM, kernel, recovery image, installer, or device port currently exists.

The exact first Samsung model is not yet confirmed. No device-specific compatibility, bootloader-unlock, kernel, firmware, root, or installation claims may be made until the exact model/variant and region are established and researched.

## 2. Root is optional

NITRO OS must operate without optional user-installed root.

Core principle:

**Root should expand what NITRO OS can do; it must never determine whether NITRO OS can run.**

Potential optional privilege providers:
- KernelSU
- Magisk
- APatch

Support is conditional on device, kernel, firmware and provider compatibility. Do not assume these providers are interchangeable or installable together. Select and validate a supported provider/configuration per device build.

### Standard Mode
No optional root required. The ordinary OS experience, supported settings/customization, app and notification management, device information, diagnostics, updates and supported health monitoring must remain usable.

### Advanced Mode
Additional privileged operations may be exposed only when the installed provider and device actually support them. Capability detection and permission checks must gate each operation. Never show unsupported controls as functional.

## 3. Proposed architecture to investigate

These are planning layers, not assertions that they are implemented:

1. **Android platform / NITRO OS:** evaluate an AOSP-based foundation and device-specific integration.
2. **NITRO Core:** trusted system components for supported OS-level services, diagnostics, update coordination and recovery integration.
3. **NITRO Privilege Manager:** capability detection, policy enforcement and provider adapters.
4. **NITRO Manager:** user-facing management application for updates, diagnostics, device information and supported advanced operations.

Keep the distinction clear between a custom ROM and a companion app running on stock firmware. A trusted system component in a custom ROM can have platform privileges without optional user-enabled root; an ordinary app on stock firmware remains subject to Android and OEM restrictions.

## 4. Kernel, platform and security strategy

- Evaluate AOSP and existing maintained device-specific Android work.
- Start from a compatible existing device kernel and its reproducible configuration; do not write a new kernel from scratch for the first release.
- Patch only when a justified requirement exists and the change can be tested.
- Research device tree, vendor blobs, HAL, firmware, bootloader, AVB, partition layout and recovery for the exact target.
- Preserve SELinux enforcement and platform security. Do not weaken security as a shortcut.
- Treat update signing, integrity verification, compatibility checks, safe installation, recovery and rollback as core reliability requirements.
- A/B updates are only applicable where the device partition scheme supports them.
- Do not claim a recovery/rollback route exists until it is implemented and tested.

## 5. Reliability and verification requirements

Plan for signed and integrity-checked updates, boot-failure handling, safe mode, recovery, diagnostics, useful logs, crash investigation, watchdog/health checks where appropriate, and thermal/memory/power monitoring where supported.

Use honest implementation states:
- Planned
- In progress
- Implemented
- CI verified
- Device verified (name the exact device and software build)
- Stable release

A successful compile does not prove that a ROM boots, that a device is supported, or that a feature is stable. Follow the project's TFTW principle: **Test, Fail, Test Until It Works.**

## 6. Current visual direction

The latest approved direction for further exploration is a restrained, elegant interface:
- Deep black and charcoal foundations.
- Restrained crimson/red as the NITRO accent.
- Neutral white and grey typography.
- No generic purple or blue gradients.
- No greeting copy such as “Good morning.”
- No unnecessary home-screen widgets or clutter.
- Avoid excessive pills, rounded cards and decorative containers.
- Use shape, spacing and hierarchy deliberately.
- Red is an accent, not a colour that floods every screen.

Study useful design principles from Samsung One UI, OPPO ColorOS and Apple iOS without copying their proprietary identity. The user intends to provide further iOS and ColorOS references later.

The user wants original, product-specific visual work in both:
- High-fidelity, Figma-like screen concepts.
- Low-fidelity, Balsamiq-like wireframes.

Concept images are design references only. Never present generated placeholder metrics, device details or screen art as a functioning or tested OS.

## 7. Notifications and Quick Panel

The requested default interaction is separate swipeable panels:
- Swipe left for notifications.
- Swipe right for Quick Panel.

The exact gesture origin, edge handling and configurability still need design validation.

Quick Panel should support compact and expanded states, with editable/reorderable controls. Candidate controls include Wi-Fi, mobile data, Bluetooth, airplane mode, flashlight, location, auto-rotate, screen recording, dark mode, sound profiles, brightness, volume, media output, device controls, privacy indicators and supported modes/routines.

Keep the panel elegant and legible. Avoid making every control a large pill or card. Use clear active states, restrained geometry and deliberate grouping.

Notifications should support useful grouping, silent notifications, clear-all and history where the platform permits.

## 8. Design and engineering workflow

1. Confirm product scope and exact first device.
2. Research actual device support, kernel, firmware, bootloader and security constraints.
3. Reconcile the existing repository documentation with this new product direction.
4. Establish the NITRO design tokens and component system.
5. Produce wireframes and high-fidelity concepts for the complete requested screen set.
6. Refine important screens individually and specify all states/interactions.
7. Define architecture, threat model, permissions and compatibility matrix.
8. Implement in testable milestones.
9. Run CI, inspect screenshots, test emulator/physical-device behaviour and fix defects.
10. Document limitations and release evidence.

Do not replace existing code or erase Git history as part of this planning record. Inspect the current repository before any implementation reset. Use a focused branch and reviewable PRs for substantive code changes.

## 9. Claude handover

When planning and implementation specifications are sufficiently complete, prepare a Claude handover package containing:
- Product requirements and scope.
- Technical architecture and device compatibility evidence.
- Approved design system, wireframes, screen references and interactions.
- Ordered implementation milestones.
- Acceptance criteria and test plans.
- Security, recovery, update and release requirements.

Claude is an implementation and polish partner, not a replacement product architect. It must inspect the repository first, preserve approved design decisions, avoid fake functionality, run tests, and report exact changes and results. Do not ask Claude to invent or redesign the product from scratch.

## 10. Unresolved decisions

1. Exact first Samsung model number and regional variant.
2. Device-specific feasibility, bootloader policy and kernel/ROM base.
3. Final red/charcoal colour tokens.
4. Detailed notification and Quick Panel gesture/interaction specification.
5. Final packaging and installation strategy (ROM, companion manager, recovery/update delivery).
6. Which features belong in the base OS versus optional advanced privilege integrations.

## 11. Continuation instruction

Continue planning from this document. Do not restart discovery or assume the old launcher-only scope remains the product definition. At the same time, do not claim the codebase has already been converted: the repository's existing README and standards still describe the prior launcher product and require deliberate reconciliation after technical feasibility and scope are reviewed.

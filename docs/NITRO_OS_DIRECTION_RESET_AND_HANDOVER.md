# NITRO OS — Product Direction Reset & Account Handover

**Status:** Planning decision / architecture exploration  
**Date:** 2026-12-22  
**Repository:** `Augustine-Dabanka/Nitro-OS`  
**Default branch at time of writing:** `main`

> This document records the user's latest product direction. It does not claim that the repository implementation already matches this direction. The existing README and older product documents still describe the previous launcher-focused scope and must be reconciled in a separately reviewed planning/documentation pass before implementation work begins.

## 1. Product direction

The user has clarified the staged product direction: first deliver a polished native Android launcher and companion app; later expand into a complete Android-based operating system with privileged management. Samsung is the initial compatibility focus, beginning with the Galaxy A16 4G (SM-A165F), subject to exact regional/firmware research.

This is a substantial product and architecture change. It is **not** a claim that a complete ROM, kernel, recovery image, installer, or device port currently exists.

The selected first device is Samsung Galaxy A16 4G, model SM-A165F. Region, CSC, firmware build and bootloader status still require confirmation before device-specific compatibility or installation claims.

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

## 6. Current visual direction (supersedes earlier palette)

The latest approved visual direction follows the established ChatGPT interface as the primary reference. The previous crimson/red direction is explicitly cancelled.

- Neutral black, white, charcoal and grey foundations.
- Light/dark appearance follows the Android system theme by default.
- Clean, readable sans-serif typography; no handwritten type.
- Subtle borders, restrained surfaces and clear information hierarchy.
- Purposeful controls, consistent spacing and minimal decoration.
- No arbitrary brand colours, crimson treatment, generic gradients or template dashboards.

Reference hierarchy:
1. ChatGPT: primary visual language and neutral interface system.
2. Samsung One UI: home-screen and app-drawer usability, reachability and lock-screen patterns.
3. OPPO ColorOS: Quick Panel composition and control organisation, restyled with ChatGPT's neutral language.
4. Apple iOS: lock-screen refinement and transitions.
5. Smart Launcher 6: app discovery, categories and launcher organisation.

Use these as pattern references, not copied brands/assets. Support both light and dark modes and follow the phone's system theme by default.

The first milestone is a complete launcher experience. Concept images are references only; actual implementation screenshots and device tests determine completion.

## 7. Notifications and Quick Panel

The user wants the notification and Quick Panel gestures to be configurable. Exact default mapping, gesture origin and edge handling must be decided in the launcher interaction design; do not hard-code the previous left/right mapping as final.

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

1. Confirm regional CSC, firmware build and bootloader status for SM-A165F before device-specific work.
2. Complete launcher experience and its acceptance tests.
3. Detailed configurable gesture and Quick Panel interaction specification.
4. Define which Manager functions can be integrated into NITRO's in-app Settings versus Android's protected system Settings.
5. Later OS/ROM feasibility, bootloader policy, kernel and firmware base.

## 11. Continuation instruction

Continue planning from this document. Do not restart discovery or assume the old launcher-only scope remains the product definition. At the same time, do not claim the codebase has already been converted: the repository's existing README and standards still describe the prior launcher product and require deliberate reconciliation after technical feasibility and scope are reviewed.

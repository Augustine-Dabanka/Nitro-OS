# Nitro OS — Product Direction Reset and Handover

**Status:** Product direction confirmed; detailed design and technical feasibility remain in progress  
**Date:** 2026-12-22  
**Repository:** `Augustine-Dabanka/Nitro-OS`

## 1. Confirmed product concept

The user has approved a staged product direction: **a complete native Android launcher and companion app first, followed later by a broader OS/alternate device-environment platform.** The first release must be a real, usable launcher rather than a mockup or cosmetic screen.

The user should feel that they have entered a different environment with its own:
- Home and navigation model.
- Entry/lock-like experience.
- Notification Centre.
- Quick Control Centre.
- App Space and search.
- Personalisation and settings.
- Motion, spatial transitions and visual identity.
- Phone/tablet adaptive behaviour.

This is an experience layer hosted by an existing OS. It is not currently a new kernel, custom ROM, firmware replacement, virtual machine or runnable second operating system.

## 2. Platform language and boundaries

The user asked to remove the old Android-product concept and its launcher framing from repository descriptions and product references. This does **not** mean deleting Android compatibility or pretending Android APIs are absent.

The correct separation is:

- For the first milestone, describe Nitro accurately as a native Android launcher and companion app. Do not claim it is already a complete operating system.
- Keep Android as the initial host-platform implementation and compatibility constraint in engineering documentation.
- Do not remove Android-specific code, build configuration, SDK dependencies, package metadata or permissions until each is intentionally replaced through an architecture plan.
- Do not claim Nitro replaces protected host surfaces where ordinary apps cannot.
- Use "host OS", "host platform", "environment layer" and "host integration" in product-facing language.
- Where necessary, say "initially hosted on Android" in technical context only.

## 3. Product positioning

**Working one-line definition:**

> Nitro OS is an alternate device environment that transforms how your existing device looks, feels and responds — without wiping the operating system it already runs.

**Product promise:** A coherent, deeply interactive system-like experience, not a launcher reskin.

**Primary user motivation:** "I'm tired of the interface on my device. I want to experience something genuinely different without replacing my current system."

Do not promise full control of the host OS. Distinguish:
- Nitro-owned interface and state.
- Host features accessible through public APIs and permissions.
- Restricted features that require OEM/system/device-owner integration.
- Future research that is not implemented.

## 4. Technical feasibility model

A normal app cannot freely replace the host's secure lock screen, system notification shade, navigation system, settings, package manager, security model or kernel.

For each proposed feature, document:
- Required host API / role / permission.
- Supported host versions and OEM differences.
- Whether the feature can be fully implemented, approximated, handed off to host UI, or is unsupported.
- Privacy and security implications.
- Failure and permission-denied behaviour.

Do not fake system controls. Use explicit capability states: available, permission required, unsupported, restricted, error.

A future guest operating system or virtualised runtime is a separate project and must not be implied by the experience-layer concept.

## 5. Design references and user's expectations

The user has previously supplied visual references for:
- iOS-inspired lock screen and large time/date composition.
- Grouped notifications.
- Control Centre-style quick settings, brightness/volume and media controls.
- Phone/call interface.
- Samsung One UI quick settings and notification shade.
- Tablet layouts.

The user also intends to provide further screenshots and videos. Those files must be inspected directly before claiming to have followed them. If a source is not available in the active conversation or connected file store, ask the user to attach it again rather than inventing its contents.

Design synthesis:
- One UI: reachability, grouping, adaptive composition.
- ColorOS: expressive control surfaces and layered material.
- iOS: typography, transition quality and spatial polish.
- Nitro: one original system tying these principles together.

Do not copy complete screens, proprietary icons, logos, artwork or assets. Do not carry forward old crimson/charcoal or electric-blue decisions as final without fresh approval.

## 6. Visual quality and 3D

The user explicitly wants professional-level visual quality and is open to 3D models and perspective. Use 3D selectively for meaningful spatial transitions, identity, device context or navigation. Do not add gratuitous 3D objects to make screenshots look busy.

Required quality controls:
- coherent perspective, depth and lighting.
- consistent material and z-order rules.
- performant fallback for mid-range devices.
- reduced-motion and low-power alternatives.
- legible text and accessible contrast at all times.

## 7. Repository audit findings (2026-12-22)

The inspected `main` branch still contains legacy launcher framing:
- README identifies the product as a native Android launcher.
- `NitroHomeActivity.kt` implements a launcher-style app grid, favourites, categories and search.
- `MainActivity.kt` presents a device companion dashboard with a launcher entry.
- `docs/ARCHITECTURE.md` describes launcher/profile concepts and explicitly says an interface profile is not an operating system.
- `docs/NITRO_FOUNDATION_DESIGN_SYSTEM.md` carries legacy launcher language and an electric-blue accent.
- Existing release workflows produce an APK for the legacy application; that does not mean the new environment product is ready.

The current implementation is not the product the user described. This reset updates the product and architecture documentation first. Source code must be audited and rebuilt in reviewed stages; do not claim the new experience is implemented merely because the documentation has changed.

## 8. Professional workflow

1. Lock the product definition and capability boundary.
2. Review all user-provided screenshots/videos as source material.
3. Audit current repository files and classify them: reuse, refactor, replace, remove.
4. Build the product map, user journeys and host capability matrix.
5. Establish the visual identity and design tokens in Figma.
6. Create wireframes, high-fidelity screens, component variants and interactive prototypes.
7. Review phone and tablet layouts and the complete journey.
8. Define architecture and milestones based on actual platform capabilities.
9. Implement one complete vertical slice at a time.
10. Test with CI, screenshot comparison, device testing, performance and accessibility checks.
11. Maintain a changelog and evidence for every completion claim.

## 9. Tooling honesty

GitHub repository access is available in this workflow. A Figma MCP action was not exposed in the connected tool list during this audit. Do not claim to have opened, edited or received feedback from Figma until an actual Figma action is available and returns a result.

When Figma becomes available, use it as the design source of truth and bring its actual frames, components and feedback back into the implementation plan.

## 10. Current next gate

Do not perform a blind mass deletion of source code. The first implementation gate is a complete launcher experience built on the existing NitroHomeActivity, with the companion app retained as the entry point for device insight and management. Keep this phase integrated directly into main as requested. Do not overwrite newer main-branch work with stale feature-branch files.

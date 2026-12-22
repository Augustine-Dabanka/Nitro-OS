# Nitro OS Architecture

**Architecture status:** Product reset / target architecture proposal  
**Current implementation:** Legacy Android application prototype  
**Product target:** Alternate device-environment layer hosted by an existing operating system

## 1. Product boundary

Nitro is designed to feel like a different operating environment on a device the user already owns. It is not a conventional launcher, and it is not currently a replacement firmware or guest operating system.

The host operating system continues to own protected device services, application execution, security enforcement, hardware abstraction and privileged system surfaces. Nitro composes an alternate user experience over the host and integrates with host capabilities through explicit, permissioned adapters.

The architecture must distinguish three things:

1. **Nitro experience layer:** the surfaces, navigation, visual system, interaction model and personalisation users experience.
2. **Host integration layer:** supported APIs, roles, intents, notifications, device information, media, accessibility and permissioned controls exposed by the host.
3. **Privileged integration (future / conditional):** capabilities that require device-owner, system-app, OEM, platform-signing or firmware-level access. These are not assumed available to a normal app.

## 2. Target logical modules

These are proposed boundaries, not claims that these modules exist in the current code.

- `experience-shell/`: environment entry, global navigation, lifecycle, task transitions and exit back to host.
- `surfaces/home/`: Nitro's environment home, glanceable information and contextual entry points.
- `surfaces/lock-entry/`: optional Nitro entry/lock-like experience; must not claim to replace the secure host lock screen without platform support.
- `surfaces/notifications/`: notification presentation and actions through supported notification APIs and permissions.
- `surfaces/control-centre/`: capability-aware control catalogue, state presentation and supported host actions.
- `surfaces/app-space/`: app discovery, organisation, search and launch handoff.
- `surfaces/personalisation/`: themes, layout, motion, depth, widgets and saved environment configurations.
- `runtime/capabilities/`: runtime discovery of host version, device form factor, available APIs, roles and permissions.
- `runtime/adapters/`: isolated host-specific integrations with explicit capability contracts.
- `device-context/`: read-only diagnostics and performance-aware adaptation.
- `design-system/`: tokens, typography, spatial rules, components, motion and accessibility.
- `persistence/`: user preferences, environment profiles and recoverable local state.
- `privileged-bridge/` (future / optional): narrowly scoped adapters for verified privileged environments. Disabled unless capability and permission checks succeed.

## 3. Runtime capability model

Every integration must expose a capability state rather than assuming support:

- `available`: host exposes the capability and Nitro has permission.
- `permission_required`: the host supports it, but the user must grant access.
- `unsupported`: the host or device does not expose the required capability.
- `restricted`: the host exposes a constrained path or OEM-specific limitation.
- `error`: the capability was expected but the integration failed.

The UI must derive control state from this model. A visible control must never imply that an unsupported operation succeeded.

## 4. Host integration principles

- Use public, documented platform APIs wherever possible.
- Request the minimum permission needed and explain why before prompting.
- Keep host-specific behaviour behind adapters; do not scatter platform checks through presentation code.
- Preserve host security boundaries and user consent.
- Treat notification access, accessibility, device-owner status and other sensitive grants as explicit opt-ins with revocation paths.
- Never silently uninstall, disable or modify packages.
- Never claim to control system lock screens, status bars, navigation, system shade or hardware settings unless the exact integration is available and verified.
- Keep the core experience useful when optional permissions are denied.

## 5. 3D, depth and rendering

3D is a design tool, not a feature checklist. Use depth to clarify spatial relationships between environment layers, panels, cards, transitions and device context. Prioritise:

- A coherent depth scale and camera language.
- Subtle parallax tied to user input, with reduced-motion alternatives.
- Lightweight materials and controlled shadows.
- Static or pre-rendered fallback assets on low-power devices.
- No continuous decorative animation or expensive blur behind every surface.
- Accessible contrast and legible text over every material.

Any true real-time 3D scene must be justified against device performance, battery, memory, thermal limits and accessibility. Do not add 3D solely to make a screenshot look impressive.

## 6. Legacy implementation inventory

The current repository is not the target architecture. Its existing code includes:

- `MainActivity`: dashboard/companion entry and links to prototype features.
- `NitroHomeActivity`: native Android launcher-style app grid, favourites, search and categories.
- `NitroLiveHubView` and media-session integration: experimental in-app activity/media surface.
- Device insight and app inventory/cleanup screens.
- Experimental interface/profile research.

These files must be audited individually. Reuse only code that satisfies the new architecture, design system, privacy model and interaction requirements. Replace or remove legacy launcher-specific flows when their replacement has been designed and tested. Do not delete the repository wholesale or change the package identity casually.

## 7. Validation gates

For each surface:
1. Product requirement and user flow approved.
2. Host capability and permission matrix documented.
3. Wireframe and high-fidelity design reviewed.
4. Empty, loading, success, error, denied and unsupported states designed.
5. Implementation complete with real actions.
6. Unit/integration tests pass.
7. Screenshot review across phone/tablet breakpoints.
8. Device verification records exact hardware and host OS version.
9. Performance, accessibility and privacy checks pass.

## 8. Explicit non-goals until separately proven

- Replacing the host kernel or firmware.
- Installing a custom ROM.
- Running a second full OS in a virtual machine.
- Running iOS or IPA apps.
- Bypassing device security or OEM restrictions.
- Advertising full system-level control from an ordinary app.

A future virtualised guest OS would be a separate major architecture project, not an assumption hidden inside the experience-layer implementation.

# NITRO PC — Unified Design Philosophy

## Product intent

NITRO PC is currently a desktop experience that runs over the host operating system. It is not yet a replacement operating system or Linux distribution. Its identity should feel cohesive and original while combining proven interaction patterns from desktop and mobile platforms.

The goal is not to paste macOS, iOS, Windows, HarmonyOS, and third-party themes together. NITRO owns the visual language, interaction rules, accessibility standards, and performance budget.

## Selected visual identity direction — A: NITRO identity first

NITRO owns the design language. macOS, iOS, Windows, HarmonyOS and Windhawk are reference points for solving user problems, not visual templates to reproduce. Their influence should be subtle and translated into NITRO-native components.

### Brand principles
- **Architectural clarity:** deliberate grids, consistent alignment, confident typography and useful negative space.
- **Quiet precision:** restrained depth, crisp boundaries, purposeful contrast and motion that communicates state.
- **Adaptive by nature:** a coherent component language across touch-first, mouse/keyboard, tablet, desktop and connected-device contexts.
- **Personal, not patched:** user customisation can change layout, density, behaviour and optional modules without fragmenting the core identity.
- **Recognisable without colour:** shape, proportion, spacing, typography and interaction must carry the brand in monochrome.

### NITRO signature — The NITRO Frame
- Use a consistent alignment grid and repeatable content-frame geometry across major surfaces.
- Use circular action affordances for high-frequency, single-purpose controls where the interaction is clear; retain rectangular surfaces for content and complex choices.
- Keep navigation, content, status and action zones visually distinct without turning every region into a card.
- Use a compact NITRO mark and restrained wordmark treatment; avoid platform lookalikes and decorative logo effects.
- Define a small motion vocabulary (enter, expand, focus, switch, dismiss) with reduced-motion alternatives.

### Visual token governance
- Typography scale, spacing, radii, borders, elevation, icon stroke and motion timings are system tokens, not one-off screen decisions.
- Titanium Frost is a working PC palette proposal only; it is not final colour approval. Do not treat the muted copper accent as mandatory.
- Validate the identity in monochrome, light/dark surfaces, high contrast, touch scale and compact desktop layouts before locking colour.
- A visual customisation must preserve readable hierarchy, accessibility and component consistency.

## Inspiration translated into product principles

### macOS — desktop refinement
- Clear visual hierarchy and calm desktop composition.
- A purposeful dock and well-considered menu-bar patterns.
- Fluid but restrained window transitions.
- Consistent application surfaces and contextual menus.

### iOS — touch-first interaction
- Direct manipulation, gestures, and touch-sized controls.
- Clear, layered notification and control surfaces.
- Responsive layouts that adapt to touch, mouse, trackpad, and stylus.
- Motion that communicates state rather than decorates it.

### Windows — compatibility and productivity
- Preserve access to native Windows applications, files, shortcuts, and workflows.
- Familiar taskbar and multitasking concepts where they improve usability.
- Hybrid window management: freeform movement and resizing plus optional Snap Assist.
- Keyboard-first navigation and power-user shortcuts.

### Huawei HarmonyOS — distributed experience and device continuity
Study HarmonyOS's distributed-device principles and Huawei's published multi-screen collaboration experiences:
- Nearby-device discovery, secure pairing, and user-approved device handoff.
- Shared clipboard and cross-device file transfer.
- Screen mirroring and tablet-as-secondary-display / extended-workspace concepts where the host and companion support them.
- Shared keyboard and mouse, companion controls, and task handoff where technically supported.
- Adaptive layouts and consistent design language across different screen sizes and input modes.
- Clear connection state, per-capability permissions, revocation, and graceful offline behaviour.

NITRO must implement these capabilities through documented host APIs and supported companion software/protocols. Do not assume Huawei HarmonyOS APIs or services are available on Windows, and do not imply interoperability with every phone or tablet. Device compatibility must be detected and explained feature by feature.

### Windhawk community — optional customisation
Use the public Windhawk mod catalogue as a source of ideas for user-controlled customisation, including:
- Taskbar layout, alignment, size, labels, and hover behaviour.
- Start/app launcher layouts and themes.
- Notification and quick-settings presentation.
- Window animation, snapping, and window-switcher behaviour.
- File Explorer presentation and information density.
- Per-monitor taskbar and window-management preferences.

These are inspiration areas, not instructions to copy mod source code, artwork, themes, or exact interfaces. Any implementation that reuses third-party code or assets must first undergo license, attribution, security, and compatibility review. Prefer original NITRO implementations of the underlying user benefit.

## Cross-device experience — selected direction C: Adaptive ecosystem

The chosen product direction includes:
1. Basic connection: file sharing, clipboard synchronisation, and notification continuity where supported.
2. Full collaboration: shared keyboard/mouse, screen mirroring, app/task handoff, and cross-device drag-and-drop where supported.
3. Adaptive ecosystem: use a compatible phone or tablet as an extended workspace, secondary display, or companion control surface.

### Device Hub information architecture
- Nearby devices and trusted devices.
- Pairing and device identity.
- Extended workspace.
- Screen mirroring.
- Companion controls.
- Shared clipboard.
- Cross-device file transfer.
- App/task handoff.
- Privacy, permissions, and disconnect/revoke controls.

### Permission and trust model
- No silent pairing. Require explicit approval for new devices.
- Show the exact capabilities requested before authorisation.
- Permissions are granular: clipboard, file transfer, screen view, remote input, notifications, and task handoff.
- Allow temporary sessions, revoke access, disconnect one device, or disconnect all.
- Encrypt data in transit using established platform security facilities; do not invent cryptography.
- Avoid exposing device content on lock screen or to untrusted local users.
- Do not retain clipboard or transfer contents longer than necessary; provide clear retention controls.
- Fail closed when identity or connection state cannot be verified.

### Compatibility and implementation tiers
- Tier 1: standard networking-based discovery/pairing, secure file transfer, and clipboard sync using a NITRO companion app.
- Tier 2: screen mirroring and remote input using documented OS capture, encoding, input, and permission APIs; require explicit consent.
- Tier 3: extended display / virtual display only where the host OS, graphics drivers, and companion device provide a supported implementation. Otherwise offer a clearly labelled companion workspace or mirroring fallback.
- Tier 4: native device-vendor integrations only through documented public APIs and supported devices.
- Cross-device application continuation requires app participation; do not promise arbitrary app handoff.

### Performance and resilience
- Discovery is on-demand or low-frequency; no continuous high-power scanning without user intent.
- Stream quality adapts to network quality, resolution, frame rate, and battery.
- Keep the PC responsive when a companion disconnects.
- Pause or end remote input immediately when the session loses trust or focus.
- Support Wi-Fi and wired connections where feasible; communicate network requirements.
- Make bandwidth, latency, battery use, and active permissions visible.
- Provide graceful fallback for devices that support files but not mirroring or extended display.

## Customisation model

- Ship a polished default experience; customisation is optional.
- Expose safe, understandable settings rather than requiring registry edits or injection.
- Let users enable, disable, and reset individual visual and behaviour modules.
- Provide preview, compatibility checks, and confirmation before applying risky changes.
- Keep accessibility settings independent of decorative themes.
- Respect reduced-motion, high-contrast, text scaling, and keyboard navigation preferences.

## Performance and reliability guardrails

- Native host OS APIs first; avoid replacing or patching core shell processes.
- Keep the desktop shell lightweight and avoid persistent background work without a user-visible purpose.
- Prefer compositor-backed effects and GPU-accelerated transitions with graceful fallbacks.
- Use adaptive effects: reduce blur, transparency, animation, and live previews on constrained hardware or battery saver.
- Never block input while an animation runs.
- Preserve native application compatibility and recover cleanly after shell restarts.
- Measure startup time, idle CPU/RAM, input latency, frame pacing, streaming latency, battery impact, and multi-monitor behaviour.
- Treat accessibility, touch targets, keyboard support, and high-DPI scaling as release requirements.

## Current product decisions

- Overall experience: Hybrid.
- Home layout: Spacious.
- Application opening: Adaptive.
- Home navigation: Hybrid.
- App launcher: Hybrid.
- Quick Settings: Adaptive.
- Notifications: Adaptive.
- Startup: Customisable.
- Window management: Hybrid — freeform windows with optional Snap Assist.
- Cross-device experience: C — Adaptive ecosystem.
- Multi-display strategy: pending user decision.
- Design inspiration set: macOS, iOS, Windows, Huawei HarmonyOS, and Windhawk community customisation.
- Visual identity: A — NITRO identity first; platform influences are translated into original NITRO patterns.
- Brand signature: The NITRO Frame (consistent alignment grid, framed content regions and restrained circular action vocabulary).
- PC palette: Titanium Frost remains a proposal pending explicit approval.

## Design review checklist

Before a screen or feature is approved:
1. Does it feel like NITRO rather than a clone of another platform?
2. Does it work with touch, mouse, trackpad, keyboard, and supported stylus input?
3. Does it preserve native Windows behaviour and application compatibility?
4. Can the user disable or tune non-essential effects?
5. Does it remain usable with reduced motion, high contrast, and text scaling?
6. Have performance and failure states been considered?
7. Are cross-device connections explicit, permissioned, encrypted in transit, and revocable?
8. Does each advertised feature have a defined compatibility tier and fallback?
9. Is the feature clearly labelled as preview-only until it is implemented and tested?

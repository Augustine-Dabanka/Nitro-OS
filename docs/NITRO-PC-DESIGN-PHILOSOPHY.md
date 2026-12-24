# NITRO PC — Unified Design Philosophy

## Product intent

NITRO PC is currently a desktop experience that runs over the host operating system. It is not yet a replacement operating system or Linux distribution. Its identity should feel cohesive and original while combining proven interaction patterns from desktop and mobile platforms.

The goal is not to paste macOS, iOS, Windows, HarmonyOS, and third-party themes together. NITRO owns the visual language, interaction rules, accessibility standards, and performance budget.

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
HarmonyOS PC is a real PC operating-system line, not just a mobile interface concept. NITRO should study both Huawei's cross-device ecosystem principles and its PC-specific experience.
- Make nearby-device discovery, secure pairing, and user-approved device handoff feel coherent.
- Explore shared clipboard, file transfer, screen extension/mirroring, and keyboard/mouse sharing as optional cross-device capabilities where supported.
- Let tasks and content move between PC, tablet, and phone without forcing every device to use the same layout.
- Use adaptive layouts and consistent design language across different screen sizes and input modes.
- Treat device collaboration as an explicit, permissioned feature with clear connection state, privacy controls, and graceful offline behaviour.
- Do not assume HarmonyOS APIs or Huawei-only services are available on Windows. Build NITRO's own integrations using documented host APIs and supported device protocols.

### Windhawk community — optional customisation
Use the public Windhawk mod catalogue as a source of ideas for user-controlled customisation, including:
- Taskbar layout, alignment, size, labels, and hover behaviour.
- Start/app launcher layouts and themes.
- Notification and quick-settings presentation.
- Window animation, snapping, and window-switcher behaviour.
- File Explorer presentation and information density.
- Per-monitor taskbar and window-management preferences.

These are inspiration areas, not instructions to copy mod source code, artwork, themes, or exact interfaces. Any implementation that reuses third-party code or assets must first undergo license, attribution, security, and compatibility review. Prefer original NITRO implementations of the underlying user benefit.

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
- Measure startup time, idle CPU/RAM, input latency, frame pacing, and multi-monitor behaviour.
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
- Multi-display strategy: pending user decision.
- Design inspiration set: macOS, iOS, Windows, Huawei HarmonyOS, and Windhawk community customisation.

## Design review checklist

Before a screen or feature is approved:
1. Does it feel like NITRO rather than a clone of another platform?
2. Does it work with touch, mouse, trackpad, keyboard, and supported stylus input?
3. Does it preserve native Windows behaviour and application compatibility?
4. Can the user disable or tune non-essential effects?
5. Does it remain usable with reduced motion, high contrast, and text scaling?
6. Have performance and failure states been considered?
7. Are cross-device connections explicit, permissioned, and secure?
8. Is the feature clearly labelled as preview-only until it is implemented and tested?

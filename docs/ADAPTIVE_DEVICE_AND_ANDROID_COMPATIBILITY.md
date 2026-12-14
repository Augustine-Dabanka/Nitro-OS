# Nitro OS — Adaptive Device and Android Compatibility

## Product requirement
Nitro OS must adapt its host app experience to the actual app window and the Android capabilities available on the device. Do not assume one screen shape, manufacturer, Android skin, or feature set.

## Supported form factors (design and test targets)
- Small and standard Android phones, portrait and landscape
- Tall/narrow phones and varied aspect ratios
- Tablets, including 7–13 inch class displays
- Foldables: folded, unfolded, tabletop/book posture where APIs expose posture
- Split-screen, freeform/resizable windows, and desktop-style Android windows
- Chromebooks and external-display Android environments where supported
- Touch, keyboard, mouse/trackpad, and stylus input where available

## Adaptive layout rules
1. Make decisions from the available app-window width/height in dp, not model names or physical screen measurements.
2. Use compact (<600dp), medium (600–839dp), and expanded (840dp+) width tiers as initial layout breakpoints; keep them configurable and test each UI destination.
3. Compact: single-column content, compact navigation, cards that fit without horizontal overflow.
4. Medium: increase spacing and use wider content columns; use two-pane views when the task benefits.
5. Expanded: navigation rail/sidebar, multi-column environment cards, persistent detail pane, max-width content containers, and richer device dashboards.
6. Handle height independently: landscape/short windows must scroll and keep primary actions reachable.
7. Recalculate layout when the window resizes, device rotates, or foldable posture changes. Preserve navigation, search text, and user choices through configuration changes.
8. Respect font scaling, display density, cutouts, system bars, insets, and accessibility settings. Never clip text or require a precise screen pixel size.
9. Support keyboard focus and shortcuts, mouse hover/selection, trackpad, and stylus affordances where relevant; touch remains first-class.

## Android OS and manufacturer compatibility
- Set a realistic minimum supported Android API and test all supported API levels in emulator/CI where possible.
- Detect Android release/API level, ABI, available memory/storage, and required platform features at runtime.
- Treat One UI, Pixel/stock Android, HyperOS/MIUI, HiOS, XOS, ColorOS/OxygenOS, and other OEM skins as Android variants—not separate operating systems.
- Prefer public Android APIs and capability checks over manufacturer-specific assumptions.
- Use guarded fallbacks when OEM background restrictions, package visibility, permissions, app launch behavior, or settings screens differ.
- Never claim support for a device or feature solely because its manufacturer/model was detected. Record compatibility based on tests and actual capability checks.
- Nitro's interface profiles are visual/interaction layers inside Nitro. They do not install, boot, or replace the OEM system UI or firmware.

## Test matrix and release gate
Every APK milestone should include:
- Phone portrait + landscape, compact width, small height
- Medium width tablet / foldable inner display
- Expanded tablet / desktop window
- Resizable and split-screen window
- At least one older supported Android API and current target API
- App launch, navigation/back, profile interaction, app inventory, App Info/uninstall handoff, Device Insight, state restoration, and overflow checks
- Font scaling and keyboard/mouse navigation smoke tests

Release notes must distinguish:
- Implemented
- CI-built but not device-tested
- Emulator-tested
- Tested on physical hardware
- Unsupported or unverified OEM-specific behavior

## Official Android design references
- Adaptive apps: https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps
- Display size and resizability: https://developer.android.com/develop/adaptive-apps/guides/support-different-display-sizes
- Window size classes: https://developer.android.com/develop/adaptive-apps/guides/use-window-size-classes
- Adaptive app quality guidelines: https://developer.android.com/docs/quality-guidelines/adaptive-app-quality

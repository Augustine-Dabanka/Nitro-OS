# Nitro UX Surface and Layout Rules

## Direction
Nitro should feel like a calm, premium Android device companion: compact, purposeful, legible, and native to the device. The dashboard is the product hub, not a marketing landing page.

## Restrained glass surfaces
- Use a dark, flat page canvas and slightly translucent charcoal cards.
- Keep a thin cool-neutral border and subtle elevation; avoid bright outlines.
- Glass is a surface treatment, not a reason to add blur everywhere.
- Do not add gradients, neon glow, glass-on-glass nesting, or noisy decoration.
- Reserve the blue accent for primary actions, focus, and meaningful state.
- Use green only for positive/review status; never imply an app is safe to uninstall just because it is highlighted.

## Layout and readability
- Maintain consistent 22dp page gutters and 12dp card spacing on compact screens.
- Keep headings, supporting text, and actions aligned to the same left edge.
- Make cards content-first and vertically compact; avoid oversized empty hero sections.
- Allow long app labels and package names to wrap without clipping.
- Search and action controls must remain reachable on small phones and tablets.
- Prefer clear button labels over decorative arrows or icon-only controls.
- Keep scroll behavior predictable and avoid fixed-height content that clips on large font settings.

## Accessibility and performance
- Support system font scaling and touch targets around 48dp where practical.
- Keep body copy contrast strong against dark surfaces.
- Avoid real-time blur and expensive compositing on low-memory devices; use alpha surfaces and fine borders as the default glass treatment.
- Respect system navigation, status bars, and Android back behavior.
- Do not claim OS-level privacy, app removal, speed gains, or runtime support unless the implementation actually provides it.

## TFTW UI checks
1. Build the APK in CI after each UI change.
2. Inspect the screen at narrow phone width and tablet width.
3. Check large font scaling, long labels, button wrapping, and scrolling.
4. Confirm every visible action opens the intended Android screen or Nitro feature.
5. Verify app hiding remains launcher-only and reversible.
6. Keep glass styling subtle enough that content and hierarchy remain dominant.

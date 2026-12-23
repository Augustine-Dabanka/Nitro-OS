# Nitro Foundation — Design System Brief

Status: Stage 1 / design-system definition  
Product: Nitro OS (native Android launcher and companion)  
Implementation baseline: Kotlin, Android Views, Gradle Kotlin DSL, minSdk 26, targetSdk 35  
Parent direction: ChatGPT is the primary visual reference; One UI, ColorOS, iOS and Smart Launcher provide platform-specific interaction patterns.

## 1. Design intent

Nitro should feel composed, tactile, confident and recognisably its own. The interface follows the established ChatGPT visual language: neutral light/dark surfaces, restrained contrast, clear typography, subtle borders, disciplined spacing and purposeful controls. One UI informs home-screen and app-drawer ergonomics; ColorOS informs Quick Panel organisation; iOS informs lock-screen refinement; Smart Launcher informs app discovery. Reuse proven patterns without copying proprietary assets or branding.

Do not reproduce another launcher's screen or use its logos, icons, artwork, typography assets or proprietary implementation.

## 2. Material system

### Base surfaces
- Canvas: wallpaper-aware, with a controlled neutral scrim when needed for readability.
- Primary surface: opaque, high-contrast material for essential content.
- Elevated surface: slightly lifted tonal layer with a fine border and restrained shadow.
- Glass surface: translucent tint + subtle edge highlight + blur only where supported and useful.
- Critical controls and text must never depend on blur alone for contrast.

### Glass rules
1. Use glass for meaningful layers: search, Live Hub, dock/control surfaces, contextual panels and selected overlays.
2. Do not put blur behind every app icon, label, list row or content block.
3. Avoid neon outlines, exaggerated glow, random gradients and excessive reflections.
4. Support low-transparency and opaque fallbacks.
5. Blur/transparency must be adjustable and should adapt to low-power conditions.
6. Test over both light and dark wallpapers and high-detail backgrounds.

### Android implementation constraints
- Keep minSdk 26 compatibility.
- Use API-gated blur/render effects only after checking platform support.
- Treat background/window blur as optional enhancement, not a required rendering path.
- Avoid continuous expensive blur or large animated translucent regions.
- If an effect is unavailable, render a designed tonal surface with a border and elevation; do not leave the UI invisible or broken.

## 3. Colour and theme tokens

The first implementation should define semantic tokens rather than scatter literal colours through Activities.

| Token | Purpose | Initial direction |
|---|---|---|
| canvas | Main background | Wallpaper-aware neutral |
| surface | Opaque content surface | Neutral tonal layer |
| surfaceElevated | Raised panels | Slightly brighter/darker than surface |
| glassTint | Translucent material tint | Theme-derived, low saturation |
| outlineSubtle | Hairline borders | Low-contrast but visible |
| textPrimary | Main content | High contrast |
| textSecondary | Supporting content | Accessible muted contrast |
| accent | Nitro identity/action | Neutral monochrome action treatment; no fixed brand hue |
| accentSecondary | Supporting accent | Limited use; not a rainbow palette |
| success/warning/error | Status feedback | Semantic, never decorative |

The current semantic values are a first implementation pass, not final brand values. Keep all colours centralised in Android resources and validate contrast in both themes.

## 4. Typography and layout

- Use a deliberate type scale with clear display, section, body, label and metadata roles.
- Prefer native system typography initially; do not add font assets without a licensing and rendering review.
- Use an 8dp base spacing rhythm with 4dp sub-steps where necessary.
- Establish consistent component radii and elevations; do not assign arbitrary values per screen.
- Respect system insets and gesture/navigation areas.
- Maintain minimum 48dp interactive targets.
- Support font scaling, TalkBack labels, focus order and landscape layouts.
- Design compact-width behavior first, then expand for tablets/foldables.

## 5. Motion principles

- Motion should explain state changes and preserve spatial continuity.
- Prefer short, interruptible transitions; avoid decorative perpetual movement.
- Respect system animator settings and provide a reduced-motion path.
- Avoid frame-heavy blur animation and large simultaneous transitions.
- Performance must be measured on entry-level hardware before enabling premium effects by default.

## 6. User control

Nitro exposes two levels:
- Simple mode: the essential choices, safe defaults and clear descriptions.
- Advanced mode: detailed layout, transparency, blur intensity, icon/grid, dock, gesture and motion controls as each feature becomes real.

Do not show a setting until it has an implemented effect, persistence behavior and a test.

## 7. Stage 1 acceptance checklist

- [ ] Semantic colour and dimension resources are defined centrally.
- [ ] Light and dark theme resources resolve without hardcoded screen colours.
- [ ] A reusable surface treatment exists for opaque, elevated and glass variants.
- [ ] Glass enhancement degrades safely on unsupported/low-performance devices.
- [ ] Typography and spacing roles are documented and consistently applied.
- [ ] System bars/insets and large-font behavior are checked.
- [ ] No decorative-only settings or non-functional controls are introduced.
- [ ] A before/after visual capture exists for the actual launcher on a device/emulator.
- [ ] Gradle build and relevant tests pass on the exact commit.

## 8. Stage boundary

Stage 1 is only the design-system foundation. Do not begin Live Hub, automation, notification access, overlays or a broad launcher rewrite as part of this stage. Stage 2 will apply the system to Nitro Home after the foundation is validated.

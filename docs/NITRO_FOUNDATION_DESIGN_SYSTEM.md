# Nitro OS — Experience Design System

**Status:** Initial neutral design direction approved; detailed screen design and visual QA remain in progress.  
**Product:** Nitro OS alternate device environment  
**Design source of truth:** User-provided screenshots/videos and the approved Figma file, once the Figma connection is available.

## 1. Design objective

Nitro must feel like a complete, authored digital environment — not a launcher skin, a dashboard made of cards, or a collection of copied operating-system screens.

The experience should be immediately distinctive, spatially coherent and polished enough to withstand a competition jury's close inspection. It must be designed as a connected system: entry, home, notifications, controls, app space, settings, personalisation, transitions and adaptive layouts all share the same rules.

The user supplied visual references spanning iOS-style lock and notification experiences, Control Centre-like controls, Samsung One UI quick settings and tablet layouts. Treat those materials as primary design research. Extract interaction principles and visual qualities; do not reproduce proprietary screens, icons, assets or branding.

## 2. Design research synthesis

Use references as ingredients, not templates:

- **One UI:** reachability, hierarchy, clear grouping and adaptive large-screen composition.
- **ColorOS:** expressive control surfaces, layered information and deliberate material treatment.
- **iOS:** refined typography, lock-screen composition, continuous motion and strong spatial transitions.

Nitro's own identity must unify the useful principles. Do not assign one vendor's complete screen to one module and another vendor's screen to another module. That produces a stitched-together imitation rather than a coherent product.

## 3. Visual system — approved foundation

The previous crimson direction is cancelled. Do not introduce arbitrary brand colours or gradients. Use the phone's system appearance by default, with semantic neutral resources in values/colors.xml and values-night/colors.xml as the current implementation baseline.

The following still need refinement through screen previews and device QA:

- Core palette and semantic colour roles.
- Typography family and type scale.
- Shape language, corner radii and edge treatment.
- Surface/material hierarchy.
- Icon family and illustration language.
- Depth scale, camera perspective and 3D asset style.
- Motion curves, durations and spatial transition rules.
- Wallpaper, ambient and context-responsive behaviour.

A design token must have a defined role and usage rule. Avoid arbitrary one-off values.

## 4. Spatial and 3D direction

Use depth when it improves understanding or emotional impact:

- Distinct environment layers that feel spatially related.
- Perspective in hero moments and transitions, not on every screen.
- Layered panels with a consistent z-order and shadow/material logic.
- Subtle parallax that never compromises reading or control.
- 3D objects only where they have a product role: identity, navigation, device context or a meaningful transition.

The interface must remain fast on mid-range hardware. Provide reduced-motion, low-power and non-3D fallbacks. Avoid gratuitous floating objects, neon glow, random gradients and decorative glass.

## 5. Core surface inventory

Design each surface as a complete flow with states, not as a static screenshot:

1. Environment entry / transition.
2. Home environment.
3. Lock or entry experience (respecting host secure-lock restrictions).
4. Notification Centre.
5. Quick Control Centre.
6. App Space and search.
7. Personalisation Studio.
8. Device context and settings.
9. Environment switch / exit to host.
10. Permission and capability explanations.

For every surface define: purpose, hierarchy, gestures, navigation, component states, accessibility labels, host integration, empty/error/denied states and responsive behaviour.

## 6. Interaction and motion

- Motion must explain spatial relationships or state changes.
- Gestures require discoverable alternatives and must not conflict with host navigation.
- Every interactive element has a real action, pressed/focused/disabled state and feedback.
- Transitions must be interruptible and respect system animation preferences.
- Reduced-motion mode must preserve the same information and task completion.
- Never design a fake system toggle. Show unavailable/permission-required states accurately.

## 7. Responsive and accessible design

- Phone, tablet, foldable, portrait, landscape and split-screen are first-class.
- Use adaptive composition rather than scaling a phone screenshot.
- Respect display cutouts, system insets, keyboard, safe areas and navigation modes.
- Support large font scaling, screen readers, focus order, sufficient contrast and practical touch targets.
- Provide low-power and reduced-motion modes.
- Test on a 4 GB-class device as well as a modern reference device; do not assume flagship GPU performance.

## 8. Figma deliverables

The design handoff should contain:

- Product map and user journeys.
- Foundations page: tokens, type, colour, spacing, shape, depth and motion.
- Component library with variants and states.
- Phone and tablet frames.
- Core surface flows and transition maps.
- Interaction prototype for the key environment journey.
- Responsive and accessibility annotations.
- 3D asset references, export specs and fallback assets.
- Developer handoff notes, including host-platform constraints.

Figma is the design source of truth. Code should implement reviewed designs, not invent a different visual direction during development.

## 9. Review standard

Reject a screen if it is merely attractive but does not explain its purpose, state, navigation or relationship to the rest of Nitro. Reject generic card dashboards, arbitrary glass panels, decorative 3D, fake metrics, inert controls and copied vendor screens.

Approval requires a consistent system across multiple surfaces and form factors — not one impressive hero screen.

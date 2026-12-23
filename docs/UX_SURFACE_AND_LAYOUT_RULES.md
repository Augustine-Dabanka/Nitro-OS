# Nitro OS — UX Surface and Interaction Rules

## Product framing

Nitro is an alternate device environment hosted by an existing operating system. It must not be designed or described as a conventional launcher, app-grid replacement, icon pack or theme.

The experience is a connected environment with its own entry, home, notifications, controls, app space, personalisation and exit flows. The host OS remains responsible for protected services and security boundaries.

## Design source and references

The user's supplied screenshots and videos are the primary references. Review the actual source material before making claims about specific details. When those files are not available in the active workspace, request them again.

Reference principles:
- **One UI:** reachability, hierarchy, clear grouping and large-screen adaptation.
- **ColorOS:** expressive control surfaces and considered material layering.
- **iOS:** typography, spatial transitions, lock-screen composition and interaction polish.

These references must be synthesised into one original Nitro design system. Do not assign entire vendor screens to individual Nitro modules or copy proprietary layouts, icons, assets, typography or branding.

## Visual language

The final palette, typeface, shape language, icon family, material system and motion tokens remain open until reviewed in Figma. Do not treat the previous crimson/charcoal or electric-blue palettes as approved.

The design must establish:
- A clear hierarchy of background, primary surface, elevated surface and overlay.
- A consistent spatial depth and z-order system.
- Deliberate typography roles and readable density.
- A coherent icon and illustration family.
- A restrained material system with legibility-first fallbacks.
- A consistent transition language across all surfaces.

Avoid generic card dashboards, arbitrary pills, random gradients, excessive blur, neon glow, decorative reflections and visual effects without a product purpose.

## Environment surfaces

Design complete flows and states for:
1. Entry into Nitro and transition from the host environment.
2. Nitro Home and global navigation.
3. Lock/entry experience, within host secure-lock limitations.
4. Notification Centre.
5. Quick Control Centre.
6. App Space, search and task entry.
7. Personalisation Studio.
8. Device context and environment settings.
9. Permission/capability education.
10. Exit and return to the host environment.

Each surface must specify purpose, hierarchy, gestures, navigation, state changes, empty/loading/error/denied/unsupported states, accessibility and host integration.

## Layout and adaptive behaviour

- Design phone and tablet compositions independently; do not simply scale phone frames.
- Support foldables, portrait, landscape, split-screen and different aspect ratios.
- Respect safe areas, cutouts, system insets, keyboards and host navigation gestures.
- Keep important actions reachable without sacrificing spatial composition.
- Support large text, screen readers, keyboard/focus navigation and practical touch targets.
- Use a responsive layout grid and shared spacing/type tokens.

## Interaction and motion

- Every visible control must have a real action, a clear state and feedback.
- Every gesture must have an accessible/discoverable alternative and avoid conflicts with host navigation.
- Motion must communicate state or spatial relationships; it must be interruptible.
- Respect reduced-motion and system animation preferences.
- Provide low-power and static fallbacks for depth, blur and 3D effects.
- Never show a fake system toggle. Distinguish available, permission-required, restricted and unsupported host capabilities.

## 3D and depth

Use 3D selectively to make the environment feel spatial and memorable: entry transitions, meaningful object focus, device context or navigation between layers. Establish camera, lighting, material and depth rules first. Do not add floating 3D objects solely for visual spectacle.

All 3D elements require performance budgets and graceful fallbacks for mid-range devices. Text and core controls must remain stable, readable and accessible.

## Implementation boundary

The UI must be honest about what the host platform permits. Nitro may present its own surfaces and use supported APIs, roles and permissions. It cannot silently replace the host secure lock screen, system shade, package manager, security model or kernel from an ordinary application.

## Review and acceptance

Reject a screen that is attractive but disconnected from the product flow, visually inconsistent, inaccessible, or built around inert controls.

A surface is ready for implementation only when:
- The user journey is approved.
- The design is represented in the shared Figma system.
- All key states and responsive variants are defined.
- Host capability and permission requirements are documented.
- Interaction and motion behaviour are specified.
- Accessibility and performance fallbacks are included.

## TFTW verification

1. Compare implementation screenshots with approved Figma frames.
2. Test phone, tablet, foldable and landscape layouts.
3. Test large text, accessibility focus and touch targets.
4. Test every control's real action and all denied/unsupported states.
5. Profile transitions, blur and 3D on mid-range hardware.
6. Verify on a named physical device and record the host OS version.
7. Fix defects and repeat until the acceptance criteria pass.

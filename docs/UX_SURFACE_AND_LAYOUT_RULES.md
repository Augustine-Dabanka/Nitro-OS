# Nitro UX Surface and Layout Rules

## Approved visual direction

Nitro has its own visual identity: expressive, composed, tactile and premium. The design may combine useful patterns from Pixel, One UI, Smart Launcher and Niagara with selective iOS-inspired material and motion principles. These are references for interaction quality, not screens or assets to copy.

Nitro supports both light and dark themes. The default theme must be chosen and tuned as part of the launcher implementation, not frozen by this document.

## Visual language

- Canvas: theme-aware and wallpaper-aware, with a tonal scrim when needed for legibility.
- Surfaces: use a hierarchy of opaque, elevated and translucent glass materials.
- Glass: selective frosted/translucent layers with restrained blur, fine highlights, controlled borders and subtle depth. Use it where it clarifies hierarchy: search, dock, Live Hub and contextual panels.
- Do not blur every card, app tile or list row. Avoid neon, excessive glow, arbitrary gradients, glass-on-glass nesting and fake glass.
- Every glass surface must retain readable contrast over varied wallpaper. Provide opaque and reduced-transparency fallbacks.
- Accent: restrained Nitro blue for primary actions, focus and meaningful state. Status colours are semantic, not decoration.
- Icons: use actual installed app icons for app shortcuts and a consistent vector icon family for Nitro controls. Never use emoji as product UI icons.
- Dock: compact and balanced; every item must launch a real Android activity or explain why no compatible handler exists.

## Layout and interaction

- Use a deliberate grid, consistent alignment and an 8dp spacing rhythm with 4dp sub-steps.
- Typography must establish clear display, section, body, label and metadata roles.
- Keep frequent actions reachable; support one-handed use and compact phones.
- Support user-selected grid density, favourites, app library and configurable home layout as each feature is implemented.
- Support phones, tablets, foldables, landscape and large font settings without clipping.
- Every visible control must have a real action and a visible state. No decorative buttons, fake toggles or inert dock labels.
- App launch tiles must use Android's actual launch intents.
- Phone, Messages, Browser and Camera shortcuts must resolve to installed Android activities before launch; provide a useful unavailable message when no handler exists.
- Hidden apps are hidden only inside Nitro Home. Never imply that this removes apps from Android Settings or other launchers.

## Glass, motion and performance

- Blur is an enhancement, not a dependency. API-gate platform effects and keep a designed tonal fallback for unsupported devices.
- Keep large or animated blur regions to a minimum; profile on entry-level hardware before enabling effects by default.
- Allow transparency and motion intensity to be reduced as the related settings become functional.
- Respect system animator settings and reduced-motion preferences.
- Motion must explain state changes, remain interruptible and avoid perpetual decorative animation.

## Accessibility, safety and platform boundaries

- Maintain practical touch targets of at least 48dp where appropriate.
- Provide content descriptions, TalkBack-friendly focus order and sufficient contrast.
- Preserve Android status/navigation bars and system insets.
- Respect package visibility and permission boundaries.
- Do not claim Nitro can silently uninstall protected apps, improve performance automatically, replace Android, or run another mobile OS.
- Android remains responsible for launching activities and handling unavailable intents.

## Reference review

Use the references as design research:
- Smart Launcher: smart organisation, app discovery and adaptive layouts.
- Pixel: glanceable information and coherent visual hierarchy.
- One UI: reachability and practical personalisation.
- Niagara: fast, low-friction navigation and search.
- iOS-inspired patterns: selective frosted material, polished transitions and live-activity presentation.

Do not copy proprietary screens, icons, branding, artwork or source code.

## TFTW release checks

1. Build the APK in CI after every launcher change.
2. Inspect narrow phone, standard phone, tablet and foldable layouts.
3. Test large font scaling, long app names, search, scrolling and back navigation.
4. Tap every dock shortcut and verify a real Android handler opens or a useful unavailable message appears.
5. Verify app launch, hide, restore and search behavior.
6. Inspect light/dark themes and glass contrast over varied wallpapers.
7. Install and test the generated APK on a real device before calling the release complete.

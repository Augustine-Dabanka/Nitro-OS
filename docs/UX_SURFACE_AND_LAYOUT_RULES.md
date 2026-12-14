# Nitro UX Surface and Layout Rules

## Approved visual direction: Option 2 — Editorial Light
Nitro Home uses a warm ivory canvas, near-black typography, soft cream panels, fine neutral borders, and restrained rounded corners. The interface should feel deliberately art-directed and native to Android: calm, useful, and carefully spaced. Do not substitute the earlier dark/glass direction.

## Visual language
- Page: warm ivory / parchment, not pure white.
- Surfaces: slightly lighter cream; secondary panels use a subtle warm-neutral tint.
- Typography: near-black for hierarchy; muted warm grey for supporting text.
- Accent: restrained blue only for meaningful interactive emphasis; no gradients, neon, glow, or decorative color blocks.
- Icons: prefer actual installed application icons for app shortcuts. Avoid emoji and generic decorative glyphs.
- Dock: compact, balanced, visually distinct from the app grid; every dock item must launch a real Android activity or explain why none is available.

## Layout and interaction
- Use a clear hierarchy: brand row, greeting, concise device summary, search, grouped apps, persistent dock.
- Group installed apps into Essentials, Media, Tools, and More apps. Categories are organizational hints, not claims about app function.
- Maintain consistent 20dp compact-phone gutters, aligned edges, and even spacing.
- Adapt grid columns to available width; support phones, tablets, and large font settings without clipping.
- Every visible control must have a real action. No decorative buttons, fake toggles, or inert dock labels.
- App launch tiles must use Android's actual launch intents.
- Phone, Messages, Browser, and Camera dock shortcuts must resolve to installed Android activities before launch; provide a clear unavailable message when no handler exists.
- Hidden apps are hidden only inside Nitro Home. Never imply that this removes apps from Android Settings or other launchers.

## Accessibility, safety, and platform boundaries
- Keep touch targets practical, provide content descriptions, and preserve system status/navigation bars.
- Respect Android package visibility and system permission boundaries.
- Do not claim Nitro can silently uninstall protected apps, improve performance automatically, replace Android, or run another mobile OS.
- Android remains responsible for launching activities and handling unavailable intents.

## Reference review
The supplied videos were reviewed for product-design principles: deliberate hierarchy, real-world visual references, strong typography, disciplined spacing, and polished interaction details. Do not copy a creator's brand or screen; translate the principles into Nitro's own visual identity.

## TFTW release checks
1. Build the APK in CI after every launcher change.
2. Inspect narrow phone, standard phone, and tablet widths.
3. Test large font scaling, long app names, search, scrolling, and back navigation.
4. Tap every dock shortcut and verify a real Android handler opens or a useful unavailable message appears.
5. Verify app launch, hide, restore, and search behavior.
6. Install and test the generated APK on a real device before calling the release complete.

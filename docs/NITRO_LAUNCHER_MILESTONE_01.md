# NITRO Launcher — Milestone 01 Build Specification

**Status:** In progress  
**Branch:** `feat/launcher-experience-chatgpt-neutral`  
**Product stage:** Native Android launcher + companion app first; full OS is a later phase.

## Approved decisions
- Product: launcher and companion app first, then a complete Android-based OS.
- Theme: follow the phone's system theme (light/dark).
- Home screen: Samsung One UI-inspired.
- App drawer: One UI-style.
- Gestures: configurable; do not assume a fixed swipe mapping.
- Quick Panel (future OS/system stage): ColorOS organisation with ChatGPT neutral styling.
- Lock screen (future OS/system stage): One UI-inspired.
- Manager: integrate its user-facing functions into one NITRO Settings experience where Android permissions allow. Do not claim third-party apps can inject pages into Samsung's protected Settings app.
- First compatibility device: Samsung Galaxy A16 4G, SM-A165F. Exact CSC/firmware and bootloader state remain to be confirmed.
- First delivery: complete launcher experience.

## Primary visual language
ChatGPT interface is the primary design reference:
- Neutral black/white/charcoal/grey surfaces.
- System-following light and dark themes.
- Clean sans-serif typography.
- Restrained borders and elevations.
- Clear hierarchy, deliberate spacing and functional controls.
- No crimson palette, handwritten font, arbitrary gradients or generic dashboard cards.

Reference roles:
- One UI: home and app-drawer usability.
- ColorOS: Quick Panel grouping and control organisation.
- iOS: lock-screen refinement and motion.
- Smart Launcher: app discovery and categorisation.

## Existing implementation retained
The existing native Kotlin launcher includes app enumeration, app launch, search, category filtering, pinned apps, hide/restore actions, app info shortcuts, a dock and media/Live Hub foundations. Existing companion screens include device insight, app cleanup and runtime research. These must be regression-tested before refactoring.

## Milestone 01 scope
1. Establish shared neutral light/dark semantic tokens.
2. Apply those tokens consistently to launcher and companion screens.
3. Preserve launcher role registration and Android's default-home selection flow.
4. Refine app drawer density, search, category and empty/loading states.
5. Create one coherent in-app NITRO Settings experience for launcher preferences and companion features.
6. Implement only settings that have working persistence and a visible effect.
7. Make launcher gesture assignments configurable after interaction details are specified.
8. Verify app launch, pin/unpin, hide/restore, search, categories, dock, theme switching, large text, TalkBack labels and system insets.

## Platform boundary
A regular launcher app cannot replace Android's notification shade, system Quick Panel, lock screen or protected Samsung Settings screens. In this milestone those remain host-Android surfaces. NITRO may expose supported shortcuts or in-app configuration, but must not fake system-level control. OS-level replacement requires a later custom-ROM/system integration phase.

## Verification gate
- GitHub Actions Android build and unit tests pass on this branch.
- Inspect actual APK screenshots in light and dark modes.
- Test install, default-home role selection and launcher behavior on emulator.
- Physical Galaxy A16 4G verification is a separate required gate; do not label the device verified until it has actually been tested.
- Do not merge to main until visual QA and regression tests pass.

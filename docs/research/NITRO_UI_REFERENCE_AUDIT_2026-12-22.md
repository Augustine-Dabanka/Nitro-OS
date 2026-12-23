# Nitro UI Reference Audit — 22 December 2026

## Status

Research-only design audit for PR #8. This document records reference patterns and implementation gaps. It does **not** approve a final Nitro visual identity, palette, screen layout, or interaction model. No UI redesign should be implemented from assumptions; obtain the user's review first.

## Product references checked

### 1. Smart Launcher 6

- Google Play listing: https://play.google.com/store/apps/details?id=ginlemon.flowerfree
- Official product site: https://www.smartlauncher.net/
- Product-site screenshots and Google Play screenshots were inspected.
- The official site describes a modular page system: Home, App, Search and optional News pages. Pages can be moved, removed or added.
- Home uses a fluid grid to align differently sized icons and widgets.
- Ambient Theme adapts the interface palette to the selected wallpaper.
- App discovery uses automatically categorised apps, with user-created categories and folders.
- Search is a first-class page, not a small afterthought.
- The Play listing describes widget stacks, one-handed placement of frequent actions, gestures, hotkeys, adaptive icons and RSS news.
- The listing's 22 Dec 2026 changelog mentions liquid-glass edge light, an alphabetical app index, widget-stack drag/drop, category-transition previews and Smart Widget improvements.

**What Nitro should learn:** strong information architecture, flexible page composition, widget geometry, wallpaper-aware colour, useful search, and consistent app categorisation. These are product-system patterns, not a request to clone Smart Launcher's screens.

### 2. Glass Launcher — LuuTinh Developer

- Google Play listing: https://play.google.com/store/apps/details?id=com.luutinhit.launcherios
- Package: `com.luutinhit.launcherios`
- Listing checked: 22 Dec 2026; updated 20 Dec 2026.
- Listing reports 10M+ downloads and 4.7 stars at the time checked.
- The latest changelog names real-time Liquid Glass, new widgets and fixes.
- The listing describes frosted-glass surfaces across folders, widgets and app library; automatic app categories; clock, weather, battery, photo and calendar widgets; swipe-down search; icon/grid customisation; fluid transitions; dynamic blur; and light/dark modes.
- Play Store screenshots were inspected. They show a wallpaper-led home surface, transparent/glass treatment, a prominent time/weather area, app icons and a dock. A second screenshot uses layered widgets over the wallpaper.

**What Nitro should learn:** material depth must be visible against real content; transparency and blur need hierarchy and contrast; widgets should feel integrated into the same material system; wallpaper should remain part of the composition. Glass is not just a pale card with opacity.

### 3. Glass Launcher: Theme & Icons — iAndroidapps

- Google Play listing: https://play.google.com/store/apps/details?id=com.os.custom.launcher.theme
- Package: `com.os.custom.launcher.theme`
- Listing checked: 22 Dec 2026; updated 8 Dec 2026.
- This is a separate app that shares the name “Glass Launcher”; it must not be confused with LuuTinh's app.
- Its listing describes separately designed light and dark glass systems, user-positioned widgets, 4–8 row grids, manual icon placement, app categories, configurable quick controls, search, notification island, optional lock screen, backup/restore, and phone/foldable/tablet adaptation.

**What Nitro should learn:** light and dark themes need deliberate surface design rather than simple colour inversion; customisation should be coherent and persistent; tablet/foldable layouts need explicit support.

## Current Nitro implementation audit (PR #8)

The current `MainActivity.kt` is not a launcher-quality or OS-environment-quality visual implementation:

- It is a vertically scrolling dashboard with a title, intro paragraph, time/date card, two action cards, a personalisation placeholder, and a device-settings card.
- Most components are plain Android `TextView`, `Button`, `LinearLayout`, and `AlertDialog` instances.
- App Space opens a dialog containing a text-only list. It does not provide a visual app grid, icon treatments, category navigation, folders, or a proper full-screen app library.
- Control Room is a list of links into host Settings, not a designed control surface.
- Personalisation does not actually change the theme.
- There are no designed lock-screen, notification-centre, widget, wallpaper, app-library, or transition experiences in this screen.
- The temporary warm-neutral colours and card treatment were not approved by the user and must not be treated as a design baseline.

This is why a green APK build did not equal a successful product-design milestone.

## Design and engineering gates before the next implementation

1. User supplies the Figma file URL (and a target frame if one exists). Figma MCP authentication is currently available, but the connected team reports a View seat; edit permission for the target file remains unverified.
2. Inspect the user's existing Figma pages, components, variables, and references before creating or modifying anything.
3. Agree on the product's exact scope: app-hosted alternate environment vs default-home launcher vs a deeper system integration. Do not silently switch between these.
4. Agree on the visual reference mix and the intended Nitro-specific identity. Do not select a palette, glass strength, icon style, typography, or layout without user review.
5. Build a complete visual prototype for the key surfaces before implementing them in Kotlin.
6. Validate the prototype on the target phone and tablet dimensions, then implement the approved system incrementally.
7. Keep host-OS functions honest: a normal app cannot silently replace protected system UI or control every device setting. Distinguish native host actions from Nitro-rendered surfaces.

## Non-goals

- Do not copy another launcher's exact screen, brand assets, icon pack, or proprietary visual identity.
- Do not use generic white cards on a blank background as a substitute for a designed system.
- Do not treat placeholder buttons, text-only dialogs, or a successful CI build as proof that the experience is finished.
- Do not merge PR #8 or present its current visual screen as approved.

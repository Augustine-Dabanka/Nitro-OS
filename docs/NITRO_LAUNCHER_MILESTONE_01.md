# NITRO — Milestone 01: Complete Launcher Experience

**Integration branch:** `main`  
**Status:** In progress  
**First target device:** Samsung Galaxy A16 4G (SM-A165F); physical verification pending.

## Approved product direction
NITRO is launcher + companion app first, then a complete OS/platform later.

## Visual direction
- Follow the phone's system light/dark theme.
- Use ChatGPT's established neutral interface language as the primary reference: black, white, charcoal, grey, restrained borders and clean sans-serif typography.
- One UI informs home-screen and app-drawer usability.
- Smart Launcher informs app discovery and organisation.
- ColorOS informs the future system Quick Panel's organisation.
- iOS informs the future system lock-screen refinement.
- Do not use the cancelled crimson palette, random accent colours, gradients, handwritten fonts or generic dashboard layouts.

## First milestone scope
1. A real selectable Android HOME activity and role request path.
2. One UI-inspired home layout and dock.
3. One UI-style app drawer with search, categories, favourites/pinning, hidden-app management and loading/empty states.
4. System-following light/dark theme.
5. A coherent NITRO companion dashboard with device insight and app review.
6. In-app launcher settings for implemented preferences.
7. Configurable gestures only when their mappings persist and work.
8. Responsive layout, safe insets, large text, TalkBack and touch-target checks.

## Platform boundary
A third-party launcher cannot replace Samsung's protected notification shade, system Quick Panel, lock screen or system Settings. The launcher can request the Android HOME role and provide supported shortcuts. Full system-surface replacement belongs to a later ROM/system integration phase.

## Repository workflow
For this milestone, integrate directly into `main` as requested. Do not create additional parallel long-lived branches. Preserve existing main-branch implementation and history. Resolve conflicts by reconciling intent, not by copying stale feature-branch files over newer code.

## Acceptance and evidence
- CI build and tests pass on the exact main commit.
- Installable debug APK is produced.
- Android HOME role can be selected and NITRO opens as default Home.
- App discovery, search, category filters, favorites, hide/restore and app launching are verified.
- Theme follows system light/dark appearance.
- Actual screenshots from emulator/device are reviewed in both themes.
- Physical Galaxy A16 4G verification is reported separately and only after a real device test.

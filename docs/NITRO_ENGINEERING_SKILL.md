# Nitro Engineering Skill

> Mandatory working standard for every Nitro OS engineering task. Read this file before planning, editing, reviewing, or releasing code.

## 1. Mission and product boundaries

Nitro OS is a native Android product built with Kotlin and Android platform APIs. Its primary experience is **Nitro Home**, a capable, polished Android launcher. Continue the existing repository and architecture; do not replace it with a web app, a mockup, or a new unrelated project.

The launcher is the product. Do not present a menu of pretend Android/iOS operating systems or imply that a launcher theme is a separate operating system. Remove the remaining Apple/iOS-inspired environment option and related product copy. Do not add Apple trademarks, assets, proprietary code, firmware, or visual replicas.

The iDroid project is a separate technical research/integration track. It is not a skin and is not automatically part of Nitro Home. Do not claim that Nitro runs iOS or has an iOS runtime unless a real, legally compliant integration is implemented and independently tested. Study iDroid architecture and documented constraints; do not blindly copy or transplant its code.

## 2. Product research before implementation

Before substantial UI or architecture work:
1. Inspect the current Nitro repository, open pull requests, branch history, build configuration, manifest, source, resources, and existing behavior.
2. Review relevant first-party product documentation/listings and maintained open-source repositories.
3. Record which idea is being borrowed, why it helps, the implementation boundary, and the source/license.
4. Prefer patterns over copying screens, branding, assets, or source code.
5. Check each dependency and source repository license before reuse. Preserve required notices and source offers where applicable. If license compatibility is uncertain, implement independently from observed behavior and public API documentation.

Reference families to study when relevant:
- Smart Launcher: automatic categories, one-handed reach, search, widgets, gestures, adaptive theming.
- Launcher27: grid control, app identity customization, hidden-app handling, app library.
- Lawnchair / Launcher3: Android launcher lifecycle, package discovery, dynamic theming, search and platform integration.
- Kvaesitso / Milki Launcher: search-first workflows, shortcut providers, configurable actions, backup/restore.
- iDroid: host/guest separation, hardware capability probing, process and IPC boundaries, rendering fallbacks, diagnostics, explicit compatibility requirements.

These are research references, not a mandate to copy their UI or code.

## 3. Nitro Home experience principles

Build a coherent, complete launcher rather than a static dashboard:
- Home surface with deliberate hierarchy, wallpaper support, favourites/dock, app shortcuts and optional widgets.
- App drawer/library with reliable installed-app discovery, useful categories, sorting, search and empty states.
- Fast, forgiving search across app names and package names; never block the UI while querying.
- Real app launch intents and accurate unavailable-handler feedback.
- Long-press context actions, drag/reorder, folders and hide/restore where supported.
- Configurable grid density, icon size/shape, labels, spacing and dock.
- Gestures only when they are discoverable, configurable, permission-appropriate and tested.
- Settings that expose real persisted preferences, not decorative toggles.
- Backup/restore with versioned, validated data and safe failure handling.
- Widget hosting only through supported Android APIs and lifecycle handling.
- Respect Android navigation, system bars, package visibility, scoped storage, background limits and permission boundaries.

Never fake phone, messaging, browser, camera, notification, widget, system-settings or control-center behavior. Resolve actual Android activities/services and explain when the device has no compatible handler. Do not use accessibility privileges or notification access as hidden shortcuts; explain optional permissions and request them only for a clearly described feature.

## 4. Visual design quality

The approved Nitro visual direction is premium, distinctive, expressive and professionally art-directed. Nitro has its own identity; it may use carefully selected interaction and material-design patterns observed in Pixel, One UI, Smart Launcher, Niagara and modern iOS interfaces, but must not copy another product's screens, branding, icons or proprietary assets.

**Glassmorphism is an approved signature material when used with restraint.** Use selective frosted/translucent surfaces, controlled blur, fine edge highlights, layered depth and soft elevation. Blur must communicate hierarchy or context, not decorate every container. Avoid generic AI-dashboard layouts, arbitrary cards, decorative glyphs, emoji, excessive gradients, neon, glow, fake glass (opaque flat cards merely labelled glass), inconsistent radii, and oversized empty hero sections. Glass must remain legible over varied wallpapers and content. Provide opaque/high-contrast fallbacks when blur is unsupported or expensive.

Design decisions must address:
- Alignment and a deliberate grid.
- Typography scale, line height, truncation and font scaling.
- Consistent spacing, touch target sizes and component states.
- Contrast, focus, accessibility labels and TalkBack behavior.
- Responsive behavior across compact phones, standard phones, tablets and foldables.
- Light/dark themes, wallpaper-aware contrast and user-adjustable transparency where supported.
- Glass intensity/blur controls with a low-power or reduced-transparency fallback; never assume hardware blur is available.
- Loading, empty, error, permission-denied and unavailable states.
- Motion that is smooth, interruptible, configurable, performant and respects reduced-motion/system animation settings.
- A simple mode and an advanced mode; advanced settings must not make the default experience overwhelming.

Use actual installed app icons and Android-provided assets where appropriate. Do not use emoji as product UI icons. Do not claim a visual change is complete without inspecting the resulting screen or a reliable screenshot/test capture.

## 5. Android engineering rules

- Preserve the existing Kotlin/Android Gradle architecture unless a documented technical reason requires a migration.
- Keep UI, launcher domain logic, persistence, package-manager access and platform adapters separated enough to test.
- Use lifecycle-aware work; cancel jobs/listeners and avoid leaking Activity, View or Context references.
- Do not perform package scans, disk I/O or expensive work on the main thread.
- Handle Android API-level differences and package visibility explicitly.
- Treat package names, labels, icons, intents and external app metadata as untrusted/missing data.
- Persist user layout/preferences robustly; use migrations and defensive decoding.
- Avoid broad exception swallowing. Log actionable diagnostics without exposing personal data.
- Keep permissions minimal and explain why each is needed.
- Never promise that a third-party launcher can replace protected system UI, silently remove system apps, force-close apps, clear other apps' private caches, or bypass Android security.

## 6. iDroid research and integration discipline

Before any iDroid-related implementation:
1. Read the current upstream README, architecture, build instructions, known issues, requirements, license and contribution rules.
2. Record upstream commit/tag and date reviewed.
3. Separate Nitro host app, guest runtime, native kernel/loader, firmware preparation, GPU bridge and guest services.
4. Build a device compatibility matrix: CPU/ARM64 features, Android/Linux kernel, RAM, free storage, GPU/Vulkan, Android version and process restrictions.
5. Probe device capabilities before offering setup; show unsupported/experimental states honestly.
6. Keep all guest processes, sockets, firmware and files sandboxed. Do not weaken Android security or expose guest services to LAN.
7. Use documented interfaces and reproducible upstream builds. Do not import a large subsystem without a reviewed dependency/license plan, threat model, resource budget and rollback plan.
8. Respect upstream licenses and Apple's firmware/software licensing. Do not redistribute firmware, proprietary frameworks, encrypted App Store apps, keys or signing material.
9. Make the runtime optional and isolated from launcher stability. Nitro Home must remain fully useful without it.
10. Label the work as research/experimental until compatibility and functional tests pass on named hardware.

## 7. Required implementation workflow

Build in explicit, reviewable stages. Each stage must have a design/engineering brief, acceptance criteria, implementation, visual inspection evidence and test results before the next stage begins. Do not rush into a large multi-feature rewrite. Prefer a small number of finished, cohesive components over a large volume of generated code.

For each task:
1. Read this skill and inspect the exact current branch/commit.
2. Reproduce the reported issue or establish a baseline.
3. Write a small acceptance checklist before editing.
4. Identify the smallest coherent change; avoid unrelated refactors.
5. Implement in a feature branch. Never force-push or push unverified work to `main`.
6. Add/update unit, instrumentation or integration tests for changed behavior.
7. Run formatting/static analysis and the relevant Gradle test/build tasks.
8. Inspect CI logs and APK artifacts; a successful build is not proof of runtime correctness.
9. Install the exact APK on a physical device where possible and test the acceptance checklist.
10. Report what is implemented, committed, built, CI-verified, device-tested and still unverified as separate statuses.
11. Keep PRs focused, document risks and screenshots/test evidence, and merge only after the owner approves and release gates pass.

## 8. Nitro Home acceptance suite

At minimum, verify:
- Nitro can be selected as the Android Home app and survives process recreation.
- Home/Back/Recents navigation behaves correctly.
- Installed apps appear with correct labels and icons; newly installed/removed/updated apps refresh.
- App launch works for ordinary apps, aliases, disabled apps and apps without launch intents.
- Search filters accurately, clears correctly and handles no results.
- Categories and sorting are stable and understandable.
- Dock shortcuts resolve actual activities or show a clear unavailable message.
- Long-press, drag/drop, folders, hide and restore work and persist after restart.
- Widgets add, resize, update and remove correctly if widget support is enabled.
- Settings persist and reset safely.
- Large fonts, landscape, narrow screens, tablets/foldables, dark mode and system insets do not clip content.
- No crash, ANR, leaked window, main-thread disk/network work or inaccessible control is introduced.

## 9. Release gates (TFTW)

TFTW means **TEST, FAIL, TEST UNTIL IT WORKS**.

A feature is not done because code compiles. A release is not done because CI passes. Never call a build production-ready without:
- Green CI on the exact commit.
- APK generated from the intended branch/commit.
- Relevant automated tests passing.
- Physical-device installation and functional verification.
- Visual inspection at supported screen sizes.
- Known limitations documented.
- Owner acceptance.

Do not merge unfinished work or silently substitute an old artifact. Keep `main` stable. After a merge, verify the resulting main commit and run CI/build from main before distributing that APK.

## 10. Required task report

For every substantial task, provide:
- **Observed baseline**
- **References and lessons applied**
- **Files/components changed**
- **Behavior now implemented**
- **Tests/build/CI evidence**
- **Physical-device status**
- **Known limitations**
- **Branch, commit, PR and artifact links**

Be concise, factual and explicit. Never invent test results, screenshots, commits, APKs or functionality.

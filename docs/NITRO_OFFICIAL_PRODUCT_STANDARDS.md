# Nitro OS — Official Product Standards

## Product status

Nitro OS is the official product under active development. It is not a throwaway demo, concept mockup, or disposable prototype. Product architecture, UI, documentation, testing, and release decisions must be maintained to a standard suitable for a long-lived Android application.

"Official product" does not mean every planned feature is complete or that every CI artifact is a stable public release. The repository must report implementation and verification honestly.

## Product principles

- Native Android first: Kotlin, Android platform APIs, and native UI.
- Preserve the established Nitro visual system: deliberate layout, restrained glass materials, legible hierarchy, responsive sizing, and performance-aware effects.
- No generic placeholder screens, fake controls, fabricated system data, or decorative interactions that imply functionality that does not exist.
- No unreviewed replacement of established product design. Extend the existing system coherently.
- User choice and transparency for sensitive permissions.
- Android remains responsible for system UI, package installation, security boundaries, and supported lifecycle behavior.
- Keep iDroid compatibility research isolated from the official Android launcher product.

## Product surfaces

1. **Nitro Home** — primary launcher, app discovery, search, pinned apps, categories, dock, and user-controlled layout.
2. **Nitro Live Hub** — glanceable activity surface for timers, media, calls, navigation, downloads, and other supported ongoing activities. Each integration must use a real Android API and explain its permission requirements.
3. **Nitro Glass Control Centre** — a Nitro-owned quick-controls surface that launches supported Android settings and controls only what public APIs permit.
4. **Nitro App Library** — searchable, categorised, configurable app collection with favourites, folders, and supported app actions.
5. **Nitro Personalisation Studio** — themes, icon presentation, grid density, gestures, wallpapers, and motion/performance preferences.
6. **Nitro Intelligence** — optional on-device assistance and user-approved automation; no hidden data collection.
7. **Nitro Device Insights** — read-only, accurate device and build diagnostics based on public Android APIs.
8. **Nitro Automation** — user-defined routines that operate within Android permissions and background-execution limits.

## Feature status vocabulary

Use these exact distinctions in the repository and release notes:

- **Planned** — not implemented.
- **In progress** — implementation is underway; do not advertise as available.
- **Implemented** — code exists, but may not yet have passed CI.
- **CI verified** — the relevant GitHub Actions build passed.
- **Device verified** — the stated behavior was tested on a named physical device and Android version.
- **Stable release** — included in a tagged release after the release gate below.

Do not call a feature stable, complete, production-ready, or device-tested without evidence. Do not present a research experiment as a finished product capability.

## Engineering workflow

- Work from the current `main` branch on a focused feature branch.
- Inspect the existing implementation and docs before changing them.
- Keep changes cohesive and reviewable; preserve unrelated working behavior.
- Run available static checks and the Android CI build for each coherent change.
- Inspect failures and fix them before requesting a merge.
- Never force-push or silently replace the main branch.
- Open a pull request with scope, permission impact, test evidence, and known limitations.
- Merge only with repository-owner approval.
- After merge, verify the main-branch build and update the documented status.

## Privacy and Android platform rules

- Ask before using sensitive Android permissions and explain what they grant.
- Prefer the narrowest public API and minimum data needed.
- Do not read notification content when a feature only needs media-session metadata.
- Do not add overlays, accessibility services, notification access, location, microphone, camera, or background services without a documented feature need and consent flow.
- Do not bypass Android restrictions, silently change system settings, or promise capabilities blocked by Android or OEM policy.
- Store user preferences locally by default. Avoid retaining notification or media history unless the user explicitly enables a feature that needs it.
- Include a visible off switch and a route to Android's permission settings for sensitive integrations.

## Release gate

A stable public release requires all of the following:

1. Android CI build succeeds on the release commit.
2. APK artifact is present and downloadable.
3. App installation and first launch are verified on a physical device or emulator.
4. Primary launcher flows, app launch, navigation, and lifecycle behavior are tested.
5. Sensitive permission prompts, denial paths, revocation, and recovery are tested.
6. No known release-blocking crashes or regressions remain.
7. Version code/name, changelog, README, and release notes match the delivered build.
8. APK package identity and signing configuration are reviewed.
9. The release is tagged and published with clear supported-device and known-limitation notes.

GitHub Actions debug APKs are CI artifacts, not stable public releases. A successful compile alone does not establish device compatibility.

## Quality mantra

**TFTW — Test, Fail, Test Until It Works.**

A passing build is necessary, not sufficient. Product behavior must be verified at the appropriate level and described accurately.

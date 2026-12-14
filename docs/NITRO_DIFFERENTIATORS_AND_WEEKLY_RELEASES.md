# Nitro OS Differentiators and Weekly Build Cadence

## Purpose

Nitro OS should deliver a useful Android-hosted multi-environment experience now, while keeping the iDroid-inspired iOS compatibility runtime as a separate long-term research track.

The features below are Nitro product differentiators. They are not claims that iDroid lacks these capabilities in every form; iDroid primarily focuses on low-level iOS user-space compatibility, while Nitro can focus on host-device experience, usability, diagnostics, profile management and safe updates.

## Product features to build

### 1. Nitro Focus Deck
Task-oriented profiles such as Work, Study, Gaming, Travel and Minimal:
- User-selected apps, shortcuts and widget slots per profile
- Fast profile switching
- Optional user-controlled notification and display preferences
- No hidden changes to Android system settings

### 2. Nitro Profile Memory
- Persist each environment's wallpaper, layout, icon presentation and favorites
- Restore profile state when switching environments
- Provide reset-to-default and export/import settings
- Store settings locally by default

### 3. Nitro App Bridge
- Search installed launchable apps across profiles
- Launch apps using Android's supported intents
- Recent and favorite app shortcuts
- Show unavailable apps and explain why they cannot launch
- Never promise that Android apps or iOS apps run inside a compatibility guest unless actually supported

### 4. Nitro Device Insight
A read-only device capability panel:
- Android version and API level
- CPU architecture / ABI
- RAM and storage availability using public Android APIs
- Display size and density
- Supported feature flags and runtime prerequisites
- Build version and diagnostics status

Avoid inaccurate battery-health, thermal, GPU or chipset claims where Android does not expose reliable public data.

### 5. Nitro Privacy Compass
- Explain app permission categories in plain language
- Link to Android's supported permission and app-info settings
- Provide a local checklist for reviewing sensitive permissions
- Do not collect app usage, messages, location or personal files
- No permission bypass or silent revocation

### 6. Nitro Safe Cleanup
- Identify user-installed apps and system apps distinctly
- Search and filter app inventory
- Explain storage-cleanup limitations
- Launch Android App Info or uninstall confirmation for user apps
- Never silently delete system apps, bulk-uninstall, root, or claim to clear other apps' private caches without permission

### 7. Nitro Feature Lab
- Clearly mark experimental features
- Per-feature enable/disable controls
- Display prerequisites and known limitations
- Keep experimental runtime isolated from the main launcher
- Capture local diagnostics only with user consent
- Allow the user to reset experimental settings

### 8. Nitro Update Channels
- Stable: tested builds only
- Preview: early features, clearly marked as potentially unstable
- Build details: version, commit, build time and test status
- User-initiated APK installation through Android's normal package installer
- No silent install, no bypass of Android package security

### 9. Runtime Research Dashboard
For the future native compatibility project:
- Module status: planned, prototype, tested, unsupported
- Device/ABI compatibility matrix
- Runtime logs and crash diagnostics
- Guest image/firmware setup status only after legal review
- Never show fake progress or claim iOS guest boot/app compatibility before tests prove it

## Implementation order

1. Keep the Android app buildable and get a verified APK.
2. Add profile persistence and Focus Deck.
3. Add Device Insight and Privacy Compass using public Android APIs.
4. Improve App Bridge and Safe Cleanup.
5. Add Feature Lab and diagnostics.
6. Add update channels and release notes.
7. Build native runtime feasibility separately, with test harnesses before Android integration.
8. Attempt genuine iOS user-space compatibility only after architecture, licensing, isolation and device tests are ready.

## Weekly build schedule

GitHub Actions is configured to run the Android CI build every Friday and Saturday at 18:00 UTC (18:00 Ghana time):
- Install stable Android SDK components
- Build the debug APK
- Upload the APK as a GitHub Actions artifact
- Keep each artifact for 14 days
- Also run on pushes to main/work branches, pull requests to main, and manual workflow dispatch

A scheduled CI build is a build/test artifact, not automatically a public stable release. Nitro OS should publish a named release only after build success and device testing. Scheduled runs can be delayed or skipped by GitHub scheduling limits, so check the Actions page.

## Release gate

A build is eligible for a public release only after:
- CI build succeeds
- App launches on a real Android device or emulator
- Environment navigation and app launching are tested
- Permission behavior is reviewed
- Crash and log output is checked
- README and release notes accurately describe implemented features
- APK artifact is downloaded and verified

## Honest status labels

Use these labels consistently:
- Planned
- In progress
- Builds
- Tested on emulator
- Tested on named device
- Experimental
- Unsupported

Never use “complete”, “stable”, “iOS compatible” or “production ready” without evidence.

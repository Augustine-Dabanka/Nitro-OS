# Nitro OS

An open-source native Android launcher and device companion, built with Kotlin and Android platform APIs.

## Technology stack
- App language: Kotlin (native Android)
- UI: Android native views and resources; XML is used where appropriate
- Build system: Gradle with Kotlin DSL (`.gradle.kts`)
- Android target tooling: Android SDK 35, JDK 17
- Automation: GitHub Actions builds a debug APK
- This is not a TypeScript/CSS web application; GitHub's language badge may not reflect the Android app implementation.

## TFTW engineering rule
Every feature follows Test → Fail → Fix → Test again until it works. A commit is not proof of a working build. We only mark a build successful after CI reports success; device behavior still requires real-device testing.

## Current milestone
- Native Kotlin Android app shell
- Nitro Home native Android launcher
- Installed-app discovery, search, categorized app library and dock shortcuts
- Launcher-only hide/restore and device companion tools
- Installed-app inventory and safe Android uninstall / App Info handoff
- Read-only Device Insight panel for Android version, device manufacturer/model, CPU ABI, RAM, app-storage volume and display metrics
- Clean neutral interface with consistent spacing and no gradients or emoji decoration
- GitHub Actions workflow for debug APK builds, including scheduled Friday and Saturday builds

## Nitro differentiators and update cadence
- [Nitro differentiators, feature roadmap and weekly build/release policy](docs/NITRO_DIFFERENTIATORS_AND_WEEKLY_RELEASES.md)
- Scheduled CI runs Friday and Saturday at 18:00 UTC / Ghana time and uploads a debug APK artifact for 14 days
- Scheduled artifacts are development builds, not automatically verified public releases
- Stable releases require successful CI plus device testing and honest release notes

## iDroid research
Nitro OS has a dedicated architecture and delivery strategy based on public research into the iDroid project:
- [iDroid runtime research strategy](docs/IDROID_RUNTIME_RESEARCH.md)
- [iDroid public repository](https://github.com/tiann/iDroid)
- [iDroid architecture reference](https://github.com/tiann/iDroid/blob/main/docs/architecture.md)

Nitro Home is an Android launcher, not an operating-system replacement. iDroid compatibility research is a separate experimental track and is not currently integrated as a runnable guest runtime.

## Important scope
This is a native Android application, not a replacement kernel or virtual machine. It does not boot manufacturer firmware or claim to run iOS. Any future iDroid-based integration requires a reviewed architecture, license and firmware workflow, device capability checks, and extensive hardware testing.

## Build
Open this folder in Android Studio, install Android SDK 35 and JDK 17, sync Gradle, then run on a device or emulator. GitHub Actions builds a debug APK and uploads it as an artifact when the workflow succeeds.

## Roadmap
1. Verify build and test on Android devices
2. Build a polished app library with categories, favourites, gestures, widgets and customization
3. Add persistent launcher preferences and backup/restore
4. Improve device insight, privacy and app management
5. Research iDroid compatibility independently from launcher stability
6. Publish tested APK releases and contribution guidelines

## License
Apache-2.0. See LICENSE.

# Nitro OS

An open-source native Android prototype for exploring multiple Android-inspired interface environments.\n\n## Technology stack\n- App language: Kotlin (native Android)\n- UI: Android native views and resources; XML is used where appropriate\n- Build system: Gradle with Kotlin DSL (`.gradle.kts`)\n- Android target tooling: Android SDK 35, JDK 17\n- Automation: GitHub Actions builds a debug APK\n- This is not a TypeScript/CSS web application; GitHub's language badge may not reflect the Android app implementation.\n\n## TFTW engineering rule\nEvery feature follows Test → Fail → Fix → Test again until it works. A commit is not proof of a working build. We only mark a build successful after CI reports success; device behavior still requires real-device testing.

## Current milestone
- Native Kotlin Android app shell
- Environment hub and profile previews
- Stock Android, One UI-inspired, XOS-inspired and HiOS-inspired profiles
- Interactive iOS-inspired Android environment with installed-app search, app grid, app launching, dock-style layout and Control Center-style Settings shortcuts (not Apple iOS)
- Installed-app inventory and safe Android uninstall / App Info handoff
- Read-only Device Insight panel for Android version, device manufacturer/model, CPU ABI, RAM, app-storage volume and display metrics
- Clean neutral interface with consistent spacing and no gradients or emoji decoration
- GitHub Actions workflow for debug APK builds, including scheduled Friday and Saturday builds

## Nitro differentiators and update cadence
- [Nitro differentiators, feature roadmap and weekly build/release policy](docs/NITRO_DIFFERENTIATORS_AND_WEEKLY_RELEASES.md)
- Scheduled CI runs Friday and Saturday at 18:00 UTC / Ghana time and uploads a debug APK artifact for 14 days
- Scheduled artifacts are development builds, not automatically verified public releases
- Stable releases require successful CI plus device testing and honest release notes

## iOS and iDroid research
Nitro OS has a dedicated architecture and delivery strategy based on public research into the iDroid project:
- [iOS guest runtime strategy](docs/IOS_GUEST_RUNTIME_STRATEGY.md)
- [iDroid public repository](https://github.com/tiann/iDroid)
- [iDroid architecture reference](https://github.com/tiann/iDroid/blob/main/docs/architecture.md)

The iOS-inspired profile is a native Android experience. It is interactive and launches installed Android apps, but does not replace Android's system UI or run IPA/iOS apps. Genuine iOS guest execution is a separate experimental compatibility-runtime project and is not currently implemented.

## Important scope
This is an interface prototype, not a guest OS virtual machine. It does not boot Samsung One UI, TECNO HiOS, Infinix XOS, proprietary firmware, or Apple iOS. Genuine guest execution requires a supported runtime, user-controlled firmware setup where legally permitted, device capability checks, licensing review and extensive hardware testing.

## Build
Open this folder in Android Studio, install Android SDK 35 and JDK 17, sync Gradle, then run on a device or emulator. GitHub Actions builds a debug APK and uploads it as an artifact when the workflow succeeds.

## Roadmap
1. Verify build and test on Android devices
2. Add modular, interactive interface profiles including the iOS-inspired environment
3. Add persistent profile preferences and device capability detection
4. Research and prototype supported guest Android execution
5. Develop an isolated, independently implemented iOS compatibility-runtime feasibility prototype
6. Publish tested APK releases and contribution guidelines

## License
Apache-2.0. See LICENSE.

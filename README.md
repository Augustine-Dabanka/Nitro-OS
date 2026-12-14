# Nitro OS

An open-source Android prototype for exploring multiple Android-inspired interface environments.

## Current milestone
- Native Kotlin Android app shell
- Environment hub and profile previews
- Stock Android, One UI-inspired, XOS-inspired and HiOS-inspired profiles
- Clean neutral interface with consistent spacing and no gradients or emoji decoration
- GitHub Actions workflow for a debug APK build

## Important scope
This is an interface prototype, not a guest OS virtual machine. It does not boot Samsung One UI, TECNO HiOS, Infinix XOS, or proprietary firmware. Genuine guest OS execution is a separate future engineering effort requiring compatible images, runtime support, licensing review, device capability checks and hardware testing.

## Build
Open this folder in Android Studio, install Android SDK 35 and JDK 17, sync Gradle, then run on a device or emulator. The GitHub Actions workflow builds a debug APK and uploads it as an artifact.

## Roadmap
1. Verify build and test on Android devices
2. Add modular, interactive interface profiles
3. Add persistent profile preferences and device capability detection
4. Research and prototype supported guest Android execution
5. Publish tested APK releases and contribution guidelines

## License
Apache-2.0. See LICENSE.
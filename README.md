# Nitro OS

**Nitro OS is an official native Android launcher and device-experience product under active development.** It is built in Kotlin on Android platform APIs and is maintained as a long-lived product—not a disposable demo or mockup.

The official product includes Nitro Home, Nitro Live Hub, Nitro Glass Control Centre, Nitro App Library, Nitro Personalisation Studio, Nitro Intelligence, Nitro Device Insights, and Nitro Automation. These surfaces are being delivered in verified stages; the list is the product scope, not a claim that every feature is already available.

## Product status

- **Nitro Home:** native launcher foundation implemented; app discovery, search, categories, favourites, hide/restore, dock, wallpaper-aware backplate, and basic icon/label/grid personalisation are in the repository.
- **Nitro Live Hub:** expandable in-launcher activity surface and persistent countdown timer implemented. Opt-in third-party media-session integration is being built with Android's notification-listener permission flow.
- **Nitro Device Insights:** initial read-only device diagnostics are implemented.
- **Other product surfaces:** planned or in progress. See the [official product standards](docs/NITRO_OFFICIAL_PRODUCT_STANDARDS.md) and [roadmap](docs/NITRO_DIFFERENTIATORS_AND_WEEKLY_RELEASES.md).

Feature status is tracked using Planned, In progress, Implemented, CI verified, Device verified, and Stable release. A GitHub Actions debug APK is a CI artifact, not automatically a stable public release.

## Engineering

- App language: Kotlin (native Android)
- UI: Android native views and resources
- Build system: Gradle with Kotlin DSL
- Android target tooling: SDK 35, JDK 17
- CI: GitHub Actions builds and uploads a debug APK
- Minimum Android version: API 26 (Android 8.0)
- Target SDK: 35

Nitro Home is an Android launcher, not a replacement kernel or virtual machine. Android remains responsible for system UI, package installation, and security boundaries. Nitro does not claim to boot iOS or provide general iOS app compatibility.

## TFTW engineering rule

**Test → Fail → Fix → Test again until it works.** A commit is not proof of a working build. CI success proves compilation and the checks run by that workflow; it does not replace emulator or physical-device verification.

## Documentation

- [Official product standards and release gate](docs/NITRO_OFFICIAL_PRODUCT_STANDARDS.md)
- [Product roadmap, differentiators and build cadence](docs/NITRO_DIFFERENTIATORS_AND_WEEKLY_RELEASES.md)
- [Foundation design system](docs/NITRO_FOUNDATION_DESIGN_SYSTEM.md)
- [Engineering skill and quality rules](docs/NITRO_ENGINEERING_SKILL.md)
- [iDroid runtime research strategy](docs/IDROID_RUNTIME_RESEARCH.md)

## CI and releases

GitHub Actions runs CI builds for pushes and pull requests. Debug APK artifacts are for testing only and are not public stable releases.

The official public APK release workflow is `.github/workflows/release-apk.yml`. It runs for version tags (`v*`) and can also be started manually for an existing tag. It runs unit tests, builds a signed release APK, creates a SHA-256 checksum, and attaches both files to a GitHub Release. Anyone can download published release assets from the repository's Releases page.

Before the first public release, configure these repository Actions secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. The Base64 value must represent the release keystore. Keep the keystore and passwords out of Git history. Back up the keystore securely: future app updates must use the same signing identity.

A successful CI build is not by itself proof of device compatibility. Before publishing a stable release, verify installation, first launch, primary launcher flows, permission paths, and crash behavior on a supported emulator or physical device. See the [release gate](docs/NITRO_OFFICIAL_PRODUCT_STANDARDS.md#release-gate).

## iDroid research

iDroid compatibility research remains a separate, isolated long-term track. The current Nitro app is not a runnable iOS guest runtime. Any future compatibility work requires architecture and legal review, a supported device matrix, and independently verified runtime tests.

- [iDroid public repository](https://github.com/tiann/iDroid)
- [iDroid architecture reference](https://github.com/tiann/iDroid/blob/main/docs/architecture.md)

## Build locally

Open the repository in Android Studio, install Android SDK 35 and JDK 17, sync Gradle, then run the app on a compatible device or emulator. GitHub Actions builds a debug APK and uploads it when the workflow succeeds.

## License

Apache-2.0. See [LICENSE](LICENSE).

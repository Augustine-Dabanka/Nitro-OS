# Nitro OS Architecture

## Current prototype
- `EnvironmentCatalog`: profile definitions
- `EnvironmentProfile`: profile metadata
- `MainActivity`: native hub, interface previews, and installed-app inventory / cleanup handoff
- `IosExperienceActivity`: original iOS-inspired Android launcher module with app search, four-column installed-app grid, direct Android app launch intents, a dock-style footer, and a Control Center-style page linking to Android Wi-Fi, Bluetooth and general Settings

## Implemented Cleaner behavior
- Uses Android package visibility permission to list installed applications.
- Shows app label, package ID, app icon, and whether Android classifies it as a system or user-installed app.
- Search filters the visible inventory by app name or package ID.
- App settings opens Android's system App info screen.
- Uninstall opens Android's package installer confirmation for user-installed apps.
- System apps are not offered a direct uninstall button; users can inspect Android's supported controls in App info.
- The inventory is a list, not a claim that every vendor/system app is bloatware. The app does not bulk-remove, root, or silently disable packages.

## Planned modules
- `host/`: navigation, lifecycle and resource policies
- `profiles/stock/`: original Stock-style experience
- `profiles/oneui-inspired/`: interface study
- `profiles/xos-inspired/`: interface study
- `profiles/hios-inspired/`: interface study
- `profiles/ios-inspired/`: Android-hosted iPhone-style launcher experience (not Apple iOS)
- `runtime/`: device capability discovery and runtime abstraction
- `guest/`: future virtualization / guest execution integrations
- `cleaner/`: inventory, evidence-based recommendations, user-approved uninstall/disable handoff, and recovery log
- `storage/`: profile preferences and snapshots

## Android limitations and privacy
- `QUERY_ALL_PACKAGES` is sensitive package visibility. Keep its use strictly tied to the Cleaner app-inventory feature and review distribution-store policy before publishing.
- Android controls package uninstall and system-app disable behavior. Nitro OS cannot silently remove protected packages as a normal app.
- Any future ADB/root mode must be opt-in, require explicit package-level confirmation, protect essential services, and provide restore/re-enable guidance. Never run a blind bulk-removal list.

## Status
The Cleaner now performs a real installed-app inventory and launches Android's supported App info / uninstall confirmation flows. It does not yet determine which apps are genuinely unnecessary, disable system apps itself, or use root/ADB.
The iOS-inspired profile is an interactive Android-hosted launcher experience: it filters and launches installed Android apps and provides shortcuts into Android Settings. It does not replace Android's launcher, notification shade, lock screen, security model, or system services. It is not Apple iOS and does not run IPA apps.

An interface profile is not an operating system. Guest OS execution is separate engineering work and must only be marked available after a real supported runtime has been implemented and tested.

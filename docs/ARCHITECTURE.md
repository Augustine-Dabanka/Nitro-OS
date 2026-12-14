# Nitro OS Architecture

## Current prototype
- `EnvironmentCatalog`: profile definitions
- `EnvironmentProfile`: profile metadata
- `MainActivity`: native hub, interface previews, and Bloatware Cleaner workflow concept

## Planned modules
- `host/`: navigation, lifecycle and resource policies
- `profiles/stock/`: original Stock-style experience
- `profiles/oneui-inspired/`: interface study
- `profiles/xos-inspired/`: interface study
- `profiles/hios-inspired/`: interface study
- `runtime/`: device capability discovery and runtime abstraction
- `guest/`: future virtualization / guest execution integrations
- `cleaner/`: installed-app inventory, risk classification, user-approved uninstall/disable handoff, and recovery log
- `storage/`: profile preferences and snapshots

## Bloatware Cleaner safety design
1. Inventory apps only after implementing Android package-visibility permissions and testing across API levels.
2. Distinguish user-installed apps, optional vendor apps, disable-able packages, and protected/core components. Do not label an app as bloatware based only on its vendor or package name.
3. Explain why each app is flagged and disclose possible effects before recommending action.
4. For ordinary apps, use Android's supported uninstall flow. For system packages, direct users to supported app settings or device-owner capabilities where applicable; ordinary apps cannot silently remove protected preinstalled packages.
5. Any future ADB/root mode must be opt-in, require explicit package-level confirmation, protect essential services, and provide restore/re-enable guidance. Never run a blind bulk-removal list.

## Status
The current cleaner screen is a UI and workflow concept only. It does not scan installed packages, uninstall, disable, or use root/ADB. These operations require separate implementation, permissions, device/API testing, and safety review.

An interface profile is not an operating system. Guest OS execution is separate engineering work and must only be marked available after a real supported runtime has been implemented and tested.

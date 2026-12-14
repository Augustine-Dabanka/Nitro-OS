# Nitro OS Architecture

## Current prototype
- `EnvironmentCatalog`: profile definitions
- `EnvironmentProfile`: profile metadata
- `MainActivity`: native hub and preview renderer

## Planned modules
- `host/`: navigation, lifecycle and resource policies
- `profiles/stock/`: original Stock-style experience
- `profiles/oneui-inspired/`: interface study
- `profiles/xos-inspired/`: interface study
- `profiles/hios-inspired/`: interface study
- `runtime/`: device capability discovery and runtime abstraction
- `guest/`: future virtualization / guest execution integrations
- `storage/`: profile preferences and snapshots

An interface profile is not an operating system. Guest OS execution is separate engineering work and must only be marked available after a real supported runtime has been implemented and tested.
# Nitro Runtime Research — Milestone 0.1

## What this milestone proves
- Android packages and loads a separately compiled C++17 shared library through JNI.
- The native probe reports the host ABI selected by the Android NDK.
- The app can distinguish a native host capability probe from guest-runtime support.

## Explicit non-capabilities
This milestone does **not** load or run iOS apps, IPA files, Mach-O guest binaries, Apple firmware, dyld shared caches, or private Apple frameworks. It does not implement XNU, Mach IPC, BSD syscall compatibility, graphics translation, or hardware bridges.

## Next gated milestones
1. Native test harness and structured capability report.
2. Independently authored tiny ARM64 guest test binary and safe parser/loader experiments.
3. Guest memory/process model and syscall compatibility matrix.
4. Mach IPC primitives and event/thread behavior.
5. User-controlled, legally reviewed firmware preparation (only if feasible).
6. Display/input/audio/network bridges, isolated behind explicit capabilities.
7. Device-specific testing, crash containment, resource limits and security review.

Each milestone must have tests and a clear supported/unsupported matrix. Never present a probe or interface preview as a working iOS runtime.

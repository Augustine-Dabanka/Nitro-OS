# NITRO PC — Product Direction & Decision Record

**Status:** Product clarification in progress  
**Implementation branch:** `feature/nitro-desktop-foundation`  
**Current product:** A desktop launcher application running over an existing host OS  
**Not current scope:** A Linux distribution, replacement OS, firmware image, bootable USB or standalone operating system.

## 1. Product intent

NITRO PC should make a Windows, macOS or Linux computer feel like a cohesive NITRO device. It must not simply reskin the host desktop or imitate a generic Linux desktop environment.

The launcher owns its home experience, app discovery, navigation and workspace presentation. The host OS continues to own protected system services, security, drivers, application permissions and updates. Native integrations must use supported APIs and clearly disclose platform limitations.

A standalone NITRO OS, potentially suitable for organisations and enterprise deployment, remains a future ambition. It requires a separate architecture and readiness programme after the launcher products are mature.

## 2. Confirmed design decisions

| Decision area | Confirmed direction | Practical implications |
|---|---|---|
| Overall interaction model | Hybrid device-like home + app windows + optional desktop workspace | Home is the default entry point; applications can live in adaptive windows; desktop workspace is optional |
| Home-screen layout | Spacious | Large app icons, generous negative space, restrained dock, few useful widgets; avoid dashboard clutter |
| App opening behaviour | Adaptive | Full-screen-first on smaller displays; resizable windows on larger displays; user can override |
| Navigation | Hybrid | Bottom dock on home; compact side rail inside workspace |
| App launcher | Hybrid | Spacious icon grid, optional categories, pinned/frequent apps and integrated search |

## 3. Open decisions

These have not yet been approved. Keep them open until the user chooses:
- Quick Settings / Control Centre layout and interaction.
- Notification presentation and notification permissions/integration.
- Window management details: snapping, tiling, focus, minimising, task switching and multi-window limits.
- Widget types, placement, sizing and permissions.
- Search scope: installed apps, files, settings, web and content.
- First-run onboarding and personalisation.
- System tray/menu bar and host OS integration details.
- Shared account, settings, theme and sync boundaries between Android and PC.

## 4. Design guardrails

- Use a restrained monochrome foundation: black, white and greys. Do not introduce arbitrary accent colours.
- No emoji in product UI; use consistent Lucide/native iconography.
- Spacious composition, strong typography, deliberate alignment and clear hierarchy.
- No generic AI dashboard styling, decorative clutter or excessive cards.
- Support mouse, keyboard and touch. Respect display scaling, text scaling, reduced motion and accessibility.
- Use circular shortcut/control affordances where appropriate, not as a blanket rule for every component.
- Every visible control must be functional, explicitly unavailable or clearly identified as planned.

## 5. Technical direction

- Current desktop foundation: Tauri 2 + Vite + TypeScript, with Rust host integration.
- Intended host targets: Windows, macOS and Linux.
- Build as a desktop application, not a new boot environment.
- Integrate with native app launching, notifications, files, system controls and windowing through platform-supported APIs.
- Do not claim identical host integration where platform APIs differ.
- Verify actual installers and runtime behaviour on each target OS before release.
- Android remains a separate client/codebase with its own Android API and privilege constraints.

## 6. Delivery sequence

1. Complete product clarification and screen/flow wireframes.
2. Create high-fidelity designs for home, app library, workspace, app windows and system surfaces.
3. Implement a polished home-to-app-launch vertical slice.
4. Implement adaptive window/full-screen behaviour and workspace navigation.
5. Add real app discovery, search and native integrations incrementally.
6. Complete responsive, accessibility, multi-monitor and performance QA.
7. Package, install, update and uninstall test on Windows, macOS and Linux.
8. Consider shared Android/PC settings and accounts after both clients have stable foundations.
9. Treat any standalone/enterprise NITRO OS as a separate future programme.

## 7. Verification policy

Never describe the desktop foundation as a finished launcher. Record CI status, artifact availability, install/runtime results and the exact OS/device tested. A successful frontend build is not proof that Tauri packaging or native integrations work.

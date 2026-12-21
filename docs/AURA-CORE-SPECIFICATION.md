# AURA CORE — Specification and implementation contract

Status: Core foundation implementation in progress. This document is the source of truth for module 00.

## Mission

AURA CORE is the small, stable composition root shared by all feature modules. It owns lifecycle coordination, event distribution, global settings, capability evidence and diagnostics contracts. It is not a screen collection and must not become a monolith.

## Responsibilities

1. Composition root: one process-wide instance created with application context; never retain an Activity, View or player surface.
2. Module registry: register modules once, validate IDs and dependencies, activate only on demand, suspend inactive modules and release subscriptions/resources.
3. Event bus: typed/versioned event names, bounded payloads, subscriber disposal and isolation so one optional module cannot crash others.
4. Settings: versioned namespaced preferences, safe defaults, asynchronous writes and explicit migration path. The current v0-to-v1 transition preserves existing keys and records a schema marker; newer stored schemas are never downgraded.
5. Capability registry: report OS/vendor/experiment evidence separately; unknown means unavailable, never guess. Reports and constraint lists are defensively copied; returned reports and snapshots cannot mutate registry state.
6. Lifecycle: foreground UI modules follow host start/stop; long-running playback remains owned by the playback app/service or an explicitly designed AURA playback service.
7. Diagnostics: structured module state, startup timings, failure reason and resource observations without collecting personal content. The event history is bounded and in-memory only; callers must exclude personal content and secrets.
8. Resource policy: no polling by default; no global permanent timers; bounded caches; release listeners and references on stop.
9. Security boundary: no hidden accessibility, notification scraping, overlay permission or device-admin privileges. Every special access must be explained and user-granted.

## Non-responsibilities

CORE does not render HOME, enumerate app icons, decode audio/video, apply DSP, control protected DRM surfaces, operate bulbs, call cloud AI or bypass vendor restrictions.

## Canonical build order

00 CORE → 01 DESIGN SYSTEM → 02 HOME → 03 APP CATALOG → 04 MEDIA ENGINE → 05 CINEMA → 06 AUDIO ENGINE → 07 AMBIENT → 08 CONNECT → 09 AI → 10 DISPLAY → 11 SYSTEM → 12 SECURITY → 13 COMMUNITY → 14 PLATFORM ADAPTERS → 15 QUALITY & INTEGRATION.

The order is a build and dependency sequence, not a requirement that every module run simultaneously. Runtime activation is demand-driven.

## Dependency rules

- Dependencies point only to earlier foundational modules or explicit platform ports.
- No circular dependencies.
- Feature modules communicate through stable interfaces and versioned events, not direct access to another module's UI or private implementation.
- CORE must not depend on feature modules.
- Platform-specific APIs remain behind adapters.
- A module must declare required and optional capabilities before enabling related controls.

## Performance rules

- Keep CORE free of heavy media, networking and image libraries.
- No polling for app/session state where platform callbacks exist.
- Lazy-load screens, artwork and optional services.
- One shared overlay host and one media-session coordinator.
- Cache only bounded, display-sized assets; clear transient state on lifecycle stop.
- Measure cold start, navigation latency, memory, CPU and background wakeups on target hardware before setting final budgets.

## Completion gate for module 00

- Unit tests cover dependency validation, lifecycle transitions, event subscription disposal, settings defaults/migration policy, Android-backed settings persistence and capability evidence.
- Robolectric tests verify that the Application exposes the process-wide CORE instance and concurrent lookups return the same singleton.
- Failure isolation: an optional module failure does not crash HOME or CORE.
- Build, unit tests, lint and debug APK packaging pass in CI; target TV Box smoke tests and hardware performance measurements remain required.
- No feature module is considered integrated merely because its specification exists.

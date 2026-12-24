# Product and Engineering Roadmap

This roadmap records engineering intent and verified progress. A design or specification is not a completed feature. No release dates are promised before implementation and test capacity are known.

## Canonical module build order

00. AURA CORE
01. AURA DESIGN SYSTEM
02. AURA HOME
03. AURA APP CATALOG
04. AURA MEDIA ENGINE
05. AURA CINEMA
06. AURA AUDIO ENGINE
07. AURA AMBIENT
08. AURA CONNECT
09. AURA AI
10. AURA DISPLAY
11. AURA SYSTEM
12. AURA SECURITY
13. AURA COMMUNITY
14. AURA PLATFORM ADAPTERS
15. AURA QUALITY & INTEGRATION

Build modules in this order. Runtime activation remains demand-driven; this is not a requirement to keep every module loaded.

## Module 00 — AURA CORE (software baseline implemented; hardware verification pending)

- [x] Define module IDs and canonical build order.
- [x] Add application-scoped composition root.
- [x] Add shared event bus and module registry foundations.
- [x] Add versioned global settings foundation and capability registry.
- [x] Document dependency, lifecycle, security and performance contracts.
- [x] Add dependency-cycle and missing-dependency validation.
- [x] Add module lifecycle and failure-isolation unit tests.
- [x] Add bounded in-memory structured diagnostics with input validation and unit tests.
- [x] Add a non-destructive settings schema marker and pure migration-policy unit tests.
- [x] Add Android-backed settings persistence, defaults, onboarding and future-schema tests with Robolectric.
- [x] Test application-scoped CORE initialization and concurrent singleton access with Robolectric.
- [x] Defensively copy capability reports and expose immutable registry snapshots.
- [x] Add boundary regression tests for capability report source, constraints and unavailable-reason limits.
- [x] Pass GitHub Actions unit tests, Android Lint and debug APK packaging for the verified CORE revision.
- [ ] Add startup, memory, CPU and navigation measurements on reference hardware.
- [x] Define versioned first-run onboarding state in CORE settings.
- [ ] Implement and validate the cinematic welcome UI in the presentation layer.
- [ ] Verify CORE initialization and behavior on Android TV reference hardware.

**Module 00 software exit:** implementation, automated regression tests, lint and debug APK packaging are complete for the current Android reference baseline. The TV Box smoke test and hardware performance measurements are explicitly deferred until the device is available; they are not represented as passed. This closes the current software workstream without claiming production readiness or cross-platform validation.

## Cross-module experience requirement

- [x] Specify AURA first-run welcome sequence and performance/accessibility contract (`docs/AURA-FIRST-RUN-EXPERIENCE.md`).
- [ ] Implement visual onboarding in the presentation layer.

## Subsequent modules

### 01 — AURA DESIGN SYSTEM
- [x] Establish semantic Cinema Gold color, spacing, shape, typography and motion tokens.
- [x] Integrate semantic colors, TV safe margin and typography scale into the Android launcher shell.
- [x] Add shared focus surface/outline tokens and animated focus scaling to app tiles.
- [x] Raise the app-search control to the 48 dp minimum interactive target.
- [x] Add automated palette-contrast and focus/target-token regression tests.
- [x] Add user-selectable theme definitions (Cinema Gold, Graphite, High Contrast) and persistence.
- [x] Add reusable native focus-navigation helpers and explicit D-pad links for theme chips and app tiles; automated navigation tests cover complete and partial rows.
- [x] Honor the Android system animator setting for focus scaling; add deterministic duration-policy regression tests.
- [x] Expand semantic typography/spacing token consumption across the Android reference home shell (hero, sections, app tiles, controls and supporting text).
- [x] Add shared elevated-card and focusable-control surfaces; apply active theme and semantic tokens to Now Playing and theme chips.
- [x] Apply the shared focusable-control surface, active theme and reduced-motion-aware focus response to app search.
- [x] Apply dedicated semantic spacing tokens and a unified accessible parent action to application tiles.
- [x] Connect theme chips → search → application grid with explicit D-pad links, including the empty-results state.
- [x] Extend the home D-pad graph into visible, enabled Now Playing transport controls, including per-column handoff from a partial final app row and direct search-to-media movement when no apps match.
- [x] Rebuild home focus links when Now Playing capabilities or visible transport controls change.
- [ ] Execute the new Robolectric regression tests for app-grid-to-media focus handoff and dynamic control availability in CI.
- [x] Add Robolectric tests for home focus traversal and search/app-tile token contracts (execution pending).
- [x] Add Robolectric coverage for Now Playing visibility, theme palette, 48 dp remote targets and shared control/card styling (execution pending).
- [ ] Complete remaining cross-screen typography/spacing rollout and device accessibility review on supported TV sizes and hardware.

### 02 — AURA HOME
- [ ] Hero area, favorites, navigation and responsive TV layout.
- [ ] Global overlay host and focus restoration.
- [ ] Persistent Now Playing surface using MEDIA contracts.

### 03 — AURA APP CATALOG
- [x] Platform-neutral app descriptor and Android discovery foundation.
- [ ] Full catalog UI, categories, filtering and compatibility evidence.
- [ ] Official-store discovery and safe launch/install handoffs.

### 04 — AURA MEDIA ENGINE
- [x] Initial external Android media-session bridge and compact Now Playing widget foundation.
- [x] Initial PiP capability helper for AURA-owned playback.
- [ ] Integrate shared overlay host across all AURA modules.
- [ ] Build AURA-owned playback surface and internal mini-player.
- [ ] Validate external PiP handoff only for apps that implement Android PiP.
- [ ] Verify remote controls, lifecycle, DRM boundaries and target-device behavior.

### 05–15
- [ ] AURA CINEMA: content interfaces, metadata adapters, artwork, licensing and screensaver.
- [ ] AURA AUDIO ENGINE: safe DSP, EQ, limiter, route/format capability detection and measured compatibility.
- [ ] AURA AMBIENT: smart-light integrations, scenes and ambient experiences.
- [ ] AURA CONNECT: device integrations and consent-based automation.
- [ ] AURA AI: optional assistant providers and user-controlled permissions.
- [ ] AURA DISPLAY: display capability reporting and supported picture controls.
- [ ] AURA SYSTEM: settings, diagnostics and safe system handoffs.
- [ ] AURA SECURITY: privacy controls, update integrity and secure storage.
- [ ] AURA COMMUNITY: proposals, voting, moderation and transparent status.
- [ ] AURA PLATFORM ADAPTERS: independently validated clients for supported TV platforms.
- [ ] AURA QUALITY & INTEGRATION: CI, device matrix, performance, regression and release gates.

## Definition of done

A module's software baseline requires implementation, automated tests, integration checks, permission review, accessibility review, performance assessment, failure behavior and documentation. Device-specific evidence must be tracked separately for each supported hardware target. Do not mark a feature complete because a mockup, contract or untested build exists.


### Restauración de foco

- [x] Helper de captura/restauración con prioridad por etiqueta estable y fallback seguro.
- [x] Integración inicial en ciclo `onStop`/`onResume` y guardado de estado.
- [x] Pruebas Robolectric para reconstrucción, fallback, foco externo y controles ocultos.
- [ ] CI del PR de restauración.
- [ ] Validación física con mando en Xiaomi TV Box.

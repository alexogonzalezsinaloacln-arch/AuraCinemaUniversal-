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
- [ ] Complete typography/spacing rollout, reduced-motion behavior and device accessibility review.

### 02 — AURA HOME
- [x] Initial hero area, installed-app launcher, local favorites and compact Now Playing surface are present in the Android reference client.
- [x] Add remote-focusable catalog navigation for All, Favorites, Cinema and Music, with real category/favorite filtering and combined search.
- [x] Preserve catalog focus when the catalog itself is refreshed; navigation selection does not steal focus from the selected section.
- [x] Keep a focusable empty-catalog state when search or category filters return no apps, with D-pad navigation back to search.
- [x] Extract the Android Home view hierarchy, search/theme/navigation controls and Now Playing surface into `feature.home.AuraHomeScreen`; keep app discovery, persistence and launch orchestration in the host activity.
- [ ] Complete responsive TV layout and verify focus transitions on reference hardware.
- [ ] Global overlay host, Back behavior and cross-module focus restoration.
- [ ] Validate persistent Now Playing behavior across media-session changes and activity lifecycle on device.

### 03 — AURA APP CATALOG
- [x] Platform-neutral app descriptor and Android discovery foundation.
- [x] Reuse package ID and visible app label to classify known media apps without guessing unknown apps.
- [x] Correct Poweramp classification to Music and add SmartTube video-player classification.
- [x] Add regression coverage for known packages, label fallback and unknown-app safety.
- [x] Add local, persistent per-app category overrides with reset-to-automatic behavior and D-pad accessible option dialogs.
- [x] Add remote-focusable Installed / Discover catalog tabs and category-based official Google Play search handoffs with browser fallback.
- [ ] Complete full catalog presentation, including verified compatibility metadata and install-state-aware recommendations.
- [ ] Verify package IDs for user-reported apps (including Tizen Cobalto) from actual device inventory; unknown IDs remain Other until confirmed.
- [x] Open official Google Play category search with a browser fallback; install remains an explicit user action in the store.

### 04 — AURA MEDIA ENGINE
- [x] Initial external Android media-session bridge and compact Now Playing widget foundation.
- [x] Initial PiP capability helper for AURA-owned playback.
- [ ] Integrate shared overlay host across all AURA modules.
- [ ] Build AURA-owned playback surface and internal mini-player.
- [ ] Validate external PiP handoff only for apps that implement Android PiP.
- [ ] Verify remote controls, lifecycle, DRM boundaries and target-device behavior.

### 05 — AURA CINEMA
- [x] Provider-neutral movie/series metadata, artwork, seasons and episode contracts with validation.
- [x] Provider capability registry with deterministic snapshots and duplicate-ID rejection.
- [x] Catalog aggregation, filtering, deterministic de-duplication, pagination and provider-failure isolation.
- [x] Content-details lookup with explicit unsupported/unavailable/error states.
- [ ] Implement authorized live metadata/artwork adapters, attribution and cache/licensing controls.
- [ ] Build cinema discovery/detail/watchlist/screensaver presentation and verify provider handoffs.

### 06 — AURA AUDIO ENGINE
- [x] Define platform-neutral audio route, signal format, evidence, capability and processing-scope contracts.
- [x] Add DSP admission policy blocking encoded/unknown signals and unverified or mismatched processing scopes.
- [x] Add JVM regression tests for disconnected routes, PCM boundaries, scope isolation and invalid capability reports.
- [ ] Implement Android public-API capability adapter.
- [x] Integrate the Android AudioTrack route inspector after PR #23 CI passed; hardware behavior remains unverified.
- [x] Add the opt-in Android Equalizer session wrapper after PR #24 CI passed; runtime attachment to an AURA playback session remains pending.
- [x] Integrate the lifecycle-bound AudioTrack route-change monitor (PR #25 merged; hardware behavior remains unverified).
- [ ] Implement Android public-API capability reporting for actual AURA-owned playback sessions.
- [x] Add AURA-owned local MediaPlayer session with bounded seek, completion/error lifecycle and opt-in session Equalizer (PR #26 merged; local playback UI and hardware validation pending).
- [x] Add Android audio-focus adapter and integrate focus request, denial, transient interruption/resume, ducking, permanent loss and focus reacquisition into playback (PR #27 and #28 merged).
- [ ] Implement preamp/limiter only where supported, with lifecycle-safe release.
- [ ] Measure Bluetooth, AUX, USB and HDMI routes on supported hardware; validate codec and passthrough claims.

### 07–15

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

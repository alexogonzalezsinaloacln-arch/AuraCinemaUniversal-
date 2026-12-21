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

## Module 00 — AURA CORE (current priority)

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
- [ ] Add startup, memory, CPU and navigation measurements on reference hardware.
- [x] Define versioned first-run onboarding state in CORE settings.
- [ ] Implement and validate the cinematic welcome UI after CORE is stable.
- [ ] Verify CORE initialization and behavior on Android TV reference hardware.

## Cross-module experience requirement

- [x] Specify AURA first-run welcome sequence and performance/accessibility contract (`docs/AURA-FIRST-RUN-EXPERIENCE.md`).
- [ ] Implement visual onboarding in the presentation layer after module 00 is complete.

## Subsequent modules

### 01 — AURA DESIGN SYSTEM
- [ ] Design tokens, Cinema Gold theme and user-selectable themes.
- [ ] TV-first components, D-pad focus, typography, spacing and motion policy.
- [ ] Contrast, accessibility and reduced-motion behavior.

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

A module is complete only after implementation, automated tests, integration tests, permission review, accessibility, performance measurements, failure behavior, documentation and relevant device evidence. Do not mark a feature complete because a mockup, contract or untested build exists.

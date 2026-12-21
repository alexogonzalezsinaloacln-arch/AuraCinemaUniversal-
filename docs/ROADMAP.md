# Product and Engineering Roadmap

This roadmap records intent, not completed functionality. Dates and release promises are intentionally omitted until feasibility, staffing, and test capacity are known.

## Phase 0 — Foundation
- [x] Establish product principles and universal architecture baseline.
- [x] Define platform/client and adapter strategy.
- [x] Establish security and privacy baseline.
- [ ] Select license and contribution governance.
- [ ] Add CI, formatting, static analysis, dependency scanning, and secret scanning.
- [ ] Define supported-device test matrix and acceptance criteria.

## Phase 1 — Android TV / Google TV reference client
- [x] Create minimal project/build structure and application shell.
- [ ] Implement remote-first navigation, focus restoration, and back behavior.
- [x] Implement Android installed-app discovery and launch using scoped package visibility (CI verified; physical-device validation pending).
- [ ] Add favorites, preferences, search entry point, clock, and optional weather integration (local favorites and search implemented; shared catalog policy added; settings, clock/weather, and device validation pending).
- [ ] Validate coexistence with system launcher and essential OS services.
- [ ] Measure startup, memory, CPU, and navigation latency on reference hardware.

## Phase 1.5 — AURA APP CATALOG foundation\n- [x] Define platform-neutral app descriptor, categories, conservative package hints, search, de-duplication, and favorite-first ordering.\n- [x] Document Installed versus Discover, official-store preference, compatibility evidence, and safe installation boundaries.\n- [ ] Implement curated Discover metadata feed with verifiable official sources and per-device availability.\n- [ ] Integrate approved store detail/install flows where supported by the target platform.\n- [ ] Add app catalog UI, category filters, publisher/source details, and compatibility states.\n\n## Phase 2 — Cinema experience
- [ ] Build content presentation interfaces and metadata provider adapters.
- [ ] Implement configurable hero artwork and themes.
- [ ] Define licensing, attribution, caching, and provider terms before catalog integration.
- [ ] Add screensaver/ambient mode with user-controlled network and power behavior.

## Phase 3 — AURA AUDIO ENGINE
- [ ] Specify supported DSP pipeline and processing scope per platform.
- [ ] Implement safe preamp, EQ, limiter, and clipping protection where permitted.
- [ ] Detect active audio route and negotiated channel/format information where exposed.
- [ ] Test Bluetooth, analog, USB, HDMI ARC/eARC, optical/coaxial only on devices that expose usable APIs.
- [ ] Publish measured support matrix; do not infer codec or surround support from UI settings.

## Phase 4 — AURA CONNECT and services
- [ ] Define integration boundaries and consent model for assistants and smart-home platforms.
- [ ] Prototype optional backend services and evaluate Cloudflare architecture.
- [ ] Add authenticated sync and service observability without making core navigation network-dependent.

## Phase 5 — AURA COMMUNITY
- [ ] Feature proposals and structured feedback.
- [ ] Discussion, voting, spam controls, and moderation workflow.
- [ ] Public status labels: proposed, evaluating, planned, in progress, shipped, declined.
- [ ] Explain decisions and preserve a transparent changelog.

## Phase 6 — Additional platforms
- [ ] Complete feasibility studies for each target TV operating system.
- [ ] Build platform-specific clients and adapters only where supported by official SDKs and policies.
- [ ] Validate architecture/CPU variants and distribution requirements.
- [ ] Publish per-platform release and support matrices.

## Definition of done

A feature is complete only when implementation, tests, permissions, accessibility, performance impact, failure behavior, documentation, and device evidence are reviewed. A roadmap checkbox must not be marked complete based only on a design, mockup, or untested build.

# AURA CINEMA — Architecture Baseline

**Status:** Proposed baseline, not an implementation claim.

## 1. Architectural objectives

AURA CINEMA must support multiple television brands, operating systems, device generations, and CPU architectures without pretending that one binary or one SDK works everywhere. Shared product behavior should be reused where practical; platform-specific behavior must remain behind explicit adapters.

Non-functional priorities, in order:
1. Security and user-data protection.
2. Correctness and preservation of native OS/media behavior.
3. Remote-control usability and accessibility.
4. Predictable performance on constrained devices.
5. Portability and maintainability.
6. Visual effects and optional integrations.

## 2. Logical layers

### Experience layer
Remote-first screens, navigation, focus management, accessibility, themes, and visual components. The Cinema Gold theme is the default visual direction, while themes and wallpapers remain configurable.

### Shared product/domain layer
Platform-independent concepts and policies:
- installed-app and favorite models;
- user preferences and profiles;
- content presentation contracts;
- feature flags and capability descriptions;
- audio configuration intent (not direct hardware assumptions);
- community proposals and moderation states.

This layer must not import Android, vendor, or Cloudflare SDKs.

### Platform client layer
A separately built client for each supported operating system. It owns lifecycle, launcher integration, input handling, permissions, background execution, app discovery, and platform compliance.

### Adapter layer
Narrow interfaces for platform-dependent capabilities:
- app catalog and launch;
- media session and playback metadata;
- audio route discovery and supported controls;
- screensaver/ambient lifecycle;
- assistant and smart-home integrations;
- secure storage and update delivery.

Adapters report actual capabilities and errors. They must not silently claim unsupported features.

### Services layer
Optional backend services for account sync, community, catalog metadata, configuration, and update metadata. The core launcher must remain useful when services are unavailable. Services must not receive unnecessary device or personal data.

## 3. Capability negotiation

At runtime, each adapter exposes a capability record with:
- capability identifier and version;
- supported operations;
- constraints and supported formats where the OS exposes them;
- permission requirements;
- confidence/source (OS-reported, vendor-documented, or experimentally verified);
- failure and fallback behavior.

The UI exposes a control only when the capability is available and permission has been granted. Unknown capability is treated as unavailable, not guessed.

## 4. Media and audio boundary

AURA AUDIO ENGINE is intended to be lightweight and device-aware. It must distinguish:
- application-level DSP from system-wide processing;
- PCM processing from encoded bitstream passthrough;
- Bluetooth, analog, USB, HDMI ARC/eARC, optical/coaxial routes;
- channel layouts actually negotiated by the OS from marketing labels;
- sample rate, bit depth, channel count, and codec support reported by the active pipeline.

A software equalizer cannot guarantee system-wide processing or alter a bitstream it does not receive as PCM. HDMI ARC/eARC, coaxial, Dolby, DTS, Atmos, spatial audio, and 360-degree audio support must be verified per device, app, route, license, and OS API. Never advertise 5.1/5.2/7.1 or a codec merely because the user selects it in a UI.

## 5. Platform strategy

The first reference implementation target is Android TV / Google TV. Other TV ecosystems are separate clients requiring feasibility work and their own SDKs, signing, distribution, and review. See [Platform Strategy](PLATFORM-STRATEGY.md).

## 6. Reliability and offline behavior

- Core navigation and installed-app access should not depend on network availability.
- Network features must have timeouts, bounded retries, and clear failure states.
- Optional services must fail closed for privileged operations and degrade gracefully for non-sensitive discovery.
- Background work must be bounded and user-configurable.
- State changes must be recoverable after process termination.

## 7. Testing strategy

- Unit tests for domain rules and capability negotiation.
- Contract tests for each adapter.
- UI tests for D-pad focus, back navigation, and accessibility.
- Device tests across representative OS versions, CPU architectures, memory classes, and audio/video routes.
- Security tests for permissions, storage, update verification, and network boundaries.
- Performance tests for startup, navigation latency, memory, CPU, and background wakeups.

No feature is production-ready until its supported-device matrix and test evidence are recorded.

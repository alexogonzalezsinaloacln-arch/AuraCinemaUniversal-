# AURA CINEMA — Architecture Baseline

**Status:** Android reference client with an initial shared Kotlin domain module. This document distinguishes implemented boundaries from target architecture.

## Product objectives
AURA CINEMA targets multiple TV brands, operating systems, device generations, and CPU architectures. A single binary or SDK is not assumed to work everywhere. Shared product behavior is reused where practical; platform-specific behavior stays behind explicit adapters.

Priorities: security and user-data protection; correctness and preservation of native OS/media behavior; remote-control usability and accessibility; predictable performance on constrained devices; portability; optional visual effects.

## Logical layers
1. **Experience:** remote-first screens, navigation, focus management, accessibility, themes, and visual components.
2. **Shared domain:** platform-independent models and policies. It must not import Android, vendor, or cloud SDKs.
3. **Platform clients:** separately built clients owning lifecycle, launcher integration, input, permissions, background execution, app discovery, and platform compliance.
4. **Adapters:** narrow interfaces for app catalog/launch, media sessions, audio routes, ambient lifecycle, assistants, smart home, secure storage, and updates.
5. **Optional services:** account sync, community, metadata, configuration, and update metadata. Core launcher functions must remain useful offline.

## Implemented boundary
- Gradle module `:core-domain` contains the app catalog descriptor, categories, classification policy, filtering/sorting policy, and category override codec.
- `:app` depends on `:core-domain`; Android UI and Android package discovery remain in the Android client.
- Domain tests execute as JVM unit tests without Android or Robolectric.
- This is the first extracted domain slice, not yet a complete platform-independent product layer.

## Capability negotiation
Adapters must report capability identifiers, versions, supported operations, constraints, permission requirements, evidence source, and failure/fallback behavior. Unknown capabilities are unavailable, not guessed. The UI exposes controls only when capability and permission are confirmed.

## Media and audio boundary
AURA must distinguish application DSP from system-wide processing, PCM from encoded passthrough, negotiated channel layouts from marketing labels, and actual sample-rate/codec support from UI selections. Dolby, DTS, Atmos, HDR, ARC/eARC, optical, coaxial, and multichannel claims require per-device, per-route, per-app validation.

## Platform strategy
Android TV / Google TV is the first reference client. Other TV ecosystems require separate feasibility, SDK, signing, distribution, and review work. See [Platform Strategy](PLATFORM-STRATEGY.md).

## Reliability and quality
Core navigation and installed-app access should work offline. Network features need timeouts, bounded retries, and clear failure states. Background work is bounded. State changes survive process recreation. Tests include domain unit tests, adapter contracts, D-pad/back/accessibility UI tests, security tests, performance tests, and representative physical-device validation.

No feature is production-ready until its supported-device matrix and test evidence are recorded.


## Android Home presentation boundary
- `app/.../feature/home/AuraHomeScreen` owns the Home view hierarchy and remote-focusable presentation controls.
- `MainActivity` retains Android lifecycle, installed-app discovery, preference persistence, launch handoff, and catalog state orchestration.
- `HomeFilter` is a presentation-level selection model; actual filtering and sorting remain in `:core-domain`.
- This is a package-level feature boundary inside the Android client, not yet a separately published Gradle feature module.


## Android Home presentation boundary
- `app/.../feature/home/AuraHomeScreen` owns the Home view hierarchy and remote-focusable presentation controls.
- `MainActivity` retains Android lifecycle, installed-app discovery, preference persistence, launch handoff, and catalog state orchestration.
- `HomeFilter` is a presentation-level selection model; actual filtering and sorting remain in `:core-domain`.
- This is a package-level feature boundary inside the Android client, not yet a separately published Gradle feature module.

# Device Capability Model

## Purpose

AURA CINEMA uses explicit capability reports so that a shared experience can adapt to different TV brands, operating systems, hardware revisions, and CPU architectures without assuming feature parity.

The Android reference client currently contains the first platform-neutral model in:
`app/src/main/java/com/auracinema/universal/core/CapabilityReport.kt`.

## Evidence levels

- `OS_REPORTED`: the active operating system or public API reports the capability.
- `VENDOR_DOCUMENTED`: official documentation for the exact device/platform combination describes the capability.
- `EXPERIMENTALLY_VERIFIED`: a repeatable test has demonstrated the capability on the target device and route.
- `UNKNOWN`: no sufficient evidence is available. Unknown must never be presented as supported.

Every report identifies its source. An unavailable capability must include a reason. Constraints must describe real limitations, such as “app audio session only” or “PCM route only”.

## Audio-specific rules

The following are separate capabilities and must be probed independently:
- audio effects / equalization;
- active route and negotiated channel information;
- HDMI ARC/eARC control;
- spatial audio processing;
- encoded passthrough and codec support (to be modeled in a later media contract).

An audio effect attached to one application's audio session does not imply system-wide equalization. A bitstream passthrough route must not be described as processed by a PCM DSP chain unless the pipeline demonstrably decodes and processes it. Channel count and format must come from the active route, not a user-selected marketing preset.

## Platform adapter contract

Each platform client should translate its public APIs and verified device-specific observations into `CapabilityReport` values. The shared domain model must not import Android, vendor SDKs, cloud SDKs, or device-specific classes.

Adapters should:
1. report only capabilities they can substantiate;
2. state the evidence source and any constraints;
3. report unknown or inaccessible features as unavailable;
4. fail safely when permissions are denied or an API is absent;
5. avoid background polling when a lifecycle event or explicit refresh is sufficient.

## Validation status

The model and its initial JVM unit tests are implemented. Android adapter probing, audio-route contracts, device measurements, and Xiaomi TV Box S (3rd Gen) validation remain pending. This document does not claim those hardware capabilities are already working.

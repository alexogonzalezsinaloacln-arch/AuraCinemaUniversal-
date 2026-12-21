# Platform Strategy

## Product commitment

AURA CINEMA is a universal, multi-brand product direction. “Universal” means a consistent product experience and shared contracts—not a promise that one APK runs on every television.

## Client and adapter model

Each operating system receives a dedicated client where required by its SDK, application model, launcher rules, security restrictions, and distribution process. Shared domain logic and design contracts are reused only when technically appropriate.

Potential platform families to assess (not yet supported):
- Android TV / Google TV;
- Fire TV (Android-derived, with distinct Amazon services and distribution constraints);
- Samsung Tizen;
- LG webOS;
- Roku OS;
- other vendor-specific Linux or proprietary TV platforms.

Each entry requires a feasibility record before implementation: official SDK availability, permitted launcher behavior, app discovery/launch APIs, background execution limits, media APIs, store policy, signing, update mechanism, accessibility, and minimum device resources.

## Hardware and CPU architecture

Do not equate operating system support with CPU support. For every release, record tested combinations such as ARM32, ARM64, or x86_64 only when the build toolchain, dependencies, and target OS support them. Avoid shipping unused native libraries.

## Capability matrix

Maintain a versioned matrix containing:
- device model and firmware/OS version;
- CPU architecture and memory class;
- app enumeration and launch support;
- remote input and focus behavior;
- audio routes and exposed processing APIs;
- media session and metadata access;
- HDR/video/audio passthrough constraints where verifiable;
- install, signing, and update constraints;
- test date, test owner, and evidence.

## Initial reference target

Android TV / Google TV is the first engineering target. The Xiaomi TV Box S (3rd Gen) is a validation device, not the only intended product target. The client must coexist with essential system components and must not disable or remove Google TV/Xiaomi services.

## Release rule

A platform is “supported” only after a working client is built, signed, installed through an approved path, tested on named devices, and documented with known limitations. A design mockup or shared code is not platform support.

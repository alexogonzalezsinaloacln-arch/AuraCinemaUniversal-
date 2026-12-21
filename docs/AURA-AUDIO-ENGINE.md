# AURA AUDIO ENGINE — Engineering Baseline

Status: domain contracts and DSP admission policy merged; Android route inspector under CI review; opt-in Android app-session equalizer implementation in review; physical validation pending.

## Scope
Route/capability inspection, app-session DSP where public APIs permit it, preamp/EQ/limiter contracts, output profiles and diagnostics.

## Signal boundaries
- App-session processing is not system-wide processing.
- A PCM DSP chain must not process an opaque encoded passthrough bitstream.
- Active route, channel count, sample rate, bit depth and signal format are reported only when exposed by the platform or measured.
- Atmos, DTS, spatial audio, ARC/eARC and passthrough are independent capabilities; one never implies another.
- User presets and device marketing labels are not evidence of an active negotiated format.
- Unknown capabilities remain unknown; unavailable capabilities include a reason.

## Implemented
- Platform-neutral route, signal-format, evidence, capability and processing-scope contracts and conservative DSP admission policy.
- JVM tests for signal and capability boundaries.
- Android AudioTrack route inspector with conservative Bluetooth, analog, USB, built-in, HDMI ARC/eARC mapping. Generic HDMI remains UNKNOWN.
- Opt-in Equalizer wrapper for AURA-owned audio sessions, with band-range validation, explicit enablement, vendor-failure isolation and idempotent release.
- JVM tests for equalizer lifecycle and failure handling.

## Pending
- CI review and integration of Android route inspector and equalizer wrapper.
- Runtime route-change observation in AURA-owned playback sessions.
- Android capability and permission/error reporting beyond an AudioTrack's routed device.
- Parametric EQ, preamp and limiter execution.
- Bluetooth/AUX/USB/HDMI route measurements on target hardware.
- System-wide DSP, ARC/eARC control, Atmos/DTS and passthrough claims.
- TV Box measurements and physical validation.

## Acceptance sequence
1. Pass shared-domain and Android unit tests.
2. Pass Android lint and debug APK build.
3. Attach effects only to AURA-owned playback session IDs; never claim system-wide processing.
4. Verify vendor failures degrade gracefully and release native resources.
5. Measure routes and audible output on actual hardware.
6. Publish only capabilities supported by recorded evidence.

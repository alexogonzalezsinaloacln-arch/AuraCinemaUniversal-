# AURA AUDIO ENGINE — Engineering Baseline

Status: Android route inspector, opt-in Equalizer wrapper and lifecycle-bound AudioTrack route monitor are merged. AURA-owned MediaPlayer session is implemented in the current review branch; integration of the AudioTrack-specific route monitor remains pending.

## Scope
App-owned playback, route/capability inspection, app-session DSP, output profiles and diagnostics.

## Signal boundaries
- App-session processing is not system-wide processing.
- A PCM DSP chain must not process an opaque encoded passthrough bitstream.
- Active route, channel count, sample rate, bit depth and signal format are reported only when exposed by the platform or measured.
- Atmos, DTS, spatial audio, ARC/eARC and passthrough are independent capabilities; one never implies another.
- User presets and device marketing labels are not evidence of an active negotiated format.
- Unknown capabilities remain unknown; unavailable capabilities include a reason.

## Implemented and merged
- Platform-neutral route, signal-format, evidence, capability and processing-scope contracts and conservative DSP admission policy.
- Android AudioTrack route inspector with conservative Bluetooth, analog, USB, built-in, HDMI ARC/eARC mapping. Generic HDMI remains UNKNOWN.
- Opt-in Android Equalizer wrapper for an AURA-owned audio session, with band-range validation, explicit enablement, vendor-failure isolation and idempotent release.
- Lifecycle-bound route-change monitor for one AURA-owned AudioTrack, with initial snapshot, callback registration/unregistration, idempotent close and failure isolation.
- Shared-domain tests, Android unit tests, Lint, debug APK build and artifact upload passed for PR #25.

## Current review branch
- Adds an AURA-owned asynchronous MediaPlayer session for local/content URIs.
- Defines explicit playback states, prepare/play/pause/seek/completion/error/release lifecycle.
- Exposes only the player's own Android audio session ID and allows opt-in Equalizer attachment to that session.
- Uses an injectable player port for deterministic lifecycle tests.
- Rejects network URIs in this initial slice; network playback, DRM, background service and UI integration are not included.

## Pending
- Integrate the AudioTrack-specific route-change monitor into an owned AudioTrack PCM playback pipeline; MediaPlayer does not expose its internal AudioTrack, so this monitor is not falsely attached to it.
- Add Android public-API capability reporting for the active AURA-owned signal path.
- Parametric EQ, preamp and limiter execution with verified signal-format gating.
- Bluetooth/AUX/USB/HDMI route measurements on target hardware.
- System-wide DSP, ARC/eARC control, Atmos/DTS and passthrough claims.
- TV Box measurements and physical validation.

## Acceptance sequence
1. Pass shared-domain and Android unit tests.
2. Pass Android lint and debug APK build.
3. Attach effects only to AURA-owned playback session IDs.
4. Verify vendor failures degrade gracefully and release native resources.
5. Measure routes and audible output on actual hardware.
6. Publish only capabilities supported by recorded evidence.

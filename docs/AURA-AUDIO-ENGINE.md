# AURA AUDIO ENGINE — Engineering Baseline

Status: Android route inspector, opt-in Equalizer wrapper, lifecycle-bound AudioTrack route monitor, AURA-owned local MediaPlayer session and Android audio-focus controller are implemented in separate, testable layers. Physical TV Box validation remains pending.

## Scope
App-owned playback, route/capability inspection, app-session DSP, audio focus, output profiles and diagnostics.

## Signal boundaries
- App-session processing is not system-wide processing.
- A PCM DSP chain must not process an opaque encoded passthrough bitstream.
- Active route, channel count, sample rate, bit depth and signal format are reported only when exposed by the platform or measured.
- Atmos, DTS, spatial audio, ARC/eARC and passthrough are independent capabilities; one never implies another.
- User presets and device marketing labels are not evidence of an active negotiated format.
- Unknown capabilities remain unknown; unavailable capabilities include a reason.

## Implemented layers
- Platform-neutral route, signal-format, evidence, capability and processing-scope contracts and conservative DSP admission policy.
- Android AudioTrack route inspector with conservative Bluetooth, analog, USB, built-in, HDMI ARC/eARC mapping. Generic HDMI remains UNKNOWN.
- Opt-in Android Equalizer wrapper for an AURA-owned audio session, with band-range validation, explicit enablement, vendor-failure isolation and idempotent release.
- Lifecycle-bound route-change monitor for one AURA-owned AudioTrack, with initial snapshot, callback registration/unregistration, idempotent close and failure isolation.
- AURA-owned asynchronous MediaPlayer session for local/content URIs, with explicit prepare/play/pause/seek/completion/error/release lifecycle and opt-in Equalizer attachment to its audio session.
- Audio-focus controller with an injectable port, idempotent request/release, normalized focus events and exception isolation.
- Playback-session integration: focus is requested before playback; denial blocks start; transient loss pauses and conditionally resumes only interrupted playback; ducking applies 20% of the user's configured linear volume; permanent loss pauses and abandons focus; completion, error and close release focus.
- Android adapter uses AudioFocusRequest on API 26+ and the legacy AudioManager request API on API 23–25. Focus denial is explicit; no playback is started implicitly.
- Automated tests cover lifecycle and focus policy boundaries.

## Explicitly outside this slice
- Network playback, DRM, background service, MediaSession and TV remote integration.
- AudioTrack PCM playback pipeline; MediaPlayer does not expose its internal AudioTrack, so the AudioTrack route monitor is not attached to it.
- Product-level focus policy beyond this local session (for example, coordination across multiple AURA players and external media sessions).
- Parametric EQ, preamp and limiter execution with verified signal-format gating.
- System-wide DSP, ARC/eARC control, Atmos/DTS and passthrough claims.

## Pending validation
- Android public-API capability reporting for the active AURA-owned signal path.
- Bluetooth/AUX/USB/HDMI route measurements on target hardware.
- TV Box measurements and physical validation.

## Acceptance sequence
1. Pass shared-domain and Android unit tests.
2. Pass Android lint and debug APK build.
3. Attach effects only to AURA-owned playback session IDs.
4. Request focus before audible playback and handle denial explicitly.
5. Apply pause/resume/duck policy in the playback owner; explicit user pause must cancel pending automatic resume.
6. Verify vendor failures degrade gracefully and release native resources.
7. Measure routes and audible output on actual hardware.
8. Publish only capabilities supported by recorded evidence.

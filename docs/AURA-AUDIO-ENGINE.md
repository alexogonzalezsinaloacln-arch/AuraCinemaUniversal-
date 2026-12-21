# AURA AUDIO ENGINE — Engineering Baseline

Status: domain contracts and safety policy implemented; platform adapters and DSP execution pending.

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
- Platform-neutral route, signal-format, evidence, capability and processing-scope contracts.
- Validation for route metadata and capability evidence.
- Pure DSP admission policy rejecting disconnected routes, encoded/unknown formats, unsupported scopes and unconfirmed capabilities.
- JVM regression tests for these boundaries.

## Pending
- Android route/capability adapter and permission/error handling.
- Effect attachment and lifecycle-safe release for supported app audio sessions.
- Parametric/graphic EQ, preamp and limiter execution.
- Bluetooth/AUX/USB/HDMI route measurements on target hardware.
- System-wide DSP, ARC/eARC control, Atmos/DTS and passthrough claims.
- TV Box measurements and physical validation.

## Acceptance sequence
1. Verify domain tests and Android integration CI.
2. Implement Android capability and active-route adapters using public APIs only.
3. Add effect lifecycle and failure-isolation tests.
4. Measure each output route and format on actual supported hardware.
5. Publish only capabilities supported by recorded evidence.

# AURA AUDIO ENGINE — Engineering Baseline

Status: domain contracts and DSP admission policy merged; Android route inspector implemented in review; DSP execution and hardware validation pending.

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
- Android inspector for the route assigned to an AURA-owned AudioTrack.
- Conservative mapping of Bluetooth, analog, USB, built-in, HDMI ARC and HDMI eARC output types.
- Generic HDMI and unknown platform device types remain UNKNOWN; supported encodings are not mistaken for the active signal format.

## Pending
- Runtime integration with AURA-owned playback sessions and route-change lifecycle.
- Android capability and permission/error reporting beyond an AudioTrack's routed device.
- Effect attachment and lifecycle-safe release for supported app audio sessions.
- Parametric/graphic EQ, preamp and limiter execution.
- Bluetooth/AUX/USB/HDMI route measurements on target hardware.
- System-wide DSP, ARC/eARC control, Atmos/DTS and passthrough claims.
- TV Box measurements and physical validation.

## Acceptance sequence
1. Verify domain tests and Android integration CI.
2. Verify route inspector mapping tests and Android lint.
3. Integrate inspector only with AURA-owned playback tracks; do not enumerate connected outputs as active.
4. Implement effect lifecycle and failure-isolation tests.
5. Measure each output route and format on actual supported hardware.
6. Publish only capabilities supported by recorded evidence.

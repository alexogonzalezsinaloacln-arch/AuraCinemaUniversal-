package com.auracinema.universal.core.audio

enum class AudioRouteType { BLUETOOTH, ANALOG, USB_DAC, HDMI_ARC, HDMI_EARC, OPTICAL, COAXIAL, BUILT_IN, UNKNOWN }
enum class AudioSignalFormat { PCM, ENCODED_BITSTREAM, UNKNOWN }
enum class AudioEvidenceLevel { OS_REPORTED, VENDOR_DOCUMENTED, EXPERIMENTALLY_VERIFIED, UNKNOWN }
enum class AudioCapabilityStatus { SUPPORTED, UNAVAILABLE, UNKNOWN }
enum class AudioCapabilityKind { EQUALIZATION, APP_SESSION_DSP, SYSTEM_WIDE_DSP, LIMITER, ACTIVE_ROUTE_INFO, HDMI_ARC_CONTROL, HDMI_EARC_CONTROL, SPATIAL_AUDIO, ENCODED_PASSTHROUGH }
enum class AudioProcessingScope { APP_SESSION, SYSTEM_WIDE, ROUTE_LEVEL, NONE }

/** A sourced observation, never a user preference or marketing label. */
data class AudioCapability(
    val kind: AudioCapabilityKind,
    val status: AudioCapabilityStatus,
    val evidence: AudioEvidenceLevel,
    val source: String,
    val scope: AudioProcessingScope = AudioProcessingScope.NONE,
    val constraints: List<String> = emptyList(),
    val unavailableReason: String? = null
) {
    init {
        require(source.isNotBlank())
        require(constraints.none { it.isBlank() })
        require(unavailableReason == null || unavailableReason.isNotBlank())
        require(status != AudioCapabilityStatus.UNAVAILABLE || unavailableReason != null)
        require(status != AudioCapabilityStatus.SUPPORTED || evidence != AudioEvidenceLevel.UNKNOWN)
        require(kind != AudioCapabilityKind.APP_SESSION_DSP || scope == AudioProcessingScope.APP_SESSION)
        require(kind != AudioCapabilityKind.SYSTEM_WIDE_DSP || scope == AudioProcessingScope.SYSTEM_WIDE)
    }
}

data class AudioRouteSnapshot(
    val routeId: String,
    val type: AudioRouteType,
    val connected: Boolean,
    val channelCount: Int? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val signalFormat: AudioSignalFormat = AudioSignalFormat.UNKNOWN,
    val evidence: AudioEvidenceLevel = AudioEvidenceLevel.UNKNOWN
) {
    init {
        require(routeId.isNotBlank())
        require(channelCount == null || channelCount in 1..32)
        require(sampleRateHz == null || sampleRateHz in 8_000..768_000)
        require(bitDepth == null || bitDepth in 8..64)
    }
}

data class AudioDspRequest(val scope: AudioProcessingScope, val requiresPcm: Boolean = true) {
    init { require(scope != AudioProcessingScope.NONE) }
}
data class AudioDspDecision(val allowed: Boolean, val reason: String) {
    init { require(reason.isNotBlank()) }
}

/** Admission policy only; it does not attach effects or modify system audio. */
object AudioDspPolicy {
    fun evaluate(route: AudioRouteSnapshot, request: AudioDspRequest, capabilities: List<AudioCapability>): AudioDspDecision {
        if (!route.connected) return denied("The output route is not connected.")
        if (request.requiresPcm && route.signalFormat != AudioSignalFormat.PCM) {
            return denied("DSP requires confirmed PCM; encoded or unknown formats are not processed.")
        }
        val expectedKind = when (request.scope) {
            AudioProcessingScope.APP_SESSION -> AudioCapabilityKind.APP_SESSION_DSP
            AudioProcessingScope.SYSTEM_WIDE -> AudioCapabilityKind.SYSTEM_WIDE_DSP
            AudioProcessingScope.ROUTE_LEVEL -> return denied("Route-level DSP requires a dedicated verified adapter.")
            AudioProcessingScope.NONE -> return denied("No processing scope was requested.")
        }
        val capability = capabilities.firstOrNull { it.kind == expectedKind }
            ?: return denied("The requested processing capability has not been reported.")
        if (capability.status != AudioCapabilityStatus.SUPPORTED) {
            return denied(capability.unavailableReason ?: "The requested processing capability is not confirmed.")
        }
        if (capability.evidence == AudioEvidenceLevel.UNKNOWN) return denied("Capability evidence is unknown.")
        if (capability.scope != request.scope) return denied("The reported processing scope does not match the request.")
        return AudioDspDecision(true, "DSP is permitted only within the reported ${request.scope} scope.")
    }
    private fun denied(reason: String) = AudioDspDecision(false, reason)
}

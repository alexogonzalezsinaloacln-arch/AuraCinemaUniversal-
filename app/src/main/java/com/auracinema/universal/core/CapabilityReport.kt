package com.auracinema.universal.core

/**
 * Platform-neutral capability identifiers shared by clients and adapters.
 * Unknown or unverified capabilities must be reported as unavailable.
 */
enum class CapabilityId {
    APP_DISCOVERY,
    APP_LAUNCH,
    MEDIA_SESSION_METADATA,
    AUDIO_EFFECTS,
    AUDIO_ROUTE_INFORMATION,
    HDMI_ARC_CONTROL,
    SPATIAL_AUDIO,
    AMBIENT_SCREENSAVER,
    VOICE_ASSISTANT,
    SMART_LIGHTING
}

enum class CapabilityEvidence {
    OS_REPORTED,
    VENDOR_DOCUMENTED,
    EXPERIMENTALLY_VERIFIED,
    UNKNOWN
}

/**
 * A factual capability report. It describes what an adapter can prove on
 * this device and OS; it is not a request to enable or emulate the feature.
 */
data class CapabilityReport(
    val id: CapabilityId,
    val available: Boolean,
    val evidence: CapabilityEvidence,
    val source: String,
    val constraints: List<String> = emptyList(),
    val reasonUnavailable: String? = null
) {
    init {
        require(source.isNotBlank()) { "A capability report must identify its source." }
        require(!available || evidence != CapabilityEvidence.UNKNOWN) {
            "Unknown capabilities cannot be advertised as available."
        }
        require(available || !reasonUnavailable.isNullOrBlank()) {
            "Unavailable capabilities must explain why they are unavailable."
        }
        require(available || evidence != CapabilityEvidence.UNKNOWN || !constraints.isNotEmpty()) {
            "Unknown capabilities cannot advertise supported constraints."
        }
    }
}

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
 *
 * Text and constraint limits keep reports bounded before they enter CORE.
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
        require(source.isNotBlank() && source.length <= MAX_SOURCE_LENGTH) {
            "A capability report must identify a bounded source."
        }
        require(constraints.size <= MAX_CONSTRAINTS) {
            "A capability report cannot contain too many constraints."
        }
        require(constraints.all { it.isNotBlank() && it.length <= MAX_CONSTRAINT_LENGTH }) {
            "Capability constraints must be non-blank and bounded."
        }
        require(reasonUnavailable == null || reasonUnavailable.length <= MAX_REASON_LENGTH) {
            "The unavailability reason is too long."
        }
        require(!available || evidence != CapabilityEvidence.UNKNOWN) {
            "Unknown capabilities cannot be advertised as available."
        }
        require(available || !reasonUnavailable.isNullOrBlank()) {
            "Unavailable capabilities must explain why they are unavailable."
        }
        require(available || evidence != CapabilityEvidence.UNKNOWN || constraints.isEmpty()) {
            "Unknown capabilities cannot advertise supported constraints."
        }
    }

    companion object {
        const val MAX_SOURCE_LENGTH = 256
        const val MAX_CONSTRAINTS = 32
        const val MAX_CONSTRAINT_LENGTH = 256
        const val MAX_REASON_LENGTH = 512
    }
}

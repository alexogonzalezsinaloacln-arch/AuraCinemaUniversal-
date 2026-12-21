package com.auracinema.universal.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class CapabilityReportTest {
    @Test
    fun unavailableCapabilityMustExplainWhy() {
        assertThrows(IllegalArgumentException::class.java) {
            CapabilityReport(
                id = CapabilityId.HDMI_ARC_CONTROL,
                available = false,
                evidence = CapabilityEvidence.UNKNOWN,
                source = "Android adapter"
            )
        }
    }

    @Test
    fun verifiedCapabilityRetainsEvidenceAndConstraints() {
        val report = CapabilityReport(
            id = CapabilityId.AUDIO_EFFECTS,
            available = true,
            evidence = CapabilityEvidence.EXPERIMENTALLY_VERIFIED,
            source = "Audio-effects adapter test",
            constraints = listOf("App audio session only")
        )

        assertEquals(CapabilityEvidence.EXPERIMENTALLY_VERIFIED, report.evidence)
        assertEquals(listOf("App audio session only"), report.constraints)
    }

    @Test
    fun unknownEvidenceCannotBeAdvertisedAsAvailable() {
        assertThrows(IllegalArgumentException::class.java) {
            CapabilityReport(
                id = CapabilityId.SPATIAL_AUDIO,
                available = true,
                evidence = CapabilityEvidence.UNKNOWN,
                source = "Capability negotiation"
            )
        }
    }

    @Test
    fun unknownCapabilityIsNotAdvertisedAsAvailable() {
        val report = CapabilityReport(
            id = CapabilityId.SPATIAL_AUDIO,
            available = false,
            evidence = CapabilityEvidence.UNKNOWN,
            source = "Capability negotiation",
            reasonUnavailable = "The platform does not expose a verifiable spatial-audio API."
        )

        assertFalse(report.available)
    }
}

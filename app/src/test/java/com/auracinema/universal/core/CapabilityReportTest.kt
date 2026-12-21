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

    @Test
    fun sourceLengthAcceptsMaximumAndRejectsOverflow() {
        val accepted = validReport(source = "s".repeat(CapabilityReport.MAX_SOURCE_LENGTH))
        assertEquals(CapabilityReport.MAX_SOURCE_LENGTH, accepted.source.length)

        assertThrows(IllegalArgumentException::class.java) {
            validReport(source = "s".repeat(CapabilityReport.MAX_SOURCE_LENGTH + 1))
        }
    }

    @Test
    fun sourceMustNotBeBlank() {
        assertThrows(IllegalArgumentException::class.java) {
            validReport(source = "   ")
        }
    }

    @Test
    fun constraintCountAcceptsMaximumAndRejectsOverflow() {
        validReport(
            constraints = List(CapabilityReport.MAX_CONSTRAINTS) { "constraint-$it" }
        )

        assertThrows(IllegalArgumentException::class.java) {
            validReport(
                constraints = List(CapabilityReport.MAX_CONSTRAINTS + 1) { "constraint-$it" }
            )
        }
    }

    @Test
    fun constraintLengthAcceptsMaximumAndRejectsOverflow() {
        val accepted = validReport(
            constraints = listOf("c".repeat(CapabilityReport.MAX_CONSTRAINT_LENGTH))
        )
        assertEquals(
            CapabilityReport.MAX_CONSTRAINT_LENGTH,
            accepted.constraints.single().length
        )

        assertThrows(IllegalArgumentException::class.java) {
            validReport(
                constraints = listOf("c".repeat(CapabilityReport.MAX_CONSTRAINT_LENGTH + 1))
            )
        }
    }

    @Test
    fun constraintsMustNotBeBlank() {
        assertThrows(IllegalArgumentException::class.java) {
            validReport(constraints = listOf("  "))
        }
    }

    @Test
    fun unavailableReasonLengthAcceptsMaximumAndRejectsOverflow() {
        val accepted = unavailableReport(
            reason = "r".repeat(CapabilityReport.MAX_REASON_LENGTH)
        )
        assertEquals(
            CapabilityReport.MAX_REASON_LENGTH,
            accepted.reasonUnavailable?.length
        )

        assertThrows(IllegalArgumentException::class.java) {
            unavailableReport(
                reason = "r".repeat(CapabilityReport.MAX_REASON_LENGTH + 1)
            )
        }
    }

    private fun validReport(
        source: String = "test source",
        constraints: List<String> = emptyList()
    ) = CapabilityReport(
        id = CapabilityId.AUDIO_EFFECTS,
        available = true,
        evidence = CapabilityEvidence.EXPERIMENTALLY_VERIFIED,
        source = source,
        constraints = constraints
    )

    private fun unavailableReport(reason: String) = CapabilityReport(
        id = CapabilityId.AUDIO_EFFECTS,
        available = false,
        evidence = CapabilityEvidence.UNKNOWN,
        source = "test source",
        reasonUnavailable = reason
    )
}

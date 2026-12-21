package com.auracinema.universal.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CapabilityRegistryTest {
    @Test fun snapshotsDoNotExposeMutableConstraintLists() {
        val registry = CapabilityRegistry()
        val constraints = mutableListOf(
            "Android API support required",
            "Device audio session must be available"
        )
        val expected = constraints.toList()
        val report = CapabilityReport(
            id = CapabilityId.AUDIO_EFFECTS,
            available = true,
            evidence = CapabilityEvidence.OS_REPORTED,
            source = "test adapter",
            constraints = constraints
        )

        registry.update(report)
        constraints += "mutated after update"

        val returned = registry.get(CapabilityId.AUDIO_EFFECTS)!!
        assertEquals(expected, returned.constraints)
        assertThrows(UnsupportedOperationException::class.java) {
            (returned.constraints as MutableList<String>).add("mutated returned value")
        }

        val snapshot = registry.snapshot()
        assertEquals(expected, snapshot.single().constraints)
        assertThrows(UnsupportedOperationException::class.java) {
            (snapshot.single().constraints as MutableList<String>).add("mutated snapshot value")
        }
        assertThrows(UnsupportedOperationException::class.java) {
            (snapshot as MutableList<CapabilityReport>).clear()
        }
        assertEquals(expected, registry.get(CapabilityId.AUDIO_EFFECTS)!!.constraints)
    }

    @Test fun newerReportReplacesPreviousReportForSameCapability() {
        val registry = CapabilityRegistry()
        registry.update(CapabilityReport(
            CapabilityId.APP_LAUNCH, true, CapabilityEvidence.OS_REPORTED, "adapter"
        ))
        registry.update(CapabilityReport(
            CapabilityId.APP_LAUNCH, false, CapabilityEvidence.UNKNOWN, "adapter",
            reasonUnavailable = "Not verified on this device"
        ))

        val report = registry.get(CapabilityId.APP_LAUNCH)!!
        assertEquals(false, report.available)
        assertEquals("Not verified on this device", report.reasonUnavailable)
    }
}

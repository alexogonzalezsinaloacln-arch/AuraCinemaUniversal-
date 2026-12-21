package com.auracinema.universal.core.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class AudioCapabilitiesTest {
    private val route = AudioRouteSnapshot(
        "route-1", AudioRouteType.BLUETOOTH, true, 2, 48_000, 16,
        AudioSignalFormat.PCM, AudioEvidenceLevel.OS_REPORTED
    )
    private fun capability(
        kind: AudioCapabilityKind = AudioCapabilityKind.APP_SESSION_DSP,
        scope: AudioProcessingScope = AudioProcessingScope.APP_SESSION,
        status: AudioCapabilityStatus = AudioCapabilityStatus.SUPPORTED,
        evidence: AudioEvidenceLevel = AudioEvidenceLevel.OS_REPORTED
    ) = AudioCapability(
        kind, status, evidence, "Android public audio API", scope,
        unavailableReason = if (status == AudioCapabilityStatus.UNAVAILABLE) "API unavailable" else null
    )

    @Test fun permitsConfirmedPcmDspWithinDeclaredScope() {
        assertTrue(AudioDspPolicy.evaluate(route, AudioDspRequest(AudioProcessingScope.APP_SESSION), listOf(capability())).allowed)
    }
    @Test fun rejectsEncodedAndUnknownSignalsForPcmDsp() {
        listOf(AudioSignalFormat.ENCODED_BITSTREAM, AudioSignalFormat.UNKNOWN).forEach { format ->
            assertFalse(AudioDspPolicy.evaluate(route.copy(signalFormat = format),
                AudioDspRequest(AudioProcessingScope.APP_SESSION), listOf(capability())).allowed)
        }
    }
    @Test fun appSessionCapabilityCannotClaimSystemWideProcessing() {
        assertFalse(AudioDspPolicy.evaluate(route, AudioDspRequest(AudioProcessingScope.SYSTEM_WIDE), listOf(capability())).allowed)
    }
    @Test fun rejectsDisconnectedRoutesAndMissingCapabilities() {
        assertFalse(AudioDspPolicy.evaluate(route.copy(connected = false),
            AudioDspRequest(AudioProcessingScope.APP_SESSION), listOf(capability())).allowed)
        assertFalse(AudioDspPolicy.evaluate(route, AudioDspRequest(AudioProcessingScope.APP_SESSION), emptyList()).allowed)
    }
    @Test fun rejectsUnavailableCapability() {
        assertFalse(AudioDspPolicy.evaluate(route, AudioDspRequest(AudioProcessingScope.APP_SESSION),
            listOf(capability(status = AudioCapabilityStatus.UNAVAILABLE))).allowed)
    }
    @Test fun unknownEvidenceCannotEstablishSupport() {
        assertThrows(IllegalArgumentException::class.java) { capability(evidence = AudioEvidenceLevel.UNKNOWN) }
    }
    @Test fun validatesRouteMetadataAndUnavailableReasons() {
        assertThrows(IllegalArgumentException::class.java) { route.copy(channelCount = 0) }
        assertThrows(IllegalArgumentException::class.java) { route.copy(sampleRateHz = 1_000) }
        assertThrows(IllegalArgumentException::class.java) {
            AudioCapability(AudioCapabilityKind.LIMITER, AudioCapabilityStatus.UNAVAILABLE,
                AudioEvidenceLevel.OS_REPORTED, "Audio API")
        }
    }
    @Test fun routeLevelDspIsNotInferredFromAppSessionSupport() {
        assertFalse(AudioDspPolicy.evaluate(route, AudioDspRequest(AudioProcessingScope.ROUTE_LEVEL),
            listOf(capability())).allowed)
    }
}

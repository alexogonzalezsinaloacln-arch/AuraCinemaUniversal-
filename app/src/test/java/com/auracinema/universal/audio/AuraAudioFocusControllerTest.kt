package com.auracinema.universal.audio

import org.junit.Assert.*
import org.junit.Test

class AuraAudioFocusControllerTest {
    private class FakeFocusPort : AuraAudioFocusPort {
        var grant = true
        var requestCalls = 0
        var abandonCalls = 0
        var callback: ((AuraAudioFocusChange) -> Unit)? = null
        var throwOnRequest = false
        var callbackDuringRequest: AuraAudioFocusChange? = null
        var throwOnAbandon = false

        override fun request(onChange: (AuraAudioFocusChange) -> Unit): Boolean {
            requestCalls++
            if (throwOnRequest) error("request failure")
            callback = onChange
            callbackDuringRequest?.let(onChange)
            return grant
        }

        override fun abandon() {
            abandonCalls++
            if (throwOnAbandon) error("abandon failure")
        }
    }

    @Test fun grantedRequestIsIdempotentAndAbandonedOnce() {
        val port = FakeFocusPort()
        val controller = AuraAudioFocusController(port)
        assertTrue(controller.request())
        assertTrue(controller.request())
        assertTrue(controller.hasFocusRequest())
        assertEquals(1, port.requestCalls)
        controller.close()
        controller.close()
        assertEquals(1, port.abandonCalls)
        assertFalse(controller.hasFocusRequest())
        assertFalse(controller.request())
    }

    @Test fun deniedRequestCanBeRetried() {
        val port = FakeFocusPort().apply { grant = false }
        val controller = AuraAudioFocusController(port)
        assertFalse(controller.request())
        assertFalse(controller.hasFocusRequest())
        port.grant = true
        assertTrue(controller.request())
        assertEquals(2, port.requestCalls)
        controller.close()
        assertEquals(1, port.abandonCalls)
    }

    @Test fun forwardsFocusChangesOnlyWhileRequestIsOwned() {
        val port = FakeFocusPort()
        val changes = mutableListOf<AuraAudioFocusChange>()
        val controller = AuraAudioFocusController(port, changes::add)
        assertTrue(controller.request())
        port.callback!!(AuraAudioFocusChange.LOSS_TRANSIENT)
        assertEquals(listOf(AuraAudioFocusChange.LOSS_TRANSIENT), changes)
        controller.close()
        port.callback!!(AuraAudioFocusChange.GAIN)
        assertEquals(listOf(AuraAudioFocusChange.LOSS_TRANSIENT), changes)
    }

    @Test fun requestFailureIsContainedAndCanBeRetried() {
        val port = FakeFocusPort().apply { throwOnRequest = true }
        val controller = AuraAudioFocusController(port)
        assertFalse(controller.request())
        assertFalse(controller.hasFocusRequest())
        port.throwOnRequest = false
        assertTrue(controller.request())
        controller.close()
    }

    @Test fun abandonFailureDoesNotBreakIdempotentClose() {
        val port = FakeFocusPort().apply { throwOnAbandon = true }
        val controller = AuraAudioFocusController(port)
        assertTrue(controller.request())
        controller.close()
        controller.close()
        assertEquals(1, port.abandonCalls)
    }

    @Test fun synchronousFocusCallbackIsDeliveredOnlyAfterGrant() {
        val port = FakeFocusPort().apply {
            callbackDuringRequest = AuraAudioFocusChange.GAIN
        }
        val changes = mutableListOf<AuraAudioFocusChange>()
        val controller = AuraAudioFocusController(port, changes::add)
        assertTrue(controller.request())
        assertEquals(listOf(AuraAudioFocusChange.GAIN), changes)
        controller.close()
    }

    @Test fun synchronousCallbackFromDeniedRequestIsDiscarded() {
        val port = FakeFocusPort().apply {
            grant = false
            callbackDuringRequest = AuraAudioFocusChange.GAIN
        }
        val changes = mutableListOf<AuraAudioFocusChange>()
        val controller = AuraAudioFocusController(port, changes::add)
        assertFalse(controller.request())
        assertTrue(changes.isEmpty())
        controller.close()
    }

    @Test fun consumerFailureDoesNotEscapeFocusCallback() {
        val port = FakeFocusPort()
        val controller = AuraAudioFocusController(port) { error("consumer failure") }
        assertTrue(controller.request())
        port.callback!!(AuraAudioFocusChange.LOSS)
        controller.close()
    }
}

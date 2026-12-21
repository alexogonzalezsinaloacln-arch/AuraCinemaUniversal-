package com.auracinema.universal.core.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuraEventBusTest {
    @Test fun subscriptionReceivesEventsUntilClosed() {
        val bus = AuraEventBus()
        var received = 0
        val subscription = bus.subscribe { received++ }
        bus.publish(AuraEventBus.Event("core.ready"))
        subscription.close()
        bus.publish(AuraEventBus.Event("core.ready"))
        assertEquals(1, received)
        assertEquals(0, bus.subscriberCount)
    }

    @Test fun duplicateListenerSubscriptionsCloseIndependently() {
        val bus = AuraEventBus()
        var received = 0
        val listener = AuraEventBus.Listener { received++ }
        val first = bus.subscribe(listener)
        val second = bus.subscribe(listener)

        first.close()
        bus.publish(AuraEventBus.Event("core.ready"))

        assertEquals(1, received)
        assertEquals(1, bus.subscriberCount)

        second.close()
        assertEquals(0, bus.subscriberCount)
    }

    @Test fun failingSubscriberDoesNotBlockOtherSubscribers() {
        val bus = AuraEventBus()
        var healthySubscriberCalls = 0
        bus.subscribe { error("subscriber failure") }
        bus.subscribe { healthySubscriberCalls++ }
        bus.publish(AuraEventBus.Event("module.started"))
        assertEquals(1, healthySubscriberCalls)
    }

    @Test fun eventRejectsBlankNamesAndInvalidVersions() {
        val blankName = runCatching { AuraEventBus.Event(" ") }.exceptionOrNull()
        val invalidVersion = runCatching { AuraEventBus.Event("core.ready", version = 0) }.exceptionOrNull()
        assertTrue(blankName is IllegalArgumentException)
        assertTrue(invalidVersion is IllegalArgumentException)
    }

    @Test fun eventRejectsOversizedNamesAndPayloads() {
        val longName = runCatching {
            AuraEventBus.Event("x".repeat(AuraEventBus.Event.MAX_EVENT_NAME_LENGTH + 1))
        }.exceptionOrNull()
        val tooManyEntries = runCatching {
            AuraEventBus.Event("core.ready", payload = (0 until 33).associate { "k$it" to "v" })
        }.exceptionOrNull()
        val longValue = runCatching {
            AuraEventBus.Event("core.ready", payload = mapOf("data" to "x".repeat(1_025)))
        }.exceptionOrNull()

        assertTrue(longName is IllegalArgumentException)
        assertTrue(tooManyEntries is IllegalArgumentException)
        assertTrue(longValue is IllegalArgumentException)
    }

    @Test fun eventPayloadIsDefensivelyCopiedAndReadOnly() {
        val source = mutableMapOf("state" to "ready")
        val event = AuraEventBus.Event("core.ready", payload = source)
        source["state"] = "changed"

        assertEquals("ready", event.payload["state"])
        val mutation = runCatching {
            (event.payload as MutableMap<String, String>)["state"] = "tampered"
        }.exceptionOrNull()
        assertTrue(mutation is UnsupportedOperationException)
        assertEquals("ready", event.payload["state"])
    }
}

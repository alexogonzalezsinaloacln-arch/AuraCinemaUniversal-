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
}

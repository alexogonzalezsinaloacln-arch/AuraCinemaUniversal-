package com.auracinema.universal.core.events

import org.junit.Assert.assertEquals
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
        assertEquals(IllegalArgumentException::class, blankName?.javaClass)
        assertEquals(IllegalArgumentException::class, invalidVersion?.javaClass)
    }
}

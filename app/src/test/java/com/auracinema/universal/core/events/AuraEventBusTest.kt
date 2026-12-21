package com.auracinema.universal.core.events

import org.junit.Assert.assertEquals
import org.junit.Test

class AuraEventBusTest {
    @Test fun subscriptionReceivesEventsAndCanBeReleased() {
        val bus = AuraEventBus()
        var received = 0
        val subscription = bus.subscribe { received++ }
        bus.publish(AuraEventBus.Event("media.playback.started"))
        subscription.close()
        bus.publish(AuraEventBus.Event("media.playback.paused"))
        assertEquals(1, received)
        assertEquals(0, bus.subscriberCount)
    }

    @Test fun brokenListenerDoesNotBlockOtherListeners() {
        val bus = AuraEventBus()
        var received = 0
        bus.subscribe { error("optional listener failure") }
        bus.subscribe { received++ }
        bus.publish(AuraEventBus.Event("core.ready"))
        assertEquals(1, received)
    }
}

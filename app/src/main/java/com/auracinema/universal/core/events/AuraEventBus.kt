package com.auracinema.universal.core.events

import java.util.concurrent.CopyOnWriteArrayList

/** Small in-process event bus. Subscribers must close their subscription when inactive. */
class AuraEventBus {
    data class Event(
        val name: String,
        val version: Int = 1,
        val payload: Map<String, String> = emptyMap()
    ) {
        init {
            require(name.isNotBlank())
            require(version > 0)
        }
    }

    fun interface Listener {
        fun onEvent(event: Event)
    }

    class Subscription internal constructor(private val dispose: () -> Unit) : AutoCloseable {
        override fun close() = dispose()
    }

    // A distinct wrapper gives every subscribe() call its own identity, even when
    // the same Listener instance is registered more than once.
    private class Subscriber(val listener: Listener)

    private val listeners = CopyOnWriteArrayList<Subscriber>()

    fun subscribe(listener: Listener): Subscription {
        val subscriber = Subscriber(listener)
        listeners.add(subscriber)
        return Subscription { listeners.remove(subscriber) }
    }

    fun publish(event: Event) {
        listeners.forEach { subscriber ->
            try {
                subscriber.listener.onEvent(event)
            } catch (_: RuntimeException) {
                // A faulty optional subscriber must not break other modules.
            }
        }
    }

    val subscriberCount: Int
        get() = listeners.size
}

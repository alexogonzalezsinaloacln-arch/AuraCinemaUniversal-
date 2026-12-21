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

    private val listeners = CopyOnWriteArrayList<Listener>()

    fun subscribe(listener: Listener): Subscription {
        listeners.add(listener)
        return Subscription { listeners.remove(listener) }
    }

    fun publish(event: Event) {
        listeners.forEach { listener ->
            try {
                listener.onEvent(event)
            } catch (_: RuntimeException) {
                // A faulty optional subscriber must not break other modules.
            }
        }
    }

    val subscriberCount: Int
        get() = listeners.size
}

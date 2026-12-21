package com.auracinema.universal.core.events

import java.util.Collections
import java.util.LinkedHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** Small in-process event bus. Subscribers must close their subscription when inactive. */
class AuraEventBus {
    class Event(
        name: String,
        version: Int = 1,
        payload: Map<String, String> = emptyMap()
    ) {
        val name: String = name
        val version: Int = version
        val payload: Map<String, String>

        init {
            require(name.isNotBlank()) { "Event name must not be blank." }
            require(name.length <= MAX_EVENT_NAME_LENGTH) { "Event name is too long." }
            require(version > 0) { "Event version must be positive." }
            require(payload.size <= MAX_PAYLOAD_ENTRIES) { "Event payload has too many entries." }

            var payloadCharacters = 0
            payload.forEach { (key, value) ->
                require(key.isNotBlank()) { "Event payload keys must not be blank." }
                require(key.length <= MAX_PAYLOAD_KEY_LENGTH) { "Event payload key is too long." }
                require(value.length <= MAX_PAYLOAD_VALUE_LENGTH) { "Event payload value is too long." }
                payloadCharacters += key.length + value.length
                require(payloadCharacters <= MAX_PAYLOAD_CHARACTERS) {
                    "Event payload exceeds the total character limit."
                }
            }
            this.payload = Collections.unmodifiableMap(LinkedHashMap(payload))
        }

        companion object {
            const val MAX_EVENT_NAME_LENGTH = 128
            const val MAX_PAYLOAD_ENTRIES = 32
            const val MAX_PAYLOAD_KEY_LENGTH = 64
            const val MAX_PAYLOAD_VALUE_LENGTH = 1_024
            const val MAX_PAYLOAD_CHARACTERS = 8_192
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

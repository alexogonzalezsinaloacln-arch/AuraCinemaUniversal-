package com.auracinema.universal.core

import java.util.ArrayDeque

/**
 * Bounded, in-memory diagnostics for CORE and feature modules.
 *
 * Callers must provide operational messages only; never include user content,
 * credentials, notification text, media titles, or other personal data.
 * Events are not persisted and no background polling is performed.
 */
class AuraDiagnostics(
    private val capacity: Int = DEFAULT_CAPACITY,
    private val clock: () -> Long = System::currentTimeMillis
) {
    init {
        require(capacity > 0) { "Diagnostic capacity must be positive." }
    }

    enum class Severity { INFO, WARNING, ERROR }

    data class Event(
        val timestampMillis: Long,
        val severity: Severity,
        val component: String,
        val message: String
    )

    private val events = ArrayDeque<Event>()

    @Synchronized
    fun record(severity: Severity, component: String, message: String): Event {
        require(component.matches(COMPONENT_PATTERN)) { "Invalid diagnostic component." }
        require(message.isNotBlank()) { "Diagnostic message must not be blank." }

        val event = Event(
            timestampMillis = clock(),
            severity = severity,
            component = component,
            message = message.take(MAX_MESSAGE_LENGTH)
        )
        if (events.size == capacity) events.removeFirst()
        events.addLast(event)
        return event
    }

    @Synchronized
    fun snapshot(): List<Event> = events.toList()

    @Synchronized
    fun clear() {
        events.clear()
    }

    @Synchronized
    fun size(): Int = events.size

    companion object {
        const val DEFAULT_CAPACITY = 100
        const val MAX_MESSAGE_LENGTH = 500
        private val COMPONENT_PATTERN = Regex("[a-z][a-z0-9_.-]{0,63}")
    }
}

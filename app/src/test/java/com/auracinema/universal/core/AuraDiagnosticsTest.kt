package com.auracinema.universal.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AuraDiagnosticsTest {
    @Test fun historyIsBoundedAndDropsOldestEvent() {
        var now = 10L
        val diagnostics = AuraDiagnostics(capacity = 2) { now++ }

        diagnostics.record(AuraDiagnostics.Severity.INFO, "core", "started")
        diagnostics.record(AuraDiagnostics.Severity.WARNING, "audio.engine", "route changed")
        diagnostics.record(AuraDiagnostics.Severity.ERROR, "home", "module failed")

        val events = diagnostics.snapshot()
        assertEquals(2, events.size)
        assertEquals("audio.engine", events[0].component)
        assertEquals("home", events[1].component)
        assertEquals(12L, events[1].timestampMillis)
    }

    @Test fun messagesAreTruncatedAndInputsValidated() {
        val diagnostics = AuraDiagnostics()
        val event = diagnostics.record(
            AuraDiagnostics.Severity.ERROR,
            "core",
            "x".repeat(AuraDiagnostics.MAX_MESSAGE_LENGTH + 20)
        )

        assertEquals(AuraDiagnostics.MAX_MESSAGE_LENGTH, event.message.length)
        assertThrows(IllegalArgumentException::class.java) {
            diagnostics.record(AuraDiagnostics.Severity.INFO, "Invalid Component", "message")
        }
        assertThrows(IllegalArgumentException::class.java) {
            diagnostics.record(AuraDiagnostics.Severity.INFO, "core", " ")
        }
    }

    @Test fun clearRemovesAllInMemoryEvents() {
        val diagnostics = AuraDiagnostics()
        diagnostics.record(AuraDiagnostics.Severity.INFO, "core", "ready")
        diagnostics.clear()
        assertEquals(0, diagnostics.size())
        assertEquals(emptyList<AuraDiagnostics.Event>(), diagnostics.snapshot())
    }
}

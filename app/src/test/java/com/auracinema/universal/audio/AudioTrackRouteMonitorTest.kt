package com.auracinema.universal.audio

import com.auracinema.universal.core.audio.AudioEvidenceLevel
import com.auracinema.universal.core.audio.AudioRouteSnapshot
import com.auracinema.universal.core.audio.AudioRouteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTrackRouteMonitorTest {
    private class FakeSource : AudioRouteObservationSource {
        var current: AudioRouteSnapshot? = route("initial")
        var listener: (() -> Unit)? = null
        var addCalls = 0
        var removeCalls = 0
        var failAdd = false
        var failSnapshot = false
        override fun snapshot(): AudioRouteSnapshot? {
            if (failSnapshot) error("snapshot failed")
            return current
        }
        override fun addListener(listener: () -> Unit) {
            addCalls++
            if (failAdd) error("registration failed")
            this.listener = listener
        }
        override fun removeListener() {
            removeCalls++
            listener = null
        }
        fun emit() { listener?.invoke() }
    }

    @Test fun startPublishesInitialSnapshotAndRegistersOnlyOnce() {
        val source = FakeSource()
        val received = mutableListOf<AudioRouteSnapshot?>()
        val monitor = AudioTrackRouteMonitor(source) { received.add(it) }
        assertTrue(monitor.start())
        assertTrue(monitor.start())
        assertEquals(1, source.addCalls)
        assertEquals(listOf(route("initial")), received)
        monitor.close()
    }

    @Test fun routeChangesPublishFreshSnapshot() {
        val source = FakeSource()
        val received = mutableListOf<AudioRouteSnapshot?>()
        val monitor = AudioTrackRouteMonitor(source) { received.add(it) }
        assertTrue(monitor.start())
        source.current = route("bluetooth", AudioRouteType.BLUETOOTH)
        source.emit()
        assertEquals(listOf(route("initial"), route("bluetooth", AudioRouteType.BLUETOOTH)), received)
        monitor.close()
    }

    @Test fun closeUnregistersOnceAndPreventsFurtherCallbacks() {
        val source = FakeSource()
        val received = mutableListOf<AudioRouteSnapshot?>()
        val monitor = AudioTrackRouteMonitor(source) { received.add(it) }
        assertTrue(monitor.start())
        monitor.close()
        monitor.close()
        source.emit()
        assertEquals(1, source.removeCalls)
        assertEquals(1, received.size)
        assertFalse(monitor.start())
    }

    @Test fun failedRegistrationIsReportedAndCleanedUp() {
        val source = FakeSource().apply { failAdd = true }
        val received = mutableListOf<AudioRouteSnapshot?>()
        val monitor = AudioTrackRouteMonitor(source) { received.add(it) }
        assertFalse(monitor.start())
        assertEquals(1, source.removeCalls)
        assertTrue(received.isEmpty())
    }

    @Test fun missingRouteIsPublishedAsNull() {
        val source = FakeSource().apply { current = null }
        val received = mutableListOf<AudioRouteSnapshot?>()
        val monitor = AudioTrackRouteMonitor(source) { received.add(it) }
        assertTrue(monitor.start())
        assertEquals(1, received.size)
        assertNull(received.single())
        monitor.close()
    }

    @Test fun snapshotFailurePublishesUnknownRouteWithoutStoppingMonitor() {
        val source = FakeSource().apply { failSnapshot = true }
        val received = mutableListOf<AudioRouteSnapshot?>()
        val monitor = AudioTrackRouteMonitor(source) { received.add(it) }
        assertTrue(monitor.start())
        assertEquals(listOf(null), received)
        source.failSnapshot = false
        source.current = route("after-recovery", AudioRouteType.BLUETOOTH)
        source.emit()
        assertEquals(route("after-recovery", AudioRouteType.BLUETOOTH), received.last())
        monitor.close()
    }

    @Test fun consumerFailureDoesNotBreakSubsequentRouteUpdates() {
        val source = FakeSource()
        var deliveries = 0
        val monitor = AudioTrackRouteMonitor(source) {
            deliveries++
            if (deliveries == 1) error("consumer failure")
        }
        assertTrue(monitor.start())
        source.current = route("after-consumer-error", AudioRouteType.BLUETOOTH)
        source.emit()
        assertEquals(2, deliveries)
        monitor.close()
    }

    private companion object {
        fun route(id: String, type: AudioRouteType = AudioRouteType.ANALOG) =
            AudioRouteSnapshot(
                routeId = id,
                type = type,
                connected = true,
                evidence = AudioEvidenceLevel.OS_REPORTED
            )
    }
}

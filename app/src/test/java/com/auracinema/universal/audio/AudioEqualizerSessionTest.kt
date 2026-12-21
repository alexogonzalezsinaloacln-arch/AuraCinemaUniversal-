package com.auracinema.universal.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEqualizerSessionTest {
    private class FakePort(
        override val bandCount: Int = 5,
        override val bandLevelRangeMillibels: IntRange = -1_500..1_500
    ) : AudioEqualizerPort {
        val levels = mutableMapOf<Int, Int>()
        var enabled: Boolean? = null
        var releases = 0
        override fun setBandLevel(band: Int, levelMillibels: Int) {
            levels[band] = levelMillibels
        }
        override fun setEnabled(enabled: Boolean): Boolean {
            this.enabled = enabled
            return true
        }
        override fun release() { releases++ }
    }

    @Test fun opensOnlyForPositiveAudioSessionIds() {
        var created = false
        val factory = AudioEqualizerPortFactory { _, _ -> created = true; FakePort() }
        assertNull(AudioEqualizerSession.open(0, factory))
        assertNull(AudioEqualizerSession.open(-1, factory))
        assertFalse(created)
        assertNotNull(AudioEqualizerSession.open(7, factory))
    }

    @Test fun appliesOnlyValidBandAndMillibelValues() {
        val port = FakePort()
        val session = AudioEqualizerSession.open(7, AudioEqualizerPortFactory { _, _ -> port })!!
        assertTrue(session.setBandLevel(2, 750))
        assertFalse(session.setBandLevel(-1, 0))
        assertFalse(session.setBandLevel(5, 0))
        assertFalse(session.setBandLevel(2, 1_501))
        assertEquals(mapOf(2 to 750), port.levels)
        session.close()
    }

    @Test fun doesNotEnableEffectUntilExplicitlyRequested() {
        val port = FakePort()
        val session = AudioEqualizerSession.open(7, AudioEqualizerPortFactory { _, _ -> port })!!
        assertNull(port.enabled)
        assertTrue(session.setEnabled(true))
        assertEquals(true, port.enabled)
        session.close()
    }

    @Test fun closeDisablesAndReleasesExactlyOnce() {
        val port = FakePort()
        val session = AudioEqualizerSession.open(7, AudioEqualizerPortFactory { _, _ -> port })!!
        session.close()
        session.close()
        assertEquals(false, port.enabled)
        assertEquals(1, port.releases)
        assertFalse(session.setEnabled(true))
        assertFalse(session.setBandLevel(0, 100))
    }

    @Test fun rejectsMalformedVendorEqualizerAndReleasesIt() {
        val port = FakePort(bandCount = 0)
        assertNull(AudioEqualizerSession.open(7, AudioEqualizerPortFactory { _, _ -> port }))
        assertEquals(1, port.releases)
    }

    @Test fun isolatesVendorRuntimeFailures() {
        val port = object : AudioEqualizerPort {
            override val bandCount = 3
            override val bandLevelRangeMillibels = -1_000..1_000
            override fun setBandLevel(band: Int, levelMillibels: Int) { error("vendor failure") }
            override fun setEnabled(enabled: Boolean): Boolean { error("vendor failure") }
            override fun release() { error("release failure") }
        }
        val session = AudioEqualizerSession.open(7, AudioEqualizerPortFactory { _, _ -> port })!!
        assertFalse(session.setBandLevel(0, 0))
        assertFalse(session.setEnabled(true))
        session.close()
        assertFalse(session.setEnabled(false))
    }
}

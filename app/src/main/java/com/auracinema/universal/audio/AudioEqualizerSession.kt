package com.auracinema.universal.audio

import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer

/**
 * Small test seam around Android's Equalizer effect.
 * The caller must pass an audio session created and owned by AURA playback.
 */
interface AudioEqualizerPort {
    val bandCount: Int
    val bandLevelRangeMillibels: IntRange
    fun setBandLevel(band: Int, levelMillibels: Int)
    fun setEnabled(enabled: Boolean): Boolean
    fun release()
}

fun interface AudioEqualizerPortFactory {
    fun create(priority: Int, audioSessionId: Int): AudioEqualizerPort
}

/**
 * Lifecycle-safe, opt-in app-session equalizer.
 *
 * It never creates a global effect and never enables itself automatically.
 * Invalid values are rejected rather than silently clipped.
 */
class AudioEqualizerSession private constructor(
    private val port: AudioEqualizerPort
) : AutoCloseable {
    private var closed = false

    val bandCount: Int = port.bandCount
    val bandLevelRangeMillibels: IntRange = port.bandLevelRangeMillibels

    @Synchronized
    fun setBandLevel(band: Int, levelMillibels: Int): Boolean {
        if (closed || band !in 0 until bandCount ||
            levelMillibels !in bandLevelRangeMillibels
        ) return false
        return try {
            port.setBandLevel(band, levelMillibels)
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    @Synchronized
    fun setEnabled(enabled: Boolean): Boolean {
        if (closed) return false
        return try {
            port.setEnabled(enabled)
        } catch (_: RuntimeException) {
            false
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        try {
            port.setEnabled(false)
        } catch (_: RuntimeException) {
            // Release is still required when disabling fails.
        } finally {
            try {
                port.release()
            } catch (_: RuntimeException) {
                // Native effect teardown can fail on vendor audio implementations.
            }
        }
    }

    companion object {
        /** Returns null when the platform/vendor does not provide a usable effect. */
        fun open(
            audioSessionId: Int,
            factory: AudioEqualizerPortFactory = AndroidAudioEqualizerPortFactory,
            priority: Int = 0
        ): AudioEqualizerSession? {
            if (audioSessionId <= 0) return null
            val port = try {
                factory.create(priority, audioSessionId)
            } catch (_: RuntimeException) {
                return null
            }
            val valid = try {
                port.bandCount > 0 &&
                    port.bandLevelRangeMillibels.first <= port.bandLevelRangeMillibels.last
            } catch (_: RuntimeException) {
                false
            }
            if (!valid) {
                try { port.release() } catch (_: RuntimeException) { }
                return null
            }
            return AudioEqualizerSession(port)
        }
    }
}

private object AndroidAudioEqualizerPortFactory : AudioEqualizerPortFactory {
    override fun create(priority: Int, audioSessionId: Int): AudioEqualizerPort {
        return AndroidAudioEqualizerPort(Equalizer(priority, audioSessionId))
    }
}

private class AndroidAudioEqualizerPort(
    private val equalizer: Equalizer
) : AudioEqualizerPort {
    override val bandCount: Int
        get() = equalizer.numberOfBands.toInt()

    override val bandLevelRangeMillibels: IntRange
        get() {
            val range = equalizer.bandLevelRange
            return range[0].toInt()..range[1].toInt()
        }

    override fun setBandLevel(band: Int, levelMillibels: Int) {
        equalizer.setBandLevel(band.toShort(), levelMillibels.toShort())
    }

    override fun setEnabled(enabled: Boolean): Boolean = equalizer.setEnabled(enabled) == AudioEffect.SUCCESS

    override fun release() = equalizer.release()
}

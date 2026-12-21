package com.auracinema.universal.audio

/**
 * Normalized Android audio-focus events. AURA playback policy decides whether
 * to pause, resume or duck; this controller never changes player volume itself.
 */
enum class AuraAudioFocusChange {
    GAIN,
    LOSS,
    LOSS_TRANSIENT,
    LOSS_TRANSIENT_CAN_DUCK,
    UNKNOWN
}

/** Injectable boundary so focus policy can be tested without device audio services. */
interface AuraAudioFocusPort {
    fun request(onChange: (AuraAudioFocusChange) -> Unit): Boolean
    fun abandon()
}

/**
 * Owns one audio-focus request for an AURA playback session.
 *
 * Requests are idempotent. Focus callbacks received after close are ignored.
 * A denied request is not treated as permission to start audible playback.
 */
class AuraAudioFocusController(
    private val port: AuraAudioFocusPort,
    private val onFocusChanged: (AuraAudioFocusChange) -> Unit = {}
) : AutoCloseable {
    private var requested = false
    private var requesting = false
    private var pendingChange: AuraAudioFocusChange? = null
    private var closed = false

    @Synchronized
    fun request(): Boolean {
        if (closed) return false
        if (requested) return true
        requesting = true
        val granted = try {
            port.request { change -> dispatch(change) }
        } catch (_: RuntimeException) {
            false
        }
        requesting = false
        requested = granted
        val earlyChange = pendingChange
        pendingChange = null
        if (granted && earlyChange != null) dispatch(earlyChange)
        return granted
    }

    @Synchronized
    fun hasFocusRequest(): Boolean = requested && !closed

    @Synchronized
    private fun dispatch(change: AuraAudioFocusChange) {
        if (closed) return
        if (requesting) {
            // Some implementations can deliver a focus callback before the
            // request call returns. Defer it until grant/denial is known.
            pendingChange = change
            return
        }
        if (!requested) return
        try {
            // Serialize delivery with close(): once close() returns, no callback
            // can still be in flight or begin afterward.
            onFocusChanged(change)
        } catch (_: RuntimeException) {
            // Consumer failures must not escape into Android's audio callback.
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        val shouldAbandon = requested
        requested = false
        requesting = false
        pendingChange = null
        if (shouldAbandon) {
            try {
                port.abandon()
            } catch (_: RuntimeException) {
                // Native focus cleanup is best-effort and remains idempotent.
            }
        }
    }
}

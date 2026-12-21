package com.auracinema.universal.audio

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri

enum class AuraPlaybackState {
    PREPARING, READY, PLAYING, PAUSED, COMPLETED, ERROR, RELEASED
}

/** Injectable adapter around Android MediaPlayer for lifecycle testing. */
interface AuraMediaPlayerPort {
    fun setDataSource(context: Context, uri: Uri)
    fun setOnPreparedListener(listener: () -> Unit)
    fun setOnCompletionListener(listener: () -> Unit)
    fun setOnErrorListener(listener: (what: Int, extra: Int) -> Boolean)
    fun prepareAsync()
    fun start()
    fun pause()
    fun setVolume(left: Float, right: Float)
    fun seekTo(positionMs: Int)
    fun currentPositionMs(): Int
    fun durationMs(): Int
    fun audioSessionId(): Int
    fun release()
}

fun interface AuraMediaPlayerFactory {
    fun create(): AuraMediaPlayerPort
}

/**
 * Owns one app-local playback session. Only content://, file:// and
 * android.resource:// URIs are accepted in this first implementation.
 *
 * Network streams, DRM, background playback service and AudioTrack PCM
 * decoding are separate work. This class makes no codec or passthrough claims.
 */
class AuraPlaybackSession private constructor(
    private val player: AuraMediaPlayerPort,
    private val onStateChanged: (AuraPlaybackState) -> Unit
) : AutoCloseable {
    private var currentState = AuraPlaybackState.PREPARING
    private var playWhenReady = false
    private var released = false
    private var playerReleased = false
    private var equalizer: AudioEqualizerSession? = null
    private var audioFocus: AuraAudioFocusController? = null
    private var focusPort: AuraAudioFocusPort? = null
    private var resumeAfterTransientFocus = false
    private var userVolume = 1f
    private var ducked = false

    @Synchronized
    fun state(): AuraPlaybackState = currentState

    @Synchronized
    fun audioSessionId(): Int? {
        if (released || playerReleased) return null
        return try { player.audioSessionId().takeIf { it > 0 } }
        catch (_: RuntimeException) { null }
    }

    @Synchronized
    fun positionMs(): Long? = readPlaybackValue { player.currentPositionMs() }

    @Synchronized
    fun durationMs(): Long? = readPlaybackValue { player.durationMs() }

    private inline fun readPlaybackValue(read: () -> Int): Long? {
        if (released || playerReleased || currentState !in setOf(
                AuraPlaybackState.READY, AuraPlaybackState.PLAYING,
                AuraPlaybackState.PAUSED, AuraPlaybackState.COMPLETED
            )
        ) return null
        return try { read().takeIf { it >= 0 }?.toLong() }
        catch (_: RuntimeException) { null }
    }

    @Synchronized
    fun play(): Boolean {
        if (released || playerReleased || currentState == AuraPlaybackState.ERROR) return false
        if (currentState == AuraPlaybackState.PREPARING) {
            playWhenReady = true
            return true
        }
        if (currentState == AuraPlaybackState.PLAYING) return true
        if (!acquireAudioFocusIfConfigured()) return false
        return try {
            if (currentState == AuraPlaybackState.COMPLETED) player.seekTo(0)
            player.start()
            playWhenReady = true
            transition(AuraPlaybackState.PLAYING)
            true
        } catch (_: RuntimeException) {
            fail()
            false
        }
    }

    @Synchronized
    fun pause(): Boolean {
        if (released || playerReleased || currentState == AuraPlaybackState.ERROR) return false
        playWhenReady = false
        // A manual pause always cancels a pending transient-focus auto-resume.
        resumeAfterTransientFocus = false
        if (currentState == AuraPlaybackState.PREPARING || currentState == AuraPlaybackState.PAUSED) return true
        if (currentState != AuraPlaybackState.PLAYING) return false
        return try {
            player.pause()
            transition(AuraPlaybackState.PAUSED)
            true
        } catch (_: RuntimeException) {
            fail()
            false
        }
    }

    private fun pauseForTransientFocusLoss() {
        if (currentState != AuraPlaybackState.PLAYING) return
        try {
            player.pause()
            transition(AuraPlaybackState.PAUSED)
        } catch (_: RuntimeException) {
            fail()
        }
    }

    /** Sets the user's linear playback volume; focus ducking is applied on top. */
    @Synchronized
    fun setVolume(volume: Float): Boolean {
        if (released || playerReleased || volume.isNaN() || volume < 0f || volume > 1f) return false
        userVolume = volume
        return applyEffectiveVolume()
    }

    private fun acquireAudioFocusIfConfigured(): Boolean {
        val port = focusPort ?: return true
        var controller = audioFocus
        if (controller == null) {
            controller = AuraAudioFocusController(port, ::handleAudioFocus)
            audioFocus = controller
        }
        return controller.hasFocusRequest() || controller.request()
    }

    private fun applyEffectiveVolume(): Boolean = try {
        val effective = userVolume * if (ducked) 0.2f else 1f
        player.setVolume(effective, effective)
        true
    } catch (_: RuntimeException) {
        false
    }

    private fun handleAudioFocus(change: AuraAudioFocusChange) {
        synchronized(this) {
            if (released || playerReleased) return
            when (change) {
                AuraAudioFocusChange.LOSS -> {
                    resumeAfterTransientFocus = false
                    ducked = false
                    applyEffectiveVolume()
                    if (currentState == AuraPlaybackState.PLAYING) pause()
                    audioFocus?.close()
                    audioFocus = null
                }
                AuraAudioFocusChange.LOSS_TRANSIENT -> {
                    resumeAfterTransientFocus = currentState == AuraPlaybackState.PLAYING
                    ducked = false
                    applyEffectiveVolume()
                    if (resumeAfterTransientFocus) pauseForTransientFocusLoss()
                }
                AuraAudioFocusChange.LOSS_TRANSIENT_CAN_DUCK -> {
                    if (currentState == AuraPlaybackState.PLAYING) {
                        ducked = true
                        applyEffectiveVolume()
                    } else {
                        resumeAfterTransientFocus = false
                    }
                }
                AuraAudioFocusChange.GAIN -> {
                    ducked = false
                    applyEffectiveVolume()
                    val shouldResume = resumeAfterTransientFocus
                    resumeAfterTransientFocus = false
                    if (shouldResume && currentState == AuraPlaybackState.PAUSED) play()
                }
                AuraAudioFocusChange.UNKNOWN -> Unit
            }
        }
    }

    @Synchronized
    fun seekTo(positionMs: Long): Boolean {
        if (released || playerReleased || currentState !in setOf(
                AuraPlaybackState.READY, AuraPlaybackState.PLAYING,
                AuraPlaybackState.PAUSED, AuraPlaybackState.COMPLETED
            ) || positionMs < 0L
        ) return false
        return try {
            val duration = player.durationMs().coerceAtLeast(0)
            val target = positionMs.coerceAtMost(duration.toLong())
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            player.seekTo(target)
            if (currentState == AuraPlaybackState.COMPLETED) transition(AuraPlaybackState.PAUSED)
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    /** Equalizer is opt-in and scoped to this player's Android audio session. */
    @Synchronized
    fun setEqualizerEnabled(enabled: Boolean): Boolean {
        if (released || playerReleased || currentState !in setOf(
                AuraPlaybackState.READY, AuraPlaybackState.PLAYING, AuraPlaybackState.PAUSED
            )
        ) return false
        if (!enabled) {
            val active = equalizer ?: return true
            val result = active.setEnabled(false)
            active.close()
            equalizer = null
            return result
        }
        if (equalizer == null) {
            val sessionId = audioSessionId() ?: return false
            equalizer = AudioEqualizerSession.open(sessionId) ?: return false
        }
        return equalizer?.setEnabled(true) == true
    }

    @Synchronized
    fun setEqualizerBandLevel(band: Int, levelMillibels: Int): Boolean =
        if (released || playerReleased) false else equalizer?.setBandLevel(band, levelMillibels) == true

    @Synchronized
    override fun close() {
        if (released) return
        released = true
        equalizer?.close()
        equalizer = null
        audioFocus?.close()
        audioFocus = null
        releasePlayerOnce()
        transition(AuraPlaybackState.RELEASED)
    }

    private fun onPrepared() {
        synchronized(this) {
            if (released || playerReleased || currentState != AuraPlaybackState.PREPARING) return
            transition(AuraPlaybackState.READY)
            if (playWhenReady) play()
        }
    }

    private fun onCompleted() {
        synchronized(this) {
            if (released || playerReleased) return
            playWhenReady = false
            resumeAfterTransientFocus = false
            audioFocus?.close()
            audioFocus = null
            transition(AuraPlaybackState.COMPLETED)
        }
    }

    private fun onPlayerError(): Boolean {
        synchronized(this) {
            if (!released && !playerReleased) fail()
        }
        return true
    }

    private fun fail() {
        playWhenReady = false
        equalizer?.close()
        equalizer = null
        audioFocus?.close()
        audioFocus = null
        releasePlayerOnce()
        transition(AuraPlaybackState.ERROR)
    }

    private fun releasePlayerOnce() {
        if (playerReleased) return
        playerReleased = true
        try { player.release() } catch (_: RuntimeException) { }
    }

    private fun transition(next: AuraPlaybackState) {
        currentState = next
        try { onStateChanged(next) } catch (_: RuntimeException) {
            // UI observers cannot interrupt native player lifecycle.
        }
    }

    companion object {
        /** Creates and asynchronously prepares a local/content URI source. */
        fun open(
            context: Context,
            uri: Uri,
            onStateChanged: (AuraPlaybackState) -> Unit = {},
            factory: AuraMediaPlayerFactory = AndroidAuraMediaPlayerFactory,
            focusPort: AuraAudioFocusPort? = AndroidAudioFocusPort(context)
        ): AuraPlaybackSession? {
            if (uri.scheme !in setOf("content", "file", "android.resource")) return null
            val player = try { factory.create() } catch (_: RuntimeException) { return null }
            val session = AuraPlaybackSession(player, onStateChanged)
            session.focusPort = focusPort
            return try {
                player.setOnPreparedListener(session::onPrepared)
                player.setOnCompletionListener(session::onCompleted)
                player.setOnErrorListener { _, _ -> session.onPlayerError() }
                player.setDataSource(context.applicationContext, uri)
                player.prepareAsync()
                session
            } catch (_: RuntimeException) {
                session.close()
                null
            }
        }
    }
}

private object AndroidAuraMediaPlayerFactory : AuraMediaPlayerFactory {
    override fun create(): AuraMediaPlayerPort = AndroidAuraMediaPlayerPort(MediaPlayer())
}

private class AndroidAuraMediaPlayerPort(
    private val player: MediaPlayer
) : AuraMediaPlayerPort {
    override fun setDataSource(context: Context, uri: Uri) = player.setDataSource(context, uri)
    override fun setOnPreparedListener(listener: () -> Unit) {
        player.setOnPreparedListener { listener() }
    }
    override fun setOnCompletionListener(listener: () -> Unit) {
        player.setOnCompletionListener { listener() }
    }
    override fun setOnErrorListener(listener: (Int, Int) -> Boolean) {
        player.setOnErrorListener { _, what, extra -> listener(what, extra) }
    }
    override fun prepareAsync() = player.prepareAsync()
    override fun start() = player.start()
    override fun pause() = player.pause()
    override fun setVolume(left: Float, right: Float) = player.setVolume(left, right)
    override fun seekTo(positionMs: Int) = player.seekTo(positionMs)
    override fun currentPositionMs(): Int = player.currentPosition
    override fun durationMs(): Int = player.duration
    override fun audioSessionId(): Int = player.audioSessionId
    override fun release() = player.release()
}

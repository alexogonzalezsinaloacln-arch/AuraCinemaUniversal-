package com.auracinema.universal.audio

import android.content.Context
import android.net.Uri
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AuraPlaybackSessionTest {
    private class FakePlayer : AuraMediaPlayerPort {
        var prepared: (() -> Unit)? = null
        var completed: (() -> Unit)? = null
        var error: ((Int, Int) -> Boolean)? = null
        var released = false
        var releaseCalls = 0
        var starts = 0
        var pauses = 0
        var volumeLeft = 1f
        var volumeRight = 1f
        var seek = -1
        var sessionId = 42
        var failPrepare = false
        override fun setDataSource(context: Context, uri: Uri) {}
        override fun setOnPreparedListener(listener: () -> Unit) { prepared = listener }
        override fun setOnCompletionListener(listener: () -> Unit) { completed = listener }
        override fun setOnErrorListener(listener: (Int, Int) -> Boolean) { error = listener }
        override fun prepareAsync() { if (failPrepare) error?.invoke(1, 2) }
        override fun start() { starts++ }
        override fun pause() { pauses++ }
        override fun setVolume(left: Float, right: Float) { volumeLeft = left; volumeRight = right }
        override fun seekTo(positionMs: Int) { seek = positionMs }
        override fun currentPositionMs() = 0
        override fun durationMs() = 60_000
        override fun audioSessionId() = sessionId
        override fun release() { released = true; releaseCalls++ }
    }

    private val context get() = RuntimeEnvironment.getApplication()

    private fun open(fake: FakePlayer, states: MutableList<AuraPlaybackState> = mutableListOf()) =
        AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            { states.add(it) }, AuraMediaPlayerFactory { fake }, null
        )

    @Test fun opensContentUriAndPreparesAsynchronously() {
        val fake = FakePlayer()
        val states = mutableListOf<AuraPlaybackState>()
        val session = open(fake, states)!!
        assertEquals(AuraPlaybackState.PREPARING, session.state())
        fake.prepared!!.invoke()
        assertEquals(AuraPlaybackState.READY, session.state())
        assertEquals(listOf(AuraPlaybackState.READY), states)
        session.close()
    }

    @Test fun playRequestedDuringPreparationStartsAfterPrepared() {
        val fake = FakePlayer()
        val session = open(fake)!!
        assertTrue(session.play())
        assertEquals(0, fake.starts)
        fake.prepared!!.invoke()
        assertEquals(1, fake.starts)
        assertEquals(AuraPlaybackState.PLAYING, session.state())
        session.close()
    }

    @Test fun pauseAndSeekAreBoundedByDuration() {
        val fake = FakePlayer()
        val session = open(fake)!!
        fake.prepared!!.invoke()
        assertTrue(session.play())
        assertTrue(session.pause())
        assertEquals(1, fake.pauses)
        assertTrue(session.seekTo(90_000))
        assertEquals(60_000, fake.seek)
        assertFalse(session.seekTo(-1))
        session.close()
    }

    @Test fun exposesProgressOnlyAfterPreparation() {
        val fake = FakePlayer()
        val session = open(fake)!!
        assertNull(session.positionMs())
        assertNull(session.durationMs())
        fake.prepared!!.invoke()
        assertEquals(0L, session.positionMs())
        assertEquals(60_000L, session.durationMs())
        session.close()
        assertNull(session.positionMs())
    }

    @Test fun completionCanBeRestartedFromBeginning() {
        val fake = FakePlayer()
        val session = open(fake)!!
        fake.prepared!!.invoke()
        fake.completed!!.invoke()
        assertEquals(AuraPlaybackState.COMPLETED, session.state())
        assertTrue(session.play())
        assertEquals(0, fake.seek)
        assertEquals(1, fake.starts)
        session.close()
    }

    @Test fun rejectsNetworkAndUnknownUriSchemes() {
        val fake = FakePlayer()
        assertNull(AuraPlaybackSession.open(
            context, Uri.parse("https://example.com/audio.mp3"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = null
        ))
        assertFalse(fake.released)
    }

    @Test fun playerErrorMovesSessionToErrorAndAbandonsAudioFocus() {
        val fake = FakePlayer()
        val focus = FakeFocusPort()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertTrue(session.play())
        fake.error!!.invoke(1, 2)
        assertEquals(AuraPlaybackState.ERROR, session.state())
        assertTrue(fake.released)
        assertEquals(1, focus.abandonCalls)
        assertFalse(session.play())
        session.close()
        assertEquals(1, fake.releaseCalls)
    }

    @Test fun closeIsIdempotentAndHidesSessionId() {
        val fake = FakePlayer()
        val session = open(fake)!!
        assertEquals(42, session.audioSessionId())
        session.close()
        session.close()
        assertTrue(fake.released)
        assertNull(session.audioSessionId())
        assertFalse(session.play())
    }

    @Test fun observerFailureDoesNotBreakPlayerLifecycle() {
        val fake = FakePlayer()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            { error("observer failure") }, AuraMediaPlayerFactory { fake }, null
        )!!
        fake.prepared!!.invoke()
        assertEquals(AuraPlaybackState.READY, session.state())
        session.close()
    }
    private class FakeFocusPort : AuraAudioFocusPort {
        var grant = true
        var callback: ((AuraAudioFocusChange) -> Unit)? = null
        var abandonCalls = 0
        var requestCalls = 0
        override fun request(onChange: (AuraAudioFocusChange) -> Unit): Boolean {
            requestCalls++
            callback = onChange
            return grant
        }
        override fun abandon() { abandonCalls++ }
    }

    @Test fun focusDenialPreventsPlaybackStart() {
        val fake = FakePlayer()
        val focus = FakeFocusPort().apply { grant = false }
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertFalse(session.play())
        assertEquals(0, fake.starts)
        session.close()
    }

    @Test fun transientFocusLossPausesAndGainResumesOnlyInterruptedPlayback() {
        val fake = FakePlayer()
        val focus = FakeFocusPort()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertTrue(session.play())
        focus.callback!!(AuraAudioFocusChange.LOSS_TRANSIENT)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        assertEquals(1, fake.pauses)
        focus.callback!!(AuraAudioFocusChange.GAIN)
        assertEquals(AuraPlaybackState.PLAYING, session.state())
        assertEquals(2, fake.starts)
        session.pause()
        focus.callback!!(AuraAudioFocusChange.GAIN)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        session.close()
        assertEquals(1, focus.abandonCalls)
    }

    @Test fun manualPauseDuringTransientFocusLossCancelsAutomaticResume() {
        val fake = FakePlayer()
        val focus = FakeFocusPort()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertTrue(session.play())
        focus.callback!!(AuraAudioFocusChange.LOSS_TRANSIENT)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        assertTrue(session.pause())
        focus.callback!!(AuraAudioFocusChange.GAIN)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        assertEquals(1, fake.starts)
        session.close()
    }

    @Test fun duckingRestoresUserVolumeAndPermanentLossDoesNotResume() {
        val fake = FakePlayer()
        val focus = FakeFocusPort()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertTrue(session.setVolume(0.7f))
        assertTrue(session.play())
        focus.callback!!(AuraAudioFocusChange.LOSS_TRANSIENT_CAN_DUCK)
        assertEquals(0.14f, fake.volumeLeft, 0.001f)
        focus.callback!!(AuraAudioFocusChange.GAIN)
        assertEquals(0.7f, fake.volumeLeft, 0.001f)
        focus.callback!!(AuraAudioFocusChange.LOSS)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        focus.callback!!(AuraAudioFocusChange.GAIN)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        session.close()
    }

    @Test fun playbackAfterPermanentFocusLossRequestsFocusAgain() {
        val fake = FakePlayer()
        val focus = FakeFocusPort()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertTrue(session.play())
        assertEquals(1, focus.requestCalls)
        focus.callback!!(AuraAudioFocusChange.LOSS)
        assertEquals(AuraPlaybackState.PAUSED, session.state())
        assertEquals(1, focus.abandonCalls)
        assertTrue(session.play())
        assertEquals(2, focus.requestCalls)
        assertEquals(AuraPlaybackState.PLAYING, session.state())
        session.close()
        assertEquals(2, focus.abandonCalls)
    }

    @Test fun replayAfterCompletionReacquiresAudioFocus() {
        val fake = FakePlayer()
        val focus = FakeFocusPort()
        val session = AuraPlaybackSession.open(
            context, Uri.parse("content://media/external/audio/media/1"),
            factory = AuraMediaPlayerFactory { fake }, focusPort = focus
        )!!
        fake.prepared!!.invoke()
        assertTrue(session.play())
        fake.completed!!.invoke()
        assertEquals(AuraPlaybackState.COMPLETED, session.state())
        assertEquals(1, focus.abandonCalls)
        assertTrue(session.play())
        assertEquals(2, focus.requestCalls)
        assertEquals(2, fake.starts)
        session.close()
    }

}

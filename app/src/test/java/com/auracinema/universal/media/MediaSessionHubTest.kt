package com.auracinema.universal.media

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionHubTest {
    @After
    fun resetHub() {
        MediaSessionHub.publish(emptyList())
    }

    @Test
    fun publishCopiesInputAndExposesAnImmutableSnapshot() {
        val input = mutableListOf(snapshot("com.example.player"))
        var observed: List<MediaSessionSnapshot> = emptyList()
        val subscription = MediaSessionHub.observe(MediaSessionObserver { observed = it })

        MediaSessionHub.publish(input)
        input.clear()

        assertEquals(1, observed.size)
        assertEquals("com.example.player", observed.single().packageName)
        assertFalse(runCatching {
            @Suppress("UNCHECKED_CAST")
            (observed as MutableList<MediaSessionSnapshot>).clear()
        }.isSuccess)
        subscription.close()
    }

    @Test
    fun failingObserverDoesNotBlockOtherObservers() {
        var deliveryCount = 0
        val failing = MediaSessionHub.observe(MediaSessionObserver {
            throw IllegalStateException("UI observer failed")
        })
        val healthy = MediaSessionHub.observe(MediaSessionObserver {
            deliveryCount += 1
        })

        MediaSessionHub.publish(listOf(snapshot("com.example.player")))

        assertEquals(2, deliveryCount)
        failing.close()
        healthy.close()
    }

    @Test
    fun observerReceivesCurrentSnapshotImmediatelyAndCanUnsubscribe() {
        val expected = listOf(snapshot("com.example.player"))
        MediaSessionHub.publish(expected)
        val received = mutableListOf<List<MediaSessionSnapshot>>()
        val subscription = MediaSessionHub.observe(MediaSessionObserver { received += it })

        assertEquals(1, received.size)
        assertEquals(expected, received.single())

        subscription.close()
        MediaSessionHub.publish(emptyList())
        assertEquals(1, received.size)
        assertTrue(received.single().isNotEmpty())
    }

    @Test
    fun transportCommandsFailSafelyWithoutAnActiveController() {
        MediaSessionHub.publish(listOf(snapshot("com.example.player", canPlayPause = true)))

        assertFalse(MediaSessionHub.playPause())
        assertFalse(MediaSessionHub.skipNext())
        assertFalse(MediaSessionHub.skipPrevious())
        assertFalse(MediaSessionHub.seekTo(1_000L))
        assertFalse(MediaSessionHub.seekTo(-1L))
    }

    private fun snapshot(
        packageName: String,
        canPlayPause: Boolean = false
    ) = MediaSessionSnapshot(
        packageName = packageName,
        title = "Track",
        artist = "Artist",
        album = "Album",
        durationMs = 180_000L,
        positionMs = 10_000L,
        isPlaying = true,
        canPlayPause = canPlayPause,
        canSkipNext = false,
        canSkipPrevious = false,
        canSeek = false
    )
}

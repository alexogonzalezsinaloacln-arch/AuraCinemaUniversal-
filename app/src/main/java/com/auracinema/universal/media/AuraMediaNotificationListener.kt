package com.auracinema.universal.media

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.content.ComponentName
import android.os.Bundle
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Process-local, event-driven bridge to media sessions exposed by other apps.
 *
 * Cross-app access is available only after the user explicitly grants
 * Notification Listener access to AURA in Android settings.
 */
data class MediaSessionSnapshot(
    val packageName: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long?,
    val positionMs: Long?,
    val isPlaying: Boolean,
    val canPlayPause: Boolean,
    val canSkipNext: Boolean,
    val canSkipPrevious: Boolean,
    val canSeek: Boolean
)

fun interface MediaSessionObserver {
    fun onSessionsChanged(sessions: List<MediaSessionSnapshot>)
}

/** Shared event hub. Observers must unregister when their UI is stopped. */
object MediaSessionHub {
    private val observers = CopyOnWriteArraySet<MediaSessionObserver>()
    @Volatile private var latest: List<MediaSessionSnapshot> = emptyList()

    fun observe(observer: MediaSessionObserver): AutoCloseable {
        observers.add(observer)
        observer.onSessionsChanged(latest)
        return AutoCloseable { observers.remove(observer) }
    }

    internal fun publish(sessions: List<MediaSessionSnapshot>) {
        latest = sessions
        observers.forEach { observer -> observer.onSessionsChanged(sessions) }
    }
}

/**
 * Android calls this service only after the user enables AURA in
 * Settings > Apps > Special app access > Notification access.
 * No polling, foreground service, audio capture, or duplicate decoder is used.
 */
class AuraMediaNotificationListener : NotificationListenerService() {
    private lateinit var mediaSessionManager: MediaSessionManager
    private val controllers = LinkedHashMap<MediaController, MediaController.Callback>()

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
            updateControllers(sessions.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        val component = ComponentName(this, AuraMediaNotificationListener::class.java)
        try {
            mediaSessionManager.addOnActiveSessionsChangedListener(
                activeSessionsListener,
                component
            )
            updateControllers(mediaSessionManager.getActiveSessions(component))
        } catch (_: SecurityException) {
            MediaSessionHub.publish(emptyList())
        }
    }

    override fun onListenerDisconnected() {
        if (::mediaSessionManager.isInitialized) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
            }
        }
        clearControllers()
        MediaSessionHub.publish(emptyList())
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        clearControllers()
        MediaSessionHub.publish(emptyList())
        super.onDestroy()
    }

    private fun updateControllers(sessions: List<MediaController>) {
        val current = sessions.toSet()
        controllers.keys.filterNot { it in current }.forEach { controller ->
            controllers.remove(controller)?.let(controller::unregisterCallback)
        }
        sessions.forEach { controller ->
            if (!controllers.containsKey(controller)) {
                val callback = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) = publishCurrent()
                    override fun onPlaybackStateChanged(state: PlaybackState?) = publishCurrent()
                    override fun onSessionDestroyed() = publishCurrent()
                    override fun onExtrasChanged(extras: Bundle?) = publishCurrent()
                }
                controllers[controller] = callback
                runCatching { controller.registerCallback(callback) }
            }
        }
        publishCurrent()
    }

    private fun publishCurrent() {
        val snapshots = controllers.keys.mapNotNull { controller ->
            runCatching { controller.toSnapshot() }.getOrNull()
        }.sortedByDescending { it.isPlaying }
        MediaSessionHub.publish(snapshots)
    }

    private fun clearControllers() {
        controllers.forEach { (controller, callback) ->
            runCatching { controller.unregisterCallback(callback) }
        }
        controllers.clear()
    }

    private fun MediaController.toSnapshot(): MediaSessionSnapshot {
        val metadata = metadata
        val state = playbackState
        val actions = state?.actions ?: 0L
        return MediaSessionSnapshot(
            packageName = packageName,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM),
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)
                ?.takeIf { it > 0L },
            positionMs = state?.position?.takeIf { it >= 0L },
            isPlaying = state?.state == PlaybackState.STATE_PLAYING,
            canPlayPause = actions and PlaybackState.ACTION_PLAY_PAUSE != 0L ||
                actions and PlaybackState.ACTION_PLAY != 0L ||
                actions and PlaybackState.ACTION_PAUSE != 0L,
            canSkipNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            canSkipPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            canSeek = actions and PlaybackState.ACTION_SEEK_TO != 0L
        )
    }
}

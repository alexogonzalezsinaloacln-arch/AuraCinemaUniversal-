package com.auracinema.universal.media

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.service.notification.NotificationListenerService
import java.util.Collections
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Process-local, event-driven bridge to media sessions exposed by other apps.
 * Cross-app access requires the user's explicit Notification Listener grant.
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

/**
 * One shared session source for the global Now Playing widget.
 *
 * Published snapshots are immutable and observer failures are isolated: a UI
 * subscriber must never prevent another subscriber receiving media updates.
 */
object MediaSessionHub {
    private val observers = CopyOnWriteArraySet<MediaSessionObserver>()
    @Volatile private var latest: List<MediaSessionSnapshot> = emptyList()
    @Volatile private var primaryController: MediaController? = null

    fun observe(observer: MediaSessionObserver): AutoCloseable {
        observers.add(observer)
        notifyObserver(observer, latest)
        return AutoCloseable { observers.remove(observer) }
    }

    /** Commands are sent to the active app's session; AURA never decodes its audio. */
    fun playPause(): Boolean {
        if (latest.firstOrNull()?.canPlayPause != true) return false
        return runCommand { controller ->
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING) controller.transportControls.pause()
            else controller.transportControls.play()
        }
    }

    fun skipNext(): Boolean {
        if (latest.firstOrNull()?.canSkipNext != true) return false
        return runCommand { it.transportControls.skipToNext() }
    }

    fun skipPrevious(): Boolean {
        if (latest.firstOrNull()?.canSkipPrevious != true) return false
        return runCommand { it.transportControls.skipToPrevious() }
    }

    fun seekTo(positionMs: Long): Boolean {
        if (positionMs < 0L || latest.firstOrNull()?.canSeek != true) return false
        return runCommand { it.transportControls.seekTo(positionMs) }
    }

    private inline fun runCommand(command: (MediaController) -> Unit): Boolean {
        val controller = primaryController ?: return false
        return runCatching { command(controller) }.isSuccess
    }

    internal fun publish(
        sessions: List<MediaSessionSnapshot>,
        controller: MediaController? = null
    ) {
        // Copy before publishing so a producer cannot mutate state after the call.
        val stableSnapshot = Collections.unmodifiableList(ArrayList(sessions))
        latest = stableSnapshot
        primaryController = controller
        observers.forEach { observer -> notifyObserver(observer, stableSnapshot) }
    }

    private fun notifyObserver(
        observer: MediaSessionObserver,
        sessions: List<MediaSessionSnapshot>
    ) {
        runCatching { observer.onSessionsChanged(sessions) }
    }
}

/**
 * Android binds this service only after the user enables AURA under
 * Settings > Apps > Special app access > Notification access.
 * It does not read notification text, poll, capture audio, or create a decoder.
 */
class AuraMediaNotificationListener : NotificationListenerService() {
    private lateinit var mediaSessionManager: MediaSessionManager
    private val controllerLock = Any()
    private val publishLock = Any()
    private val controllers = LinkedHashMap<MediaController, MediaController.Callback>()
    private var activeSessionsListenerRegistered = false
    @Volatile private var listenerActive = false

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
            updateControllers(sessions.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        synchronized(publishLock) { listenerActive = true }
        val component = ComponentName(this, AuraMediaNotificationListener::class.java)
        try {
            mediaSessionManager.addOnActiveSessionsChangedListener(activeSessionsListener, component)
            activeSessionsListenerRegistered = true
            updateControllers(mediaSessionManager.getActiveSessions(component))
        } catch (_: SecurityException) {
            resetListenerState()
        } catch (_: RuntimeException) {
            resetListenerState()
        }
    }

    override fun onListenerDisconnected() {
        resetListenerState()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        resetListenerState()
        super.onDestroy()
    }

    /** Atomically invalidate callbacks, clear controllers, and publish the empty state. */
    private fun resetListenerState() {
        synchronized(publishLock) {
            listenerActive = false
            unregisterActiveSessionsListener()
            clearControllers()
            MediaSessionHub.publish(emptyList())
        }
    }

    private fun unregisterActiveSessionsListener() {
        if (!activeSessionsListenerRegistered || !::mediaSessionManager.isInitialized) return
        activeSessionsListenerRegistered = false
        runCatching {
            mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
    }

    private fun updateControllers(sessions: List<MediaController>) {
        synchronized(publishLock) {
            if (!listenerActive) return
            synchronized(controllerLock) {
                val current = sessions.toSet()
                controllers.keys.filterNot { it in current }.forEach { controller ->
                    controllers.remove(controller)?.let { callback ->
                        runCatching { controller.unregisterCallback(callback) }
                    }
                }

                sessions.forEach { controller ->
                    if (!controllers.containsKey(controller)) {
                        val callback = object : MediaController.Callback() {
                            override fun onMetadataChanged(metadata: MediaMetadata?) = publishCurrent()
                            override fun onPlaybackStateChanged(state: PlaybackState?) = publishCurrent()
                            override fun onExtrasChanged(extras: Bundle?) = publishCurrent()

                            override fun onSessionDestroyed() {
                                removeController(controller)
                            }
                        }
                        controllers[controller] = callback
                        val registered = runCatching { controller.registerCallback(callback) }.isSuccess
                        if (!registered) controllers.remove(controller)
                    }
                }
            }
            publishCurrent()
        }
    }

    private fun removeController(controller: MediaController) {
        val callback = synchronized(controllerLock) {
            controllers.remove(controller)
        }
        if (callback != null) {
            runCatching { controller.unregisterCallback(callback) }
            publishCurrent()
        }
    }

    private fun publishCurrent() {
        // Lifecycle invalidation and publication share this lock. A callback queued
        // before disconnect cannot republish stale controllers after reset.
        synchronized(publishLock) {
            if (!listenerActive) {
                MediaSessionHub.publish(emptyList())
                return
            }
            val activeControllers = synchronized(controllerLock) { controllers.keys.toList() }
            val entries = activeControllers.mapNotNull { controller ->
                runCatching { controller to controller.toSnapshot() }.getOrNull()
            }
            val primaryEntry = entries.firstOrNull { it.second.isPlaying } ?: entries.firstOrNull()
            val orderedEntries = if (primaryEntry == null) {
                entries
            } else {
                listOf(primaryEntry) + entries.filterNot { it.first == primaryEntry.first }
                    .sortedByDescending { it.second.isPlaying }
            }
            MediaSessionHub.publish(
                orderedEntries.map { it.second },
                primaryEntry?.first
            )
        }
    }

    private fun clearControllers() {
        val callbacks = synchronized(controllerLock) {
            controllers.toMap().also { controllers.clear() }
        }
        callbacks.forEach { (controller, callback) ->
            runCatching { controller.unregisterCallback(callback) }
        }
    }

    private fun MediaController.toSnapshot(): MediaSessionSnapshot {
        val mediaMetadata = metadata
        val state = playbackState
        val actions = state?.actions ?: 0L
        return MediaSessionSnapshot(
            packageName = packageName,
            title = mediaMetadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
            artist = mediaMetadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: mediaMetadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            album = mediaMetadata?.getString(MediaMetadata.METADATA_KEY_ALBUM),
            durationMs = mediaMetadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)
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

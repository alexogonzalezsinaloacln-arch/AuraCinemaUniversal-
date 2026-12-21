package com.auracinema.universal.audio

import android.annotation.TargetApi
import android.media.AudioRouting
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.auracinema.universal.core.audio.AudioRouteSnapshot

/** Minimal seam that makes route-monitor lifecycle testable without real hardware. */
interface AudioRouteObservationSource {
    fun snapshot(): AudioRouteSnapshot?
    fun addListener(listener: () -> Unit)
    fun removeListener()
}

/**
 * Observes route changes for one AURA-owned AudioTrack only.
 * It does not enumerate device inventory or claim that unrelated outputs are active.
 *
 * Use createIfSupported: AudioRouting route listeners require Android 7.0 (API 24).
 */
@TargetApi(Build.VERSION_CODES.N)
class AudioTrackRouteObservationSource private constructor(
    private val track: AudioTrack,
    private val handler: Handler,
    private val inspector: AndroidAudioRouteInspector
) : AudioRouteObservationSource {
    @Volatile private var callback: (() -> Unit)? = null
    private val platformListener = AudioRouting.OnRoutingChangedListener {
        callback?.invoke()
    }

    override fun snapshot(): AudioRouteSnapshot? = inspector.snapshotForTrack(track)

    @Synchronized
    override fun addListener(listener: () -> Unit) {
        check(callback == null) { "A route listener is already registered." }
        callback = listener
        try {
            track.addOnRoutingChangedListener(platformListener, handler)
        } catch (failure: RuntimeException) {
            callback = null
            throw failure
        }
    }

    @Synchronized
    override fun removeListener() {
        if (callback == null) return
        callback = null
        track.removeOnRoutingChangedListener(platformListener)
    }

    companion object {
        fun createIfSupported(
            track: AudioTrack,
            handler: Handler = Handler(Looper.getMainLooper()),
            inspector: AndroidAudioRouteInspector = AndroidAudioRouteInspector()
        ): AudioTrackRouteObservationSource? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
            return AudioTrackRouteObservationSource(track, handler, inspector)
        }
    }
}

/**
 * Lifecycle owner for route observations. Call start when the owning playback
 * session becomes active and close when it is released.
 */
class AudioTrackRouteMonitor(
    private val source: AudioRouteObservationSource,
    private val onRouteChanged: (AudioRouteSnapshot?) -> Unit
) : AutoCloseable {
    private var started = false
    private var closed = false

    @Synchronized
    fun start(): Boolean {
        if (closed) return false
        if (started) return true
        return try {
            source.addListener(::publishSnapshot)
            started = true
            publishSnapshot()
            true
        } catch (_: RuntimeException) {
            try { source.removeListener() } catch (_: RuntimeException) { }
            started = false
            false
        }
    }

    /**
     * Serialize snapshot delivery with close(): once close() returns, no
     * in-flight callback can still publish a stale route to the consumer.
     */
    @Synchronized
    private fun publishSnapshot() {
        if (!started || closed) return
        val snapshot = try {
            source.snapshot()
        } catch (_: RuntimeException) {
            null
        }
        try {
            onRouteChanged(snapshot)
        } catch (_: RuntimeException) {
            // Consumer errors must not break Android's audio-routing callback.
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        if (started) {
            try { source.removeListener() } catch (_: RuntimeException) { }
        }
        started = false
    }
}

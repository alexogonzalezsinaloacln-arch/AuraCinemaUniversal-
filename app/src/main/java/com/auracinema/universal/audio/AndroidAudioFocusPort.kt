package com.auracinema.universal.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build

/**
 * Android audio-focus adapter. It requests media focus only; it does not
 * start, pause, resume or change the volume of a player.
 */
class AndroidAudioFocusPort(context: Context) : AuraAudioFocusPort {
    private val audioManager = context.applicationContext
        .getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Volatile private var callback: ((AuraAudioFocusChange) -> Unit)? = null
    private var focusRequest: AudioFocusRequest? = null
    private var requestGranted = false

    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        val normalized = when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> AuraAudioFocusChange.GAIN
            AudioManager.AUDIOFOCUS_LOSS -> AuraAudioFocusChange.LOSS
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> AuraAudioFocusChange.LOSS_TRANSIENT
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
                AuraAudioFocusChange.LOSS_TRANSIENT_CAN_DUCK
            else -> AuraAudioFocusChange.UNKNOWN
        }
        callback?.invoke(normalized)
    }

    @Synchronized
    override fun request(onChange: (AuraAudioFocusChange) -> Unit): Boolean {
        if (requestGranted) return true
        val manager = audioManager ?: return false
        callback = onChange
        val result = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(listener)
                    .build()
                focusRequest = request
                manager.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    listener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (_: RuntimeException) {
            AudioManager.AUDIOFOCUS_REQUEST_FAILED
        }
        requestGranted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!requestGranted) callback = null
        return requestGranted
    }

    @Synchronized
    override fun abandon() {
        val manager = audioManager
        if (manager != null && requestGranted) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    focusRequest?.let { manager.abandonAudioFocusRequest(it) }
                } else {
                    @Suppress("DEPRECATION")
                    manager.abandonAudioFocus(listener)
                }
            } catch (_: RuntimeException) {
                // Best-effort cleanup; clear local ownership regardless.
            }
        }
        requestGranted = false
        focusRequest = null
        callback = null
    }
}

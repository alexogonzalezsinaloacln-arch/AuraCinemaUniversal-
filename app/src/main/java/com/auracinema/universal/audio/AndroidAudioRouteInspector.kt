package com.auracinema.universal.audio

import android.media.AudioDeviceInfo
import android.media.AudioTrack
import com.auracinema.universal.core.audio.AudioEvidenceLevel
import com.auracinema.universal.core.audio.AudioRouteSnapshot
import com.auracinema.universal.core.audio.AudioRouteType
import com.auracinema.universal.core.audio.AudioSignalFormat

/**
 * Inspects the device currently routed to an AURA-owned AudioTrack.
 *
 * This intentionally does not enumerate all connected outputs and call them
 * active. A null routedDevice means that this track has no reported route.
 * Signal format is supplied by the playback pipeline; it is never inferred
 * from a device name or from the list of supported encodings.
 */
class AndroidAudioRouteInspector {
    fun snapshotForTrack(
        track: AudioTrack,
        signalFormat: AudioSignalFormat = AudioSignalFormat.UNKNOWN
    ): AudioRouteSnapshot? {
        val device = track.routedDevice ?: return null
        return AudioRouteSnapshot(
            routeId = "android-audio-device:${device.id}",
            type = AndroidAudioDeviceTypeMapper.map(device.type),
            connected = true,
            channelCount = track.channelCount.takeIf { it in 1..32 },
            sampleRateHz = track.sampleRate.takeIf { it in 8_000..768_000 },
            bitDepth = null,
            signalFormat = signalFormat,
            evidence = AudioEvidenceLevel.OS_REPORTED
        )
    }
}

/** Conservative mapping: generic HDMI/digital outputs are not mislabeled as ARC/eARC. */
internal object AndroidAudioDeviceTypeMapper {
    fun map(platformType: Int): AudioRouteType = when (platformType) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioRouteType.BLUETOOTH

        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_AUX_LINE,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> AudioRouteType.ANALOG

        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
        AudioDeviceInfo.TYPE_USB_HEADSET -> AudioRouteType.USB_DAC

        AudioDeviceInfo.TYPE_HDMI_ARC -> AudioRouteType.HDMI_ARC
        AudioDeviceInfo.TYPE_HDMI_EARC -> AudioRouteType.HDMI_EARC

        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> AudioRouteType.BUILT_IN

        else -> AudioRouteType.UNKNOWN
    }
}

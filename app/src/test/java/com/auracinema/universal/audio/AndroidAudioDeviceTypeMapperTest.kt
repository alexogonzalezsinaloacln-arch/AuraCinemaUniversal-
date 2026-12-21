package com.auracinema.universal.audio

import android.media.AudioDeviceInfo
import com.auracinema.universal.core.audio.AudioRouteType
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAudioDeviceTypeMapperTest {
    @Test fun mapsBluetoothOutputs() {
        assertEquals(AudioRouteType.BLUETOOTH, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
        assertEquals(AudioRouteType.BLUETOOTH, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_BLE_HEADSET))
    }

    @Test fun mapsAnalogAndUsbOutputs() {
        assertEquals(AudioRouteType.ANALOG, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_LINE_ANALOG))
        assertEquals(AudioRouteType.ANALOG, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_WIRED_HEADPHONES))
        assertEquals(AudioRouteType.USB_DAC, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_USB_DEVICE))
        assertEquals(AudioRouteType.USB_DAC, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_USB_HEADSET))
    }

    @Test fun distinguishesArcAndEarcFromGenericHdmi() {
        assertEquals(AudioRouteType.HDMI_ARC, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_HDMI_ARC))
        assertEquals(AudioRouteType.HDMI_EARC, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_HDMI_EARC))
        assertEquals(AudioRouteType.UNKNOWN, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_HDMI))
    }

    @Test fun unknownAndBuiltInTypesAreNotMisclassified() {
        assertEquals(AudioRouteType.UNKNOWN, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_UNKNOWN))
        assertEquals(AudioRouteType.BUILT_IN, AndroidAudioDeviceTypeMapper.map(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER))
    }
}

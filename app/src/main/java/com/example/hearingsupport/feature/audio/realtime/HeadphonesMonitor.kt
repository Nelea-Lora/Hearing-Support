package com.example.hearingsupport.feature.audio.realtime

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HeadphonesMonitor @Inject constructor(
    @ApplicationContext context: Context
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val _isConnected = MutableStateFlow(hasHeadphonesConnected())
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refresh()
        }
    }

    init {
        audioManager.registerAudioDeviceCallback(callback, null)
    }

    fun hasHeadphonesConnected(): Boolean {
        return audioManager
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .any { it.isHeadphonesOutput() }
    }

    private fun refresh() {
        _isConnected.value = hasHeadphonesConnected()
    }

    private fun AudioDeviceInfo.isHeadphonesOutput(): Boolean {
        return when (type) {
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_USB_HEADSET -> true
            else -> {
                val isHearingAid = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    type == AudioDeviceInfo.TYPE_HEARING_AID
                val isBleHeadset = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    type == AudioDeviceInfo.TYPE_BLE_HEADSET
                isHearingAid || isBleHeadset
            }
        }
    }
}

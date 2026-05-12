package com.example.hearingsupport.domain.call

import com.example.hearingsupport.feature.call.CallStatus
import kotlinx.coroutines.flow.StateFlow

interface AgoraCallManager {
    val connectionState: StateFlow<CallStatus>
    val isAudioProcessingEnabled: StateFlow<Boolean>
    val lastErrorMessage: StateFlow<String?>
    suspend fun joinCall(channelName: String, token: String?, uid: Int)
    fun setMicEnabled(enabled: Boolean)
    fun setAudioProcessingEnabled(enabled: Boolean)
    fun hangUp()
}

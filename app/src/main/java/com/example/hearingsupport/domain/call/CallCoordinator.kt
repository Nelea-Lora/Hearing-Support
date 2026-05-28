package com.example.hearingsupport.domain.call

import com.example.hearingsupport.feature.call.CallUiState
import kotlinx.coroutines.flow.StateFlow

interface CallCoordinator {
    val uiState: StateFlow<CallUiState>
    suspend fun startOutgoingCall(calleeUserId: String, calleeName: String)
    fun prepareIncomingCall(callId: String, callerId: String, callerName: String, channelName: String)
    suspend fun acceptIncomingCall(callId: String, peerUserId: String, peerName: String, offerSdp: String)
    fun rejectIncomingCall(callId: String)
    fun toggleMic()
    fun toggleAudioProcessing()
    fun hangUp()
    fun startIncomingObserver()
    fun clearForLogout()
}

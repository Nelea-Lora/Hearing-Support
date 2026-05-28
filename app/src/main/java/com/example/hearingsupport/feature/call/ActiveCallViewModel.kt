package com.example.hearingsupport.feature.call

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hearingsupport.domain.call.CallCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ActiveCallViewModel @Inject constructor(
    private val callCoordinator: CallCoordinator
) : ViewModel() {

    val uiState: StateFlow<CallUiState> = callCoordinator.uiState

    fun startIncomingObserver() {
        callCoordinator.startIncomingObserver()
    }

    fun prepareIncomingCall(request: IncomingCallLaunchRequest) {
        callCoordinator.prepareIncomingCall(
            callId = request.callId,
            callerId = request.callerId,
            callerName = request.callerName,
            channelName = request.channelName
        )
    }

    fun acceptIncoming() {
        val state = uiState.value
        val callId = state.callId ?: return
        val peerUserId = state.peerUserId ?: return

        viewModelScope.launch {
            callCoordinator.acceptIncomingCall(
                callId = callId,
                peerUserId = peerUserId,
                peerName = state.peerName,
                offerSdp = ""
            )
        }
    }

    fun toggleMic() {
        callCoordinator.toggleMic()
    }

    fun toggleAudioProcessing() {
        callCoordinator.toggleAudioProcessing()
    }

    fun hangUp() {
        callCoordinator.hangUp()
    }
}

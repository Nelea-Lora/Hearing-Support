package com.example.hearingsupport.feature.call

data class CallUiState(
    val callId: String? = null,
    val channelName: String = "",
    val peerUserId: String? = null,
    val peerName: String = "",
    val direction: CallDirection? = null,
    val status: CallStatus = CallStatus.IDLE,
    val isMicEnabled: Boolean = true,
    val isAudioProcessingEnabled: Boolean = false,
    val hasHearingProfile: Boolean = false,
    val transcriptionText: String = "",
    val isTranscriptionActive: Boolean = false,
    val transcriptionError: String? = null,
    val error: String? = null
)

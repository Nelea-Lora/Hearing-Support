package com.example.hearingsupport.domain.call

interface IncomingCallNotifier {
    fun showIncomingCall(
        callId: String,
        callerName: String,
        channelName: String,
        callerId: String,
        showNotification: Boolean
    )

    fun clearIncomingCall()
    fun getNotificationAvailability(): IncomingCallNotificationAvailability
}

data class IncomingCallNotificationAvailability(
    val canShowNotification: Boolean,
    val message: String? = null
)

package com.example.hearingsupport.domain.call

interface IncomingCallNotifier {
    fun showIncomingCall(callId: String, callerName: String, showNotification: Boolean)
    fun clearIncomingCall()
}

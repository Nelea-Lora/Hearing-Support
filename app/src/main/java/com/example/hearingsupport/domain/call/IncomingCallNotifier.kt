package com.example.hearingsupport.domain.call

interface IncomingCallNotifier {
    fun showIncomingCall(callId: String, callerName: String)
    fun clearIncomingCall()
}
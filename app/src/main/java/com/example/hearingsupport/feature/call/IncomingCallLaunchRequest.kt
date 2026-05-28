package com.example.hearingsupport.feature.call

data class IncomingCallLaunchRequest(
    val requestId: Long,
    val callId: String,
    val channelName: String,
    val callerId: String,
    val callerName: String
)

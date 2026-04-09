package com.example.hearingsupport.data.remote

data class SignalingSession(
    val callId: String = "",
    val callerUserId: String = "",
    val calleeUserId: String = "",
    val callerName: String = "",
    val channelName: String = "",
    val agoraToken: String? = null,
    val status: String = ""
)
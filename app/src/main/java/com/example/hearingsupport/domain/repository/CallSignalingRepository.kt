package com.example.hearingsupport.domain.repository

import com.example.hearingsupport.data.remote.SignalingSession
import kotlinx.coroutines.flow.Flow

interface CallSignalingRepository {
    suspend fun createOutgoingCall(
        callerUserId: String,
        calleeUserId: String,
        callerName: String,
        channelName: String,
        agoraToken: String?
    ): String

    suspend fun updateStatus(callId: String, status: String)

    fun observeSession(callId: String): Flow<SignalingSession?>

    fun observeIncomingCalls(calleeUserId: String): Flow<List<SignalingSession>>

    suspend fun endCall(callId: String)
}
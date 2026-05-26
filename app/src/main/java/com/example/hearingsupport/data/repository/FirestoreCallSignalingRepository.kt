package com.example.hearingsupport.data.repository

import android.util.Log
import com.example.hearingsupport.data.remote.SignalingSession
import com.example.hearingsupport.domain.repository.CallSignalingRepository
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Singleton
class FirestoreCallSignalingRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) : CallSignalingRepository {

    private val callsCollection = firestore.collection("calls")

    override suspend fun createOutgoingCall(
        callerUserId: String,
        calleeUserId: String,
        callerName: String,
        channelName: String,
        agoraToken: String?
    ): String {
        val callId = callsCollection.document().id

        val session = SignalingSession(
            callId = callId,
            callerUserId = callerUserId,
            calleeUserId = calleeUserId,
            callerName = callerName,
            channelName = channelName,
            agoraToken = agoraToken,
            status = "ringing"
        )

        callsCollection
            .document(callId)
            .set(session)
            .await()

        return callId
    }

    override suspend fun updateStatus(callId: String, status: String) {
        callsCollection
            .document(callId)
            .update("status", status)
            .await()
    }

    override fun observeSession(callId: String): Flow<SignalingSession?> = callbackFlow {
        val registration = callsCollection
            .document(callId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Call session listener stopped for callId=$callId", error)
                    trySend(null)
                    close()
                    return@addSnapshotListener
                }

                trySend(snapshot?.toObject(SignalingSession::class.java))
            }

        awaitClose {
            registration.remove()
        }
    }

    override fun observeIncomingCalls(calleeUserId: String): Flow<List<SignalingSession>> = callbackFlow {
        val registration = callsCollection
            .whereEqualTo("calleeUserId", calleeUserId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Incoming calls listener stopped for calleeUserId=$calleeUserId", error)
                    trySend(emptyList())
                    close()
                    return@addSnapshotListener
                }

                val items = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toObject(SignalingSession::class.java) }
                    .filter { session ->
                        session.status.equals("ringing", ignoreCase = true)
                    }

                trySend(items)
            }

        awaitClose {
            registration.remove()
        }
    }

    override suspend fun endCall(callId: String) {
        callsCollection
            .document(callId)
            .update("status", "ended")
            .await()
    }

    private companion object {
        const val TAG = "CallSignalingRepo"
    }
}

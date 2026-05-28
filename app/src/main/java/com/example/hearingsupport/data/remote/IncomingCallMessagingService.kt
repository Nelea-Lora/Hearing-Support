package com.example.hearingsupport.data.remote

import android.util.Log
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class IncomingCallMessagingService : FirebaseMessagingService() {

    @Inject lateinit var incomingCallNotifier: IncomingCallNotifier

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val callId = data[KEY_CALL_ID].orEmpty()
        val callerName = data[KEY_CALLER_NAME].orEmpty()
        val channelName = data[KEY_CHANNEL_NAME].orEmpty()
        val callerId = data[KEY_CALLER_ID].orEmpty()

        if (
            callId.isBlank() ||
            callerName.isBlank() ||
            channelName.isBlank() ||
            callerId.isBlank()
        ) {
            Log.w(TAG, "Incoming call FCM ignored because required data fields are missing")
            return
        }

        incomingCallNotifier.showIncomingCall(
            callId = callId,
            callerName = callerName,
            channelName = channelName,
            callerId = callerId,
            showNotification = true
        )
    }

    private companion object {
        const val TAG = "IncomingCallFcm"
        const val KEY_CALL_ID = "callId"
        const val KEY_CALLER_NAME = "callerName"
        const val KEY_CHANNEL_NAME = "channelName"
        const val KEY_CALLER_ID = "callerId"
    }
}

package com.example.hearingsupport.feature.call

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.hearingsupport.domain.call.CallCoordinator
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class IncomingCallActionReceiver : BroadcastReceiver() {

    @Inject lateinit var callCoordinator: CallCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != CallNotificationIntent.ACTION_REJECT_INCOMING_CALL) {
            return
        }

        val callId = intent.getStringExtra(CallNotificationIntent.EXTRA_CALL_ID).orEmpty()
        if (callId.isNotBlank()) {
            callCoordinator.rejectIncomingCall(callId)
        }
    }
}

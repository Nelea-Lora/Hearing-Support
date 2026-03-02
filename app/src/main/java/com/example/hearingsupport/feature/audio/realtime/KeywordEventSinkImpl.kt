package com.example.hearingsupport.feature.audio.realtime

import android.Manifest
import androidx.annotation.RequiresPermission
import kotlin.math.abs

class KeywordEventSinkImpl(
    private val booster: Booster,
    private val notifications: NotificationDispatcher
) : KeywordEventSink {
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onKeywordDetected(action: KeywordAction, confidence: Float?) {
        booster.boost(action.gainDb, action.boostDurationMs)

        val title = "Keyword detected"
        val text = action.phrase

        when (action.notifyMode) {
            1 -> notifications.notifyMessage(
                id = stableId(action.keywordId),
                title = title,
                text = text,
                vibrate = action.notifyVibrate,
                soundUri = action.notifySoundUri
            )
            2 -> notifications.notifyAlarm(
                id = stableId(action.keywordId),
                title = title,
                text = text,
                vibrate = action.notifyVibrate,
                soundUri = action.notifySoundUri
            )
        }
    }

    private fun stableId(id: Long): Int {
        return abs(id.toInt())
    }
}
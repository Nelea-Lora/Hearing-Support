package com.example.hearingsupport.feature.audio.yamnet

import android.Manifest
import androidx.annotation.RequiresPermission
import com.example.hearingsupport.domain.repository.TrackedSoundItem
import com.example.hearingsupport.domain.repository.TrackedSoundNotifyMode
import com.example.hearingsupport.feature.audio.keyword.NotificationDispatcher
import com.example.hearingsupport.feature.audio.realtime.engine.Booster
import kotlin.math.abs

class TrackedSoundEventSinkImpl(
    private val booster: Booster,
    private val notifications: NotificationDispatcher
) {
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun onSoundDetected(item: TrackedSoundItem, metadata: YamnetTrackedSound) {
        booster.boost(item.gainDb, SOUND_GAIN_DURATION_MS)

        when (item.notifyMode) {
            TrackedSoundNotifyMode.VIBRATION -> notifications.vibrateOnly()
            TrackedSoundNotifyMode.MESSAGE -> notifications.notifyMessage(
                id = stableId(item.id),
                title = "\u041e\u0431\u043d\u0430\u0440\u0443\u0436\u0435\u043d \u0437\u0432\u0443\u043a",
                text = metadata.title,
                vibrate = false,
                soundUri = null
            )
        }
    }

    private fun stableId(id: Long): Int {
        return abs(id.toInt())
    }

    private companion object {
        const val SOUND_GAIN_DURATION_MS = 10_000L
    }
}

package com.example.hearingsupport.feature.audio.realtime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.hearingsupport.feature.audio.keyword.ServiceActions
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListeningServiceController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val headphonesMonitor: HeadphonesMonitor,
    private val realtimeServiceState: RealtimeServiceState
) {
    fun start() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)==
                PackageManager.PERMISSION_GRANTED
        if (!ok) return
        if (!headphonesMonitor.hasHeadphonesConnected()) {
            realtimeServiceState.showMessage(HEADPHONES_REQUIRED_MESSAGE)
            return
        }
        val i = Intent(context, ListeningService::class.java).apply {
            setAction(ServiceActions.ACTION_START)
        }
        ContextCompat.startForegroundService(context, i)
    }

    fun stop() {
        val i = Intent(context, ListeningService::class.java).apply {
            setAction(ServiceActions.ACTION_STOP)
        }
        context.startService(i)
    }

    fun setFilterEnabled(enabled: Boolean) {
        val i = Intent(context, ListeningService::class.java).apply {
            action = ServiceActions.ACTION_SET_FILTER_ENABLED
            putExtra(ServiceActions.EXTRA_FILTER_ENABLED, enabled)
        }
        context.startService(i)
    }

    fun setSituationVolume(volume: Float) {
        val i = Intent(context, ListeningService::class.java).apply {
            action = ServiceActions.ACTION_SET_SITUATION_VOLUME
            putExtra(ServiceActions.EXTRA_SITUATION_VOLUME, volume)
        }
        context.startService(i)
    }

    fun setSpeechToTextEnabled(enabled: Boolean) {
        val i = Intent(context, ListeningService::class.java).apply {
            action = ServiceActions.ACTION_SET_SPEECH_TO_TEXT_ENABLED
            putExtra(ServiceActions.EXTRA_SPEECH_TO_TEXT_ENABLED, enabled)
        }
        context.startService(i)
    }

    fun showMessage(message: String) {
        realtimeServiceState.showMessage(message)
    }

    private companion object {
        const val HEADPHONES_REQUIRED_MESSAGE =
            "Подключите наушники, чтобы включить обработку звука в реальном времени."
    }
}

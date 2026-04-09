package com.example.hearingsupport.data.remote

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.example.hearingsupport.feature.call.CallNotificationIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultIncomingCallNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) : IncomingCallNotifier {

    private val notificationManager = NotificationManagerCompat.from(context)
    private val vibrationPattern = longArrayOf(0, 400, 250, 400, 250, 700)

    override fun showIncomingCall(callId: String, callerName: String, showNotification: Boolean) {
        startVibration()

        if (!showNotification) {
            notificationManager.cancel(NOTIFICATION_ID)
            return
        }

        createChannel()

        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = (
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                putExtra(CallNotificationIntent.EXTRA_OPEN_ACTIVE_CALL, true)
                putExtra(CallNotificationIntent.EXTRA_CALL_ID, callId)
            }

        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("Входящий звонок")
            .setContentText(
                if (callerName.isBlank()) "Кто-то звонит вам" else "$callerName звонит вам"
            )
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }

    override fun clearIncomingCall() {
        notificationManager.cancel(NOTIFICATION_ID)
        getVibrator()?.cancel()
    }

    private fun createChannel() {

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Входящие звонки",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомления о входящих звонках"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = this@DefaultIncomingCallNotifier.vibrationPattern
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun startVibration() {
        val vibrator = getVibrator() ?: return
        vibrator.vibrate(VibrationEffect.createWaveform(vibrationPattern, 0))
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
    }

    private companion object {
        const val CHANNEL_ID = "incoming_calls"
        const val NOTIFICATION_ID = 1001
    }
}

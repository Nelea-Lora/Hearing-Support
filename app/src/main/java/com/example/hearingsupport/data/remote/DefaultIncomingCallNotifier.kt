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
import com.example.hearingsupport.domain.call.IncomingCallNotificationAvailability
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.example.hearingsupport.feature.call.CallNotificationIntent
import com.example.hearingsupport.feature.call.IncomingCallActionReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultIncomingCallNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) : IncomingCallNotifier {

    private val notificationManager = NotificationManagerCompat.from(context)
    private val vibrationPattern = longArrayOf(0, 400, 250, 400, 250, 700)
    private var activeCallId: String? = null

    override fun showIncomingCall(
        callId: String,
        callerName: String,
        channelName: String,
        callerId: String,
        showNotification: Boolean
    ) {
        if (activeCallId != callId) {
            getVibrator()?.cancel()
            activeCallId = callId
            startVibration()
        }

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
                putExtra(CallNotificationIntent.EXTRA_CHANNEL_NAME, channelName)
                putExtra(CallNotificationIntent.EXTRA_CALLER_ID, callerId)
                putExtra(CallNotificationIntent.EXTRA_CALLER_NAME, callerName)
            }

        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                callId.hashCode(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val rejectIntent = Intent(context, IncomingCallActionReceiver::class.java).apply {
            action = CallNotificationIntent.ACTION_REJECT_INCOMING_CALL
            putExtra(CallNotificationIntent.EXTRA_CALL_ID, callId)
            putExtra(CallNotificationIntent.EXTRA_CHANNEL_NAME, channelName)
            putExtra(CallNotificationIntent.EXTRA_CALLER_ID, callerId)
        }
        val rejectPendingIntent = PendingIntent.getBroadcast(
            context,
            callId.hashCode(),
            rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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
            .addAction(
                android.R.drawable.sym_call_incoming,
                "\u041e\u0442\u0432\u0435\u0442\u0438\u044c",
                pendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "\u041e\u0442\u043a\u043b\u043e\u043d\u0438\u0442\u044c",
                rejectPendingIntent
            )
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
        activeCallId = null
        notificationManager.cancel(NOTIFICATION_ID)
        getVibrator()?.cancel()
    }

    override fun getNotificationAvailability(): IncomingCallNotificationAvailability {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return IncomingCallNotificationAvailability(false, "Notifications permission is not granted")
        }

        if (!notificationManager.areNotificationsEnabled()) {
            return IncomingCallNotificationAvailability(false, "App notifications are disabled")
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
            return IncomingCallNotificationAvailability(false, "Incoming calls notification channel is disabled")
        }

        return IncomingCallNotificationAvailability(true)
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

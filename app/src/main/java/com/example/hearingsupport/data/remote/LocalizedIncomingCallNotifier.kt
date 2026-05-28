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
import androidx.core.app.Person
import com.example.hearingsupport.MainActivity
import com.example.hearingsupport.domain.call.IncomingCallNotificationAvailability
import com.example.hearingsupport.domain.call.IncomingCallNotifier
import com.example.hearingsupport.feature.call.CallNotificationIntent
import com.example.hearingsupport.feature.call.IncomingCallActionReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalizedIncomingCallNotifier @Inject constructor(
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
        if (!getNotificationAvailability().canShowNotification) {
            return
        }

        val answerPendingIntent = PendingIntent.getActivity(
            context,
            callId.hashCode(),
            buildAnswerIntent(callId, callerName, channelName, callerId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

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

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(INCOMING_CALL_TITLE)
            .setContentText(
                if (callerName.isBlank()) UNKNOWN_CALLER_TEXT else "$callerName $IS_CALLING_YOU"
            )
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(answerPendingIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setFullScreenIntent(answerPendingIntent, true)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val caller = Person.Builder()
                .setName(callerName.ifBlank { UNKNOWN_CALLER_TEXT })
                .build()
            builder.setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    caller,
                    rejectPendingIntent,
                    answerPendingIntent
                )
            )
        } else {
            builder
                .addAction(
                    android.R.drawable.sym_call_incoming,
                    ANSWER_ACTION_TEXT,
                    answerPendingIntent
                )
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    REJECT_ACTION_TEXT,
                    rejectPendingIntent
                )
        }

        notificationManager.notify(NOTIFICATION_ID, builder.build())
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
            return IncomingCallNotificationAvailability(
                canShowNotification = false,
                message = POST_NOTIFICATIONS_DISABLED_MESSAGE
            )
        }

        if (!notificationManager.areNotificationsEnabled()) {
            return IncomingCallNotificationAvailability(
                canShowNotification = false,
                message = APP_NOTIFICATIONS_DISABLED_MESSAGE
            )
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
            return IncomingCallNotificationAvailability(
                canShowNotification = false,
                message = INCOMING_CALLS_CHANNEL_DISABLED_MESSAGE
            )
        }

        return IncomingCallNotificationAvailability(canShowNotification = true)
    }

    private fun buildAnswerIntent(
        callId: String,
        callerName: String,
        channelName: String,
        callerId: String
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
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
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = this@LocalizedIncomingCallNotifier.vibrationPattern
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
        const val INCOMING_CALL_TITLE = "\u0412\u0445\u043e\u0434\u044f\u0449\u0438\u0439 \u0437\u0432\u043e\u043d\u043e\u043a"
        const val UNKNOWN_CALLER_TEXT = "\u041a\u0442\u043e-\u0442\u043e \u0437\u0432\u043e\u043d\u0438\u0442 \u0432\u0430\u043c"
        const val IS_CALLING_YOU = "\u0437\u0432\u043e\u043d\u0438\u0442 \u0432\u0430\u043c"
        const val ANSWER_ACTION_TEXT = "\u041e\u0442\u0432\u0435\u0442\u0438\u0442\u044c"
        const val REJECT_ACTION_TEXT = "\u041e\u0442\u043a\u043b\u043e\u043d\u0438\u0442\u044c"
        const val CHANNEL_NAME = "\u0412\u0445\u043e\u0434\u044f\u0449\u0438\u0435 \u0437\u0432\u043e\u043d\u043a\u0438"
        const val CHANNEL_DESCRIPTION = "\u0423\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u044f \u043e \u0432\u0445\u043e\u0434\u044f\u0449\u0438\u0445 \u0437\u0432\u043e\u043d\u043a\u0430\u0445"
        const val POST_NOTIFICATIONS_DISABLED_MESSAGE =
            "\u0420\u0430\u0437\u0440\u0435\u0448\u0438\u0442\u0435 \u0443\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u044f, \u0447\u0442\u043e\u0431\u044b \u043d\u0435 \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u0442\u044c \u0432\u0445\u043e\u0434\u044f\u0449\u0438\u0435 \u0437\u0432\u043e\u043d\u043a\u0438"
        const val APP_NOTIFICATIONS_DISABLED_MESSAGE =
            "\u0423\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u044f HearingSupport \u043e\u0442\u043a\u043b\u044e\u0447\u0435\u043d\u044b \u0432 \u0441\u0438\u0441\u0442\u0435\u043c\u0435"
        const val INCOMING_CALLS_CHANNEL_DISABLED_MESSAGE =
            "\u041a\u0430\u043d\u0430\u043b \u00ab\u0412\u0445\u043e\u0434\u044f\u0449\u0438\u0435 \u0437\u0432\u043e\u043d\u043a\u0438\u00bb \u043e\u0442\u043a\u043b\u044e\u0447\u0435\u043d"
    }
}

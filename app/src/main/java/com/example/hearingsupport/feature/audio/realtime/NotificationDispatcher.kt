package com.example.hearingsupport.feature.audio.realtime

import android.Manifest
import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri

class NotificationDispatcher(
    private val context: Context,
    private val channelMessageId: String = "kw_message",
    private val channelAlarmId: String = "kw_alarm"
) {
    fun ensureChannels() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val msg = NotificationChannel(
            channelMessageId,
            "Keyword messages",
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(msg)

        val alarm = NotificationChannel(
            channelAlarmId,
            "Keyword alarms",
            NotificationManager.IMPORTANCE_HIGH
        )
        alarm.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), null)
        nm.createNotificationChannel(alarm)
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun notifyMessage(id: Int, title: String, text: String, vibrate: Boolean, soundUri: String?) {
        val b = NotificationCompat.Builder(context, channelMessageId)
            .setSmallIcon(R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (vibrate) b.setVibrate(longArrayOf(0, 150, 80, 150))
        soundUri?.let { b.setSound(it.toUri()) }

        NotificationManagerCompat.from(context).notify(id, b.build())
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun notifyAlarm(id: Int, title: String, text: String, vibrate: Boolean, soundUri: String?) {
        val b = NotificationCompat.Builder(context, channelAlarmId)
            .setSmallIcon(R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setAutoCancel(true)

        if (vibrate) b.setVibrate(longArrayOf(0, 300, 150, 300))
        b.setSound(soundUri?.toUri() ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))

        NotificationManagerCompat.from(context).notify(id, b.build())
    }
}
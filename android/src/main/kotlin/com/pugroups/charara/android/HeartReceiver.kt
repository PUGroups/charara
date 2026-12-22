package com.pugroups.charara.android

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.pugroups.charara.R

/** Shows "a heart is back" when the alarm set on leaving the game goes off. */
class HeartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "القلوب", NotificationManager.IMPORTANCE_DEFAULT))
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val open = PendingIntent.getActivity(context, 0, Intent(context, AndroidLauncher::class.java), FLAGS)
        builder.setSmallIcon(R.mipmap.ic_launcher_monochrome)
            .setContentTitle("عاد إليك قلب")
            .setContentText("ارجع وأكمل رحلتك.")
            .setContentIntent(open)
            .setAutoCancel(true)
        manager.notify(ID, builder.build())
    }

    companion object {
        private const val CHANNEL = "hearts"
        private const val ID = 1
        private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        /** Sets the reminder `delayMs` from now, or cancels it (and clears a shown one) when 0. */
        fun schedule(context: Context, delayMs: Long) {
            val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = PendingIntent.getBroadcast(context, 0, Intent(context, HeartReceiver::class.java), FLAGS)
            alarms.cancel(pending)
            if (delayMs > 0L) alarms.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + delayMs, pending)
            else (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ID)
        }
    }
}

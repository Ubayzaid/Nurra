package com.nurra.islamic.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class AdhanActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MARK_PRAYER_COMPLETED = "com.nurra.islamic.ACTION_MARK_PRAYER_COMPLETED"
        const val ACTION_SNOOZE_5_MINUTES = "com.nurra.islamic.ACTION_SNOOZE_5_MINUTES"
        const val ACTION_SNOOZE_10_MINUTES = "com.nurra.islamic.ACTION_SNOOZE_10_MINUTES"
        const val ACTION_SNOOZE_15_MINUTES = "com.nurra.islamic.ACTION_SNOOZE_15_MINUTES"
        private const val TAG = "AdhanActionReceiver"
    }

    @SuppressLint("ScheduleExactAlarm")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val prayerName = intent.getStringExtra("EXTRA_PRAYER_NAME") ?: "Salat"
        val notifId = intent.getIntExtra("EXTRA_NOTIF_ID", prayerName.hashCode())

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(notifId)

        val snoozeMinutes = when (action) {
            ACTION_SNOOZE_5_MINUTES -> 5
            ACTION_SNOOZE_10_MINUTES -> 10
            ACTION_SNOOZE_15_MINUTES -> 15
            else -> 10
        }

        if (action.startsWith("com.nurra.islamic.ACTION_SNOOZE")) {
            Log.d(TAG, "Snoozing prayer reminder: $prayerName for $snoozeMinutes minutes")

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val snoozeTimeMs = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)

            val snoozeIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                putExtra("EXTRA_PRAYER_NAME", prayerName)
                putExtra("EXTRA_IS_SNOOZE", true)
            }

            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                prayerName.hashCode() + 500,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        snoozeTimeMs,
                        snoozePendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        snoozeTimeMs,
                        snoozePendingIntent
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error setting snooze alarm: ${e.message}")
            }
        }
    }
}

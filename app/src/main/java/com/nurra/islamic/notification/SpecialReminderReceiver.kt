package com.nurra.islamic.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.nurra.islamic.MainActivity
import com.nurra.islamic.R
import com.nurra.islamic.repository.LocalSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

class SpecialReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val title = intent.getStringExtra("EXTRA_TITLE") ?: "Pengingat Nurra"
        val message = intent.getStringExtra("EXTRA_MESSAGE") ?: "Waktu ibadah dan amalan sunnah."
        val notifId = intent.getIntExtra("EXTRA_NOTIF_ID", 9999)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settingsRepo = LocalSettingsRepository(context)
                val settings = settingsRepo.getSettings().first()

                val shouldShow = when {
                    notifId in 50000..50999 -> settings.isIslamicHolidayReminderEnabled
                    title.contains("Puasa Sunnah", ignoreCase = true) || notifId in 60000..60999 -> {
                        val todayDow = LocalDate.now().dayOfWeek
                        if (todayDow == DayOfWeek.MONDAY || todayDow == DayOfWeek.SUNDAY) {
                            settings.isMondayFastReminderEnabled
                        } else if (todayDow == DayOfWeek.THURSDAY || todayDow == DayOfWeek.WEDNESDAY) {
                            settings.isThursdayFastReminderEnabled
                        } else {
                            true
                        }
                    }
                    title.contains("Jumat Berkah", ignoreCase = true) || notifId in 70000..70999 -> settings.isFridayBlessingReminderEnabled
                    title.contains("Sahur", ignoreCase = true) || notifId == 80001 -> settings.isSahurReminderEnabled
                    title.contains("Berbuka", ignoreCase = true) || notifId == 80002 -> settings.isIftarReminderEnabled
                    else -> true
                }

                if (!shouldShow) {
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(notifId)
                    return@launch
                }

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channelId = "nurra_special_reminders_channel"
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val audioAttributes = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .build()

                    val channel = NotificationChannel(
                        channelId,
                        "Pengingat Hari Besar & Amalan Sunnah",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Notifikasi pengingat Hari Besar Islam, Puasa Sunnah, Jumat Berkah, Sahur, dan Berbuka"
                        enableVibration(true)
                        setSound(soundUri, audioAttributes)
                    }
                    notificationManager.createNotificationChannel(channel)
                }

                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    mainIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_notification_mosque)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setSound(soundUri)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                notificationManager.notify(notifId, notification)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}

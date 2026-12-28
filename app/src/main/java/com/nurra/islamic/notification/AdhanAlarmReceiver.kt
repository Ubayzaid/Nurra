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
import android.util.Log
import androidx.core.app.NotificationCompat
import com.nurra.islamic.MainActivity
import com.nurra.islamic.R
import com.nurra.islamic.model.AVAILABLE_ADHAN_SOUNDS
import com.nurra.islamic.repository.LocalLocationRepository
import com.nurra.islamic.repository.LocalPrayerRepository
import com.nurra.islamic.repository.LocalSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settingsRepo = LocalSettingsRepository(context)
                val settings = settingsRepo.getSettings().first()

                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    Log.d("AdhanAlarmReceiver", "Device rebooted. BOOT_COMPLETED received. Rescheduling all alarms.")
                    val locationRepo = LocalLocationRepository(context)
                    val activeLoc = locationRepo.getActiveLocation().first()
                    val prayerRepo = LocalPrayerRepository(context)
                    val schedule = prayerRepo.getDailySchedule(activeLoc.apiCityId, activeLoc.timezoneId, "0").first()
                    NotificationScheduler(context).scheduleAllReminders(schedule, settings)
                    return@launch
                }

                val prayerName = intent.getStringExtra("EXTRA_PRAYER_NAME") ?: return@launch
                val soundId = intent.getStringExtra("EXTRA_SOUND_ID") ?: "MAKKAH"
                val isPrePrayer = intent.getBooleanExtra("EXTRA_IS_PRE_PRAYER", false)
                val isSnooze = intent.getBooleanExtra("EXTRA_IS_SNOOZE", false)
                val minutesBefore = intent.getIntExtra("EXTRA_PRE_MINUTES", 5)
                val nextPrayerName = intent.getStringExtra("EXTRA_NEXT_PRAYER_NAME")
                val nextPrayerTime = intent.getStringExtra("EXTRA_NEXT_PRAYER_TIME")

                // Single source of truth check
                if (!settings.isAdhanNotificationEnabled && !isSnooze) {
                    Log.d("AdhanAlarmReceiver", "Adhan notifications are disabled in settings. Skipping.")
                    return@launch
                }

                val cleanName = prayerName.lowercase().replace("salat", "").replace("shalat", "").trim()
                val isPrayerEnabled = when (cleanName) {
                    "subuh" -> settings.isSubuhNotifEnabled
                    "dzuhur", "zuhur" -> settings.isDzuhurNotifEnabled
                    "ashar", "asar" -> settings.isAsharNotifEnabled
                    "maghrib", "magrib" -> settings.isMaghribNotifEnabled
                    "isya" -> settings.isIsyaNotifEnabled
                    else -> true
                }

                if (!isPrayerEnabled && !isSnooze) {
                    Log.d("AdhanAlarmReceiver", "Notification disabled for prayer: $prayerName. Skipping.")
                    return@launch
                }

                if (isPrePrayer && !settings.isPrePrayerReminderEnabled) {
                    Log.d("AdhanAlarmReceiver", "Pre-prayer reminders disabled in settings. Skipping.")
                    return@launch
                }

                val notifId = prayerName.hashCode() + if (isPrePrayer) 100 else 0

                Log.d("AdhanAlarmReceiver", "Adhan Alarm Fired for: $prayerName (soundId = $soundId, isPre = $isPrePrayer, isSnooze = $isSnooze)")

                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channelId = "nurra_adhan_channel_$soundId"

                val selectedOption = AVAILABLE_ADHAN_SOUNDS.find { it.id.equals(soundId, ignoreCase = true) }
                    ?: AVAILABLE_ADHAN_SOUNDS.first()

                val soundUri: Uri = if (selectedOption.rawResId != null) {
                    Uri.parse("android.resource://${context.packageName}/${selectedOption.rawResId}")
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val audioAttributes = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .build()

                    val channel = NotificationChannel(
                        channelId,
                        "Pengingat Adzan (${selectedOption.name})",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Notifikasi pengingat waktu adzan dan salat 5 waktu"
                        enableVibration(true)
                        setSound(soundUri, audioAttributes)
                    }
                    notificationManager.createNotificationChannel(channel)
                }

                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pendingMainIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    mainIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                // Action 1: Tunda 10 Menit
                val snooze10Intent = Intent(context, AdhanActionReceiver::class.java).apply {
                    action = AdhanActionReceiver.ACTION_SNOOZE_10_MINUTES
                    putExtra("EXTRA_PRAYER_NAME", prayerName)
                    putExtra("EXTRA_NOTIF_ID", notifId)
                }
                val snooze10Pi = PendingIntent.getBroadcast(context, notifId + 4000, snooze10Intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

                // Action 2: Sudah Shalat
                val markCompletedIntent = Intent(context, AdhanActionReceiver::class.java).apply {
                    action = AdhanActionReceiver.ACTION_MARK_PRAYER_COMPLETED
                    putExtra("EXTRA_PRAYER_NAME", prayerName)
                    putExtra("EXTRA_NOTIF_ID", notifId)
                }
                val markCompletedPi = PendingIntent.getBroadcast(context, notifId + 1000, markCompletedIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

                val cleanPrayerName = prayerName.replace("Salat", "", ignoreCase = true).replace("Shalat", "", ignoreCase = true).trim()

                val title = cleanPrayerName

                val body = when {
                    isSnooze -> "Waktu $cleanPrayerName (Tunda)."
                    isPrePrayer -> "Waktu salat $cleanPrayerName akan tiba dalam $minutesBefore menit. Persiapkan diri untuk menunaikan salat."
                    else -> {
                        val nextInfo = if (!nextPrayerName.isNullOrBlank() && !nextPrayerTime.isNullOrBlank()) {
                            val cleanTime = nextPrayerTime.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim()
                            val timeParts = cleanTime.split(":")
                            val countdownStr = if (timeParts.size == 2) {
                                val nextH = timeParts[0].toIntOrNull() ?: 0
                                val nextM = timeParts[1].toIntOrNull() ?: 0
                                val calNext = Calendar.getInstance().apply {
                                    set(Calendar.HOUR_OF_DAY, nextH)
                                    set(Calendar.MINUTE, nextM)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                if (calNext.timeInMillis <= System.currentTimeMillis()) {
                                    calNext.add(Calendar.DAY_OF_YEAR, 1)
                                }
                                val diffMs = calNext.timeInMillis - System.currentTimeMillis()
                                val totalSecs = (diffMs / 1000).coerceAtLeast(0)
                                val hh = totalSecs / 3600
                                val mm = (totalSecs % 3600) / 60
                                val ss = totalSecs % 60
                                String.format(Locale.getDefault(), "%02d:%02d:%02d", hh, mm, ss)
                            } else "00:00:00"
                            " Berikutnya: $nextPrayerName pukul $cleanTime · $countdownStr lagi"
                        } else ""
                        "Waktu $cleanPrayerName telah tiba.$nextInfo"
                    }
                }

                val notificationBuilder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_notification_mosque)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setSound(soundUri)
                    .setAutoCancel(true)
                    .setContentIntent(pendingMainIntent)
                    .addAction(0, "Tunda 10 Menit", snooze10Pi)
                    .addAction(0, "Sudah Shalat", markCompletedPi)

                notificationManager.notify(notifId, notificationBuilder.build())
            } catch (e: Exception) {
                Log.e("AdhanAlarmReceiver", "Error handling broadcast: ${e.message}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

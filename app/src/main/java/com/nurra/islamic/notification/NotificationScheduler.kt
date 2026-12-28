package com.nurra.islamic.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.nurra.islamic.model.DailyPrayerSchedule
import com.nurra.islamic.repository.AppSettings
import com.nurra.islamic.util.HijriCalendarUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Calendar

class NotificationScheduler(private val context: Context) {

    private val TAG = "NurraNotifScheduler"
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleAllReminders(
        schedule: DailyPrayerSchedule,
        settings: AppSettings
    ) {
        // 1. Schedule Adhan and Pre-Prayer Alarms
        schedulePrayerAlarms(schedule, settings)

        // 2. Schedule Islamic Holiday Reminders
        if (settings.isIslamicHolidayReminderEnabled) {
            scheduleIslamicHolidayReminders(settings)
        }

        // 3. Schedule Sunnah Fasting Reminders (Mon/Thu)
        scheduleSunnahFastingReminders(settings)

        // 4. Schedule Friday Blessings Reminders
        if (settings.isFridayBlessingReminderEnabled) {
            scheduleFridayBlessingReminders(settings)
        }

        // 5. Schedule Sahur & Iftar Reminders
        scheduleSahurAndIftarReminders(schedule, settings)
    }

    @SuppressLint("ScheduleExactAlarm")
    fun schedulePrayerAlarms(
        schedule: DailyPrayerSchedule,
        settings: AppSettings
    ) {
        if (!settings.isAdhanNotificationEnabled) {
            cancelAllAlarms()
            return
        }

        val now = Calendar.getInstance()
        val prayerList = schedule.prayerList

        prayerList.forEachIndexed { index, item ->
            val prayerName = item.name
            val isEnabledForPrayer = when (prayerName.lowercase()) {
                "subuh" -> settings.isSubuhNotifEnabled
                "dzuhur", "zuhur" -> settings.isDzuhurNotifEnabled
                "ashar", "asar" -> settings.isAsharNotifEnabled
                "maghrib", "magrib" -> settings.isMaghribNotifEnabled
                "isya" -> settings.isIsyaNotifEnabled
                else -> false
            }

            val requestCode = prayerName.hashCode()

            if (!isEnabledForPrayer) {
                cancelAlarm(requestCode)
                return@forEachIndexed
            }

            // Find next prayer in order (Subuh -> Dzuhur -> Asar -> Maghrib -> Isya -> Subuh)
            val nextItem = if (index < prayerList.size - 1) {
                prayerList[index + 1]
            } else {
                prayerList.first()
            }
            val nextPrayerName = nextItem.name
            val nextPrayerTime = nextItem.time

            // Parse time string e.g. "04:35 WIB"
            val timeParts = item.time.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim().split(":")
            if (timeParts.size == 2) {
                val hour = timeParts[0].toIntOrNull() ?: return@forEachIndexed
                val minute = timeParts[1].toIntOrNull() ?: return@forEachIndexed

                val prayerCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                if (prayerCal.timeInMillis <= now.timeInMillis) {
                    prayerCal.add(Calendar.DAY_OF_YEAR, 1)
                }

                val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                    putExtra("EXTRA_PRAYER_NAME", prayerName)
                    putExtra("EXTRA_SOUND_ID", settings.notificationSoundType)
                    putExtra("EXTRA_IS_PRE_PRAYER", false)
                    putExtra("EXTRA_NEXT_PRAYER_NAME", nextPrayerName)
                    putExtra("EXTRA_NEXT_PRAYER_TIME", nextPrayerTime)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            prayerCal.timeInMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            prayerCal.timeInMillis,
                            pendingIntent
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error scheduling alarm for $prayerName: ${e.message}")
                }

                if (settings.isPrePrayerReminderEnabled) {
                    val preCal = (prayerCal.clone() as Calendar).apply {
                        add(Calendar.MINUTE, -settings.prePrayerMinutes)
                    }
                    if (preCal.timeInMillis > now.timeInMillis) {
                        val preIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                            putExtra("EXTRA_PRAYER_NAME", prayerName)
                            putExtra("EXTRA_SOUND_ID", settings.notificationSoundType)
                            putExtra("EXTRA_IS_PRE_PRAYER", true)
                            putExtra("EXTRA_PRE_MINUTES", settings.prePrayerMinutes)
                        }
                        val prePendingIntent = PendingIntent.getBroadcast(
                            context,
                            requestCode + 100,
                            preIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        try {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                preCal.timeInMillis,
                                prePendingIntent
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Error scheduling pre-prayer alarm for $prayerName: ${e.message}")
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleIslamicHolidayReminders(settings: AppSettings) {
        val today = LocalDate.now()
        for (i in 0..60) {
            val checkDate = today.plusDays(i.toLong())
            val eventTitle = HijriCalendarUtils.getIslamicEventForDate(checkDate)
            if (eventTitle != null) {
                val cleanTitle = eventTitle.replace(Regex("[^A-Za-z0-9\\s()'-]"), "").trim()
                val cal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, checkDate.year)
                    set(Calendar.MONTH, checkDate.monthValue - 1)
                    set(Calendar.DAY_OF_MONTH, checkDate.dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, settings.islamicHolidayReminderHour)
                    set(Calendar.MINUTE, settings.islamicHolidayReminderMinute)
                    set(Calendar.SECOND, 0)
                }
                if (cal.timeInMillis > System.currentTimeMillis()) {
                    val intent = Intent(context, SpecialReminderReceiver::class.java).apply {
                        putExtra("EXTRA_TITLE", cleanTitle)
                        putExtra("EXTRA_MESSAGE", HijriCalendarUtils.getIslamicEventDescription(eventTitle))
                        putExtra("EXTRA_NOTIF_ID", 50000 + i)
                    }
                    val pi = PendingIntent.getBroadcast(context, 50000 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    try {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                    } catch (_: Exception) { }
                }
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleSunnahFastingReminders(settings: AppSettings) {
        val today = LocalDate.now()
        for (i in 0..14) {
            val checkDate = today.plusDays(i.toLong())
            val dayOfWeek = checkDate.dayOfWeek
            val isMondayEve = (dayOfWeek == DayOfWeek.SUNDAY && settings.isMondayFastReminderEnabled)
            val isThursdayEve = (dayOfWeek == DayOfWeek.WEDNESDAY && settings.isThursdayFastReminderEnabled)

            if (isMondayEve || isThursdayEve) {
                val fastDayName = if (isMondayEve) "Senin" else "Kamis"
                val cal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, checkDate.year)
                    set(Calendar.MONTH, checkDate.monthValue - 1)
                    set(Calendar.DAY_OF_MONTH, checkDate.dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, settings.fastingReminderHour)
                    set(Calendar.MINUTE, settings.fastingReminderMinute)
                    set(Calendar.SECOND, 0)
                }
                if (cal.timeInMillis > System.currentTimeMillis()) {
                    val intent = Intent(context, SpecialReminderReceiver::class.java).apply {
                        putExtra("EXTRA_TITLE", "Puasa Sunnah")
                        putExtra("EXTRA_MESSAGE", "Besok adalah puasa sunnah $fastDayName. Jangan lupa sahur dan berniat puasa.")
                        putExtra("EXTRA_NOTIF_ID", 60000 + i)
                    }
                    val pi = PendingIntent.getBroadcast(context, 60000 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    try {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                    } catch (_: Exception) { }
                }
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleFridayBlessingReminders(settings: AppSettings) {
        val today = LocalDate.now()
        for (i in 0..14) {
            val checkDate = today.plusDays(i.toLong())
            if (checkDate.dayOfWeek == DayOfWeek.FRIDAY) {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, checkDate.year)
                    set(Calendar.MONTH, checkDate.monthValue - 1)
                    set(Calendar.DAY_OF_MONTH, checkDate.dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, settings.fridayReminderHour)
                    set(Calendar.MINUTE, settings.fridayReminderMinute)
                    set(Calendar.SECOND, 0)
                }
                if (cal.timeInMillis > System.currentTimeMillis()) {
                    val intent = Intent(context, SpecialReminderReceiver::class.java).apply {
                        putExtra("EXTRA_TITLE", "Jumat Berkah")
                        putExtra("EXTRA_MESSAGE", "Jangan lupa membaca Surah Al-Kahfi dan memperbanyak shalawat. Semoga Jumatmu penuh berkah.")
                        putExtra("EXTRA_NOTIF_ID", 70000 + i)
                    }
                    val pi = PendingIntent.getBroadcast(context, 70000 + i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    try {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                    } catch (_: Exception) { }
                }
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleSahurAndIftarReminders(schedule: DailyPrayerSchedule, settings: AppSettings) {
        val imsakItem = schedule.prayerList.find { it.name.equals("Imsak", ignoreCase = true) } ?: schedule.prayerList.find { it.name.equals("Subuh", ignoreCase = true) }
        val maghribItem = schedule.prayerList.find { it.name.equals("Maghrib", ignoreCase = true) }

        if (settings.isSahurReminderEnabled && imsakItem != null) {
            val cleanImsakTime = imsakItem.time.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim()
            val parts = cleanImsakTime.split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull() ?: 4
                val m = parts[1].toIntOrNull() ?: 30
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    add(Calendar.MINUTE, -settings.sahurMinutesBefore)
                }
                if (cal.timeInMillis <= System.currentTimeMillis()) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                val intent = Intent(context, SpecialReminderReceiver::class.java).apply {
                    putExtra("EXTRA_TITLE", "Sahur")
                    putExtra("EXTRA_MESSAGE", "Waktunya bersiap untuk sahur. Imsak pukul $cleanImsakTime.")
                    putExtra("EXTRA_NOTIF_ID", 80001)
                }
                val pi = PendingIntent.getBroadcast(context, 80001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                } catch (_: Exception) { }
            }
        }

        if (settings.isIftarReminderEnabled && maghribItem != null) {
            val parts = maghribItem.time.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim().split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull() ?: 18
                val m = parts[1].toIntOrNull() ?: 0
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                }
                if (cal.timeInMillis <= System.currentTimeMillis()) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                val intent = Intent(context, SpecialReminderReceiver::class.java).apply {
                    putExtra("EXTRA_TITLE", "Berbuka Puasa")
                    putExtra("EXTRA_MESSAGE", "Alhamdulillah, waktu berbuka puasa telah tiba.")
                    putExtra("EXTRA_NOTIF_ID", 80002)
                }
                val pi = PendingIntent.getBroadcast(context, 80002, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                } catch (_: Exception) { }
            }
        }
    }

    fun cancelAlarm(requestCode: Int) {
        val intent = Intent(context, AdhanAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        val prePendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode + 100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(prePendingIntent)
    }

    fun cancelSpecialReminderAlarm(requestCode: Int) {
        val intent = Intent(context, SpecialReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun cancelIslamicHolidayAlarms() {
        for (i in 0..60) {
            cancelSpecialReminderAlarm(50000 + i)
        }
    }

    fun cancelSunnahFastingAlarms() {
        for (i in 0..14) {
            cancelSpecialReminderAlarm(60000 + i)
        }
    }

    fun cancelFridayBlessingAlarms() {
        for (i in 0..14) {
            cancelSpecialReminderAlarm(70000 + i)
        }
    }

    fun cancelSahurAlarm() {
        cancelSpecialReminderAlarm(80001)
    }

    fun cancelIftarAlarm() {
        cancelSpecialReminderAlarm(80002)
    }

    fun cancelAllAlarms() {
        listOf("Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya").forEach { name ->
            cancelAlarm(name.hashCode())
        }
    }
}

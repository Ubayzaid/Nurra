package com.nurra.islamic.repository

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.nurra.islamic.notification.NotificationScheduler

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK, DYNAMIC_LIGHT, DYNAMIC_DARK, AMOLED
}

enum class AppThemeColor(val displayName: String, val primaryColor: Color) {
    EMERALD("Emerald Nurra", Color(0xFF10B981)),
    TEAL("Teal Hijau", Color(0xFF0D9488)),
    INDIGO("Indigo Biru", Color(0xFF6366F1)),
    AMBER("Gold Emas", Color(0xFFF59E0B)),
    ROSE("Rose Merah", Color(0xFFF43F5E))
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appThemeColor: AppThemeColor = AppThemeColor.EMERALD,
    val isDynamicColorEnabled: Boolean = true,
    val isAmoledBlackEnabled: Boolean = false,
    val isAnimationDisabled: Boolean = false,
    val isAutoLocationEnabled: Boolean = true,
    val quranFontSizeSp: Float = 24f,
    val isAdhanNotificationEnabled: Boolean = true,
    val isPrePrayerReminderEnabled: Boolean = true,
    val prePrayerMinutes: Int = 10,
    val isSubuhNotifEnabled: Boolean = true,
    val isDzuhurNotifEnabled: Boolean = true,
    val isAsharNotifEnabled: Boolean = true,
    val isMaghribNotifEnabled: Boolean = true,
    val isIsyaNotifEnabled: Boolean = true,
    val isNotificationSoundEnabled: Boolean = true,
    val notificationSoundType: String = "DEFAULT",
    val isDailyAyahNotificationEnabled: Boolean = true,
    val isTasbihVibrationEnabled: Boolean = true,
    val isTasbihSoundEnabled: Boolean = false,
    val tasbihCountToday: Int = 0,
    val lastReadSurahId: Int = 18,
    val lastReadSurahName: String = "Al-Kahf",
    val lastReadAyahNumber: Int = 10,
    val lastUpdateCheckTimestamp: Long = 0L,
    val isAutoCheckUpdateEnabled: Boolean = true,
    val isUpdateNotificationEnabled: Boolean = true,
    val includeBetaReleases: Boolean = true,
    val isIslamicHolidayReminderEnabled: Boolean = true,
    val islamicHolidayReminderHour: Int = 7,
    val islamicHolidayReminderMinute: Int = 0,
    val isMondayFastReminderEnabled: Boolean = true,
    val isThursdayFastReminderEnabled: Boolean = true,
    val fastingReminderHour: Int = 20,
    val fastingReminderMinute: Int = 0,
    val isFridayBlessingReminderEnabled: Boolean = true,
    val fridayReminderHour: Int = 8,
    val fridayReminderMinute: Int = 0,
    val isSahurReminderEnabled: Boolean = true,
    val sahurMinutesBefore: Int = 30,
    val isIftarReminderEnabled: Boolean = true,
    val isNextAdhanOngoingNotifEnabled: Boolean = true,
    val isDeveloperOptionsActive: Boolean = false
)

interface SettingsRepository {
    fun getSettings(): Flow<AppSettings>
    fun updateThemeMode(mode: AppThemeMode)
    fun updateAppThemeColor(color: AppThemeColor)
    fun toggleDynamicColor(enabled: Boolean)
    fun toggleAmoledBlack(enabled: Boolean)
    fun toggleAnimationDisabled(enabled: Boolean)
    fun toggleAutoLocation(enabled: Boolean)
    fun updateQuranFontSize(sizeSp: Float)
    fun toggleAdhanNotification(enabled: Boolean)
    fun togglePrePrayerReminder(enabled: Boolean)
    fun updatePrePrayerMinutes(minutes: Int)
    fun togglePrayerNotif(prayerName: String, enabled: Boolean)
    fun toggleNotificationSound(enabled: Boolean)
    fun updateNotificationSoundType(type: String)
    fun toggleDailyAyahNotification(enabled: Boolean)
    fun toggleTasbihVibration(enabled: Boolean)
    fun toggleTasbihSound(enabled: Boolean)
    fun updateTasbihCountToday(count: Int)
    fun updateLastReadQuran(surahId: Int, surahName: String, ayahNumber: Int = 1)
    fun updateLastUpdateCheckTimestamp(timestampMs: Long)
    fun toggleAutoCheckUpdate(enabled: Boolean)
    fun toggleUpdateNotification(enabled: Boolean)
    fun toggleIncludeBetaReleases(enabled: Boolean)
    fun toggleIslamicHolidayReminder(enabled: Boolean)
    fun updateIslamicHolidayReminderTime(hour: Int, minute: Int)
    fun toggleMondayFastReminder(enabled: Boolean)
    fun toggleThursdayFastReminder(enabled: Boolean)
    fun updateFastingReminderTime(hour: Int, minute: Int)
    fun toggleFridayBlessingReminder(enabled: Boolean)
    fun updateFridayReminderTime(hour: Int, minute: Int)
    fun toggleSahurReminder(enabled: Boolean)
    fun updateSahurMinutesBefore(minutes: Int)
    fun toggleIftarReminder(enabled: Boolean)
    fun toggleNextAdhanOngoingNotif(enabled: Boolean)
    fun toggleDeveloperOptions(active: Boolean)
}

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nurra_settings")

class LocalSettingsRepository(
    private val context: Context? = null
) : SettingsRepository {

    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_THEME_COLOR = stringPreferencesKey("theme_color")
    private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    private val KEY_AMOLED_BLACK = booleanPreferencesKey("amoled_black")
    private val KEY_ANIMATION_DISABLED = booleanPreferencesKey("animation_disabled")
    private val KEY_AUTO_LOCATION = booleanPreferencesKey("auto_location")
    private val KEY_QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")

    private val KEY_ADHAN_NOTIF = booleanPreferencesKey("adhan_notif")
    private val KEY_PRE_PRAYER_NOTIF = booleanPreferencesKey("pre_prayer_notif")
    private val KEY_PRE_PRAYER_MINUTES = intPreferencesKey("pre_prayer_minutes")

    private val KEY_NOTIF_SUBUH = booleanPreferencesKey("notif_subuh")
    private val KEY_NOTIF_DZUHUR = booleanPreferencesKey("notif_dzuhur")
    private val KEY_NOTIF_ASHAR = booleanPreferencesKey("notif_ashar")
    private val KEY_NOTIF_MAGHRIB = booleanPreferencesKey("notif_maghrib")
    private val KEY_NOTIF_ISYA = booleanPreferencesKey("notif_isya")

    private val KEY_NOTIF_SOUND = booleanPreferencesKey("notif_sound")
    private val KEY_NOTIF_SOUND_TYPE = stringPreferencesKey("notif_sound_type")

    private val KEY_DAILY_AYAH_NOTIF = booleanPreferencesKey("daily_ayah_notif")
    private val KEY_TASBIH_VIBE = booleanPreferencesKey("tasbih_vibe")
    private val KEY_TASBIH_COUNT_TODAY = intPreferencesKey("tasbih_count_today")

    private val KEY_LAST_READ_SURAH_ID = intPreferencesKey("last_read_surah_id")
    private val KEY_LAST_READ_SURAH_NAME = stringPreferencesKey("last_read_surah_name")
    private val KEY_LAST_READ_AYAH_NUMBER = intPreferencesKey("last_read_ayah_number")
    private val KEY_LAST_UPDATE_CHECK_TIMESTAMP = longPreferencesKey("last_update_check_time")

    private val KEY_AUTO_CHECK_UPDATE = booleanPreferencesKey("auto_check_update")
    private val KEY_UPDATE_NOTIF = booleanPreferencesKey("update_notif")
    private val KEY_INCLUDE_BETA = booleanPreferencesKey("include_beta")

    private val KEY_ISLAMIC_HOLIDAY_NOTIF = booleanPreferencesKey("islamic_holiday_notif")
    private val KEY_ISLAMIC_HOLIDAY_HOUR = intPreferencesKey("islamic_holiday_hour")
    private val KEY_ISLAMIC_HOLIDAY_MINUTE = intPreferencesKey("islamic_holiday_minute")

    private val KEY_MONDAY_FAST_NOTIF = booleanPreferencesKey("monday_fast_notif")
    private val KEY_THURSDAY_FAST_NOTIF = booleanPreferencesKey("thursday_fast_notif")
    private val KEY_FASTING_REMINDER_HOUR = intPreferencesKey("fasting_reminder_hour")
    private val KEY_FASTING_REMINDER_MINUTE = intPreferencesKey("fasting_reminder_minute")

    private val KEY_FRIDAY_BLESSING_NOTIF = booleanPreferencesKey("friday_blessing_notif")
    private val KEY_FRIDAY_REMINDER_HOUR = intPreferencesKey("friday_reminder_hour")
    private val KEY_FRIDAY_REMINDER_MINUTE = intPreferencesKey("friday_reminder_minute")

    private val KEY_SAHUR_NOTIF = booleanPreferencesKey("sahur_notif")
    private val KEY_SAHUR_MINUTES_BEFORE = intPreferencesKey("sahur_minutes_before")
    private val KEY_IFTAR_NOTIF = booleanPreferencesKey("iftar_notif")
    private val KEY_NEXT_ADHAN_ONGOING_NOTIF = booleanPreferencesKey("next_adhan_ongoing_notif")
    private val KEY_DEVELOPER_OPTIONS_ACTIVE = booleanPreferencesKey("developer_options_active")

    private val inMemorySettings = MutableStateFlow(AppSettings())

    override fun getSettings(): Flow<AppSettings> {
        if (context == null) return inMemorySettings.asStateFlow()

        return context.dataStore.data.map { prefs ->
            val modeStr = prefs[KEY_THEME_MODE] ?: AppThemeMode.SYSTEM.name
            val mode = try {
                AppThemeMode.valueOf(modeStr)
            } catch (e: Exception) {
                AppThemeMode.SYSTEM
            }

            val colorStr = prefs[KEY_THEME_COLOR] ?: AppThemeColor.EMERALD.name
            val color = try {
                AppThemeColor.valueOf(colorStr)
            } catch (e: Exception) {
                AppThemeColor.EMERALD
            }

            AppSettings(
                themeMode = mode,
                appThemeColor = color,
                isDynamicColorEnabled = prefs[KEY_DYNAMIC_COLOR] ?: true,
                isAmoledBlackEnabled = prefs[KEY_AMOLED_BLACK] ?: false,
                isAnimationDisabled = prefs[KEY_ANIMATION_DISABLED] ?: false,
                isAutoLocationEnabled = prefs[KEY_AUTO_LOCATION] ?: true,
                quranFontSizeSp = prefs[KEY_QURAN_FONT_SIZE] ?: 24f,
                isAdhanNotificationEnabled = prefs[KEY_ADHAN_NOTIF] ?: true,
                isPrePrayerReminderEnabled = prefs[KEY_PRE_PRAYER_NOTIF] ?: true,
                prePrayerMinutes = prefs[KEY_PRE_PRAYER_MINUTES] ?: 10,
                isSubuhNotifEnabled = prefs[KEY_NOTIF_SUBUH] ?: true,
                isDzuhurNotifEnabled = prefs[KEY_NOTIF_DZUHUR] ?: true,
                isAsharNotifEnabled = prefs[KEY_NOTIF_ASHAR] ?: true,
                isMaghribNotifEnabled = prefs[KEY_NOTIF_MAGHRIB] ?: true,
                isIsyaNotifEnabled = prefs[KEY_NOTIF_ISYA] ?: true,
                isNotificationSoundEnabled = prefs[KEY_NOTIF_SOUND] ?: true,
                notificationSoundType = prefs[KEY_NOTIF_SOUND_TYPE] ?: "DEFAULT",
                isDailyAyahNotificationEnabled = prefs[KEY_DAILY_AYAH_NOTIF] ?: true,
                isTasbihVibrationEnabled = prefs[KEY_TASBIH_VIBE] ?: true,
                isTasbihSoundEnabled = false,
                tasbihCountToday = prefs[KEY_TASBIH_COUNT_TODAY] ?: 0,
                lastReadSurahId = prefs[KEY_LAST_READ_SURAH_ID] ?: 18,
                lastReadSurahName = prefs[KEY_LAST_READ_SURAH_NAME] ?: "Al-Kahf",
                lastReadAyahNumber = prefs[KEY_LAST_READ_AYAH_NUMBER] ?: 10,
                lastUpdateCheckTimestamp = prefs[KEY_LAST_UPDATE_CHECK_TIMESTAMP] ?: 0L,
                isAutoCheckUpdateEnabled = prefs[KEY_AUTO_CHECK_UPDATE] ?: true,
                isUpdateNotificationEnabled = prefs[KEY_UPDATE_NOTIF] ?: true,
                includeBetaReleases = prefs[KEY_INCLUDE_BETA] ?: true,
                isIslamicHolidayReminderEnabled = prefs[KEY_ISLAMIC_HOLIDAY_NOTIF] ?: true,
                islamicHolidayReminderHour = prefs[KEY_ISLAMIC_HOLIDAY_HOUR] ?: 7,
                islamicHolidayReminderMinute = prefs[KEY_ISLAMIC_HOLIDAY_MINUTE] ?: 0,
                isMondayFastReminderEnabled = prefs[KEY_MONDAY_FAST_NOTIF] ?: true,
                isThursdayFastReminderEnabled = prefs[KEY_THURSDAY_FAST_NOTIF] ?: true,
                fastingReminderHour = prefs[KEY_FASTING_REMINDER_HOUR] ?: 20,
                fastingReminderMinute = prefs[KEY_FASTING_REMINDER_MINUTE] ?: 0,
                isFridayBlessingReminderEnabled = prefs[KEY_FRIDAY_BLESSING_NOTIF] ?: true,
                fridayReminderHour = prefs[KEY_FRIDAY_REMINDER_HOUR] ?: 8,
                fridayReminderMinute = prefs[KEY_FRIDAY_REMINDER_MINUTE] ?: 0,
                isSahurReminderEnabled = prefs[KEY_SAHUR_NOTIF] ?: true,
                sahurMinutesBefore = prefs[KEY_SAHUR_MINUTES_BEFORE] ?: 30,
                isIftarReminderEnabled = prefs[KEY_IFTAR_NOTIF] ?: true,
                isNextAdhanOngoingNotifEnabled = prefs[KEY_NEXT_ADHAN_ONGOING_NOTIF] ?: true,
                isDeveloperOptionsActive = prefs[KEY_DEVELOPER_OPTIONS_ACTIVE] ?: false
            )
        }
    }

    override fun updateThemeMode(mode: AppThemeMode) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_THEME_MODE] = mode.name
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(themeMode = mode)
        }
    }

    override fun updateAppThemeColor(color: AppThemeColor) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_THEME_COLOR] = color.name
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(appThemeColor = color)
        }
    }

    override fun toggleDynamicColor(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_DYNAMIC_COLOR] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isDynamicColorEnabled = enabled)
        }
    }

    override fun toggleAmoledBlack(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_AMOLED_BLACK] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isAmoledBlackEnabled = enabled)
        }
    }

    override fun toggleAnimationDisabled(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_ANIMATION_DISABLED] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isAnimationDisabled = enabled)
        }
    }

    override fun toggleAutoLocation(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_AUTO_LOCATION] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isAutoLocationEnabled = enabled)
        }
    }

    override fun updateQuranFontSize(sizeSp: Float) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_QURAN_FONT_SIZE] = sizeSp
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(quranFontSizeSp = sizeSp)
        }
    }

    override fun toggleAdhanNotification(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_ADHAN_NOTIF] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isAdhanNotificationEnabled = enabled)
        }
    }

    override fun togglePrePrayerReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_PRE_PRAYER_NOTIF] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isPrePrayerReminderEnabled = enabled)
        }
    }

    override fun updatePrePrayerMinutes(minutes: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_PRE_PRAYER_MINUTES] = minutes
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(prePrayerMinutes = minutes)
        }
    }

    override fun togglePrayerNotif(prayerName: String, enabled: Boolean) {
        val key = when (prayerName.lowercase()) {
            "subuh" -> KEY_NOTIF_SUBUH
            "dzuhur", "zuhur" -> KEY_NOTIF_DZUHUR
            "ashar", "asar" -> KEY_NOTIF_ASHAR
            "maghrib", "magrib" -> KEY_NOTIF_MAGHRIB
            "isya" -> KEY_NOTIF_ISYA
            else -> return
        }
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[key] = enabled
                }
            }
        }
    }

    override fun toggleNotificationSound(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_NOTIF_SOUND] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isNotificationSoundEnabled = enabled)
        }
    }

    override fun updateNotificationSoundType(type: String) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_NOTIF_SOUND_TYPE] = type
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(notificationSoundType = type)
        }
    }

    override fun toggleDailyAyahNotification(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_DAILY_AYAH_NOTIF] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isDailyAyahNotificationEnabled = enabled)
        }
    }

    override fun toggleTasbihVibration(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_TASBIH_VIBE] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isTasbihVibrationEnabled = enabled)
        }
    }

    override fun toggleTasbihSound(enabled: Boolean) {
        // Reserved
    }

    override fun updateTasbihCountToday(count: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_TASBIH_COUNT_TODAY] = count
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(tasbihCountToday = count)
        }
    }

    override fun updateLastReadQuran(surahId: Int, surahName: String, ayahNumber: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_LAST_READ_SURAH_ID] = surahId
                    prefs[KEY_LAST_READ_SURAH_NAME] = surahName
                    prefs[KEY_LAST_READ_AYAH_NUMBER] = ayahNumber
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(
                lastReadSurahId = surahId,
                lastReadSurahName = surahName,
                lastReadAyahNumber = ayahNumber
            )
        }
    }

    override fun updateLastUpdateCheckTimestamp(timestampMs: Long) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_LAST_UPDATE_CHECK_TIMESTAMP] = timestampMs
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(lastUpdateCheckTimestamp = timestampMs)
        }
    }

    override fun toggleAutoCheckUpdate(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_AUTO_CHECK_UPDATE] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isAutoCheckUpdateEnabled = enabled)
        }
    }

    override fun toggleUpdateNotification(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_UPDATE_NOTIF] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(isUpdateNotificationEnabled = enabled)
        }
    }

    override fun toggleIncludeBetaReleases(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_INCLUDE_BETA] = enabled
                }
            }
        } else {
            inMemorySettings.value = inMemorySettings.value.copy(includeBetaReleases = enabled)
        }
    }

    override fun toggleIslamicHolidayReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { it[KEY_ISLAMIC_HOLIDAY_NOTIF] = enabled }
                if (!enabled) NotificationScheduler(context).cancelIslamicHolidayAlarms()
            }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isIslamicHolidayReminderEnabled = enabled) }
    }

    override fun updateIslamicHolidayReminderTime(hour: Int, minute: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch { context.dataStore.edit { it[KEY_ISLAMIC_HOLIDAY_HOUR] = hour; it[KEY_ISLAMIC_HOLIDAY_MINUTE] = minute } }
        } else { inMemorySettings.value = inMemorySettings.value.copy(islamicHolidayReminderHour = hour, islamicHolidayReminderMinute = minute) }
    }

    override fun toggleMondayFastReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { it[KEY_MONDAY_FAST_NOTIF] = enabled }
                if (!enabled) NotificationScheduler(context).cancelSunnahFastingAlarms()
            }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isMondayFastReminderEnabled = enabled) }
    }

    override fun toggleThursdayFastReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { it[KEY_THURSDAY_FAST_NOTIF] = enabled }
                if (!enabled) NotificationScheduler(context).cancelSunnahFastingAlarms()
            }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isThursdayFastReminderEnabled = enabled) }
    }

    override fun updateFastingReminderTime(hour: Int, minute: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch { context.dataStore.edit { it[KEY_FASTING_REMINDER_HOUR] = hour; it[KEY_FASTING_REMINDER_MINUTE] = minute } }
        } else { inMemorySettings.value = inMemorySettings.value.copy(fastingReminderHour = hour, fastingReminderMinute = minute) }
    }

    override fun toggleFridayBlessingReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { it[KEY_FRIDAY_BLESSING_NOTIF] = enabled }
                if (!enabled) NotificationScheduler(context).cancelFridayBlessingAlarms()
            }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isFridayBlessingReminderEnabled = enabled) }
    }

    override fun updateFridayReminderTime(hour: Int, minute: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch { context.dataStore.edit { it[KEY_FRIDAY_REMINDER_HOUR] = hour; it[KEY_FRIDAY_REMINDER_MINUTE] = minute } }
        } else { inMemorySettings.value = inMemorySettings.value.copy(fridayReminderHour = hour, fridayReminderMinute = minute) }
    }

    override fun toggleSahurReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { it[KEY_SAHUR_NOTIF] = enabled }
                if (!enabled) NotificationScheduler(context).cancelSahurAlarm()
            }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isSahurReminderEnabled = enabled) }
    }

    override fun updateSahurMinutesBefore(minutes: Int) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch { context.dataStore.edit { it[KEY_SAHUR_MINUTES_BEFORE] = minutes } }
        } else { inMemorySettings.value = inMemorySettings.value.copy(sahurMinutesBefore = minutes) }
    }

    override fun toggleIftarReminder(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { it[KEY_IFTAR_NOTIF] = enabled }
                if (!enabled) NotificationScheduler(context).cancelIftarAlarm()
            }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isIftarReminderEnabled = enabled) }
    }

    override fun toggleNextAdhanOngoingNotif(enabled: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch { context.dataStore.edit { it[KEY_NEXT_ADHAN_ONGOING_NOTIF] = enabled } }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isNextAdhanOngoingNotifEnabled = enabled) }
    }

    override fun toggleDeveloperOptions(active: Boolean) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch { context.dataStore.edit { it[KEY_DEVELOPER_OPTIONS_ACTIVE] = active } }
        } else { inMemorySettings.value = inMemorySettings.value.copy(isDeveloperOptionsActive = active) }
    }
}

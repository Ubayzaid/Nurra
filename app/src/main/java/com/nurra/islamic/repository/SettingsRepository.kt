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

enum class AppThemeMode {
    SYSTEM,          // System Default
    LIGHT,           // Light Theme
    DARK,            // Dark Theme
    DYNAMIC_LIGHT,   // Dynamic Light
    DYNAMIC_DARK,    // Dynamic Dark
    AMOLED           // AMOLED Black
}

enum class AppThemeColor(val displayName: String, val primaryColor: Color, val hexCode: String) {
    EMERALD("Emerald Green", Color(0xFF0F766E), "#0F766E"),
    SAPPHIRE("Sapphire Blue", Color(0xFF1D4ED8), "#1D4ED8"),
    AMETHYST("Royal Purple", Color(0xFF6D28D9), "#6D28D9"),
    AMBER("Warm Amber", Color(0xFFB45309), "#B45309"),
    SLATE("Modern Slate", Color(0xFF334155), "#334155")
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appThemeColor: AppThemeColor = AppThemeColor.EMERALD,
    val isDynamicColorEnabled: Boolean = true,
    val isAmoledBlackEnabled: Boolean = false,
    val isAutoLocationEnabled: Boolean = false,
    val quranFontSizeSp: Float = 24f,
    val isAdhanNotificationEnabled: Boolean = true,
    val isPrePrayerReminderEnabled: Boolean = false,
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
    val lastReadSurahId: Int = 18,
    val lastReadSurahName: String = "Al-Kahf",
    val lastReadAyahNumber: Int = 10,
    val lastUpdateCheckTimestamp: Long = 0L,
    val isAutoCheckUpdateEnabled: Boolean = true,
    val isUpdateNotificationEnabled: Boolean = true,
    val includeBetaReleases: Boolean = true
)

interface SettingsRepository {
    fun getSettings(): Flow<AppSettings>
    fun updateThemeMode(mode: AppThemeMode)
    fun updateAppThemeColor(color: AppThemeColor)
    fun toggleDynamicColor(enabled: Boolean)
    fun toggleAmoledBlack(enabled: Boolean)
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
    fun updateLastReadQuran(surahId: Int, surahName: String, ayahNumber: Int = 1)
    fun updateLastUpdateCheckTimestamp(timestampMs: Long)
    fun toggleAutoCheckUpdate(enabled: Boolean)
    fun toggleUpdateNotification(enabled: Boolean)
    fun toggleIncludeBetaReleases(enabled: Boolean)
}

// DataStore Preferences extension on Context
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nurra_settings")

class LocalSettingsRepository(
    private val context: Context? = null
) : SettingsRepository {

    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_THEME_COLOR = stringPreferencesKey("theme_color")
    private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    private val KEY_AMOLED_BLACK = booleanPreferencesKey("amoled_black")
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

    private val KEY_LAST_READ_SURAH_ID = intPreferencesKey("last_read_surah_id")
    private val KEY_LAST_READ_SURAH_NAME = stringPreferencesKey("last_read_surah_name")
    private val KEY_LAST_READ_AYAH_NUMBER = intPreferencesKey("last_read_ayah_number")
    private val KEY_LAST_UPDATE_CHECK_TIMESTAMP = longPreferencesKey("last_update_check_time")

    private val KEY_AUTO_CHECK_UPDATE = booleanPreferencesKey("auto_check_update")
    private val KEY_UPDATE_NOTIF = booleanPreferencesKey("update_notif")
    private val KEY_INCLUDE_BETA = booleanPreferencesKey("include_beta")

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
                isAutoLocationEnabled = prefs[KEY_AUTO_LOCATION] ?: false,
                quranFontSizeSp = prefs[KEY_QURAN_FONT_SIZE] ?: 24f,
                isAdhanNotificationEnabled = prefs[KEY_ADHAN_NOTIF] ?: true,
                isPrePrayerReminderEnabled = prefs[KEY_PRE_PRAYER_NOTIF] ?: false,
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
                lastReadSurahId = prefs[KEY_LAST_READ_SURAH_ID] ?: 18,
                lastReadSurahName = prefs[KEY_LAST_READ_SURAH_NAME] ?: "Al-Kahf",
                lastReadAyahNumber = prefs[KEY_LAST_READ_AYAH_NUMBER] ?: 10,
                lastUpdateCheckTimestamp = prefs[KEY_LAST_UPDATE_CHECK_TIMESTAMP] ?: 0L,
                isAutoCheckUpdateEnabled = prefs[KEY_AUTO_CHECK_UPDATE] ?: true,
                isUpdateNotificationEnabled = prefs[KEY_UPDATE_NOTIF] ?: true,
                includeBetaReleases = prefs[KEY_INCLUDE_BETA] ?: true
            )
        }
    }

    override fun updateThemeMode(mode: AppThemeMode) {
        if (context != null) {
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { prefs ->
                    prefs[KEY_THEME_MODE] = mode.name
                    if (mode == AppThemeMode.LIGHT || mode == AppThemeMode.DYNAMIC_LIGHT) {
                        prefs[KEY_AMOLED_BLACK] = false
                    }
                }
            }
        } else {
            val newAmoled = if (mode == AppThemeMode.LIGHT || mode == AppThemeMode.DYNAMIC_LIGHT) false else inMemorySettings.value.isAmoledBlackEnabled
            inMemorySettings.value = inMemorySettings.value.copy(themeMode = mode, isAmoledBlackEnabled = newAmoled)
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
                    if (enabled && (prefs[KEY_THEME_MODE] == AppThemeMode.LIGHT.name || prefs[KEY_THEME_MODE] == AppThemeMode.DYNAMIC_LIGHT.name)) {
                        prefs[KEY_THEME_MODE] = AppThemeMode.DARK.name
                    }
                }
            }
        } else {
            val newMode = if (enabled && (inMemorySettings.value.themeMode == AppThemeMode.LIGHT || inMemorySettings.value.themeMode == AppThemeMode.DYNAMIC_LIGHT)) AppThemeMode.DARK else inMemorySettings.value.themeMode
            inMemorySettings.value = inMemorySettings.value.copy(isAmoledBlackEnabled = enabled, themeMode = newMode)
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
            else -> null
        }
        if (key != null && context != null) {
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
}

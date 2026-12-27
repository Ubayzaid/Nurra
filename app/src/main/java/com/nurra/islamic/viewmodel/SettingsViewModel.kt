package com.nurra.islamic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nurra.islamic.repository.AppSettings
import com.nurra.islamic.repository.AppThemeColor
import com.nurra.islamic.repository.AppThemeMode
import com.nurra.islamic.repository.LocalSettingsRepository
import com.nurra.islamic.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SettingsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository: SettingsRepository = LocalSettingsRepository(application.applicationContext)

    val settings: StateFlow<AppSettings> = repository.getSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    fun updateThemeMode(mode: AppThemeMode) {
        repository.updateThemeMode(mode)
    }

    fun updateAppThemeColor(color: AppThemeColor) {
        repository.updateAppThemeColor(color)
    }

    fun toggleDynamicColor(enabled: Boolean) {
        repository.toggleDynamicColor(enabled)
    }

    fun toggleAmoledBlack(enabled: Boolean) {
        repository.toggleAmoledBlack(enabled)
    }

    fun toggleAnimationDisabled(enabled: Boolean) {
        repository.toggleAnimationDisabled(enabled)
    }

    fun toggleAutoLocation(enabled: Boolean) {
        repository.toggleAutoLocation(enabled)
    }

    fun togglePrePrayerReminder(enabled: Boolean) {
        repository.togglePrePrayerReminder(enabled)
    }

    fun updatePrePrayerMinutes(minutes: Int) {
        repository.updatePrePrayerMinutes(minutes)
    }

    fun togglePrayerNotif(prayerName: String, enabled: Boolean) {
        repository.togglePrayerNotif(prayerName, enabled)
    }

    fun toggleNotificationSound(enabled: Boolean) {
        repository.toggleNotificationSound(enabled)
    }

    fun updateNotificationSoundType(type: String) {
        repository.updateNotificationSoundType(type)
    }

    fun updateQuranFontSize(sizeSp: Float) {
        repository.updateQuranFontSize(sizeSp)
    }

    fun toggleAdhanNotification(enabled: Boolean) {
        repository.toggleAdhanNotification(enabled)
    }

    fun toggleDailyAyahNotification(enabled: Boolean) {
        repository.toggleDailyAyahNotification(enabled)
    }

    fun toggleTasbihVibration(enabled: Boolean) {
        repository.toggleTasbihVibration(enabled)
    }

    fun updateLastUpdateCheckTimestamp(timestampMs: Long) {
        repository.updateLastUpdateCheckTimestamp(timestampMs)
    }

    fun toggleAutoCheckUpdate(enabled: Boolean) {
        repository.toggleAutoCheckUpdate(enabled)
    }

    fun toggleUpdateNotification(enabled: Boolean) {
        repository.toggleUpdateNotification(enabled)
    }

    fun toggleIncludeBetaReleases(enabled: Boolean) {
        repository.toggleIncludeBetaReleases(enabled)
    }

    fun toggleIslamicHolidayReminder(enabled: Boolean) {
        repository.toggleIslamicHolidayReminder(enabled)
    }

    fun updateIslamicHolidayReminderTime(hour: Int, minute: Int) {
        repository.updateIslamicHolidayReminderTime(hour, minute)
    }

    fun toggleMondayFastReminder(enabled: Boolean) {
        repository.toggleMondayFastReminder(enabled)
    }

    fun toggleThursdayFastReminder(enabled: Boolean) {
        repository.toggleThursdayFastReminder(enabled)
    }

    fun updateFastingReminderTime(hour: Int, minute: Int) {
        repository.updateFastingReminderTime(hour, minute)
    }

    fun toggleFridayBlessingReminder(enabled: Boolean) {
        repository.toggleFridayBlessingReminder(enabled)
    }

    fun updateFridayReminderTime(hour: Int, minute: Int) {
        repository.updateFridayReminderTime(hour, minute)
    }

    fun toggleSahurReminder(enabled: Boolean) {
        repository.toggleSahurReminder(enabled)
    }

    fun updateSahurMinutesBefore(minutes: Int) {
        repository.updateSahurMinutesBefore(minutes)
    }

    fun toggleIftarReminder(enabled: Boolean) {
        repository.toggleIftarReminder(enabled)
    }

    fun toggleNextAdhanOngoingNotif(enabled: Boolean) {
        repository.toggleNextAdhanOngoingNotif(enabled)
    }

    fun toggleDeveloperOptions(active: Boolean) {
        repository.toggleDeveloperOptions(active)
    }
}

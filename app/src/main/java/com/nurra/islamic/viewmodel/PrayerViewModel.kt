package com.nurra.islamic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nurra.islamic.model.DailyPrayerSchedule
import com.nurra.islamic.model.LocationInfo
import com.nurra.islamic.model.PrayerType
import com.nurra.islamic.repository.LocalLocationRepository
import com.nurra.islamic.repository.LocalPrayerRepository
import com.nurra.islamic.repository.LocationRepository
import com.nurra.islamic.repository.PrayerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

class PrayerViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val locationRepository: LocationRepository = LocalLocationRepository(application.applicationContext)
    private val prayerRepository: PrayerRepository = LocalPrayerRepository(application.applicationContext)

    @OptIn(ExperimentalCoroutinesApi::class)
    val dailySchedule: StateFlow<DailyPrayerSchedule?> = locationRepository.getActiveLocation()
        .flatMapLatest { loc ->
            prayerRepository.getDailySchedule(loc.apiCityId, loc.timezoneId, "0")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val isLocationPickerVisible = MutableStateFlow(false)
    val showLocationPicker: StateFlow<Boolean> = isLocationPickerVisible.asStateFlow()

    fun getAvailableLocations(): List<LocationInfo> = prayerRepository.getAvailableLocations()

    fun setLocationPickerVisible(visible: Boolean) {
        isLocationPickerVisible.value = visible
    }

    fun selectLocation(location: LocationInfo) {
        prayerRepository.updateLocation(location)
        isLocationPickerVisible.value = false
    }

    fun toggleNotification(prayerType: PrayerType) {
        prayerRepository.togglePrayerNotification(prayerType)
    }
}

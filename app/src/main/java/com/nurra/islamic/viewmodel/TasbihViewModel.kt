package com.nurra.islamic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nurra.islamic.model.DhikrPreset
import com.nurra.islamic.repository.DoaRepository
import com.nurra.islamic.repository.LocalDoaRepository
import com.nurra.islamic.repository.LocalSettingsRepository
import com.nurra.islamic.repository.SettingsRepository
import com.nurra.islamic.repository.StatisticsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasbihUiState(
    val counter: Int = 0,
    val lapCount: Int = 0,
    val targetCount: Int = 10,
    val selectedPreset: DhikrPreset = DhikrPreset("preset-1", "Subhanallah", "سُبْحَانَ اللَّهِ", "Maha Suci Allah", 10),
    val isVibrationEnabled: Boolean = true,
    val isSoundEnabled: Boolean = false,
    val totalCountEver: Int = 0
)

class TasbihViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val doaRepository: DoaRepository = LocalDoaRepository()
    private val settingsRepository: SettingsRepository = LocalSettingsRepository(application.applicationContext)
    private val statisticsRepository = StatisticsRepository(application)

    private val _counterState = MutableStateFlow(0)
    private val _lapCountState = MutableStateFlow(0)
    private val _targetCountState = MutableStateFlow(10)
    private val _selectedPresetState = MutableStateFlow(DhikrPreset("preset-1", "Subhanallah", "سُبْحَانَ اللَّهِ", "Maha Suci Allah", 10))

    val uiState: StateFlow<TasbihUiState> = combine(
        _counterState,
        _lapCountState,
        _targetCountState,
        _selectedPresetState,
        settingsRepository.getSettings()
    ) { counter, lap, target, preset, settings ->
        val total = (lap * (if (target > 0) target else 33)) + counter
        TasbihUiState(
            counter = counter,
            lapCount = lap,
            targetCount = target,
            selectedPreset = preset,
            isVibrationEnabled = settings.isTasbihVibrationEnabled,
            isSoundEnabled = settings.isNotificationSoundEnabled,
            totalCountEver = total
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasbihUiState())

    fun getPresets(): List<DhikrPreset> = doaRepository.getDhikrPresets()

    fun incrementCounter() {
        val nextCount = _counterState.value + 1
        val target = _targetCountState.value

        viewModelScope.launch(Dispatchers.IO) {
            statisticsRepository.recordTasbihIncrement(1, _selectedPresetState.value.nameLatin)
        }

        if (nextCount >= target && target > 0) {
            _counterState.value = 0
            val nextLap = _lapCountState.value + 1
            _lapCountState.value = nextLap
            val total = nextLap * target
            settingsRepository.updateTasbihCountToday(total)
        } else {
            _counterState.value = nextCount
            val total = (_lapCountState.value * (if (target > 0) target else 33)) + nextCount
            settingsRepository.updateTasbihCountToday(total)
        }
    }

    fun resetCounter() {
        _counterState.value = 0
        _lapCountState.value = 0
        settingsRepository.updateTasbihCountToday(0)
    }

    fun setTargetCount(target: Int) {
        _targetCountState.value = target
        _counterState.value = 0
        val total = _lapCountState.value * target
        settingsRepository.updateTasbihCountToday(total)
    }

    fun selectPreset(preset: DhikrPreset) {
        _selectedPresetState.value = preset
        _targetCountState.value = preset.defaultTarget
        _counterState.value = 0
        _lapCountState.value = 0
        settingsRepository.updateTasbihCountToday(0)
    }

    fun toggleVibration() {
        val currentVibe = uiState.value.isVibrationEnabled
        settingsRepository.toggleTasbihVibration(!currentVibe)
    }

    fun toggleSound() {
        val currentSound = uiState.value.isSoundEnabled
        settingsRepository.toggleNotificationSound(!currentSound)
    }
}

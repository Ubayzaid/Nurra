package com.nurra.islamic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nurra.islamic.model.ImsakiyahDetailData
import com.nurra.islamic.repository.ImsakiyahRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ImsakiyahUiState(
    val selectedProvinsi: String = "DKI JAKARTA",
    val selectedKabKota: String = "KOTA JAKARTA",
    val provinces: List<String> = emptyList(),
    val regencies: List<String> = emptyList(),
    val scheduleData: ImsakiyahDetailData? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLocationLoading: Boolean = false,
    val errorMessage: String? = null
)

class ImsakiyahViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ImsakiyahRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(ImsakiyahUiState())
    val uiState: StateFlow<ImsakiyahUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val initialProv = repository.getSelectedProvinsi()
            val initialKab = repository.getSelectedKabKota()

            _uiState.value = _uiState.value.copy(
                selectedProvinsi = initialProv,
                selectedKabKota = initialKab
            )

            // 1. Fetch Provinces
            val provResult = repository.fetchProvinces()
            val provList = provResult.getOrDefault(emptyList())

            // 2. Fetch Regencies for selected province
            val regResult = repository.fetchRegencies(initialProv)
            val regList = regResult.getOrDefault(emptyList())

            // 3. Fetch Schedule
            val schedResult = repository.fetchImsakiyahSchedule(initialProv, initialKab)

            schedResult.onSuccess { data ->
                _uiState.value = _uiState.value.copy(
                    provinces = provList,
                    regencies = regList,
                    scheduleData = data,
                    isLoading = false,
                    errorMessage = null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    provinces = provList,
                    regencies = regList,
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Gagal memuat jadwal Imsakiyah"
                )
            }
        }
    }

    fun onSelectProvinsi(provinsi: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                selectedProvinsi = provinsi,
                isLocationLoading = true,
                errorMessage = null
            )

            val regResult = repository.fetchRegencies(provinsi)
            regResult.onSuccess { regList ->
                val firstKab = regList.firstOrNull() ?: ""
                _uiState.value = _uiState.value.copy(
                    regencies = regList,
                    selectedKabKota = firstKab,
                    isLocationLoading = false
                )
                if (firstKab.isNotEmpty()) {
                    loadSchedule(provinsi, firstKab)
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLocationLoading = false,
                    errorMessage = err.localizedMessage ?: "Gagal memuat kabupaten/kota"
                )
            }
        }
    }

    fun onSelectKabKota(kabkota: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                selectedKabKota = kabkota,
                errorMessage = null
            )
            loadSchedule(_uiState.value.selectedProvinsi, kabkota)
        }
    }

    private fun loadSchedule(provinsi: String, kabkota: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val res = repository.fetchImsakiyahSchedule(provinsi, kabkota)
            res.onSuccess { data ->
                _uiState.value = _uiState.value.copy(
                    scheduleData = data,
                    isLoading = false,
                    errorMessage = null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Gagal memuat jadwal Imsakiyah"
                )
            }
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, errorMessage = null)
            val currentProv = _uiState.value.selectedProvinsi
            val currentKab = _uiState.value.selectedKabKota

            val provResult = repository.fetchProvinces()
            val provList = provResult.getOrDefault(_uiState.value.provinces)

            val regResult = repository.fetchRegencies(currentProv)
            val regList = regResult.getOrDefault(_uiState.value.regencies)

            val res = repository.fetchImsakiyahSchedule(currentProv, currentKab)
            res.onSuccess { data ->
                _uiState.value = _uiState.value.copy(
                    provinces = provList,
                    regencies = regList,
                    scheduleData = data,
                    isRefreshing = false,
                    errorMessage = null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    provinces = provList,
                    regencies = regList,
                    isRefreshing = false,
                    errorMessage = err.localizedMessage ?: "Gagal memperbarui data"
                )
            }
        }
    }
}

package com.nurra.islamic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nurra.islamic.repository.HistoryEntry
import com.nurra.islamic.repository.StatisticsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class StatisticsPeriod {
    TODAY, LAST_7_DAYS, LAST_30_DAYS
}

data class StatisticsUiState(
    val period: StatisticsPeriod = StatisticsPeriod.LAST_7_DAYS,
    val totalPrayersCompleted: Int = 0,
    val totalPrayersPossible: Int = 5,
    val totalQuranVersesRead: Int = 0,
    val totalTasbihCount: Int = 0,
    val todayTasbihCount: Int = 0,
    val activeDaysCount: Int = 0,
    val prayerBreakdown: Map<String, Int> = emptyMap(), // "subuh" -> count
    val historyEntries: List<HistoryEntry> = emptyList(),
    val dailyChartData: List<Pair<String, Int>> = emptyList(), // Date label -> Activity score or count
    val isRefreshing: Boolean = false
)

class StatisticsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StatisticsRepository(application)

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    init {
        loadStatistics()
    }

    fun setPeriod(period: StatisticsPeriod) {
        _uiState.value = _uiState.value.copy(period = period)
        loadStatistics()
    }

    fun refreshStatistics() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)
            loadStatistics()
            _uiState.value = _uiState.value.copy(isRefreshing = false)
        }
    }

    fun loadStatistics() {
        viewModelScope.launch {
            val records = repository.loadAllRecords()
            val period = _uiState.value.period
            val today = LocalDate.now()

            val daysCount = when (period) {
                StatisticsPeriod.TODAY -> 1
                StatisticsPeriod.LAST_7_DAYS -> 7
                StatisticsPeriod.LAST_30_DAYS -> 30
            }

            val targetDates = (0 until daysCount).map { i ->
                today.minusDays(i.toLong()).format(DateTimeFormatter.ISO_DATE)
            }

            var totalPrayers = 0
            var totalVerses = 0
            var totalTasbih = 0
            var activeDays = 0
            val prayerBreakdownMap = mutableMapOf("subuh" to 0, "dzuhur" to 0, "asar" to 0, "maghrib" to 0, "isya" to 0)
            val allHistory = mutableListOf<HistoryEntry>()
            val chartMap = mutableMapOf<String, Int>()

            targetDates.reversed().forEach { dateStr ->
                val record = records[dateStr]
                var dayActivityCount = 0
                if (record != null) {
                    val pCount = record.prayerCompletedList.size
                    totalPrayers += pCount
                    dayActivityCount += pCount

                    record.prayerCompletedList.forEach { p ->
                        val norm = p.lowercase().trim()
                        prayerBreakdownMap[norm] = (prayerBreakdownMap[norm] ?: 0) + 1
                    }

                    val vCount = record.quranReadVerses.size
                    totalVerses += vCount
                    dayActivityCount += vCount

                    val tCount = record.tasbihCount
                    totalTasbih += tCount
                    dayActivityCount += tCount

                    if (dayActivityCount > 0) {
                        activeDays++
                    }

                    allHistory.addAll(record.historyEntries)
                    chartMap[dateStr] = dayActivityCount
                } else {
                    chartMap[dateStr] = 0
                }
            }

            val todayStr = today.format(DateTimeFormatter.ISO_DATE)
            val todayRecord = records[todayStr]
            val todayTasbih = todayRecord?.tasbihCount ?: 0

            val maxPossiblePrayers = daysCount * 5

            _uiState.value = _uiState.value.copy(
                totalPrayersCompleted = totalPrayers,
                totalPrayersPossible = maxPossiblePrayers,
                totalQuranVersesRead = totalVerses,
                totalTasbihCount = totalTasbih,
                todayTasbihCount = todayTasbih,
                activeDaysCount = activeDays,
                prayerBreakdown = prayerBreakdownMap,
                historyEntries = allHistory.sortedByDescending { it.timestamp },
                dailyChartData = chartMap.toList()
            )
        }
    }
}

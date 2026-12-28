package com.nurra.islamic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nurra.islamic.repository.HistoryEntry
import com.nurra.islamic.repository.StatisticsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class StatisticsPeriod {
    TODAY, LAST_7_DAYS, LAST_30_DAYS
}

enum class ChartCategory {
    PRAYER, QURAN, TASBIH
}

data class DailyDataPoint(
    val dateStr: String, // "yyyy-MM-dd"
    val fullDateLabel: String, // e.g. "Senin, 21 Desember"
    val displayLabel: String, // e.g. "Sen", "21 Des"
    val value: Int
)

data class StatisticsUiState(
    val period: StatisticsPeriod = StatisticsPeriod.LAST_7_DAYS,
    val chartCategory: ChartCategory = ChartCategory.PRAYER,
    val selectedBarIndex: Int? = null,
    val totalPrayersCompleted: Int = 0,
    val totalPrayersPossible: Int = 5,
    val totalQuranVersesRead: Int = 0,
    val totalTasbihCount: Int = 0,
    val todayTasbihCount: Int = 0,
    val activeDaysCount: Int = 0,
    val prayerBreakdown: Map<String, Int> = emptyMap(), // "subuh" -> count
    val historyEntries: List<HistoryEntry> = emptyList(),
    val chartDataPoints: List<DailyDataPoint> = emptyList(),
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
        _uiState.value = _uiState.value.copy(period = period, selectedBarIndex = null)
        loadStatistics()
    }

    fun setChartCategory(category: ChartCategory) {
        _uiState.value = _uiState.value.copy(chartCategory = category, selectedBarIndex = null)
        loadStatistics()
    }

    fun setSelectedBarIndex(index: Int?) {
        _uiState.value = _uiState.value.copy(selectedBarIndex = index)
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
            val category = _uiState.value.chartCategory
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
            val prayerBreakdownMap = mutableMapOf("subuh" to 0, "dzuhur" to 0, "ashar" to 0, "maghrib" to 0, "isya" to 0)
            val allHistory = mutableListOf<HistoryEntry>()

            val chartPoints = targetDates.reversed().map { dateStr ->
                val record = records[dateStr]
                val localDate = LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE)

                val pCount = record?.prayerCompletedList?.size ?: 0
                val vCount = record?.quranReadVerses?.size ?: 0
                val tCount = record?.tasbihCount ?: 0

                val value = when (category) {
                    ChartCategory.PRAYER -> pCount
                    ChartCategory.QURAN -> vCount
                    ChartCategory.TASBIH -> tCount
                }

                val fullLabel = localDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID")))
                val displayLabel = when (period) {
                    StatisticsPeriod.TODAY -> localDate.format(DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID")))
                    StatisticsPeriod.LAST_7_DAYS -> localDate.format(DateTimeFormatter.ofPattern("E", Locale("id", "ID")))
                    StatisticsPeriod.LAST_30_DAYS -> localDate.format(DateTimeFormatter.ofPattern("d/M", Locale("id", "ID")))
                }

                var dayActivityCount = 0
                if (record != null) {
                    totalPrayers += pCount
                    dayActivityCount += pCount

                    record.prayerCompletedList.forEach { p ->
                        val norm = when (p.lowercase().trim()) {
                            "asar", "ashar" -> "ashar"
                            "zuhur", "dzuhur" -> "dzuhur"
                            "magrib", "maghrib" -> "maghrib"
                            else -> p.lowercase().trim()
                        }
                        prayerBreakdownMap[norm] = (prayerBreakdownMap[norm] ?: 0) + 1
                    }

                    totalVerses += vCount
                    dayActivityCount += vCount

                    totalTasbih += tCount
                    dayActivityCount += tCount

                    if (dayActivityCount > 0) {
                        activeDays++
                    }

                    allHistory.addAll(record.historyEntries)
                }

                DailyDataPoint(
                    dateStr = dateStr,
                    fullDateLabel = fullLabel,
                    displayLabel = displayLabel,
                    value = value
                )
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
                chartDataPoints = chartPoints
            )
        }
    }
}

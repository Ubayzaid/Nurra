package com.nurra.islamic.repository

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ActivityLogRecord(
    val date: String = "", // "yyyy-MM-dd"
    val prayerCompletedList: List<String> = emptyList(), // e.g. ["subuh", "dzuhur"]
    val quranReadVerses: Set<String> = emptySet(), // e.g. ["2:255", "18:10"]
    val tasbihCount: Int = 0,
    val historyEntries: List<HistoryEntry> = emptyList()
)

data class HistoryEntry(
    val timestamp: Long = 0L,
    val title: String = "",
    val description: String = "",
    val type: ActivityType = ActivityType.PRAYER
)

enum class ActivityType {
    PRAYER, QURAN, TASBIH
}

class StatisticsRepository(private val context: Context) {
    private val gson = Gson()
    private val file = File(context.filesDir, "statistics_records.json")
    private val mutex = Mutex()

    suspend fun loadAllRecords(): Map<String, ActivityLogRecord> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                if (!file.exists() || file.length() <= 0) return@withContext emptyMap()
                val json = file.readText(Charsets.UTF_8)
                val type = object : TypeToken<Map<String, ActivityLogRecord>>() {}.type
                gson.fromJson<Map<String, ActivityLogRecord>>(json, type) ?: emptyMap()
            } catch (e: Exception) {
                Log.e("StatisticsRepo", "Error loading records: ${e.message}")
                emptyMap()
            }
        }
    }

    private suspend fun saveAllRecords(records: Map<String, ActivityLogRecord>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val tempFile = File(context.filesDir, "statistics_records.tmp")
                val json = gson.toJson(records)
                FileOutputStream(tempFile).use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                if (tempFile.exists() && tempFile.length() > 0) {
                    if (file.exists()) file.delete()
                    tempFile.renameTo(file)
                }
            } catch (e: Exception) {
                Log.e("StatisticsRepo", "Error saving records: ${e.message}")
            }
        }
    }

    suspend fun recordPrayerCompleted(prayerName: String) = withContext(Dispatchers.IO) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
        val records = loadAllRecords().toMutableMap()
        val record = records[today] ?: ActivityLogRecord(date = today)

        val clean = prayerName.lowercase().replace("shalat", "").replace("salat", "").trim()
        val normalizedPrayer = when (clean) {
            "asar", "ashar" -> "ashar"
            "zuhur", "dzuhur" -> "dzuhur"
            "magrib", "maghrib" -> "maghrib"
            else -> clean
        }

        if (!record.prayerCompletedList.contains(normalizedPrayer)) {
            val updatedPrayers = record.prayerCompletedList + normalizedPrayer
            val entry = HistoryEntry(
                timestamp = System.currentTimeMillis(),
                title = "Salat ${prayerName.replaceFirstChar { it.uppercase() }}",
                description = "Salat ${prayerName.replaceFirstChar { it.uppercase() }} ditandai selesai",
                type = ActivityType.PRAYER
            )
            val updatedHistory = listOf(entry) + record.historyEntries
            records[today] = record.copy(prayerCompletedList = updatedPrayers, historyEntries = updatedHistory)
            saveAllRecords(records)
        }
    }

    suspend fun recordQuranRead(surahId: Int, ayahNumber: Int, surahName: String) = withContext(Dispatchers.IO) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
        val records = loadAllRecords().toMutableMap()
        val record = records[today] ?: ActivityLogRecord(date = today)

        val verseKey = "$surahId:$ayahNumber"
        val mutableVerses = record.quranReadVerses.toMutableSet()
        if (!mutableVerses.contains(verseKey)) {
            mutableVerses.add(verseKey)
            val entry = HistoryEntry(
                timestamp = System.currentTimeMillis(),
                title = "Membaca Al-Quran",
                description = "Membaca Surah $surahName ayat $ayahNumber",
                type = ActivityType.QURAN
            )
            val updatedHistory = listOf(entry) + record.historyEntries
            records[today] = record.copy(quranReadVerses = mutableVerses, historyEntries = updatedHistory)
            saveAllRecords(records)
        }
    }

    suspend fun recordTasbihIncrement(countToAdd: Int = 1, presetName: String = "Dzikir") = withContext(Dispatchers.IO) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
        val records = loadAllRecords().toMutableMap()
        val record = records[today] ?: ActivityLogRecord(date = today)

        val newCount = record.tasbihCount + countToAdd
        val entry = HistoryEntry(
            timestamp = System.currentTimeMillis(),
            title = "Tasbih Digital",
            description = "Menambah $countToAdd hitungan ($presetName)",
            type = ActivityType.TASBIH
        )
        val updatedHistory = listOf(entry) + record.historyEntries
        records[today] = record.copy(tasbihCount = newCount, historyEntries = updatedHistory)
        saveAllRecords(records)
    }
}

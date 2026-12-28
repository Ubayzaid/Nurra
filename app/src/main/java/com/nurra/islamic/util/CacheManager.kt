package com.nurra.islamic.util

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.nurra.islamic.model.Ayah
import com.nurra.islamic.model.DailyPrayerSchedule
import com.nurra.islamic.model.DoaItem
import com.nurra.islamic.model.Hadith
import com.nurra.islamic.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class CacheManager(private val context: Context) {

    private val gson = Gson()

    suspend fun savePrayerSchedule(key: String, schedule: DailyPrayerSchedule) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "prayer_$key.json")
            file.writeText(gson.toJson(schedule))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getPrayerSchedule(key: String): DailyPrayerSchedule? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "prayer_$key.json")
            if (file.exists()) {
                gson.fromJson(file.readText(), DailyPrayerSchedule::class.java)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveSurahs(surahs: List<Surah>) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "surahs_cache_v2.json")
            file.writeText(gson.toJson(surahs))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getSurahs(): List<Surah>? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "surahs_cache_v2.json")
            if (file.exists()) {
                val type = object : TypeToken<List<Surah>>() {}.type
                gson.fromJson(file.readText(), type)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveSurahAyahs(surahId: Int, ayahs: List<Ayah>) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "surah_ayahs_$surahId.json")
            file.writeText(gson.toJson(ayahs))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getSurahAyahs(surahId: Int): List<Ayah>? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "surah_ayahs_$surahId.json")
            if (file.exists()) {
                val type = object : TypeToken<List<Ayah>>() {}.type
                gson.fromJson(file.readText(), type)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveDoas(doas: List<DoaItem>) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "doas_cache_v2.json")
            file.writeText(gson.toJson(doas))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getDoas(): List<DoaItem>? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "doas_cache_v2.json")
            if (file.exists()) {
                val type = object : TypeToken<List<DoaItem>>() {}.type
                gson.fromJson(file.readText(), type)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveHadith(hadith: Hadith) = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "daily_hadith.json")
            file.writeText(gson.toJson(hadith))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getHadith(): Hadith? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "daily_hadith.json")
            if (file.exists()) {
                gson.fromJson(file.readText(), Hadith::class.java)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    // Storage Size Calculations & File Operations
    suspend fun getCacheSize(): Long = withContext(Dispatchers.IO) {
        var size = 0L
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (!file.name.startsWith("surah_ayahs_") && !file.name.startsWith("surahs_cache")) {
                    size += file.length()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        size
    }

    suspend fun getOfflineQuranSize(): Long = withContext(Dispatchers.IO) {
        var size = 0L
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("surah_ayahs_") || file.name.startsWith("surahs_cache")) {
                    size += file.length()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        size
    }

    suspend fun getDownloadedSurahIds(): List<Int> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Int>()
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("surah_ayahs_") && file.name.endsWith(".json")) {
                    val idStr = file.name.replace("surah_ayahs_", "").replace(".json", "")
                    idStr.toIntOrNull()?.let { list.add(it) }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        list.sorted()
    }

    suspend fun getSurahFileSize(surahId: Int): Long = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "surah_ayahs_$surahId.json")
            if (file.exists()) file.length() else 0L
        } catch (e: Exception) {
            0L
        }
    }

    suspend fun deleteDownloadedSurah(surahId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "surah_ayahs_$surahId.json")
            if (file.exists()) file.delete() else false
        } catch (e: Exception) {
            false
        }
    }

    suspend fun deleteAllDownloadedSurahs() = withContext(Dispatchers.IO) {
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("surah_ayahs_") && file.name.endsWith(".json")) {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun clearTemporaryCache() = withContext(Dispatchers.IO) {
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (!file.name.startsWith("surah_ayahs_") && !file.name.startsWith("surahs_cache")) {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> "%.2f MB".format(mb)
            else -> "%.1f KB".format(kb)
        }
    }
}

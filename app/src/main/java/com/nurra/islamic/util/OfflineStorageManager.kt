package com.nurra.islamic.util

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.nurra.islamic.model.Ayah
import com.nurra.islamic.model.DoaItem
import com.nurra.islamic.model.Hadith
import java.io.File
import java.io.FileOutputStream

class OfflineStorageManager(private val context: Context) {

    private val TAG = "NurraOfflineStorage"
    private val gson = Gson()

    private val offlineBaseDir: File
        get() = File(context.filesDir, "offline_downloads").also { if (!it.exists()) it.mkdirs() }

    private val quranDir: File
        get() = File(offlineBaseDir, "quran").also { if (!it.exists()) it.mkdirs() }

    private val doaDir: File
        get() = File(offlineBaseDir, "doa").also { if (!it.exists()) it.mkdirs() }

    private val hadithDir: File
        get() = File(offlineBaseDir, "hadith").also { if (!it.exists()) it.mkdirs() }

    // --- AL-QUR'AN OFFLINE STORAGE ---

    fun saveSurahAyahs(surahId: Int, ayahs: List<Ayah>): Boolean {
        return try {
            val file = File(quranDir, "surah_$surahId.json")
            val tempFile = File(quranDir, "surah_$surahId.tmp")

            val json = gson.toJson(ayahs)
            FileOutputStream(tempFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }

            if (tempFile.exists()) {
                if (file.exists()) file.delete()
                tempFile.renameTo(file)
            }
            Log.d(TAG, "Saved offline Surah $surahId with ${ayahs.size} ayahs")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline surah $surahId: ${e.message}")
            false
        }
    }

    fun getSurahAyahs(surahId: Int): List<Ayah>? {
        return try {
            val file = File(quranDir, "surah_$surahId.json")
            if (!file.exists()) return null
            val json = file.readText(Charsets.UTF_8)
            val array = gson.fromJson(json, Array<Ayah>::class.java)
            array.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Error reading offline surah $surahId: ${e.message}")
            null
        }
    }

    fun isSurahDownloaded(surahId: Int, expectedVerseCount: Int): Boolean {
        val ayahs = getSurahAyahs(surahId) ?: return false
        return ayahs.size == expectedVerseCount && ayahs.isNotEmpty()
    }

    fun getDownloadedSurahIds(): List<Int> {
        val files = quranDir.listFiles { file -> file.name.startsWith("surah_") && file.name.endsWith(".json") }
        return files?.mapNotNull { file ->
            file.name.replace("surah_", "").replace(".json", "").toIntOrNull()
        }?.sorted() ?: emptyList()
    }

    fun deleteSurah(surahId: Int): Boolean {
        val file = File(quranDir, "surah_$surahId.json")
        return if (file.exists()) file.delete() else true
    }

    fun deleteAllSurahs(): Boolean {
        return try {
            quranDir.listFiles()?.forEach { it.delete() }
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- DOA & DZIKIR OFFLINE STORAGE ---

    fun saveDoas(doas: List<DoaItem>): Boolean {
        return try {
            val file = File(doaDir, "doa_collection.json")
            val tempFile = File(doaDir, "doa_collection.tmp")

            val json = gson.toJson(doas)
            FileOutputStream(tempFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }

            if (tempFile.exists()) {
                if (file.exists()) file.delete()
                tempFile.renameTo(file)
            }
            Log.d(TAG, "Saved offline ${doas.size} Doas")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline doas: ${e.message}")
            false
        }
    }

    fun getDoas(): List<DoaItem>? {
        return try {
            val file = File(doaDir, "doa_collection.json")
            if (!file.exists()) return null
            val json = file.readText(Charsets.UTF_8)
            val array = gson.fromJson(json, Array<DoaItem>::class.java)
            array.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Error reading offline doas: ${e.message}")
            null
        }
    }

    fun deleteDoas(): Boolean {
        val file = File(doaDir, "doa_collection.json")
        return if (file.exists()) file.delete() else true
    }

    // --- HADITH OFFLINE STORAGE ---

    fun saveHadiths(hadiths: List<Hadith>): Boolean {
        return try {
            val file = File(hadithDir, "hadith_collection.json")
            val tempFile = File(hadithDir, "hadith_collection.tmp")

            val json = gson.toJson(hadiths)
            FileOutputStream(tempFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }

            if (tempFile.exists()) {
                if (file.exists()) file.delete()
                tempFile.renameTo(file)
            }
            Log.d(TAG, "Saved offline ${hadiths.size} Hadiths")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline hadiths: ${e.message}")
            false
        }
    }

    fun getHadiths(): List<Hadith>? {
        return try {
            val file = File(hadithDir, "hadith_collection.json")
            if (!file.exists()) return null
            val json = file.readText(Charsets.UTF_8)
            val array = gson.fromJson(json, Array<Hadith>::class.java)
            array.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Error reading offline hadiths: ${e.message}")
            null
        }
    }

    fun deleteHadiths(): Boolean {
        val file = File(hadithDir, "hadith_collection.json")
        return if (file.exists()) file.delete() else true
    }

    // --- METRICS & CACHE MANAGEMENT ---

    fun getQuranStorageSize(): Long {
        return getFolderSize(quranDir)
    }

    fun getDoaStorageSize(): Long {
        return getFolderSize(doaDir)
    }

    fun getHadithStorageSize(): Long {
        return getFolderSize(hadithDir)
    }

    fun getTemporaryCacheSize(): Long {
        return getFolderSize(context.cacheDir)
    }

    fun clearTemporaryCacheOnly(): Boolean {
        return try {
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun getFolderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        var size = 0L
        file.listFiles()?.forEach { child ->
            size += getFolderSize(child)
        }
        return size
    }
}

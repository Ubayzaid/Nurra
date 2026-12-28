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
        if (ayahs.isEmpty()) {
            Log.w(TAG, "Refusing to save empty ayahs for Surah $surahId")
            return false
        }
        return try {
            val file = File(quranDir, "surah_$surahId.json")
            val tempFile = File(quranDir, "surah_$surahId.tmp")

            val json = gson.toJson(ayahs)
            FileOutputStream(tempFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }

            if (tempFile.exists() && tempFile.length() > 0) {
                if (file.exists()) file.delete()
                tempFile.renameTo(file)
            }
            val success = file.exists() && file.length() > 0
            if (success) {
                Log.d(TAG, "Saved offline Surah $surahId with ${ayahs.size} ayahs (${file.length()} bytes)")
            }
            success
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline surah $surahId: ${e.message}", e)
            false
        }
    }

    fun getSurahAyahs(surahId: Int): List<Ayah>? {
        return try {
            val file = File(quranDir, "surah_$surahId.json")
            if (!file.exists() || file.length() <= 0) return null
            val json = file.readText(Charsets.UTF_8)
            val array = gson.fromJson(json, Array<Ayah>::class.java)
            array?.toList()?.filter { it.arabicText.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading offline surah $surahId: ${e.message}", e)
            null
        }
    }

    fun isSurahDownloaded(surahId: Int, expectedVerseCount: Int): Boolean {
        val ayahs = getSurahAyahs(surahId) ?: return false
        if (ayahs.isEmpty()) return false
        if (expectedVerseCount > 0 && ayahs.size != expectedVerseCount) return false

        val verseNumbers = ayahs.map { it.verseNumber }.toSet()
        if (verseNumbers.size != ayahs.size) return false

        val maxVerse = verseNumbers.maxOrNull() ?: 0
        if (maxVerse != ayahs.size) return false

        return ayahs.all { it.arabicText.isNotBlank() }
    }

    fun getDownloadedSurahIds(): List<Int> {
        val files = quranDir.listFiles { file -> file.name.startsWith("surah_") && file.name.endsWith(".json") && file.length() > 0 }
        return files?.mapNotNull { file ->
            file.name.replace("surah_", "").replace(".json", "").toIntOrNull()
        }?.sorted() ?: emptyList()
    }

    fun deleteSurah(surahId: Int): Boolean {
        val file = File(quranDir, "surah_$surahId.json")
        val tmpFile = File(quranDir, "surah_$surahId.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        return if (file.exists()) file.delete() else true
    }

    fun deleteAllSurahs(): Boolean {
        return try {
            quranDir.listFiles()?.forEach { it.delete() }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting all surahs: ${e.message}")
            false
        }
    }

    // --- DOA & DZIKIR OFFLINE STORAGE ---

    fun saveDoas(doas: List<DoaItem>): Boolean {
        val validDoas = doas.filter { it.title.isNotBlank() && it.arabicText.isNotBlank() }
        if (validDoas.isEmpty()) {
            Log.w(TAG, "Refusing to save empty or invalid doas collection")
            return false
        }
        return try {
            val file = File(doaDir, "doa_collection.json")
            val tempFile = File(doaDir, "doa_collection.tmp")

            val json = gson.toJson(validDoas)
            FileOutputStream(tempFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }

            if (tempFile.exists() && tempFile.length() > 0) {
                if (file.exists()) file.delete()
                tempFile.renameTo(file)
            }
            val success = file.exists() && file.length() > 0
            if (success) {
                Log.d(TAG, "Saved offline ${validDoas.size} Doas (${file.length()} bytes)")
            }
            success
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline doas: ${e.message}", e)
            false
        }
    }

    fun getDoas(): List<DoaItem>? {
        return try {
            val file = File(doaDir, "doa_collection.json")
            if (!file.exists() || file.length() <= 0) return null
            val json = file.readText(Charsets.UTF_8)
            val array = gson.fromJson(json, Array<DoaItem>::class.java)
            array?.toList()?.filter { it.title.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading offline doas: ${e.message}", e)
            null
        }
    }

    fun deleteDoas(): Boolean {
        val file = File(doaDir, "doa_collection.json")
        val tmpFile = File(doaDir, "doa_collection.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        return if (file.exists()) file.delete() else true
    }

    // --- HADITH OFFLINE STORAGE ---

    fun saveHadiths(hadiths: List<Hadith>): Boolean {
        val validHadiths = hadiths.filter { it.id.isNotBlank() && (it.arabicText.isNotBlank() || it.indonesianTranslation.isNotBlank()) }
        if (validHadiths.isEmpty()) {
            Log.w(TAG, "Refusing to save empty or invalid hadiths collection")
            return false
        }
        return try {
            val file = File(hadithDir, "hadith_collection.json")
            val tempFile = File(hadithDir, "hadith_collection.tmp")

            val json = gson.toJson(validHadiths)
            FileOutputStream(tempFile).use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            }

            if (tempFile.exists() && tempFile.length() > 0) {
                if (file.exists()) file.delete()
                tempFile.renameTo(file)
            }
            val success = file.exists() && file.length() > 0
            if (success) {
                Log.d(TAG, "Saved offline ${validHadiths.size} Hadiths (${file.length()} bytes)")
            }
            success
        } catch (e: Exception) {
            Log.e(TAG, "Error saving offline hadiths: ${e.message}", e)
            false
        }
    }

    fun getHadiths(): List<Hadith>? {
        return try {
            val file = File(hadithDir, "hadith_collection.json")
            if (!file.exists() || file.length() <= 0) return null
            val json = file.readText(Charsets.UTF_8)
            val array = gson.fromJson(json, Array<Hadith>::class.java)
            array?.toList()?.filter { it.id.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading offline hadiths: ${e.message}", e)
            null
        }
    }

    fun deleteHadiths(): Boolean {
        val file = File(hadithDir, "hadith_collection.json")
        val tmpFile = File(hadithDir, "hadith_collection.tmp")
        if (tmpFile.exists()) tmpFile.delete()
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
            Log.e(TAG, "Error clearing temporary cache: ${e.message}")
            false
        }
    }

    private fun getFolderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) {
            return if (file.name.endsWith(".tmp")) 0L else file.length()
        }
        var size = 0L
        file.listFiles()?.forEach { child ->
            size += getFolderSize(child)
        }
        return size
    }
}

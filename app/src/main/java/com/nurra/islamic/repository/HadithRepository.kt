package com.nurra.islamic.repository

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.api.HadithDto
import com.nurra.islamic.model.Hadith
import com.nurra.islamic.util.CacheManager
import com.nurra.islamic.util.OfflineStorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.net.ConnectException
import java.net.UnknownHostException

interface HadithRepository {
    suspend fun getRandomHadithFromApi(): Result<Hadith>
    suspend fun getHadithDetailFromApi(id: String): Result<Hadith>
    suspend fun getDailyHadith(): Hadith?
    suspend fun getRandomHadith(): Hadith?
    fun getAllHadiths(): Flow<List<Hadith>>
}

fun cleanHadithText(text: String?): String {
    if (text.isNullOrBlank()) return ""

    var cleaned = text

    // 1. Decode HTML entities and line breaks
    cleaned = cleaned
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&laquo;", "«")
        .replace("&raquo;", "»")
        .replace("&lsaquo;", "‹")
        .replace("&rsaquo;", "›")
        .replace("<br>", "\n")
        .replace("<br/>", "\n")
        .replace("<br />", "\n")
        .replace("\r\n", "\n")
        .replace("\r", "\n")

    // 2. Remove guillemets and quotation markup symbols
    cleaned = cleaned
        .replace("«", "")
        .replace("»", "")
        .replace("‹", "")
        .replace("›", "")
        .replace("<<", "")
        .replace(">>", "")

    // 3. Remove zero-width and invisible control characters
    cleaned = cleaned
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\u200E", "")
        .replace("\u200F", "")
        .replace("\uFEFF", "")
        .replace("\u00AD", "")
        .replace("\u00A0", " ")

    // 4. Normalize multiple whitespace and newlines while preserving all Arabic characters and harakat
    cleaned = cleaned
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    return cleaned
}

fun Hadith.sanitized(): Hadith {
    return copy(
        title = cleanHadithText(title).ifBlank { "Hadis #$id" },
        arabicText = cleanHadithText(arabicText),
        indonesianTranslation = cleanHadithText(indonesianTranslation),
        source = cleanHadithText(source).ifBlank { "Ensiklopedia Hadis" },
        bookName = cleanHadithText(bookName).ifBlank { "Ensiklopedia Hadis" },
        grade = grade?.let { cleanHadithText(it) }?.ifBlank { null },
        chapter = chapter?.let { cleanHadithText(it) }?.ifBlank { null }
    )
}

fun HadithDto.toHadith(): Hadith? {
    val rawId = id?.toString() ?: idHadis?.toString() ?: return null
    if (rawId.isBlank()) return null

    val t = title ?: judul ?: nama ?: "Hadis #$rawId"
    val ar = arabic ?: arab ?: text?.teksArab ?: text?.ar ?: ""
    val idn = terjemah ?: indo ?: idn ?: text?.teksIndonesia ?: text?.idn ?: ""
    val src = sumber ?: perawi ?: "Ensiklopedia Hadis"
    val bName = kitab ?: book ?: "Ensiklopedia Hadis"
    val numStr = no?.toString() ?: nomor?.toString() ?: number?.toString() ?: "0"
    val num = numStr.toIntOrNull() ?: 0
    val g = derajat ?: status ?: grade ?: takhrij
    val c = bab

    return Hadith(
        id = rawId,
        title = t,
        arabicText = ar,
        indonesianTranslation = idn,
        source = src,
        bookName = bName,
        hadithNumber = num,
        grade = g,
        chapter = c
    )
}

fun parseHadithDtoFromJson(jsonElement: JsonElement?): HadithDto? {
    if (jsonElement == null || jsonElement.isJsonNull) return null
    val gson = Gson()
    try {
        if (jsonElement.isJsonObject) {
            val obj = jsonElement.asJsonObject
            if (obj.has("data")) {
                val dataElem = obj.get("data")
                if (dataElem.isJsonObject) {
                    val dataObj = dataElem.asJsonObject
                    if (dataObj.has("hadis") && dataObj.get("hadis").isJsonObject) {
                        return gson.fromJson(dataObj.get("hadis"), HadithDto::class.java)
                    }
                    if (dataObj.has("contents") && dataObj.get("contents").isJsonObject) {
                        return gson.fromJson(dataObj.get("contents"), HadithDto::class.java)
                    }
                    return gson.fromJson(dataObj, HadithDto::class.java)
                } else if (dataElem.isJsonArray) {
                    val arr = dataElem.asJsonArray
                    if (arr.size() > 0 && arr.get(0).isJsonObject) {
                        return gson.fromJson(arr.get(0), HadithDto::class.java)
                    }
                }
            }

            return gson.fromJson(obj, HadithDto::class.java)
        } else if (jsonElement.isJsonArray) {
            val arr = jsonElement.asJsonArray
            if (arr.size() > 0 && arr.get(0).isJsonObject) {
                return gson.fromJson(arr.get(0), HadithDto::class.java)
            }
        }
    } catch (e: Exception) {
        Log.e("NurraHadithParser", "Error parsing Hadith JSON: ${e.message}", e)
    }
    return null
}

class RemoteHadithRepository(
    context: Context? = null
) : HadithRepository {

    private val TAG = "NurraHadithRepo"
    private val cacheManager = context?.let { CacheManager(it) }
    private val offlineManager = context?.let { OfflineStorageManager(it) }

    private val cachedHadithsMap = mutableMapOf<String, Hadith>()
    private val mutex = Mutex()
    private val allHadithsFlow = MutableStateFlow<List<Hadith>>(emptyList())

    init {
        CoroutineScope(Dispatchers.IO).launch {
            mutex.withLock {
                try {
                    cacheManager?.getHadith()?.let {
                        val sanitized = it.sanitized()
                        cachedHadithsMap[sanitized.id] = sanitized
                    }
                    offlineManager?.getHadiths()?.forEach {
                        val sanitized = it.sanitized()
                        cachedHadithsMap[sanitized.id] = sanitized
                    }
                    allHadithsFlow.value = cachedHadithsMap.values.toList()
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading offline/cache hadiths in init: ${e.message}")
                }
            }
        }
    }

    override suspend fun getRandomHadithFromApi(): Result<Hadith> = withContext(Dispatchers.IO) {
        var lastErrorMessage = "Gagal memuat hadis dari API."

        try {
            val response = ApiClient.myQuranV3ApiService.getRandomHadithRaw()
            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                val hadith = dto?.toHadith()?.sanitized()
                if (hadith != null) {
                    mutex.withLock {
                        cachedHadithsMap[hadith.id] = hadith
                        allHadithsFlow.value = cachedHadithsMap.values.toList()
                    }
                    cacheManager?.saveHadith(hadith)
                    return@withContext Result.success(hadith)
                }
            }
        } catch (e: Exception) {
            lastErrorMessage = mapException(e)
        }

        mutex.withLock {
            val offlineHadiths = offlineManager?.getHadiths()
            if (!offlineHadiths.isNullOrEmpty()) {
                val cachedOffline = offlineHadiths.random().sanitized()
                return@withContext Result.success(cachedOffline)
            }

            if (cachedHadithsMap.isNotEmpty()) {
                val memoryCached = cachedHadithsMap.values.random().sanitized()
                return@withContext Result.success(memoryCached)
            }
        }

        Result.failure(Exception(lastErrorMessage))
    }

    override suspend fun getHadithDetailFromApi(id: String): Result<Hadith> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cachedMemory = cachedHadithsMap[id]?.sanitized()
            if (cachedMemory != null && cachedMemory.arabicText.isNotBlank() && cachedMemory.indonesianTranslation.isNotBlank()) {
                return@withContext Result.success(cachedMemory)
            }
        }

        var lastErrorMessage = "Gagal memuat detail hadis dari API."

        try {
            val response = ApiClient.myQuranV3ApiService.getHadithDetailRaw(id)
            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                val hadith = dto?.toHadith()?.sanitized()
                if (hadith != null) {
                    mutex.withLock {
                        cachedHadithsMap[hadith.id] = hadith
                        allHadithsFlow.value = cachedHadithsMap.values.toList()
                    }
                    return@withContext Result.success(hadith)
                }
            }
        } catch (e: Exception) {
            lastErrorMessage = mapException(e)
        }

        mutex.withLock {
            val offlineHadiths = offlineManager?.getHadiths()
            val cachedOffline = offlineHadiths?.find { it.id == id }?.sanitized()
            if (cachedOffline != null) {
                return@withContext Result.success(cachedOffline)
            }

            val cachedDaily = cacheManager?.getHadith()?.sanitized()
            if (cachedDaily?.id == id) {
                return@withContext Result.success(cachedDaily)
            }
        }

        Result.failure(Exception(lastErrorMessage))
    }

    private fun mapHttpError(code: Int): String {
        return when (code) {
            404 -> "Hadis tidak ditemukan di server MyQuran (HTTP 404)."
            429 -> "Terlalu banyak permintaan ke server (HTTP 429)."
            in 500..599 -> "Server MyQuran sedang mengalami gangguan (HTTP $code)."
            else -> "Gagal memuat data dari server (HTTP $code)."
        }
    }

    private fun mapException(e: Exception): String {
        return when (e) {
            is UnknownHostException, is ConnectException -> "Tidak ada koneksi internet. Periksa jaringan jaringan Anda."
            is HttpException -> mapHttpError(e.code())
            else -> "Terjadi kesalahan koneksi: ${e.localizedMessage ?: e.message}"
        }
    }

    override suspend fun getDailyHadith(): Hadith? = withContext(Dispatchers.IO) {
        mutex.withLock {
            (cacheManager?.getHadith() ?: cachedHadithsMap.values.firstOrNull())?.sanitized()
        }
    }

    override suspend fun getRandomHadith(): Hadith? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val list = offlineManager?.getHadiths() ?: cachedHadithsMap.values.toList()
            list.randomOrNull()?.sanitized()
        }
    }

    override fun getAllHadiths(): Flow<List<Hadith>> {
        return allHadithsFlow.asStateFlow()
    }
}

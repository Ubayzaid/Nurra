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
        chapter = chapter?.let { cleanHadithText(it) }?.ifBlank { null },
        prevId = prevId,
        nextId = nextId
    )
}

fun HadithDto.toHadith(): Hadith? {
    val rawId = id?.toString() ?: idHadis?.toString() ?: return null
    if (rawId.isBlank()) return null

    val rawArabic = cleanHadithText(text?.ar ?: text?.teksArab ?: arabic ?: arab ?: ar ?: teksArab)
    val rawIndo = cleanHadithText(text?.id ?: text?.idn ?: text?.teksIndonesia ?: terjemah ?: indo ?: idn ?: teksIndonesia)

    if (rawArabic.isBlank() && rawIndo.isBlank()) return null

    val rawTitle = cleanHadithText(title ?: judul ?: nama ?: "Hadis #$rawId")
    val rawSource = cleanHadithText(takhrij ?: sumber ?: perawi ?: "Ensiklopedia Hadis")
    val rawBook = cleanHadithText(kitab ?: book ?: "Ensiklopedia Hadis")
    val rawNumber = (no ?: nomor ?: number ?: rawId)?.toString()?.toIntOrNull() ?: rawId.toIntOrNull() ?: 1
    val rawGrade = cleanHadithText(grade ?: derajat ?: status).ifBlank { null }
    val rawBab = cleanHadithText(hikmah ?: bab).ifBlank { null }
    val rawPrev = prev?.toString()
    val rawNext = next?.toString()

    return Hadith(
        id = rawId,
        title = if (rawTitle.isBlank()) "Hadis #$rawId" else rawTitle,
        arabicText = rawArabic,
        indonesianTranslation = rawIndo,
        source = if (rawSource.isBlank()) "Ensiklopedia Hadis" else rawSource,
        bookName = if (rawBook.isBlank()) "Ensiklopedia Hadis" else rawBook,
        hadithNumber = rawNumber,
        grade = rawGrade,
        chapter = rawBab,
        prevId = rawPrev,
        nextId = rawNext
    ).sanitized()
}

fun parseHadithDtoFromJson(jsonElement: JsonElement?): HadithDto? {
    if (jsonElement == null || jsonElement.isJsonNull) return null
    val gson = Gson()
    try {
        if (jsonElement.isJsonObject) {
            val obj = jsonElement.asJsonObject
            if (obj.has("data") && !obj.get("data").isJsonNull) {
                val dataElem = obj.get("data")
                if (dataElem.isJsonObject) {
                    val dataObj = dataElem.asJsonObject
                    if (dataObj.has("hadis")) {
                        val hadisElem = dataObj.get("hadis")
                        if (hadisElem.isJsonObject) {
                            return gson.fromJson(hadisElem, HadithDto::class.java)
                        } else if (hadisElem.isJsonArray) {
                            val arr = hadisElem.asJsonArray
                            if (arr.size() > 0 && arr.get(0).isJsonObject) {
                                return gson.fromJson(arr.get(0), HadithDto::class.java)
                            }
                        }
                    }
                    if (dataObj.has("contents")) {
                        val contentsElem = dataObj.get("contents")
                        if (contentsElem.isJsonObject) {
                            return gson.fromJson(contentsElem, HadithDto::class.java)
                        } else if (contentsElem.isJsonArray) {
                            val arr = contentsElem.asJsonArray
                            if (arr.size() > 0 && arr.get(0).isJsonObject) {
                                return gson.fromJson(arr.get(0), HadithDto::class.java)
                            }
                        }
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
            try {
                val initialList = mutableListOf<Hadith>()
                cacheManager?.getHadith()?.let {
                    initialList.add(it.sanitized())
                }
                offlineManager?.getHadiths()?.forEach {
                    initialList.add(it.sanitized())
                }
                if (initialList.isNotEmpty()) {
                    mutex.withLock {
                        initialList.forEach { cachedHadithsMap[it.id] = it }
                        allHadithsFlow.value = cachedHadithsMap.values.toList()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading offline/cache hadiths in init: ${e.message}")
            }
        }
    }

    override suspend fun getRandomHadithFromApi(): Result<Hadith> = withContext(Dispatchers.IO) {
        var lastErrorMessage = "Gagal memuat hadis dari API."

        // 1. Primary: MyQuran v3 Raw Random Endpoint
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
                } else {
                    lastErrorMessage = "Respons API tidak dapat dipetakan."
                }
            } else {
                lastErrorMessage = mapHttpError(response.code())
            }
        } catch (e: Exception) {
            lastErrorMessage = mapException(e)
        }

        // 2. Secondary Fallback: MyQuran v3 Explore Raw Endpoint
        try {
            val randomPage = (1..30).random()
            val response = ApiClient.myQuranV3ApiService.getHadithsExploreRaw(page = randomPage, limit = 1)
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
            Log.e(TAG, "Explore endpoint fallback error: ${e.message}")
        }

        // 3. Disk & Offline Fallback
        val cachedDisk = cacheManager?.getHadith()?.sanitized()
        if (cachedDisk != null && cachedDisk.arabicText.isNotBlank()) {
            return@withContext Result.success(cachedDisk)
        }

        val offlineHadiths = offlineManager?.getHadiths()
        if (!offlineHadiths.isNullOrEmpty()) {
            val cachedOffline = offlineHadiths.random().sanitized()
            return@withContext Result.success(cachedOffline)
        }

        mutex.withLock {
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

        // 1. Try MyQuran v3 Raw Show Endpoint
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
                } else {
                    lastErrorMessage = "Respons detail API tidak dapat dipetakan."
                }
            } else {
                lastErrorMessage = mapHttpError(response.code())
            }
        } catch (e: Exception) {
            lastErrorMessage = mapException(e)
        }

        // 2. Check Offline Storage & Disk Cache
        val offlineHadiths = offlineManager?.getHadiths()
        val cachedOffline = offlineHadiths?.find { it.id == id }?.sanitized()
        if (cachedOffline != null) {
            return@withContext Result.success(cachedOffline)
        }

        val cachedDaily = cacheManager?.getHadith()?.sanitized()
        if (cachedDaily?.id == id) {
            return@withContext Result.success(cachedDaily)
        }

        Result.failure(Exception(lastErrorMessage))
    }

    private fun mapHttpError(code: Int): String {
        return when (code) {
            404 -> "Hadis tidak ditemukan di server MyQuran (HTTP 404)."
            429 -> "Terlalu banyak permintaan ke server (HTTP 429). Silakan tunggu beberapa saat."
            in 500..599 -> "Server MyQuran sedang mengalami gangguan (HTTP $code)."
            else -> "Gagal memuat data dari server (HTTP $code)."
        }
    }

    private fun mapException(e: Exception): String {
        if (e is kotlinx.coroutines.CancellationException) throw e
        return when (e) {
            is UnknownHostException, is ConnectException -> "Tidak ada koneksi internet. Periksa jaringan Anda."
            is HttpException -> mapHttpError(e.code())
            else -> "Terjadi kesalahan koneksi: ${e.localizedMessage ?: e.message}"
        }
    }

    override suspend fun getDailyHadith(): Hadith? = withContext(Dispatchers.IO) {
        val diskHadith = cacheManager?.getHadith()?.sanitized()
        if (diskHadith != null) return@withContext diskHadith
        mutex.withLock {
            cachedHadithsMap.values.firstOrNull()?.sanitized()
        }
    }

    override suspend fun getRandomHadith(): Hadith? = withContext(Dispatchers.IO) {
        val offlineList = offlineManager?.getHadiths()
        if (!offlineList.isNullOrEmpty()) {
            return@withContext offlineList.random().sanitized()
        }
        mutex.withLock {
            cachedHadithsMap.values.randomOrNull()?.sanitized()
        }
    }

    override fun getAllHadiths(): Flow<List<Hadith>> {
        return allHadithsFlow.asStateFlow()
    }
}

class LocalHadithRepository(
    context: Context? = null
) : HadithRepository by RemoteHadithRepository(context)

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
import retrofit2.HttpException
import java.net.ConnectException
import java.net.UnknownHostException

interface HadithRepository {
    suspend fun getRandomHadithFromApi(): Result<Hadith>
    suspend fun getHadithDetailFromApi(id: String): Result<Hadith>
    fun getDailyHadith(): Hadith?
    fun getRandomHadith(): Hadith?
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

    // 2. Remove guillemets and quotation markup symbols («, », ‹, ›, <<, >>)
    cleaned = cleaned
        .replace("«", "")
        .replace("»", "")
        .replace("‹", "")
        .replace("›", "")
        .replace("<<", "")
        .replace(">>", "")

    // 3. Remove zero-width and invisible control characters that break Arabic font rendering & harakat anchoring
    // \u200C: Zero-Width Non-Joiner (ZWNJ) - breaks cursive Arabic joining & causes harakat detachment
    // \u200D: Zero-Width Joiner (ZWJ)
    // \u200E: Left-to-Right Mark (LRM)
    // \u200F: Right-to-Left Mark (RLM)
    // \uFEFF: Byte Order Mark / Zero-Width No-Break Space
    // \u00AD: Soft Hyphen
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

                    if (dataObj.has("hadis") && dataObj.get("hadis").isJsonArray) {
                        val arr = dataObj.getAsJsonArray("hadis")
                        if (arr.size() > 0 && arr.get(0).isJsonObject) {
                            return gson.fromJson(arr.get(0), HadithDto::class.java)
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

    init {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                cacheManager?.getHadith()?.let {
                    val sanitized = it.sanitized()
                    cachedHadithsMap[sanitized.id] = sanitized
                }
                offlineManager?.getHadiths()?.forEach {
                    val sanitized = it.sanitized()
                    cachedHadithsMap[sanitized.id] = sanitized
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading offline/cache hadiths in init: ${e.message}")
            }
        }
    }

    override suspend fun getRandomHadithFromApi(): Result<Hadith> {
        var lastErrorMessage = "Gagal memuat hadis dari API."

        // 1. Try MyQuran v3 Raw Random Endpoint
        try {
            Log.d(TAG, "[API Call] GET https://api.myquran.com/v3/hadis/enc/random")
            val response = ApiClient.myQuranV3ApiService.getRandomHadithRaw()
            Log.d(TAG, "[API Res] HTTP ${response.code()} for hadis/enc/random")

            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                val hadith = dto?.toHadith()?.sanitized()
                if (hadith != null) {
                    cachedHadithsMap[hadith.id] = hadith
                    cacheManager?.saveHadith(hadith)
                    Log.d(TAG, "[API Success] Random Hadith loaded from v3 random endpoint: ID=${hadith.id}, title=${hadith.title}")
                    return Result.success(hadith)
                } else {
                    lastErrorMessage = "Respons API tidak dapat dipetakan."
                    Log.e(TAG, "[API Parse Error] Failed to map JsonElement into HadithDto")
                }
            } else {
                lastErrorMessage = mapHttpError(response.code())
                Log.e(TAG, "[API Error] HTTP ${response.code()}: ${response.message()}")
            }
        } catch (e: Exception) {
            lastErrorMessage = mapException(e)
            Log.e(TAG, "[API Exception] getRandomHadithRaw exception: ${e.message}", e)
        }

        // 2. Try MyQuran v3 Explore Raw Endpoint
        try {
            val randomPage = (1..30).random()
            Log.d(TAG, "[API Call] GET https://api.myquran.com/v3/hadis/enc/explore?page=$randomPage&limit=1")
            val response = ApiClient.myQuranV3ApiService.getHadithsExploreRaw(page = randomPage, limit = 1)
            Log.d(TAG, "[API Res] HTTP ${response.code()} for hadis/enc/explore")

            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                val hadith = dto?.toHadith()?.sanitized()
                if (hadith != null) {
                    cachedHadithsMap[hadith.id] = hadith
                    cacheManager?.saveHadith(hadith)
                    Log.d(TAG, "[API Success] Random Hadith loaded from v3 explore endpoint: ID=${hadith.id}")
                    return Result.success(hadith)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "[API Exception] explore raw exception: ${e.message}", e)
        }

        // 3. Disk / Cache Fallback for Daily Hadith
        val cachedDisk = cacheManager?.getHadith()?.sanitized()
        if (cachedDisk != null && cachedDisk.arabicText.isNotBlank()) {
            Log.d(TAG, "Returning cached API Hadith from disk for Daily Hadith")
            return Result.success(cachedDisk)
        }

        val offlineHadiths = offlineManager?.getHadiths()
        if (!offlineHadiths.isNullOrEmpty()) {
            val cachedOffline = offlineHadiths.random().sanitized()
            return Result.success(cachedOffline)
        }

        if (cachedHadithsMap.isNotEmpty()) {
            val memoryCached = cachedHadithsMap.values.random().sanitized()
            return Result.success(memoryCached)
        }

        return Result.failure(Exception(lastErrorMessage))
    }

    override suspend fun getHadithDetailFromApi(id: String): Result<Hadith> {
        val cachedMemory = cachedHadithsMap[id]?.sanitized()
        if (cachedMemory != null && cachedMemory.arabicText.isNotBlank() && cachedMemory.indonesianTranslation.isNotBlank()) {
            Log.d(TAG, "Returning in-memory cached Hadith detail for ID=$id")
            return Result.success(cachedMemory)
        }

        var lastErrorMessage = "Gagal memuat detail hadis dari API."

        // 1. Try MyQuran v3 Raw Show Endpoint
        try {
            Log.d(TAG, "[API Call] GET https://api.myquran.com/v3/hadis/enc/show/$id")
            val response = ApiClient.myQuranV3ApiService.getHadithDetailRaw(id)
            Log.d(TAG, "[API Res] HTTP ${response.code()} for hadis/enc/show/$id")

            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                val hadith = dto?.toHadith()?.sanitized()
                if (hadith != null) {
                    cachedHadithsMap[hadith.id] = hadith
                    Log.d(TAG, "[API Success] Hadith detail loaded from v3 show endpoint: ID=${hadith.id}")
                    return Result.success(hadith)
                } else {
                    lastErrorMessage = "Respons detail API tidak dapat dipetakan."
                }
            } else {
                lastErrorMessage = mapHttpError(response.code())
                Log.e(TAG, "[API Error] HTTP ${response.code()}: ${response.message()}")
            }
        } catch (e: Exception) {
            lastErrorMessage = mapException(e)
            Log.e(TAG, "[API Exception] getHadithDetailRaw exception: ${e.message}", e)
        }

        // Check Disk Cache
        val offlineHadiths = offlineManager?.getHadiths()
        val cachedOffline = offlineHadiths?.find { it.id == id }?.sanitized()
        if (cachedOffline != null) {
            return Result.success(cachedOffline)
        }

        val cachedDaily = cacheManager?.getHadith()?.sanitized()
        if (cachedDaily?.id == id) {
            return Result.success(cachedDaily)
        }

        return Result.failure(Exception(lastErrorMessage))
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
        return when (e) {
            is UnknownHostException, is ConnectException -> "Tidak ada koneksi internet. Periksa jaringan Anda."
            is HttpException -> mapHttpError(e.code())
            else -> "Terjadi kesalahan koneksi: ${e.localizedMessage ?: e.message}"
        }
    }

    override fun getDailyHadith(): Hadith? {
        return (cacheManager?.getHadith() ?: cachedHadithsMap.values.firstOrNull())?.sanitized()
    }

    override fun getRandomHadith(): Hadith? {
        val list = offlineManager?.getHadiths() ?: cachedHadithsMap.values.toList()
        return list.randomOrNull()?.sanitized()
    }

    override fun getAllHadiths(): Flow<List<Hadith>> {
        val list = (offlineManager?.getHadiths() ?: cachedHadithsMap.values.toList()).map { it.sanitized() }
        return MutableStateFlow(list).asStateFlow()
    }
}

class LocalHadithRepository : HadithRepository by RemoteHadithRepository()

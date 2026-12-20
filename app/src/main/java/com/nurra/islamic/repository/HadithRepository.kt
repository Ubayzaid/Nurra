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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

interface HadithRepository {
    suspend fun getRandomHadithFromApi(): Result<Hadith>
    suspend fun getHadithDetailFromApi(id: String): Result<Hadith>
    fun getDailyHadith(): Hadith?
    fun getRandomHadith(): Hadith?
    fun getAllHadiths(): Flow<List<Hadith>>
}

fun HadithDto.toHadith(fallbackId: String = "1"): Hadith {
    val rawId = id?.toString() ?: idHadis?.toString() ?: fallbackId
    val rawTitle = title ?: judul ?: nama ?: "Hadis No. ${no ?: nomor ?: number ?: rawId}"
    val rawArabic = arabic ?: arab ?: ar ?: teksArab ?: ""
    val rawIndo = terjemah ?: indo ?: idn ?: teksIndonesia ?: ""
    val rawSource = sumber ?: perawi ?: "HR. Hadis"
    val rawBook = kitab ?: book ?: "Ensiklopedia Hadis"
    val rawNumber = (no ?: nomor ?: number)?.toString()?.toIntOrNull() ?: 1
    val rawGrade = derajat ?: status ?: grade
    val rawBab = bab
    val rawPrev = prev?.toString()
    val rawNext = next?.toString()

    return Hadith(
        id = rawId,
        title = rawTitle,
        arabicText = rawArabic,
        indonesianTranslation = rawIndo,
        source = rawSource,
        bookName = rawBook,
        hadithNumber = rawNumber,
        grade = rawGrade,
        chapter = rawBab,
        prevId = rawPrev,
        nextId = rawNext
    )
}

fun parseHadithDtoFromJson(jsonElement: JsonElement?): HadithDto? {
    if (jsonElement == null || jsonElement.isJsonNull) return null
    val gson = Gson()

    try {
        if (jsonElement.isJsonObject) {
            val obj = jsonElement.asJsonObject

            // 1. Check if obj has "data" field
            if (obj.has("data") && !obj.get("data").isJsonNull) {
                val dataElem = obj.get("data")
                if (dataElem.isJsonObject) {
                    val dataObj = dataElem.asJsonObject
                    if (dataObj.has("hadis") && dataObj.get("hadis").isJsonObject) {
                        return gson.fromJson(dataObj.get("hadis"), HadithDto::class.java)
                    }
                    return gson.fromJson(dataObj, HadithDto::class.java)
                } else if (dataElem.isJsonArray) {
                    val arr = dataElem.asJsonArray
                    if (arr.size() > 0 && arr.get(0).isJsonObject) {
                        return gson.fromJson(arr.get(0), HadithDto::class.java)
                    }
                }
            }

            // 2. Direct JsonObject representing HadithDto
            if (obj.has("arabic") || obj.has("arab") || obj.has("teksArab") || obj.has("ar") || obj.has("title") || obj.has("judul") || obj.has("terjemah")) {
                return gson.fromJson(obj, HadithDto::class.java)
            }
        } else if (jsonElement.isJsonArray) {
            val arr = jsonElement.asJsonArray
            if (arr.size() > 0 && arr.get(0).isJsonObject) {
                return gson.fromJson(arr.get(0), HadithDto::class.java)
            }
        }
    } catch (e: Exception) {
        Log.e("NurraHadithParser", "Error parsing Hadith JSON: ${e.message}")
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
        // Hydrate in-memory cache with genuine API results from disk cache if available
        cacheManager?.getHadith()?.let {
            cachedHadithsMap[it.id] = it
        }
        offlineManager?.getHadiths()?.forEach {
            cachedHadithsMap[it.id] = it
        }
    }

    override suspend fun getRandomHadithFromApi(): Result<Hadith> {
        // 1. Try MyQuran v3 Raw Endpoint (handles Object/Array/Wrapped flexible JSON)
        try {
            Log.d(TAG, "[API Call] Fetching random Hadith from MyQuran v3 raw endpoint...")
            val response = ApiClient.myQuranV3ApiService.getRandomHadithRaw()
            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                if (dto != null) {
                    val hadith = dto.toHadith(fallbackId = "rand-${System.currentTimeMillis()}")
                    if (hadith.arabicText.isNotBlank() || hadith.indonesianTranslation.isNotBlank()) {
                        cachedHadithsMap[hadith.id] = hadith
                        cacheManager?.saveHadith(hadith)
                        Log.d(TAG, "Successfully fetched random Hadith from v3 raw endpoint: ID=${hadith.id}, title=${hadith.title}")
                        return Result.success(hadith)
                    }
                }
            } else {
                Log.e(TAG, "[API Error] MyQuran v3 raw random hadith failed HTTP ${response.code()}: ${response.message()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "[API Exception] MyQuran v3 raw random hadith failed: ${e.message}", e)
        }

        // 2. Try MyQuran v3 Explore Raw Endpoint
        try {
            val randomPage = (1..30).random()
            Log.d(TAG, "[API Call] Fetching random Hadith from MyQuran v3 explore raw page $randomPage...")
            val response = ApiClient.myQuranV3ApiService.getHadithsExploreRaw(page = randomPage, limit = 1)
            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                if (dto != null) {
                    val hadith = dto.toHadith(fallbackId = "explore-$randomPage")
                    if (hadith.arabicText.isNotBlank() || hadith.indonesianTranslation.isNotBlank()) {
                        cachedHadithsMap[hadith.id] = hadith
                        cacheManager?.saveHadith(hadith)
                        Log.d(TAG, "Successfully fetched random Hadith from v3 explore raw endpoint: ID=${hadith.id}")
                        return Result.success(hadith)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "[API Exception] MyQuran v3 explore raw hadith failed: ${e.message}", e)
        }

        // 3. Try Standard Typed Endpoint
        try {
            val response = ApiClient.myQuranV3ApiService.getRandomHadith()
            if (response.isSuccessful && response.body()?.data != null) {
                val hadith = response.body()!!.data!!.toHadith(fallbackId = "rand-${System.currentTimeMillis()}")
                if (hadith.arabicText.isNotBlank() || hadith.indonesianTranslation.isNotBlank()) {
                    cachedHadithsMap[hadith.id] = hadith
                    cacheManager?.saveHadith(hadith)
                    return Result.success(hadith)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "[API Exception] Standard typed getRandomHadith failed: ${e.message}", e)
        }

        // Offline / Failure fallback: Use genuine API hadith saved in cache if present
        val cachedDisk = cacheManager?.getHadith()
        if (cachedDisk != null && (cachedDisk.arabicText.isNotBlank() || cachedDisk.indonesianTranslation.isNotBlank())) {
            Log.d(TAG, "Returning cached API Hadith from disk for Daily Hadith")
            return Result.success(cachedDisk)
        }

        val offlineHadiths = offlineManager?.getHadiths()
        if (!offlineHadiths.isNullOrEmpty()) {
            val cachedOffline = offlineHadiths.random()
            return Result.success(cachedOffline)
        }

        if (cachedHadithsMap.isNotEmpty()) {
            val memoryCached = cachedHadithsMap.values.random()
            return Result.success(memoryCached)
        }

        return Result.failure(Exception("Gagal memuat hadis dari API. Hubungkan perangkat ke internet untuk memuat hadis."))
    }

    override suspend fun getHadithDetailFromApi(id: String): Result<Hadith> {
        val cachedMemory = cachedHadithsMap[id]
        if (cachedMemory != null && (cachedMemory.arabicText.isNotBlank() || cachedMemory.indonesianTranslation.isNotBlank())) {
            Log.d(TAG, "Returning in-memory cached Hadith detail for ID=$id")
            return Result.success(cachedMemory)
        }

        // 1. Try MyQuran v3 Raw Show Endpoint
        try {
            Log.d(TAG, "[API Call] Fetching Hadith detail for ID=$id from MyQuran v3 raw show endpoint...")
            val response = ApiClient.myQuranV3ApiService.getHadithDetailRaw(id)
            if (response.isSuccessful && response.body() != null) {
                val dto = parseHadithDtoFromJson(response.body())
                if (dto != null) {
                    val hadith = dto.toHadith(fallbackId = id)
                    if (hadith.arabicText.isNotBlank() || hadith.indonesianTranslation.isNotBlank()) {
                        cachedHadithsMap[hadith.id] = hadith
                        Log.d(TAG, "Successfully fetched Hadith detail from v3 raw endpoint: ID=${hadith.id}")
                        return Result.success(hadith)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "[API Exception] getHadithDetailFromApi v3 raw failed for ID=$id: ${e.message}", e)
        }

        // 2. Try Standard Typed Endpoint
        try {
            val response = ApiClient.myQuranV3ApiService.getHadithDetail(id)
            if (response.isSuccessful && response.body()?.data != null) {
                val hadith = response.body()!!.data!!.toHadith(fallbackId = id)
                if (hadith.arabicText.isNotBlank() || hadith.indonesianTranslation.isNotBlank()) {
                    cachedHadithsMap[hadith.id] = hadith
                    return Result.success(hadith)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "[API Exception] getHadithDetailFromApi standard failed: ${e.message}", e)
        }

        // Return cached if available on disk
        val offlineHadiths = offlineManager?.getHadiths()
        val cachedOffline = offlineHadiths?.find { it.id == id }
        if (cachedOffline != null) {
            return Result.success(cachedOffline)
        }

        val cachedDaily = cacheManager?.getHadith()
        if (cachedDaily?.id == id) {
            return Result.success(cachedDaily)
        }

        return Result.failure(Exception("Detail hadis belum tersimpan di cache. Hubungkan perangkat ke internet untuk memuat."))
    }

    override fun getDailyHadith(): Hadith? {
        return cacheManager?.getHadith() ?: cachedHadithsMap.values.firstOrNull()
    }

    override fun getRandomHadith(): Hadith? {
        val list = offlineManager?.getHadiths() ?: cachedHadithsMap.values.toList()
        return list.randomOrNull()
    }

    override fun getAllHadiths(): Flow<List<Hadith>> {
        val list = offlineManager?.getHadiths() ?: cachedHadithsMap.values.toList()
        return MutableStateFlow(list).asStateFlow()
    }
}

class LocalHadithRepository : HadithRepository by RemoteHadithRepository()

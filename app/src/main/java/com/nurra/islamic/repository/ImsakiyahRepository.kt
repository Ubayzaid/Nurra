package com.nurra.islamic.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.ImsakiyahDetailData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class ImsakiyahRepository(private val context: Context) {

    private val KEY_IMSAKIYAH_PROVINSI = stringPreferencesKey("imsakiyah_provinsi")
    private val KEY_IMSAKIYAH_KABKOTA = stringPreferencesKey("imsakiyah_kabkota")

    private fun getCacheKey(provinsi: String, kabkota: String): androidx.datastore.preferences.core.Preferences.Key<String> {
        val cleanKey = "imsakiyah_cache_${provinsi.lowercase().trim().replace(" ", "_")}_${kabkota.lowercase().trim().replace(" ", "_")}"
        return stringPreferencesKey(cleanKey)
    }

    private val gson = Gson()

    private val fallbackProvinces = listOf(
        "ACEH", "SUMATERA UTARA", "SUMATERA BARAT", "RIAU", "KEPULAUAN RIAU",
        "JAMBI", "SUMATERA SELATAN", "BANGKA BELITUNG", "BENGKULU", "LAMPUNG",
        "DKI JAKARTA", "JAWA BARAT", "BANTEN", "JAWA TENGAH", "DI YOGYAKARTA",
        "JAWA TIMUR", "BALI", "NUSA TENGGARA BARAT", "NUSA TENGGARA TIMUR",
        "KALIMANTAN BARAT", "KALIMANTAN TENGAH", "KALIMANTAN SELATAN", "KALIMANTAN TIMUR", "KALIMANTAN UTARA",
        "SULAWESI UTARA", "GORONTALO", "SULAWESI TENGAH", "SULAWESI BARAT", "SULAWESI SELATAN", "SULAWESI TENGGARA",
        "MALUKU", "MALUKU UTARA", "PAPUA", "PAPUA BARAT", "PAPUA SELATAN", "PAPUA TENGAH", "PAPUA PEGUNUNGAN"
    )

    private val fallbackCitiesMap = mapOf(
        "DKI JAKARTA" to listOf("KOTA JAKARTA", "KOTA JAKARTA PUSAT", "KOTA JAKARTA SELATAN", "KOTA JAKARTA BARAT", "KOTA JAKARTA TIMUR", "KOTA JAKARTA UTARA", "KAB. KEPULAUAN SERIBU"),
        "JAWA BARAT" to listOf("KOTA BANDUNG", "KOTA BOGOR", "KOTA BEKASI", "KOTA DEPOK", "KOTA CIMAHI", "KOTA TASIKMALAYA", "KAB. BANDUNG", "KAB. BOGOR"),
        "JAWA TENGAH" to listOf("KOTA SEMARANG", "KOTA SURAKARTA (SOLO)", "KOTA MAGELANG", "KOTA PEKALONGAN", "KAB. BANYUMAS"),
        "DI YOGYAKARTA" to listOf("KOTA YOGYAKARTA", "KAB. SLEMAN", "KAB. BANTUL", "KAB. GUNUNGKIDUL", "KAB. KULON PROGO"),
        "JAWA TIMUR" to listOf("KOTA SURABAYA", "KOTA MALANG", "KOTA KEDIRI", "KOTA MADIUN", "KAB. SIDOARJO", "KAB. GRESIK"),
        "BANTEN" to listOf("KOTA TANGERANG", "KOTA TANGERANG SELATAN", "KOTA SERANG", "KOTA CILEGON", "KAB. TANGERANG")
    )

    suspend fun getSelectedProvinsi(): String = withContext(Dispatchers.IO) {
        val prefs = context.dataStore.data.firstOrNull()
        prefs?.get(KEY_IMSAKIYAH_PROVINSI) ?: "DKI JAKARTA"
    }

    suspend fun getSelectedKabKota(): String = withContext(Dispatchers.IO) {
        val prefs = context.dataStore.data.firstOrNull()
        prefs?.get(KEY_IMSAKIYAH_KABKOTA) ?: "KOTA JAKARTA"
    }

    suspend fun saveSelectedLocation(provinsi: String, kabkota: String) = withContext(Dispatchers.IO) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IMSAKIYAH_PROVINSI] = provinsi
            prefs[KEY_IMSAKIYAH_KABKOTA] = kabkota
        }
    }

    suspend fun getCachedSchedule(provinsi: String, kabkota: String): ImsakiyahDetailData? {
        return withContext(Dispatchers.IO) {
            try {
                val prefs = context.dataStore.data.firstOrNull()
                val json = prefs?.get(getCacheKey(provinsi, kabkota))
                if (!json.isNullOrBlank()) {
                    val data = gson.fromJson(json, ImsakiyahDetailData::class.java)
                    data.copy(isFromCache = true)
                } else null
            } catch (e: Exception) {
                null
            }
        }
    }

    private suspend fun saveCachedSchedule(provinsi: String, kabkota: String, data: ImsakiyahDetailData) {
        withContext(Dispatchers.IO) {
            try {
                val cacheData = data.copy(isFromCache = false, cacheTimestampMs = System.currentTimeMillis())
                val json = gson.toJson(cacheData)
                context.dataStore.edit { prefs ->
                    prefs[getCacheKey(provinsi, kabkota)] = json
                }
            } catch (e: Exception) {
                // Ignore cache write error
            }
        }
    }

    suspend fun fetchProvinces(): Result<List<String>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = ApiClient.eQuranApiService.getImsakiyahProvinsi()
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.data
                    if (list.isNotEmpty()) {
                        Result.success(list)
                    } else {
                        Result.success(fallbackProvinces)
                    }
                } else {
                    Result.success(fallbackProvinces)
                }
            } catch (e: Exception) {
                Result.success(fallbackProvinces)
            }
        }
    }

    suspend fun fetchRegencies(provinsi: String): Result<List<String>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = ApiClient.eQuranApiService.getImsakiyahKabKota(provinsi)
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.data
                    if (list.isNotEmpty()) {
                        Result.success(list)
                    } else {
                        val fallback = fallbackCitiesMap[provinsi] ?: listOf("KOTA $provinsi", "KAB. $provinsi")
                        Result.success(fallback)
                    }
                } else {
                    val fallback = fallbackCitiesMap[provinsi] ?: listOf("KOTA $provinsi", "KAB. $provinsi")
                    Result.success(fallback)
                }
            } catch (e: Exception) {
                val fallback = fallbackCitiesMap[provinsi] ?: listOf("KOTA $provinsi", "KAB. $provinsi")
                Result.success(fallback)
            }
        }
    }

    suspend fun fetchImsakiyahSchedule(provinsi: String, kabkota: String): Result<ImsakiyahDetailData> {
        return withContext(Dispatchers.IO) {
            try {
                val response = ApiClient.eQuranApiService.getImsakiyahSchedule(provinsi, kabkota)
                if (response.isSuccessful && response.body() != null && response.body()!!.data != null) {
                    val data = response.body()!!.data!!
                    if (data.jadwal.isNotEmpty()) {
                        saveCachedSchedule(provinsi, kabkota, data)
                        saveSelectedLocation(provinsi, kabkota)
                        Result.success(data)
                    } else {
                        val cached = getCachedSchedule(provinsi, kabkota)
                        if (cached != null) {
                            Result.success(cached)
                        } else {
                            Result.failure(Exception("Jadwal Imsakiyah untuk $kabkota, $provinsi belum dirilis oleh Bimas Islam Kemenag RI"))
                        }
                    }
                } else {
                    val cached = getCachedSchedule(provinsi, kabkota)
                    if (cached != null) {
                        Result.success(cached)
                    } else {
                        Result.failure(Exception("Jadwal Imsakiyah untuk $kabkota, $provinsi belum dirilis oleh Bimas Islam Kemenag RI"))
                    }
                }
            } catch (e: Exception) {
                val cached = getCachedSchedule(provinsi, kabkota)
                if (cached != null) {
                    Result.success(cached)
                } else {
                    Result.failure(Exception("Tidak dapat terhubung ke server. Jadwal Imsakiyah belum tersedia untuk $kabkota, $provinsi"))
                }
            }
        }
    }
}

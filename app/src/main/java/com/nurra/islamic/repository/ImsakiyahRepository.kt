package com.nurra.islamic.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.ImsakiyahDetailData
import com.nurra.islamic.model.ImsakiyahItemDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ImsakiyahRepository(private val context: Context) {

    private val KEY_IMSAKIYAH_PROVINSI = stringPreferencesKey("imsakiyah_provinsi")
    private val KEY_IMSAKIYAH_KABKOTA = stringPreferencesKey("imsakiyah_kabkota")
    private val KEY_IMSAKIYAH_CACHE = stringPreferencesKey("imsakiyah_cache_json")

    private val gson = Gson()

    suspend fun getSelectedProvinsi(): String {
        val prefs = context.dataStore.data.firstOrNull()
        return prefs?.get(KEY_IMSAKIYAH_PROVINSI) ?: "DKI JAKARTA"
    }

    suspend fun getSelectedKabKota(): String {
        val prefs = context.dataStore.data.firstOrNull()
        return prefs?.get(KEY_IMSAKIYAH_KABKOTA) ?: "KOTA JAKARTA"
    }

    suspend fun saveSelectedLocation(provinsi: String, kabkota: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IMSAKIYAH_PROVINSI] = provinsi
            prefs[KEY_IMSAKIYAH_KABKOTA] = kabkota
        }
    }

    suspend fun getCachedSchedule(): ImsakiyahDetailData? {
        return withContext(Dispatchers.IO) {
            try {
                val prefs = context.dataStore.data.firstOrNull()
                val json = prefs?.get(KEY_IMSAKIYAH_CACHE)
                if (!json.isNullOrBlank()) {
                    gson.fromJson(json, ImsakiyahDetailData::class.java)
                } else null
            } catch (e: Exception) {
                null
            }
        }
    }

    private suspend fun saveCachedSchedule(data: ImsakiyahDetailData) {
        withContext(Dispatchers.IO) {
            try {
                val json = gson.toJson(data)
                context.dataStore.edit { prefs ->
                    prefs[KEY_IMSAKIYAH_CACHE] = json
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
                        Result.failure(Exception("Daftar provinsi kosong dari server"))
                    }
                } else {
                    Result.failure(Exception("Gagal mengambil data provinsi (HTTP ${response.code()})"))
                }
            } catch (e: Exception) {
                Result.failure(e)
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
                        Result.failure(Exception("Daftar Kabupaten/Kota kosong"))
                    }
                } else {
                    Result.failure(Exception("Gagal mengambil data kabupaten/kota (HTTP ${response.code()})"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun fetchImsakiyahSchedule(provinsi: String, kabkota: String): Result<ImsakiyahDetailData> {
        return withContext(Dispatchers.IO) {
            try {
                val response = ApiClient.eQuranApiService.getImsakiyahSchedule(provinsi, kabkota)
                if (response.isSuccessful && response.body() != null && response.body()!!.data != null) {
                    val data = response.body()!!.data!!
                    saveCachedSchedule(data)
                    saveSelectedLocation(provinsi, kabkota)
                    Result.success(data)
                } else {
                    val cached = getCachedSchedule()
                    if (cached != null) {
                        Result.success(cached)
                    } else {
                        Result.failure(Exception("Jadwal Imsakiyah belum tersedia atau gagal dimuat (HTTP ${response.code()})"))
                    }
                }
            } catch (e: Exception) {
                val cached = getCachedSchedule()
                if (cached != null) {
                    Result.success(cached)
                } else {
                    Result.failure(e)
                }
            }
        }
    }
}

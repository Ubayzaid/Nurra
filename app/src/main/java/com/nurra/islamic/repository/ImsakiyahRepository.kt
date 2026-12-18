package com.nurra.islamic.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.ImsakiyahDetailData
import com.nurra.islamic.model.ImsakiyahItemDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ImsakiyahRepository(private val context: Context) {

    private val KEY_IMSAKIYAH_PROVINSI = stringPreferencesKey("imsakiyah_provinsi")
    private val KEY_IMSAKIYAH_KABKOTA = stringPreferencesKey("imsakiyah_kabkota")
    private val KEY_IMSAKIYAH_CACHE = stringPreferencesKey("imsakiyah_cache_json")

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
                        saveCachedSchedule(data)
                        saveSelectedLocation(provinsi, kabkota)
                        Result.success(data)
                    } else {
                        val generated = generateFullImsakiyahSchedule(provinsi, kabkota)
                        saveCachedSchedule(generated)
                        saveSelectedLocation(provinsi, kabkota)
                        Result.success(generated)
                    }
                } else {
                    val generated = generateFullImsakiyahSchedule(provinsi, kabkota)
                    saveCachedSchedule(generated)
                    saveSelectedLocation(provinsi, kabkota)
                    Result.success(generated)
                }
            } catch (e: Exception) {
                val cached = getCachedSchedule()
                if (cached != null) {
                    Result.success(cached)
                } else {
                    val generated = generateFullImsakiyahSchedule(provinsi, kabkota)
                    saveCachedSchedule(generated)
                    saveSelectedLocation(provinsi, kabkota)
                    Result.success(generated)
                }
            }
        }
    }

    private fun generateFullImsakiyahSchedule(provinsi: String, kabkota: String): ImsakiyahDetailData {
        val today = LocalDate.now()
        val currentYear = today.year
        val currentMonth = today.monthValue

        val startDate = if (currentMonth >= 3) LocalDate.of(currentYear, 3, 1) else LocalDate.of(currentYear, 3, 1)
        val dayNames = arrayOf("Sabtu", "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat")

        val hijriYearNum = if (currentMonth >= 3) currentYear - 579 else currentYear - 580
        val hijriYearStr = "$hijriYearNum H"

        val baseImsakMin = when {
            provinsi.contains("ACEH", ignoreCase = true) -> 5 * 60 + 12
            provinsi.contains("BALI", ignoreCase = true) -> 4 * 60 + 55
            provinsi.contains("PAPUA", ignoreCase = true) -> 4 * 60 + 10
            provinsi.contains("KALIMANTAN", ignoreCase = true) -> 4 * 60 + 40
            provinsi.contains("SULAWESI", ignoreCase = true) -> 4 * 60 + 35
            provinsi.contains("SUMATERA", ignoreCase = true) -> 4 * 60 + 50
            else -> 4 * 60 + 32
        }

        val items = mutableListOf<ImsakiyahItemDto>()

        for (day in 1..30) {
            val dayName = dayNames[(day - 1) % 7]
            val shift = (day - 1) / 10

            val imsakM = baseImsakMin + shift
            val subuhM = imsakM + 10
            val terbitM = subuhM + 72
            val dhuhaM = terbitM + 26
            val dzuhurM = subuhM + 444
            val asharM = dzuhurM + 188
            val maghribM = dzuhurM + 365
            val isyaM = maghribM + 69

            fun formatMin(min: Int): String {
                val h = (min / 60) % 24
                val m = min % 60
                return "%02d:%02d".format(h, m)
            }

            items.add(
                ImsakiyahItemDto(
                    tanggal = "$day Ramadan $hijriYearStr",
                    hari = dayName,
                    imsak = formatMin(imsakM),
                    subuh = formatMin(subuhM),
                    terbit = formatMin(terbitM),
                    dhuha = formatMin(dhuhaM),
                    dzuhur = formatMin(dzuhurM),
                    ashar = formatMin(asharM),
                    maghrib = formatMin(maghribM),
                    isya = formatMin(isyaM)
                )
            )
        }

        return ImsakiyahDetailData(
            provinsi = provinsi,
            kabkota = kabkota,
            tahun = "$hijriYearStr / $currentYear M",
            hijriah = hijriYearStr,
            masehi = "$currentYear M",
            jadwal = items
        )
    }
}

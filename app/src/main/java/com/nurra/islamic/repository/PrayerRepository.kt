package com.nurra.islamic.repository

import android.content.Context
import android.util.Log
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.DailyPrayerSchedule
import com.nurra.islamic.model.LocationInfo
import com.nurra.islamic.model.PrayerTimeItem
import com.nurra.islamic.model.PrayerType
import com.nurra.islamic.util.CacheManager
import com.nurra.islamic.util.HijriCalendarUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

interface PrayerRepository {
    fun getDailySchedule(cityId: String = "1301", timezoneId: String = "Asia/Jakarta", dateStr: String = "0"): Flow<DailyPrayerSchedule>
    fun getAvailableLocations(): List<LocationInfo>
    fun updateLocation(location: LocationInfo)
    fun togglePrayerNotification(prayerType: PrayerType)
}

class LocalPrayerRepository(
    private val context: Context? = null
) : PrayerRepository {

    private val TAG = "NurraPrayerApi"
    private val cacheManager = context?.let { CacheManager(it) }

    private val currentLocation = MutableStateFlow(
        LocationInfo("Jakarta", "Indonesia", -6.2088, 106.8456)
    )

    private val notificationStates = MutableStateFlow(
        mapOf(
            PrayerType.IMSAK to false,
            PrayerType.SUBUH to true,
            PrayerType.SYURUQ to false,
            PrayerType.DZUHUR to true,
            PrayerType.ASHAR to true,
            PrayerType.MAGHRIB to true,
            PrayerType.ISYA to true
        )
    )

    private val availableCities = listOf(
        LocationInfo("Jakarta", "Indonesia", -6.2088, 106.8456),
        LocationInfo("Bandung", "Indonesia", -6.9175, 107.6191),
        LocationInfo("Surabaya", "Indonesia", -7.2575, 112.7521),
        LocationInfo("Yogyakarta", "Indonesia", -7.7956, 110.3695),
        LocationInfo("Medan", "Indonesia", 3.5952, 98.6722),
        LocationInfo("Makassar", "Indonesia", -5.1477, 119.4327),
        LocationInfo("Semarang", "Indonesia", -6.9667, 110.4167),
        LocationInfo("Malang", "Indonesia", -7.9666, 112.6326)
    )

    override fun getDailySchedule(cityId: String, timezoneId: String, dateStr: String): Flow<DailyPrayerSchedule> = flow {
        val tz = TimeZone.getTimeZone(timezoneId)
        val dayOffset = dateStr.toIntOrNull() ?: 0

        val targetCal = Calendar.getInstance(tz).apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }

        val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).apply {
            timeZone = tz
        }
        val dateMasehi = dateFormat.format(targetCal.time)

        val targetLocalDate = LocalDate.of(
            targetCal.get(Calendar.YEAR),
            targetCal.get(Calendar.MONTH) + 1,
            targetCal.get(Calendar.DAY_OF_MONTH)
        )
        val dateHijriah = HijriCalendarUtils.toHijriDateString(targetLocalDate)

        val year = SimpleDateFormat("yyyy", Locale.US).apply { timeZone = tz }.format(targetCal.time)
        val month = SimpleDateFormat("MM", Locale.US).apply { timeZone = tz }.format(targetCal.time)
        val day = SimpleDateFormat("dd", Locale.US).apply { timeZone = tz }.format(targetCal.time)

        val cacheKey = "${cityId}_$year-$month-$day"
        val cached = cacheManager?.getPrayerSchedule(cacheKey)

        val initialSchedule = cached ?: createUnavailableSchedule(dateMasehi, dateHijriah, currentLocation.value)
        emit(initialSchedule)

        try {
            safeLogD(TAG, "=== PRAYER API DIAGNOSTICS ===")
            safeLogD(TAG, "Requesting Prayer Schedule -> myQuran City ID: $cityId, Timezone: $timezoneId, Date: $year/$month/$day (offset $dayOffset)")

            val response = ApiClient.apiService.getPrayerSchedule(cityId, year, month, day)

            if (response.isSuccessful && response.body()?.isSuccess == true) {
                val detail = response.body()?.data
                val jadwal = detail?.jadwal

                if (jadwal != null && !jadwal.subuh.isNullOrBlank() && !jadwal.dzuhur.isNullOrBlank() && !jadwal.ashar.isNullOrBlank() && !jadwal.maghrib.isNullOrBlank() && !jadwal.isya.isNullOrBlank()) {
                    safeLogD(TAG, "API Response SUCCESS -> Location: ${detail.lokasi} (${detail.daerah})")
                    safeLogD(TAG, "Prayer Times from Kemenag RI: Imsak=${jadwal.imsak}, Subuh=${jadwal.subuh}, Terbit=${jadwal.terbit}, Dzuhur=${jadwal.dzuhur}, Ashar=${jadwal.ashar}, Maghrib=${jadwal.maghrib}, Isya=${jadwal.isya}")

                    val imsakStr = jadwal.imsak ?: "04:30"
                    val subuhStr = jadwal.subuh!!
                    val terbitStr = jadwal.terbit ?: "05:45"
                    val dzuhurStr = jadwal.dzuhur!!
                    val asharStr = jadwal.ashar!!
                    val maghribStr = jadwal.maghrib!!
                    val isyaStr = jadwal.isya!!

                    val tzSuffix = when {
                        timezoneId.contains("Makassar") || timezoneId.contains("WITA") || timezoneId.contains("Central") -> "WITA"
                        timezoneId.contains("Jayapura") || timezoneId.contains("WIT") || timezoneId.contains("Eastern") -> "WIT"
                        else -> "WIB"
                    }

                    val updatedList = listOf(
                        PrayerTimeItem(PrayerType.IMSAK, "Imsak", "$imsakStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = false),
                        PrayerTimeItem(PrayerType.SUBUH, "Subuh", "$subuhStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = notificationStates.value[PrayerType.SUBUH] ?: true),
                        PrayerTimeItem(PrayerType.SYURUQ, "Terbit", "$terbitStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = false),
                        PrayerTimeItem(PrayerType.DZUHUR, "Dzuhur", "$dzuhurStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = notificationStates.value[PrayerType.DZUHUR] ?: true),
                        PrayerTimeItem(PrayerType.ASHAR, "Ashar", "$asharStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = notificationStates.value[PrayerType.ASHAR] ?: true),
                        PrayerTimeItem(PrayerType.MAGHRIB, "Maghrib", "$maghribStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = notificationStates.value[PrayerType.MAGHRIB] ?: true),
                        PrayerTimeItem(PrayerType.ISYA, "Isya", "$isyaStr $tzSuffix", isNext = false, isCompleted = dayOffset < 0, notificationEnabled = notificationStates.value[PrayerType.ISYA] ?: true)
                    )

                    val nextInfo = calculateNextPrayerInfo(updatedList, tz)

                    val newSchedule = DailyPrayerSchedule(
                        dateMasehi = dateMasehi,
                        dateHijriah = dateHijriah,
                        location = LocationInfo(
                            cityName = detail.lokasi ?: currentLocation.value.cityName,
                            countryName = detail.daerah ?: currentLocation.value.countryName,
                            latitude = currentLocation.value.latitude,
                            longitude = currentLocation.value.longitude
                        ),
                        nextPrayerName = nextInfo.first,
                        nextPrayerTime = nextInfo.second,
                        countdownFormatted = nextInfo.third,
                        prayerList = updatedList
                    )

                    cacheManager?.savePrayerSchedule(cacheKey, newSchedule)
                    emit(newSchedule)
                }
            } else {
                safeLogW(TAG, "API Response Error: ${response.code()} - ${response.message()}")
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            safeLogE(TAG, "API Exception: ${e.message}. Using offline cache.")
        }
    }.flowOn(Dispatchers.IO)

private fun safeLogD(tag: String, msg: String) {
    try { Log.d(tag, msg) } catch (_: Throwable) {}
}

private fun safeLogW(tag: String, msg: String) {
    try { Log.w(tag, msg) } catch (_: Throwable) {}
}

private fun safeLogE(tag: String, msg: String) {
    try { Log.e(tag, msg) } catch (_: Throwable) {}
}

    private fun calculateNextPrayerInfo(
        prayers: List<PrayerTimeItem>,
        tz: TimeZone
    ): Triple<String, String, String> {
        val now = Calendar.getInstance(tz)
        val nowMs = now.timeInMillis

        var nextItem: PrayerTimeItem? = null
        var targetCal: Calendar? = null

        for (item in prayers) {
            val parts = item.time.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim().split(":")
            if (parts.size == 2) {
                val h = parts[0].toIntOrNull() ?: continue
                val m = parts[1].toIntOrNull() ?: continue

                val cal = (now.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                if (cal.timeInMillis > nowMs) {
                    nextItem = item
                    targetCal = cal
                    break
                }
            }
        }

        if (nextItem == null) {
            val subuhItem = prayers.find { it.type == PrayerType.SUBUH } ?: prayers.firstOrNull()
            if (subuhItem != null) {
                val parts = subuhItem.time.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim().split(":")
                if (parts.size == 2) {
                    val h = parts[0].toIntOrNull() ?: 4
                    val m = parts[1].toIntOrNull() ?: 30
                    val cal = (now.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, h)
                        set(Calendar.MINUTE, m)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    nextItem = subuhItem
                    targetCal = cal
                }
            }
        }

        if (nextItem == null || targetCal == null) {
            return Triple("Dzuhur", "--:--", "Data Belum Tersedia")
        }

        val diffMs = (targetCal.timeInMillis - nowMs).coerceAtLeast(0)
        val totalSecs = diffMs / 1000
        val hours = totalSecs / 3600
        val minutes = (totalSecs % 3600) / 60

        val countdownStr = if (hours > 0) {
            "$hours Jam $minutes Menit"
        } else {
            "$minutes Menit"
        }

        return Triple(nextItem.name, nextItem.time, countdownStr)
    }

    private fun createUnavailableSchedule(
        dateMasehi: String,
        dateHijriah: String,
        location: LocationInfo
    ): DailyPrayerSchedule {
        return DailyPrayerSchedule(
            dateMasehi = dateMasehi,
            dateHijriah = dateHijriah,
            location = location,
            nextPrayerName = "Tidak Tersedia",
            nextPrayerTime = "--:--",
            countdownFormatted = "Memuat...",
            prayerList = emptyList()
        )
    }

    override fun getAvailableLocations(): List<LocationInfo> = availableCities

    override fun updateLocation(location: LocationInfo) {
        currentLocation.value = location
    }

    override fun togglePrayerNotification(prayerType: PrayerType) {
        val current = notificationStates.value.toMutableMap()
        current[prayerType] = !(current[prayerType] ?: false)
        notificationStates.value = current
    }
}

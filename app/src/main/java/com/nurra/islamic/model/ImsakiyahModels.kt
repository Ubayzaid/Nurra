package com.nurra.islamic.model

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class ImsakiyahProvinsiResponse(
    @SerializedName("code") val code: Int = 0,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: List<String> = emptyList()
)

@Keep
data class ImsakiyahKabKotaResponse(
    @SerializedName("code") val code: Int = 0,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: List<String> = emptyList()
)

@Keep
data class ImsakiyahScheduleResponse(
    @SerializedName("code") val code: Int = 0,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: ImsakiyahDetailData? = null
)

@Keep
data class ImsakiyahDetailData(
    @SerializedName("provinsi") val provinsi: String? = null,
    @SerializedName("kabkota") val kabkota: String? = null,
    @SerializedName("tahun") val tahun: String? = null,
    @SerializedName("hijriah") val hijriah: String? = null,
    @SerializedName("masehi") val masehi: String? = null,
    @SerializedName("status") val status: Boolean? = null,
    @SerializedName("perkiraan") val perkiraan: Boolean? = null,
    @SerializedName("keterangan") val keterangan: String? = null,
    @SerializedName("mulai") val mulai: String? = null,
    @SerializedName("selesai") val selesai: String? = null,

    @SerializedName("imsakiyah") private val _imsakiyah: List<ImsakiyahItemDto>? = null,
    @SerializedName("jadwal") private val _jadwal: List<ImsakiyahItemDto>? = null,

    val isFromCache: Boolean = false,
    val cacheTimestampMs: Long = 0L
) {
    val jadwal: List<ImsakiyahItemDto>
        get() = when {
            !_imsakiyah.isNullOrEmpty() -> _imsakiyah
            !_jadwal.isNullOrEmpty() -> _jadwal
            else -> emptyList()
        }

    val displayPeriod: String
        get() {
            if (!tahun.isNullOrBlank()) return tahun
            if (!hijriah.isNullOrBlank()) {
                val masehiStr = if (!masehi.isNullOrBlank()) " / $masehi" else ""
                return "$hijriah$masehiStr"
            }
            val firstTanggal = jadwal.firstOrNull()?.tanggal ?: ""
            val hijriMatch = Regex("(\\d{4}\\s*H)").find(firstTanggal)?.value
            if (hijriMatch != null) {
                val hijriNum = Regex("\\d{4}").find(hijriMatch)?.value?.toIntOrNull()
                if (hijriNum != null) {
                    val masehiYear = hijriNum + 579
                    return "$hijriMatch / $masehiYear M"
                }
                return hijriMatch
            }
            return "Periode belum tersedia"
        }
}

@Keep
data class ImsakiyahItemDto(
    @SerializedName("tanggal") val tanggal: String = "",
    @SerializedName("tanggal_masehi") val tanggalMasehi: String? = null,
    @SerializedName("hari") val hari: String = "",
    @SerializedName("imsak") val imsak: String = "",
    @SerializedName("subuh") val subuh: String = "",
    @SerializedName("terbit") val terbit: String = "",
    @SerializedName("dhuha") val dhuha: String = "",
    @SerializedName("dzuhur") val dzuhur: String = "",
    @SerializedName("ashar") val ashar: String = "",
    @SerializedName("maghrib") val maghrib: String = "",
    @SerializedName("isya") val isya: String = ""
)

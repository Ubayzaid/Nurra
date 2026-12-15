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
    @SerializedName("jadwal") val jadwal: List<ImsakiyahItemDto> = emptyList()
)

@Keep
data class ImsakiyahItemDto(
    @SerializedName("tanggal") val tanggal: String = "",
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

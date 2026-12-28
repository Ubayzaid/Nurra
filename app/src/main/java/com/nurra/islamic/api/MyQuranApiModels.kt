package com.nurra.islamic.api

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

// Generic API Response Wrapper
@Keep
data class MyQuranResponse<T>(
    @SerializedName("status") val status: Any? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("message") val message: String? = null
) {
    val isSuccess: Boolean
        get() = when (status) {
            is Boolean -> status
            is Number -> status.toInt() == 1 || status.toInt() == 200
            is String -> status.equals("true", ignoreCase = true) || status == "1" || status == "200" || status.equals("success", ignoreCase = true) || status.equals("ok", ignoreCase = true)
            else -> data != null
        }
}

// City Item DTO
@Keep
data class CityDto(
    @SerializedName("id") val id: String,
    @SerializedName("lokasi") val lokasi: String
)

// Prayer Schedule Detail DTO
@Keep
data class PrayerScheduleDetailDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("lokasi") val lokasi: String? = null,
    @SerializedName("daerah") val daerah: String? = null,
    @SerializedName("jadwal") val jadwal: PrayerTimesDto? = null
)

@Keep
data class PrayerTimesDto(
    @SerializedName("tanggal") val tanggal: String? = null,
    @SerializedName("imsak") val imsak: String? = null,
    @SerializedName("subuh") val subuh: String? = null,
    @SerializedName("terbit") val terbit: String? = null,
    @SerializedName("dhuha") val dhuha: String? = null,
    @SerializedName("dzuhur") val dzuhur: String? = null,
    @SerializedName("ashar") val ashar: String? = null,
    @SerializedName("maghrib") val maghrib: String? = null,
    @SerializedName("isya") val isya: String? = null,
    @SerializedName("date") val date: String? = null
)

// Surah List & Detail DTO
@Keep
data class SurahDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nomor") val nomor: Int? = null,
    @SerializedName("nama") val nama: String? = null,
    @SerializedName("nama_latin") val namaLatin: String? = null,
    @SerializedName("jumlah_ayat") val jumlahAyat: Int? = null,
    @SerializedName("tempat_turun") val tempatTurun: String? = null,
    @SerializedName("arti") val arti: String? = null,
    @SerializedName("audio") val audio: String? = null,
    @SerializedName("ayat") val ayatList: List<AyahDto>? = null
)

@Keep
data class AyahDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("surah") val surah: Int? = null,
    @SerializedName("nomor") val nomor: Int? = null,
    @SerializedName("nomorAyat") val nomorAyat: Int? = null,
    @SerializedName("ar") val ar: String? = null,
    @SerializedName("teksArab") val teksArab: String? = null,
    @SerializedName("arabic") val arabic: String? = null,
    @SerializedName("tr") val tr: String? = null,
    @SerializedName("teksLatin") val teksLatin: String? = null,
    @SerializedName("latin") val latin: String? = null,
    @SerializedName("idn") val idn: String? = null,
    @SerializedName("teksIndonesia") val teksIndonesia: String? = null,
    @SerializedName("terjemah") val terjemah: String? = null
)

// Official EQuran.id DTOs
@Keep
data class EQuranListResponse(
    @SerializedName("code") val code: Int = 0,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: List<EQuranSurahDto> = emptyList()
)

@Keep
data class EQuranSurahDto(
    @SerializedName("nomor") val nomor: Int = 0,
    @SerializedName("nama") val nama: String = "",
    @SerializedName("namaLatin") val namaLatin: String = "",
    @SerializedName("jumlahAyat") val jumlahAyat: Int = 0,
    @SerializedName("tempatTurun") val tempatTurun: String = "",
    @SerializedName("arti") val arti: String = "",
    @SerializedName("deskripsi") val deskripsi: String? = null,
    @SerializedName("audioFull") val audioFull: Any? = null
)

@Keep
data class EQuranDetailResponse(
    @SerializedName("code") val code: Int = 0,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: EQuranSurahDetailDto? = null
)

@Keep
data class EQuranSurahDetailDto(
    @SerializedName("nomor") val nomor: Int = 0,
    @SerializedName("nama") val nama: String = "",
    @SerializedName("namaLatin") val namaLatin: String = "",
    @SerializedName("jumlahAyat") val jumlahAyat: Int = 0,
    @SerializedName("tempatTurun") val tempatTurun: String = "",
    @SerializedName("arti") val arti: String = "",
    @SerializedName("deskripsi") val deskripsi: String? = null,
    @SerializedName("audioFull") val audioFull: Any? = null,
    @SerializedName("ayat") val ayat: List<EQuranAyatDto> = emptyList()
)

@Keep
data class EQuranAyatDto(
    @SerializedName("nomorAyat") val nomorAyat: Int = 0,
    @SerializedName("teksArab") val teksArab: String = "",
    @SerializedName("teksLatin") val teksLatin: String = "",
    @SerializedName("teksIndonesia") val teksIndonesia: String = "",
    @SerializedName("audio") val audio: Any? = null
)

// Hadith DTOs
@Keep
data class HadithTextDto(
    @SerializedName("ar") val ar: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("idn") val idn: String? = null,
    @SerializedName("teksArab") val teksArab: String? = null,
    @SerializedName("teksIndonesia") val teksIndonesia: String? = null
)

@Keep
data class HadithDto(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("id_hadis") val idHadis: Any? = null,
    @SerializedName("text") val text: HadithTextDto? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("judul") val judul: String? = null,
    @SerializedName("nama") val nama: String? = null,
    @SerializedName("arabic") val arabic: String? = null,
    @SerializedName("arab") val arab: String? = null,
    @SerializedName("ar") val ar: String? = null,
    @SerializedName("teksArab") val teksArab: String? = null,
    @SerializedName("terjemah") val terjemah: String? = null,
    @SerializedName("indo") val indo: String? = null,
    @SerializedName("idn") val idn: String? = null,
    @SerializedName("teksIndonesia") val teksIndonesia: String? = null,
    @SerializedName("sumber") val sumber: String? = null,
    @SerializedName("kitab") val kitab: String? = null,
    @SerializedName("book") val book: String? = null,
    @SerializedName("perawi") val perawi: String? = null,
    @SerializedName("no") val no: Any? = null,
    @SerializedName("nomor") val nomor: Any? = null,
    @SerializedName("number") val number: Any? = null,
    @SerializedName("derajat") val derajat: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("grade") val grade: String? = null,
    @SerializedName("takhrij") val takhrij: String? = null,
    @SerializedName("hikmah") val hikmah: String? = null,
    @SerializedName("bab") val bab: String? = null,
    @SerializedName("next") val next: Any? = null,
    @SerializedName("prev") val prev: Any? = null
)

@Keep
data class PagingDto(
    @SerializedName("total") val total: Int? = null,
    @SerializedName("page") val page: Int? = null,
    @SerializedName("limit") val limit: Int? = null,
    @SerializedName("total_page") val totalPage: Int? = null
)

@Keep
data class HadithExploreDto(
    @SerializedName("paging") val paging: PagingDto? = null,
    @SerializedName("hadis") val hadis: List<HadithDto>? = null
)

// Doa DTO
@Keep
data class DoaDto(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("judul") val judul: String? = null,
    @SerializedName("nama") val nama: String? = null,
    @SerializedName("doa") val doa: String? = null,
    @SerializedName("ar") val ar: String? = null,
    @SerializedName("arabic") val arabic: String? = null,
    @SerializedName("ayat") val ayat: String? = null,
    @SerializedName("latin") val latin: String? = null,
    @SerializedName("tr") val tr: String? = null,
    @SerializedName("artinya") val artinya: String? = null,
    @SerializedName("idn") val idn: String? = null,
    @SerializedName("terjemah") val terjemah: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("sumber") val sumber: String? = null
)

// Hijri Calendar DTO
@Keep
data class HijriDateDto(
    @SerializedName("date") val dateMasehi: String? = null,
    @SerializedName("hijri") val hijriDateFormatted: String? = null,
    @SerializedName("day") val dayName: String? = null
)

// Qibla Bearing DTO
@Keep
data class QiblaBearingDto(
    @SerializedName("degree") val degree: Float? = null,
    @SerializedName("direction") val direction: String? = null
)

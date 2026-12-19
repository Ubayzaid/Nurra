package com.nurra.islamic.util

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object HijriCalendarUtils {

    private val HIJRI_MONTH_NAMES_ID = listOf(
        "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
        "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
        "Ramadan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    )

    private val MASEHI_MONTH_NAMES_ID = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun getHijriMonthName(monthNumber: Int): String {
        val index = (monthNumber - 1).coerceIn(0, 11)
        return HIJRI_MONTH_NAMES_ID[index]
    }

    fun getMasehiMonthName(monthNumber: Int): String {
        val index = (monthNumber - 1).coerceIn(0, 11)
        return MASEHI_MONTH_NAMES_ID[index]
    }

    fun toHijriDateString(date: LocalDate): String {
        return try {
            val hijrahDate = HijrahDate.from(date)
            val day = hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
            val month = hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
            val year = hijrahDate.get(java.time.temporal.ChronoField.YEAR)
            "$day ${getHijriMonthName(month)} $year H"
        } catch (e: Exception) {
            "Tanggal Hijriah tidak tersedia"
        }
    }

    fun toHijriHeaderString(date: LocalDate): String {
        return try {
            val hijrahDate = HijrahDate.from(date)
            val month = hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
            val year = hijrahDate.get(java.time.temporal.ChronoField.YEAR)
            "${getHijriMonthName(month)} $year H"
        } catch (e: Exception) {
            "Bulan Hijriah tidak tersedia"
        }
    }

    fun toHijriDay(date: LocalDate): Int {
        return try {
            val hijrahDate = HijrahDate.from(date)
            hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        } catch (e: Exception) {
            -1
        }
    }

    fun toMasehiDateString(date: LocalDate): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID"))
        return date.format(formatter)
    }

    fun getIslamicEventForDate(date: LocalDate): String? {
        val hijrahDate = try { HijrahDate.from(date) } catch (e: Exception) { return null }
        val day = hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val month = hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)

        return when {
            month == 1 && day == 1 -> "Tahun Baru Islam (1 Muharram)"
            month == 1 && day == 9 -> "Puasa Tasu'a (9 Muharram)"
            month == 1 && day == 10 -> "Puasa Asyura (10 Muharram)"
            month == 3 && day == 12 -> "Maulid Nabi Muhammad SAW (12 Rabiul Awal)"
            month == 7 && day == 27 -> "Isra Mikraj Nabi Muhammad SAW (27 Rajab)"
            month == 8 && day == 15 -> "Nisfu Sya'ban (15 Sya'ban)"
            month == 9 && day == 1 -> "Awal Ramadan (1 Ramadan - Puasa Wajib)"
            month == 9 && day == 17 -> "Nuzulul Qur'an (17 Ramadan)"
            month == 9 && day in 21..29 && day % 2 == 1 -> "Malam Lailatul Qadar"
            month == 10 && day == 1 -> "Hari Raya Idul Fitri (1 Syawal)"
            month == 12 && day == 9 -> "Puasa Sunnah Arafah (9 Dzulhijjah)"
            month == 12 && day == 10 -> "Hari Raya Idul Adha (10 Dzulhijjah)"
            month == 12 && day in 11..13 -> "Hari Tasyrik (11-13 Dzulhijjah)"
            else -> null
        }
    }

    fun getIslamicEventDescription(eventTitle: String): String {
        return when {
            eventTitle.contains("Tahun Baru Islam") -> "Awal tahun baru penanggalan Hijriah Islam. Momen refleksi dan hijrah menuju kebaikan."
            eventTitle.contains("Tasu'a") || eventTitle.contains("Asyura") -> "Puasa sunnah di bulan Muharram yang menghapuskan dosa setahun yang lalu."
            eventTitle.contains("Maulid Nabi") -> "Peringatan hari kelahiran Baginda Rasulullah Muhammad SAW."
            eventTitle.contains("Isra Mikraj") -> "Perjalanan agung Rasulullah SAW dari Masjidil Haram ke Masjidil Aqsa lalu ke Sidratul Muntaha menerima perintah shalat 5 waktu."
            eventTitle.contains("Nisfu Sya'ban") -> "Malam penuh berkah pengampunan dosa dan diangkatnya amalan ke hadirat Allah SWT."
            eventTitle.contains("Awal Ramadan") -> "Hari pertama ibadah puasa wajib bulan suci Ramadan."
            eventTitle.contains("Nuzulul Qur'an") -> "Peringatan malam pertama kali diturunkannya wahyu Al-Qur'anul Karim kepada Nabi Muhammad SAW."
            eventTitle.contains("Lailatul Qadar") -> "Malam mulia di 10 hari terakhir Ramadan yang lebih baik dari seribu bulan."
            eventTitle.contains("Idul Fitri") -> "Hari kemenangan Umat Islam setelah sebulan penuh berpuasa Ramadan."
            eventTitle.contains("Arafah") -> "Puasa sunnah sangat dianjurkan yang menghapuskan dosa setahun lalu dan setahun mendatang."
            eventTitle.contains("Idul Adha") -> "Hari Raya Kurban memperingati ketakwaan dan ketaatan Nabi Ibrahim AS dan Nabi Ismail AS."
            eventTitle.contains("Tasyrik") -> "Hari-hari berzikir dan makan-minum (diutamakan menyembelih hewan kurban)."
            else -> "Hari penting dalam penanggalan kalender Islam."
        }
    }
}

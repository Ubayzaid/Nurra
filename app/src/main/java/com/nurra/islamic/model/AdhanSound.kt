package com.nurra.islamic.model

import com.nurra.islamic.R

data class AdhanSoundOption(
    val id: String,
    val name: String,
    val description: String,
    val rawResId: Int? = null,
    val isDefaultTone: Boolean = false
)

val AVAILABLE_ADHAN_SOUNDS = listOf(
    AdhanSoundOption(
        id = "MAKKAH",
        name = "Adzan Makkah (Masjidil Haram)",
        description = "Lantunan Adzan Makkah oleh Sheikh Ali Ahmed Mulla",
        rawResId = R.raw.adhan_makkah
    ),
    AdhanSoundOption(
        id = "MADINAH",
        name = "Adzan Madinah (Masjid Nabawi)",
        description = "Lantunan Adzan Madinah oleh Sheikh Essam Bukhari",
        rawResId = R.raw.adhan_madinah
    ),
    AdhanSoundOption(
        id = "ALAQSA",
        name = "Adzan Al-Aqsa (Palestina)",
        description = "Lantunan Adzan merdu dari Kompleks Masjid Al-Aqsa",
        rawResId = R.raw.adhan_alaqsa
    ),
    AdhanSoundOption(
        id = "INDONESIA",
        name = "Adzan Nusantara (Indonesia)",
        description = "Lantunan Adzan khusyu khas muadzin Nusantara Indonesia",
        rawResId = R.raw.adhan_indonesia
    ),
    AdhanSoundOption(
        id = "DEFAULT",
        name = "Nada Ringkas System",
        description = "Nada notifikasi ringkas standar bawaan HP",
        isDefaultTone = true
    )
)

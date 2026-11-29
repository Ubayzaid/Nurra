package com.nurra.islamic.model

data class AdhanSoundOption(
    val id: String,
    val name: String,
    val description: String,
    val audioUrl: String? = null
)

val AVAILABLE_ADHAN_SOUNDS = listOf(
    AdhanSoundOption(
        id = "DEFAULT",
        name = "Default Notifikasi Sistem",
        description = "Nada nada pengingat standar perangkat",
        audioUrl = null
    ),
    AdhanSoundOption(
        id = "MAKKAH",
        name = "Azan Makkah (Masjidil Haram)",
        description = "Kumandang adzan syahdu dari Masjidil Haram, Makkah",
        audioUrl = "https://cdn.equran.id/audio-full/Misyari-Rasyid-Al-Afasi/001.mp3" // Online audio stream sample
    ),
    AdhanSoundOption(
        id = "MADINAH",
        name = "Azan Madinah (Masjid An-Nabawi)",
        description = "Kumandang adzan merdu dari Masjid An-Nabawi, Madinah",
        audioUrl = "https://cdn.equran.id/audio-full/Abdullah-Al-Juhany/001.mp3"
    ),
    AdhanSoundOption(
        id = "ALAQSA",
        name = "Azan Al-Aqsa (Palestina)",
        description = "Kumandang adzan khusyu dari Kompleks Masjid Al-Aqsa",
        audioUrl = "https://cdn.equran.id/audio-full/Saad-Al-Ghamidi/001.mp3"
    ),
    AdhanSoundOption(
        id = "SOFT",
        name = "Azan Lembut (Merdu & Halus)",
        description = "Suara adzan lembut yang tenang dan menyejukkan hati",
        audioUrl = "https://cdn.equran.id/audio-full/Yasser-Ad-Dussary/001.mp3"
    )
)

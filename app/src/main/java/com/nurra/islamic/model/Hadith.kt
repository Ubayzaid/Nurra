package com.nurra.islamic.model

data class Hadith(
    val id: String,
    val title: String,
    val arabicText: String,
    val indonesianTranslation: String,
    val source: String, // e.g., HR. Bukhari
    val bookName: String, // e.g., Shahih Bukhari
    val hadithNumber: Int, // e.g., 13
    val grade: String? = null, // e.g., Shahih
    val chapter: String? = null,
    val prevId: String? = null,
    val nextId: String? = null
)

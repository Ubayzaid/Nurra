package com.nurra.islamic.repository

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.DhikrPreset
import com.nurra.islamic.model.DoaCategory
import com.nurra.islamic.model.DoaItem
import com.nurra.islamic.util.CacheManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

interface DoaRepository {
    fun getDoas(): Flow<List<DoaItem>>
    fun getDoaById(id: String): DoaItem?
    fun toggleFavoriteDoa(id: String)
    fun getDhikrPresets(): List<DhikrPreset>
    fun refreshDoas()
}

class LocalDoaRepository(
    private val context: Context? = null
) : DoaRepository {

    private val TAG = "NurraDoaRepo"
    private val cacheManager = context?.let { CacheManager(it) }
    private val KEY_FAVORITE_DOAS = stringPreferencesKey("favorite_doa_ids")

    private val favoriteDoaIds = MutableStateFlow<Set<String>>(setOf("doa-1", "doa-5"))

    init {
        loadFavoritesFromDataStore()
        fetchDoasFromApi()
    }

    private fun loadFavoritesFromDataStore() {
        if (context == null) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = context.dataStore.data.firstOrNull()
                val rawSetString = prefs?.get(KEY_FAVORITE_DOAS)
                if (!rawSetString.isNullOrBlank()) {
                    val loadedSet = rawSetString.split(",").filter { it.isNotBlank() }.toSet()
                    favoriteDoaIds.value = loadedSet
                    Log.d(TAG, "Loaded ${loadedSet.size} favorite Doa IDs from DataStore: $loadedSet")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading favorite doas: ${e.message}")
            }
        }
    }

    private fun saveFavoritesToDataStore(set: Set<String>) {
        if (context == null) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val rawString = set.joinToString(",")
                context.dataStore.edit { prefs ->
                    prefs[KEY_FAVORITE_DOAS] = rawString
                }
                Log.d(TAG, "Saved favorite Doa IDs to DataStore: $rawString")
            } catch (e: Exception) {
                Log.e(TAG, "Error saving favorite doas: ${e.message}")
            }
        }
    }

    // Exact Surah & Verse mapping for Qur'anic Doas
    private val quranDoaVerseMap = mapOf(
        "Doa Mohon Kebaikan Dunia dan Akhirat" to "QS. Al-Baqarah: 201",
        "Doa Tabah Menghadapi Lawan" to "QS. Al-Baqarah: 250",
        "Doa Diberi Keteguhan Iman" to "QS. Ali 'Imran: 8",
        "Doa Mohon Ampunan Dosa" to "QS. Ali 'Imran: 16",
        "Doa Mohon Rahmat & Ampunan" to "QS. Al-A'raf: 23",
        "Doa Husnul Khatimah" to "QS. Ali 'Imran: 193",
        "Doa Mohon Kebaikan Keluarga & Keturunan" to "QS. Al-Furqan: 74",
        "Doa Mohon Kelapangan Dada & Kemudahan" to "QS. Taha: 25-28",
        "Doa Mohon Ampunan Orang Tua" to "QS. Ibrahim: 41",
        "Doa Mohon Bertambah Ilmu" to "QS. Taha: 114",
        "Doa Selamat dari Orang Zalim" to "QS. Al-Qasas: 21",
        "Doa Nabi Yunus dalam Perut Ikan" to "QS. Al-Anbiya': 87",
        "Doa Nabi Ayyub Mohon Kesembuhan" to "QS. Al-Anbiya': 83",
        "Doa Nabi Zakariya Mohon Keturunan" to "QS. Ali 'Imran: 38",
        "Doa Keturunan Yang Sholeh" to "QS. As-Saffat: 100",
        "Doa Bangun Bangunan & Rumah Berkah" to "QS. Al-Mu'minun: 29",
        "Doa Berlindung dari Bisikan Setan" to "QS. Al-Mu'minun: 97-98",
        "Doa Diberi Hikmah & Kebijaksanaan" to "QS. Asy-Syu'ara': 83-85"
    )

    private val fallbackDoas = listOf(
        DoaItem(
            id = "doa-1",
            title = "Doa Sebelum Makan",
            arabicText = "اللَّهُمَّ بَارِكْ لَنَا فِيمَا رَزَقْتَنَا وَقِنَا عَذَابَ النَّارِ",
            latinText = "Allahumma barik lana fi ma razaqtana wa qina 'adzaban-nar",
            indonesianTranslation = "Ya Allah, berkahilah rezeki yang telah Engkau berikan kepada kami dan peliharalah kami dari siksa api neraka.",
            category = DoaCategory.HARIAN,
            source = "HR. Ibny As-Sunni"
        ),
        DoaItem(
            id = "doa-2",
            title = "Doa Sesudah Makan",
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مُسْلِمِينَ",
            latinText = "Alhamdu lillahilladzi at'amana wa saqana wa ja'alana muslimin",
            indonesianTranslation = "Segala puji bagi Allah yang telah memberi kami makan dan minum serta menjadikan kami orang-orang muslim.",
            category = DoaCategory.HARIAN,
            source = "HR. Abu Daud"
        ),
        DoaItem(
            id = "doa-3",
            title = "Doa Sebelum Tidur",
            arabicText = "بِاسْمِكَ اللَّهُمَّ أَحْيَا وَأَمُوتُ",
            latinText = "Bismikallahumma ahya wa amut",
            indonesianTranslation = "Dengan nama-Mu ya Allah, aku hidup dan aku mati.",
            category = DoaCategory.HARIAN,
            source = "HR. Bukhari & Muslim"
        ),
        DoaItem(
            id = "doa-4",
            title = "Doa Bangun Tidur",
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            latinText = "Alhamdu lillahilladzi ahyana ba'da ma amatana wa ilaihin-nusyur",
            indonesianTranslation = "Segala puji bagi Allah yang telah menghidupkan kami setelah mematikan kami dan hanya kepada-Nya kami dikembalikan.",
            category = DoaCategory.HARIAN,
            source = "HR. Bukhari"
        ),
        DoaItem(
            id = "doa-5",
            title = "Sayyidul Istighfar",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ وَأَنَا عَلَىٰ عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ",
            latinText = "Allahumma anta rabbi la ilaha illa anta khalaqtani wa ana 'abduka wa ana 'ala 'ahdika wa wa'dika mastata'tu",
            indonesianTranslation = "Ya Allah, Engkau adalah Tuhanku, tidak ada tuhan selain Engkau. Engkau yang menciptakanku dan aku adalah hamba-Mu.",
            category = DoaCategory.DZIKIR_PAGI,
            source = "HR. Bukhari No. 6306"
        )
    )

    private val liveDoaList = MutableStateFlow<List<DoaItem>>(fallbackDoas)

    private fun fetchDoasFromApi() {
        CoroutineScope(Dispatchers.IO).launch {
            val startTime = System.currentTimeMillis()
            try {
                Log.d(TAG, "[API Call] Fetching Doa & Dzikir collection from myQuran API v2 (https://api.myquran.com/v2/doa/semua)...")
                val response = ApiClient.apiService.getAllDoas()
                val duration = System.currentTimeMillis() - startTime
                Log.d(TAG, "[API Res] myQuran Doa HTTP ${response.code()}, duration: ${duration}ms")

                if (response.isSuccessful && response.body()?.status == true) {
                    val dtos = response.body()?.data ?: emptyList()
                    if (dtos.isNotEmpty()) {
                        Log.d(TAG, "Successfully fetched ${dtos.size} doas from myQuran API v2!")

                        val mappedDoas = dtos.mapIndexed { index, dto ->
                            val rawId = dto.id?.toString()?.trim()
                            val cleanId = if (!rawId.isNullOrBlank()) rawId else "$index"
                            val title = dto.judul ?: dto.nama ?: "Doa Islami $cleanId"
                            val arabic = dto.doa ?: dto.ar ?: dto.arabic ?: "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً"
                            val latin = dto.latin ?: dto.tr ?: ""
                            val translation = dto.artinya ?: dto.idn ?: dto.terjemah ?: ""

                            val rawSource = (dto.source ?: dto.sumber ?: "").toString().lowercase().trim()
                            val rawAyat = (dto.ayat ?: "").toString().trim()

                            // Exact Surah & Verse lookup or clean source string
                            val mappedVerse = quranDoaVerseMap[title]
                            val cleanSource = when {
                                !mappedVerse.isNullOrBlank() -> mappedVerse
                                rawAyat.isNotBlank() -> rawAyat
                                rawSource.isNotBlank() && !rawSource.equals("quran", ignoreCase = true) -> rawSource.replace("sumber:", "").trim().replaceFirstChar { it.uppercase() }
                                rawSource.contains("quran") -> "Ayat Al-Qur'anul Karim"
                                rawSource.contains("hadit") || rawSource.contains("hadi") -> "Hadits Shahih Rasulullah SAW"
                                else -> "Al-Qur'an & Sunnah"
                            }

                            val category = when {
                                title.contains("Pagi", ignoreCase = true) -> DoaCategory.DZIKIR_PAGI
                                title.contains("Petang", ignoreCase = true) || title.contains("Sore", ignoreCase = true) -> DoaCategory.DZIKIR_PETANG
                                title.contains("Salat", ignoreCase = true) || title.contains("Shalat", ignoreCase = true) || title.contains("Wudhu", ignoreCase = true) -> DoaCategory.SALAT
                                rawSource.contains("quran") || rawAyat.contains("QS") || mappedVerse != null -> DoaCategory.QURAN
                                else -> DoaCategory.HARIAN
                            }

                            DoaItem(
                                id = "api-doa-$index-$cleanId", // GUARANTEED UNIQUE COMPOSE KEY!
                                title = title,
                                arabicText = arabic,
                                latinText = latin,
                                indonesianTranslation = translation,
                                category = category,
                                source = cleanSource
                            )
                        }

                        cacheManager?.saveDoas(mappedDoas)
                        liveDoaList.value = mappedDoas
                    }
                } else {
                    Log.e(TAG, "[API Error] myQuran Doa HTTP ${response.code()}: ${response.message()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "[API Error] Exception fetching doas from myQuran API: ${e.javaClass.simpleName} - ${e.localizedMessage ?: e.message}", e)
                cacheManager?.getDoas()?.let { cached ->
                    liveDoaList.value = cached
                }
            }
        }
    }

    override fun getDoas(): Flow<List<DoaItem>> {
        return combine(liveDoaList, favoriteDoaIds) { list, favorites ->
            list.map { item ->
                item.copy(isFavorite = favorites.contains(item.id))
            }
        }
    }

    override fun getDoaById(id: String): DoaItem? {
        val item = liveDoaList.value.find { it.id == id } ?: return null
        return item.copy(isFavorite = favoriteDoaIds.value.contains(id))
    }

    override fun toggleFavoriteDoa(id: String) {
        val current = favoriteDoaIds.value.toMutableSet()
        if (current.contains(id)) {
            current.remove(id)
            Log.d(TAG, "Removed Doa $id from favorites")
        } else {
            current.add(id)
            Log.d(TAG, "Added Doa $id to favorites")
        }
        favoriteDoaIds.value = current
        saveFavoritesToDataStore(current)
    }

    override fun refreshDoas() {
        fetchDoasFromApi()
    }

    override fun getDhikrPresets(): List<DhikrPreset> {
        return listOf(
            DhikrPreset("preset-1", "Subhanallah", "سُبْحَانَ اللَّهِ", "Maha Suci Allah", 10),
            DhikrPreset("preset-2", "Alhamdulillah", "الْحَمْدُ لِلَّهِ", "Segala puji bagi Allah", 10),
            DhikrPreset("preset-3", "Allahu Akbar", "اللَّهُ أَكْبَرُ", "Allah Maha Besar", 10),
            DhikrPreset("preset-4", "Astaghfirullah", "أَسْتَغْفِرُ اللَّهَ", "Aku memohon ampun kepada Allah", 50),
            DhikrPreset("preset-5", "La ilaha illallah", "لَا إِلَٰهَ إِلَّا اللَّهُ", "Tiada tuhan selain Allah", 100)
        )
    }
}

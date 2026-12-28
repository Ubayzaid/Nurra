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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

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
    private val offlineManager = context?.let { com.nurra.islamic.util.OfflineStorageManager(it) }
    private val KEY_FAVORITE_DOAS = stringPreferencesKey("favorite_doa_ids")

    private val favoriteDoaIds = MutableStateFlow<Set<String>>(emptySet())
    private val fetchMutex = Mutex()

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

    private val liveDoaList = MutableStateFlow<List<DoaItem>>(emptyList())

    init {
        loadOfflineOrCacheDoas()
        loadFavoritesFromDataStore()
        fetchDoasFromApi()
    }

    private fun loadOfflineOrCacheDoas() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cached = offlineManager?.getDoas() ?: cacheManager?.getDoas()
                if (!cached.isNullOrEmpty() && liveDoaList.value.isEmpty()) {
                    liveDoaList.value = cached
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading offline/cache doas: ${e.message}")
            }
        }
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
            } catch (e: Exception) {
                Log.e(TAG, "Error saving favorite doas: ${e.message}")
            }
        }
    }

    private fun fetchDoasFromApi() {
        CoroutineScope(Dispatchers.IO).launch {
            if (!fetchMutex.tryLock()) return@launch
            try {
                val response = ApiClient.apiService.getAllDoas()

                if (response.isSuccessful && response.body()?.status == true) {
                    val dtos = response.body()?.data ?: emptyList()
                    if (dtos.isNotEmpty()) {
                        val mappedDoas = dtos.mapIndexed { index, dto ->
                            val rawId = dto.id?.toString()?.trim()
                            val cleanId = if (!rawId.isNullOrBlank()) rawId else "$index"
                            val title = dto.judul ?: dto.nama ?: "Doa Islami $cleanId"
                            val arabic = dto.doa ?: dto.ar ?: dto.arabic ?: "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً"
                            val latin = dto.latin ?: dto.tr ?: ""
                            val translation = dto.artinya ?: dto.idn ?: dto.terjemah ?: ""

                            val rawSource = (dto.source ?: dto.sumber ?: "").toString().lowercase().trim()
                            val rawAyat = (dto.ayat ?: "").toString().trim()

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
                                id = "api-doa-$index-$cleanId",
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
                    val fallback = offlineManager?.getDoas() ?: cacheManager?.getDoas()
                    if (!fallback.isNullOrEmpty() && liveDoaList.value.isEmpty()) {
                        liveDoaList.value = fallback
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching doas: ${e.message}", e)
                val fallback = offlineManager?.getDoas() ?: cacheManager?.getDoas()
                if (!fallback.isNullOrEmpty() && liveDoaList.value.isEmpty()) {
                    liveDoaList.value = fallback
                }
            } finally {
                fetchMutex.unlock()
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
        val item = liveDoaList.value.find { it.id == id }
            ?: offlineManager?.getDoas()?.find { it.id == id }
            ?: cacheManager?.getDoas()?.find { it.id == id }
            ?: return null
        return item.copy(isFavorite = favoriteDoaIds.value.contains(id))
    }

    override fun toggleFavoriteDoa(id: String) {
        val current = favoriteDoaIds.value.toMutableSet()
        if (current.contains(id)) {
            current.remove(id)
        } else {
            current.add(id)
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

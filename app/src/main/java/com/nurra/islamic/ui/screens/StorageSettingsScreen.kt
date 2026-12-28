package com.nurra.islamic.ui.screens

import android.util.Log
import com.nurra.islamic.util.SnackbarManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.Ayah
import com.nurra.islamic.model.DoaCategory
import com.nurra.islamic.model.DoaItem
import com.nurra.islamic.model.Hadith
import com.nurra.islamic.repository.toHadith
import com.nurra.islamic.ui.components.PixelSectionHeader
import com.nurra.islamic.util.OfflineStorageManager
import com.nurra.islamic.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class StorageMetricsData(
    val cacheSize: Long,
    val offlineQuranSize: Long,
    val offlineDoaSize: Long,
    val offlineHadithSize: Long,
    val quranDownloadedCount: Int,
    val doaDownloadedCount: Int,
    val hadithDownloadedCount: Int
)

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> "%.2f MB".format(mb)
        else -> "%.1f KB".format(kb)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageSettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToManageDownloads: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val offlineManager = remember { OfflineStorageManager(context) }

    var cacheSize by remember { mutableLongStateOf(0L) }
    var offlineQuranSize by remember { mutableLongStateOf(0L) }
    var offlineDoaSize by remember { mutableLongStateOf(0L) }
    var offlineHadithSize by remember { mutableLongStateOf(0L) }

    var quranDownloadedCount by remember { mutableStateOf(0) }
    var doaDownloadedCount by remember { mutableStateOf(0) }
    var hadithDownloadedCount by remember { mutableStateOf(0) }

    // Download States
    var isDownloadingQuran by remember { mutableStateOf(false) }
    var quranDownloadProgress by remember { mutableFloatStateOf(0f) }
    var quranDownloadStatus by remember { mutableStateOf("") }

    var isDownloadingDoa by remember { mutableStateOf(false) }
    var isDownloadingHadith by remember { mutableStateOf(false) }
    var hadithDownloadStatus by remember { mutableStateOf("") }

    var showClearCacheDialog by remember { mutableStateOf(false) }
    var isClearingCache by remember { mutableStateOf(false) }

    fun refreshStorageInfo() {
        coroutineScope.launch {
            val metrics = withContext(Dispatchers.IO) {
                val c = offlineManager.getTemporaryCacheSize()
                val q = offlineManager.getQuranStorageSize()
                val d = offlineManager.getDoaStorageSize()
                val h = offlineManager.getHadithStorageSize()
                val qc = offlineManager.getDownloadedSurahIds().size
                val dc = offlineManager.getDoas()?.size ?: 0
                val hc = offlineManager.getHadiths()?.size ?: 0
                StorageMetricsData(c, q, d, h, qc, dc, hc)
            }

            cacheSize = metrics.cacheSize
            offlineQuranSize = metrics.offlineQuranSize
            offlineDoaSize = metrics.offlineDoaSize
            offlineHadithSize = metrics.offlineHadithSize
            quranDownloadedCount = metrics.quranDownloadedCount
            doaDownloadedCount = metrics.doaDownloadedCount
            hadithDownloadedCount = metrics.hadithDownloadedCount
        }
    }

    LaunchedEffect(Unit) {
        refreshStorageInfo()
    }

    // 1. Resumable Quran Download Engine with Verse Validation
    fun downloadAllQuranSurahs() {
        if (isDownloadingQuran) return
        coroutineScope.launch {
            isDownloadingQuran = true
            quranDownloadProgress = 0f
            quranDownloadStatus = "Mengekstrak daftar 114 Surah dari server..."

            var totalSaved = 0

            withContext(Dispatchers.IO) {
                try {
                    val response = ApiClient.eQuranApiService.getAllSurahs()
                    if (response.isSuccessful && response.body()?.code == 200) {
                        val surahs = response.body()?.data ?: emptyList()
                        val total = surahs.size.coerceAtLeast(1)

                        surahs.forEachIndexed { index, surahDto ->
                            val surahId = surahDto.nomor
                            val expectedVerses = surahDto.jumlahAyat

                            if (offlineManager.isSurahDownloaded(surahId, expectedVerses)) {
                                quranDownloadProgress = (index + 1).toFloat() / total.toFloat()
                                return@forEachIndexed
                            }

                            quranDownloadStatus = "Mengunduh Surah $surahId: ${surahDto.namaLatin} (${index + 1}/114)..."
                            quranDownloadProgress = (index + 1).toFloat() / total.toFloat()

                            var attempts = 0
                            var success = false

                            while (attempts < 3 && !success) {
                                attempts++
                                try {
                                    val detailResp = ApiClient.eQuranApiService.getSurahDetail(surahId)
                                    if (detailResp.isSuccessful && detailResp.body()?.code == 200) {
                                        val ayatList = detailResp.body()?.data?.ayat ?: emptyList()
                                        if (ayatList.isNotEmpty() && (expectedVerses <= 0 || ayatList.size == expectedVerses)) {
                                            val mappedAyahs = ayatList.map { dto ->
                                                Ayah(
                                                    id = surahId * 1000 + dto.nomorAyat,
                                                    surahId = surahId,
                                                    verseNumber = dto.nomorAyat,
                                                    arabicText = dto.teksArab,
                                                    latinText = dto.teksLatin,
                                                    indonesianTranslation = dto.teksIndonesia
                                                )
                                            }
                                            offlineManager.saveSurahAyahs(surahId, mappedAyahs)
                                            success = true
                                        }
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                totalSaved = offlineManager.getDownloadedSurahIds().size
            }

            isDownloadingQuran = false
            refreshStorageInfo()
            if (totalSaved == 114) {
                SnackbarManager.showMessage("Seluruh 114 Surah Al-Qur'an berhasil diunduh dan divalidasi!")
            } else if (totalSaved > 0) {
                SnackbarManager.showMessage("Unduhan selesai: $totalSaved dari 114 Surah tersimpan. Jalankan kembali untuk melengkapi.")
            } else {
                SnackbarManager.showMessage("Gagal mengunduh Al-Qur'an. Periksa jaringan Anda.")
            }
        }
    }

    // 2. Doa & Dzikir Offline Download Engine
    fun downloadAllDoas() {
        if (isDownloadingDoa) return
        coroutineScope.launch {
            isDownloadingDoa = true
            var count = 0
            withContext(Dispatchers.IO) {
                try {
                    val response = ApiClient.apiService.getAllDoas()
                    if (response.isSuccessful && response.body()?.status == true) {
                        val dtos = response.body()?.data ?: emptyList()
                        val mappedDoas = dtos.mapIndexedNotNull { index, dto ->
                            val cleanId = dto.id?.toString() ?: index.toString()
                            val title = dto.judul ?: dto.nama ?: ""
                            val arabic = dto.doa ?: dto.ar ?: dto.arabic ?: ""
                            val latin = dto.latin ?: dto.tr ?: ""
                            val translation = dto.artinya ?: dto.idn ?: dto.terjemah ?: ""

                            if (title.isBlank() || arabic.isBlank()) return@mapIndexedNotNull null

                            val rawSource = (dto.source ?: dto.sumber ?: "").lowercase()
                            val category = when {
                                title.contains("Pagi", ignoreCase = true) -> DoaCategory.DZIKIR_PAGI
                                title.contains("Petang", ignoreCase = true) || title.contains("Sore", ignoreCase = true) -> DoaCategory.DZIKIR_PETANG
                                title.contains("Salat", ignoreCase = true) || title.contains("Shalat", ignoreCase = true) || title.contains("Wudhu", ignoreCase = true) -> DoaCategory.SALAT
                                rawSource.contains("quran") || rawSource.contains("ayat") -> DoaCategory.QURAN
                                else -> DoaCategory.HARIAN
                            }

                            DoaItem(
                                id = "api-doa-$index-$cleanId",
                                title = title,
                                arabicText = arabic,
                                latinText = latin,
                                indonesianTranslation = translation,
                                category = category,
                                source = dto.source ?: dto.sumber ?: "Al-Qur'an & Sunnah"
                            )
                        }

                        if (mappedDoas.isNotEmpty()) {
                            offlineManager.saveDoas(mappedDoas)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                count = offlineManager.getDoas()?.size ?: 0
            }
            isDownloadingDoa = false
            refreshStorageInfo()
            if (count > 0) {
                SnackbarManager.showMessage("Koleksi Doa & Dzikir berhasil diunduh permanen!")
            } else {
                SnackbarManager.showMessage("Gagal mengunduh koleksi doa. Periksa jaringan Anda.")
            }
        }
    }

    // 3. Hadith Sequential Pagination Offline Download Engine (MyQuran v3 limit=10)
    fun downloadAllHadiths() {
        if (isDownloadingHadith) return
        coroutineScope.launch {
            isDownloadingHadith = true
            hadithDownloadStatus = "Menghubungkan ke API MyQuran v3 Hadis..."

            var totalSavedCount = 0
            var errorMessage: String? = null

            withContext(Dispatchers.IO) {
                val downloadedMap = mutableMapOf<String, Hadith>()
                offlineManager.getHadiths()?.forEach {
                    downloadedMap[it.id] = it
                }

                var currentPage = 1
                var totalPages = 1
                var hasMore = true
                val maxPagesLimit = 100

                while (hasMore && currentPage <= maxPagesLimit) {
                    var pageSuccess = false
                    var retryCount = 0
                    val maxRetriesPerPage = 3

                    while (!pageSuccess && retryCount < maxRetriesPerPage) {
                        try {
                            val statusText = "Mengunduh Hadis... Halaman $currentPage (${downloadedMap.size} Tersimpan)"
                            withContext(Dispatchers.Main) {
                                hadithDownloadStatus = statusText
                            }

                            Log.d("NurraStorage", "[API Pagination] GET /hadis/enc/explore?page=$currentPage&limit=10")
                            val response = ApiClient.myQuranV3ApiService.getHadiths(page = currentPage, limit = 10)

                            if (response.isSuccessful) {
                                val exploreDto = response.body()?.data
                                val dtos = exploreDto?.hadis ?: emptyList()
                                val paging = exploreDto?.paging

                                val pageTotalPages = paging?.totalPage
                                if (pageTotalPages != null && pageTotalPages > 0) {
                                    totalPages = pageTotalPages
                                }

                                var newItemsAdded = 0
                                dtos.forEach { dto ->
                                    val hadith = dto.toHadith()
                                    if (hadith != null && hadith.id.isNotBlank() && (hadith.arabicText.isNotBlank() || hadith.indonesianTranslation.isNotBlank())) {
                                        if (!downloadedMap.containsKey(hadith.id)) {
                                            downloadedMap[hadith.id] = hadith
                                            newItemsAdded++
                                        }
                                    }
                                }

                                pageSuccess = true
                                if (dtos.isEmpty() || (currentPage >= totalPages && totalPages > 1) || (currentPage > 1 && newItemsAdded == 0)) {
                                    hasMore = false
                                } else {
                                    currentPage++
                                    delay(200)
                                }
                            } else {
                                retryCount++
                                val code = response.code()
                                if (code == 429) {
                                    val retryAfterHeader = response.headers()["Retry-After"]
                                    val waitMs = retryAfterHeader?.toLongOrNull()?.times(1000) ?: (1000L * retryCount)
                                    delay(waitMs)
                                } else {
                                    delay(500L * retryCount)
                                }
                                if (retryCount >= maxRetriesPerPage) {
                                    errorMessage = "HTTP $code: ${response.message()}"
                                    hasMore = false
                                }
                            }
                        } catch (e: Exception) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            retryCount++
                            Log.e("NurraStorage", "Error downloading hadiths page $currentPage (attempt $retryCount): ${e.message}")
                            if (retryCount >= maxRetriesPerPage) {
                                errorMessage = e.localizedMessage ?: e.message
                                hasMore = false
                            } else {
                                delay(500L * retryCount)
                            }
                        }
                    }
                }

                if (downloadedMap.isNotEmpty()) {
                    val list = downloadedMap.values.toList()
                    offlineManager.saveHadiths(list)
                    totalSavedCount = list.size
                }
            }

            isDownloadingHadith = false
            refreshStorageInfo()

            if (totalSavedCount > 0) {
                SnackbarManager.showMessage("Koleksi Hadits Shahih berhasil diunduh permanen!")
            } else {
                SnackbarManager.showMessage("Gagal mengunduh hadis.")
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Data & Penyimpanan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // Card 1: Metrik Penyimpanan
            item {
                PixelSectionHeader("Metrik Penyimpanan")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Penyimpanan Perangkat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Cache Sementara", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatBytes(cacheSize), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }

                            Column {
                                Text("Konten Offline Permanen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val totalOffline = offlineQuranSize + offlineDoaSize + offlineHadithSize
                                Text(formatBytes(totalOffline), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }

            // Card 2: Al-Qur'an Offline Card (NO Manage Downloads button inside!)
            item {
                PixelSectionHeader("Konten Al-Qur'an Offline")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Al-Qur'an Offline (114 Surah)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("Status: $quranDownloadedCount/114 Surah tersimpan (${formatBytes(offlineQuranSize)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (isDownloadingQuran) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(quranDownloadStatus, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { quranDownloadProgress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { downloadAllQuranSurahs() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (quranDownloadedCount > 0) "Lanjutkan / Unduh Ulang 114 Surah" else "Unduh Seluruh Al-Qur'an (114 Surah)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Card 3: Kelola Unduhan Offline Standalone Card
            item {
                PixelSectionHeader("Pengelolaan Unduhan")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Surface(
                        onClick = onNavigateToManageDownloads,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.DownloadDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column {
                                    Text(
                                        text = "Kelola Unduhan Offline",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Kelola surah, koleksi doa, dan hadis yang tersimpan di perangkat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = "Kelola Unduhan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Card 4: Doa & Dzikir Offline Card
            item {
                PixelSectionHeader("Koleksi Doa & Dzikir Offline")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Doa & Dzikir Harian", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("Status: $doaDownloadedCount Doa tersimpan (${formatBytes(offlineDoaSize)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { downloadAllDoas() },
                            enabled = !isDownloadingDoa,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        ) {
                            if (isDownloadingDoa) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mengunduh Koleksi Doa...")
                            } else {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unduh Seluruh Doa & Dzikir", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Card 5: Hadits Offline Card
            item {
                PixelSectionHeader("Koleksi Hadits Shahih Offline")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Hadits Shahih Rasulullah SAW", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("Status: $hadithDownloadedCount Hadits tersimpan (${formatBytes(offlineHadithSize)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (isDownloadingHadith) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(hadithDownloadStatus, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { downloadAllHadiths() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                            ) {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unduh Koleksi Hadits Shahih", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Card 6: Bersihkan Cache Sementara
            item {
                PixelSectionHeader("Cache Temporer")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Bersihkan Cache Sementara", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("Hapus file temporer (${formatBytes(cacheSize)}). Data unduhan offline Al-Qur'an, Doa, Hadits, dan setelan Anda tetap aman.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { showClearCacheDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                        ) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bersihkan Cache Sekarang", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { if (!isClearingCache) showClearCacheDialog = false },
            title = { Text("Bersihkan Cache Sementara?", fontWeight = FontWeight.Bold) },
            text = { Text("Proses ini akan menghapus ${formatBytes(cacheSize)} file temporer. Seluruh data unduhan Al-Qur'an, Doa, Hadits, dan setelan Anda tetap aman.") },
            confirmButton = {
                Button(
                    onClick = {
                        if (isClearingCache) return@Button
                        coroutineScope.launch {
                            isClearingCache = true
                            val success = withContext(Dispatchers.IO) {
                                offlineManager.clearTemporaryCacheOnly()
                            }
                            if (success) {
                                refreshStorageInfo()
                                SnackbarManager.showMessage("Cache sementara berhasil dibersihkan!")
                            } else {
                                SnackbarManager.showMessage("Gagal membersihkan cache.")
                            }
                            isClearingCache = false
                            showClearCacheDialog = false
                        }
                    },
                    enabled = !isClearingCache,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (isClearingCache) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onError, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Hapus Cache")
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!isClearingCache) showClearCacheDialog = false }, enabled = !isClearingCache) {
                    Text("Batal")
                }
            }
        )
    }
}

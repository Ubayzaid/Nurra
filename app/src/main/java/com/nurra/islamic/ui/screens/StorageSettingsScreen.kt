package com.nurra.islamic.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.sp
import com.nurra.islamic.api.ApiClient
import com.nurra.islamic.model.Ayah
import com.nurra.islamic.model.DoaCategory
import com.nurra.islamic.model.DoaItem
import com.nurra.islamic.model.Hadith
import com.nurra.islamic.ui.components.PixelSectionHeader
import com.nurra.islamic.util.OfflineStorageManager
import com.nurra.islamic.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    var showClearCacheDialog by remember { mutableStateOf(false) }

    fun refreshStorageInfo() {
        cacheSize = offlineManager.getTemporaryCacheSize()
        offlineQuranSize = offlineManager.getQuranStorageSize()
        offlineDoaSize = offlineManager.getDoaStorageSize()
        offlineHadithSize = offlineManager.getHadithStorageSize()

        quranDownloadedCount = offlineManager.getDownloadedSurahIds().size
        doaDownloadedCount = offlineManager.getDoas()?.size ?: 0
        hadithDownloadedCount = offlineManager.getHadiths()?.size ?: 0
    }

    LaunchedEffect(Unit) {
        refreshStorageInfo()
    }

    // 1. Resumable Quran Download Engine with Verse Validation
    fun downloadAllQuranSurahs() {
        coroutineScope.launch {
            isDownloadingQuran = true
            quranDownloadProgress = 0f
            quranDownloadStatus = "Mengekstrak daftar 114 Surah dari server..."

            withContext(Dispatchers.IO) {
                try {
                    val response = ApiClient.eQuranApiService.getAllSurahs()
                    if (response.isSuccessful && response.body()?.code == 200) {
                        val surahs = response.body()?.data ?: emptyList()
                        val total = surahs.size.coerceAtLeast(1)

                        surahs.forEachIndexed { index, surahDto ->
                            val surahId = surahDto.nomor
                            val expectedVerses = surahDto.jumlahAyat

                            // Skip already downloaded & verified complete surahs!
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
                                        if (ayatList.size == expectedVerses) {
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
            }

            isDownloadingQuran = false
            refreshStorageInfo()
            val totalSaved = offlineManager.getDownloadedSurahIds().size
            Toast.makeText(context, "Proses unduhan Al-Qur'an selesai! ($totalSaved/114 Surah tersimpan offline)", Toast.LENGTH_LONG).show()
        }
    }

    // 2. Doa & Dzikir Offline Download Engine
    fun downloadAllDoas() {
        coroutineScope.launch {
            isDownloadingDoa = true
            withContext(Dispatchers.IO) {
                try {
                    val response = ApiClient.apiService.getAllDoas()
                    if (response.isSuccessful && response.body()?.status == true) {
                        val dtos = response.body()?.data ?: emptyList()
                        val mappedDoas = dtos.mapIndexed { index, dto ->
                            val cleanId = dto.id?.toString() ?: index.toString()
                            val title = dto.judul ?: dto.nama ?: "Doa Islami $cleanId"
                            val arabic = dto.doa ?: dto.ar ?: dto.arabic ?: "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً"
                            val latin = dto.latin ?: dto.tr ?: ""
                            val translation = dto.artinya ?: dto.idn ?: dto.terjemah ?: ""

                            DoaItem(
                                id = "api-doa-$index-$cleanId",
                                title = title,
                                arabicText = arabic,
                                latinText = latin,
                                indonesianTranslation = translation,
                                category = DoaCategory.HARIAN,
                                source = dto.source ?: dto.sumber ?: "Al-Qur'an & Sunnah"
                            )
                        }
                        offlineManager.saveDoas(mappedDoas)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            isDownloadingDoa = false
            refreshStorageInfo()
            val count = offlineManager.getDoas()?.size ?: 0
            Toast.makeText(context, "Koleksi $count Doa & Dzikir berhasil diunduh permanen!", Toast.LENGTH_SHORT).show()
        }
    }

    // 3. Hadith Offline Download Engine
    fun downloadAllHadiths() {
        coroutineScope.launch {
            isDownloadingHadith = true
            withContext(Dispatchers.IO) {
                try {
                    val response = ApiClient.apiService.getHadiths(page = 1, limit = 50)
                    if (response.isSuccessful && response.body()?.status == true) {
                        val dtos = response.body()?.data ?: emptyList()
                        val mappedHadiths = dtos.mapIndexed { index, dto ->
                            Hadith(
                                id = "hadith-$index",
                                title = dto.title ?: "Hadits Shahih No. ${dto.no ?: (index + 1)}",
                                arabicText = dto.arabic ?: "قَالَ رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
                                indonesianTranslation = dto.terjemah ?: "",
                                source = dto.sumber ?: "HR. Bukhari & Muslim",
                                bookName = "Shahih Hadits",
                                hadithNumber = dto.no ?: (index + 1)
                            )
                        }
                        offlineManager.saveHadiths(mappedHadiths)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            isDownloadingHadith = false
            refreshStorageInfo()
            val count = offlineManager.getHadiths()?.size ?: 0
            Toast.makeText(context, "Koleksi $count Hadits Shahih berhasil diunduh permanen!", Toast.LENGTH_SHORT).show()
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
            // Section 1: Ringkasan Penyimpanan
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

            // Section 2: Al-Qur'an Offline Card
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

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onNavigateToManageDownloads,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Kelola Unduhan Offline Surah & Koleksi")
                                Icon(imageVector = Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Section 3: Doa & Dzikir Offline Card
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

            // Section 4: Hadits Offline Card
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

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { downloadAllHadiths() },
                            enabled = !isDownloadingHadith,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        ) {
                            if (isDownloadingHadith) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mengunduh Hadits...")
                            } else {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Unduh Koleksi Hadits Shahih", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Section 5: Bersihkan Cache Sementara (Leaves Offline Files Safe!)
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
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Bersihkan Cache Sementara?", fontWeight = FontWeight.Bold) },
            text = { Text("Proses ini akan menghapus ${formatBytes(cacheSize)} file temporer. Seluruh data unduhan Al-Qur'an, Doa, Hadits, dan setelan Anda tetap aman.") },
            confirmButton = {
                Button(
                    onClick = {
                        offlineManager.clearTemporaryCacheOnly()
                        refreshStorageInfo()
                        showClearCacheDialog = false
                        Toast.makeText(context, "Cache sementara berhasil dibersihkan!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Cache")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

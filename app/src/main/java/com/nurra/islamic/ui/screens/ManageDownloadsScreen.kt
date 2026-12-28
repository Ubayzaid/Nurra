package com.nurra.islamic.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nurra.islamic.ui.components.PixelSectionHeader
import com.nurra.islamic.util.OfflineStorageManager
import com.nurra.islamic.viewmodel.QuranViewModel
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
fun ManageDownloadsScreen(
    quranViewModel: QuranViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val offlineManager = remember { OfflineStorageManager(context) }
    val allSurahs by quranViewModel.surahs.collectAsState()

    var downloadedIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var surahVerseCounts by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var doaCount by remember { mutableStateOf(0) }
    var hadithCount by remember { mutableStateOf(0) }

    var showDeleteAllQuranDialog by remember { mutableStateOf(false) }
    var showDeleteDoasDialog by remember { mutableStateOf(false) }
    var showDeleteHadithsDialog by remember { mutableStateOf(false) }

    fun refreshDownloads() {
        coroutineScope.launch {
            val ids = withContext(Dispatchers.IO) { offlineManager.getDownloadedSurahIds() }
            val dCount = withContext(Dispatchers.IO) { offlineManager.getDoas()?.size ?: 0 }
            val hCount = withContext(Dispatchers.IO) { offlineManager.getHadiths()?.size ?: 0 }
            val counts = withContext(Dispatchers.IO) {
                ids.associateWith { id -> offlineManager.getSurahAyahs(id)?.size ?: 0 }
            }

            downloadedIds = ids
            doaCount = dCount
            hadithCount = hCount
            surahVerseCounts = counts
        }
    }

    LaunchedEffect(Unit) {
        refreshDownloads()
    }

    val downloadedSurahs = remember(downloadedIds, allSurahs, surahVerseCounts) {
        downloadedIds.map { id ->
            allSurahs.find { it.id == id } ?: com.nurra.islamic.model.Surah(
                id = id,
                nameArabic = "سورة $id",
                nameLatin = "Surah #$id",
                translationIndonesian = "Terunduh Offline",
                verseCount = surahVerseCounts[id] ?: 0,
                revelationType = "Offline"
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Kelola Unduhan Offline",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Section 1: Al-Qur'an Surah Downloads
            item {
                PixelSectionHeader("Surah Al-Qur'an (${downloadedSurahs.size})")

                if (downloadedSurahs.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Belum ada surah yang diunduh offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total ${downloadedSurahs.size} Surah Tersimpan",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                TextButton(
                                    onClick = { showDeleteAllQuranDialog = true }
                                ) {
                                    Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hapus Semua", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Surah items
            items(
                items = downloadedSurahs,
                key = { it.id }
            ) { surah ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${surah.id}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surah.nameLatin,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${surah.translationIndonesian} • ${surah.verseCount} Ayat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    val success = withContext(Dispatchers.IO) {
                                        offlineManager.deleteSurah(surah.id)
                                    }
                                    refreshDownloads()
                                    if (success) {
                                        SnackbarManager.showMessage("Surah ${surah.nameLatin} dihapus dari offline.")
                                    } else {
                                        SnackbarManager.showMessage("Gagal menghapus Surah ${surah.nameLatin}.")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Hapus Surah",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Section 2: Doa & Dzikir Offline
            item {
                Spacer(modifier = Modifier.height(12.dp))
                PixelSectionHeader("Koleksi Doa & Dzikir Offline")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(imageVector = Icons.Default.Book, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Doa & Dzikir Harian", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = "$doaCount Doa tersimpan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (doaCount > 0) {
                            OutlinedButton(
                                onClick = { showDeleteDoasDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                            ) {
                                Text("Hapus", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Section 3: Hadis Offline
            item {
                Spacer(modifier = Modifier.height(12.dp))
                PixelSectionHeader("Koleksi Hadits Shahih Offline")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(imageVector = Icons.Default.FormatQuote, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Hadits Shahih", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = "$hadithCount Hadis tersimpan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (hadithCount > 0) {
                            OutlinedButton(
                                onClick = { showDeleteHadithsDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                            ) {
                                Text("Hapus", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteAllQuranDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllQuranDialog = false },
            title = { Text("Hapus Semua Surah Offline?", fontWeight = FontWeight.Bold) },
            text = { Text("Semua data surah yang tersimpan di perangkat akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val success = withContext(Dispatchers.IO) {
                                offlineManager.deleteAllSurahs()
                            }
                            refreshDownloads()
                            showDeleteAllQuranDialog = false
                            if (success) {
                                SnackbarManager.showMessage("Semua surah offline berhasil dihapus.")
                            } else {
                                SnackbarManager.showMessage("Gagal menghapus semua surah offline.")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllQuranDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showDeleteDoasDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDoasDialog = false },
            title = { Text("Hapus Koleksi Doa?", fontWeight = FontWeight.Bold) },
            text = { Text("Koleksi doa offline akan dihapus dari perangkat.") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val success = withContext(Dispatchers.IO) {
                                offlineManager.deleteDoas()
                            }
                            refreshDownloads()
                            showDeleteDoasDialog = false
                            if (success) {
                                SnackbarManager.showMessage("Koleksi doa berhasil dihapus.")
                            } else {
                                SnackbarManager.showMessage("Gagal menghapus koleksi doa.")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDoasDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showDeleteHadithsDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteHadithsDialog = false },
            title = { Text("Hapus Koleksi Hadis?", fontWeight = FontWeight.Bold) },
            text = { Text("Koleksi hadis offline akan dihapus dari perangkat.") },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val success = withContext(Dispatchers.IO) {
                                offlineManager.deleteHadiths()
                            }
                            refreshDownloads()
                            showDeleteHadithsDialog = false
                            if (success) {
                                SnackbarManager.showMessage("Koleksi hadis berhasil dihapus.")
                            } else {
                                SnackbarManager.showMessage("Gagal menghapus koleksi hadis.")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteHadithsDialog = false }) { Text("Batal") }
            }
        )
    }
}

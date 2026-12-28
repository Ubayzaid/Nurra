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

            downloadedIds = ids
            doaCount = dCount
            hadithCount = hCount
        }
    }

    LaunchedEffect(Unit) {
        refreshDownloads()
    }

    val downloadedSurahs = remember(downloadedIds, allSurahs) {
        downloadedIds.map { id ->
            allSurahs.find { it.id == id } ?: com.nurra.islamic.model.Surah(
                id = id,
                nameArabic = "سورة $id",
                nameLatin = "Surah #$id",
                translationIndonesian = "Terunduh Offline",
                verseCount = offlineManager.getSurahAyahs(id)?.size ?: 0,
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
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "Belum ada Surah Al-Qur'an yang diunduh offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { showDeleteAllQuranDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hapus Semua Unduhan Surah (${downloadedSurahs.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(
                items = downloadedSurahs,
                key = { "surah-${it.id}" }
            ) { surah ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${surah.id}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = surah.nameLatin,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${surah.translationIndonesian} • ${surah.verseCount} Ayat",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                offlineManager.deleteSurah(surah.id)
                                refreshDownloads()
                                SnackbarManager.showMessage("Unduhan berhasil dihapus.")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Hapus Surah",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Section 2: Doa & Dzikir Offline
            item {
                Spacer(modifier = Modifier.height(16.dp))
                PixelSectionHeader("Koleksi Doa & Dzikir ($doaCount)")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Doa & Dzikir Harian", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Status: ${if (doaCount > 0) "$doaCount Doa tersimpan (${formatBytes(offlineManager.getDoaStorageSize())})" else "Belum diunduh"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (doaCount > 0) {
                            IconButton(onClick = { showDeleteDoasDialog = true }) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Hapus Doa", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Section 3: Hadits Offline
            item {
                Spacer(modifier = Modifier.height(16.dp))
                PixelSectionHeader("Koleksi Hadits Shahih ($hadithCount)")

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Hadits Shahih Rasulullah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Status: ${if (hadithCount > 0) "$hadithCount Hadits tersimpan (${formatBytes(offlineManager.getHadithStorageSize())})" else "Belum diunduh"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (hadithCount > 0) {
                            IconButton(onClick = { showDeleteHadithsDialog = true }) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Hapus Hadits", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Dialogs
    if (showDeleteAllQuranDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllQuranDialog = false },
            title = { Text("Hapus Semua Unduhan Surah?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus seluruh ${downloadedSurahs.size} surah offline yang tersimpan?") },
            confirmButton = {
                Button(
                    onClick = {
                        offlineManager.deleteAllSurahs()
                        refreshDownloads()
                        showDeleteAllQuranDialog = false
                        SnackbarManager.showMessage("Unduhan berhasil dihapus.")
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
            title = { Text("Hapus Koleksi Doa Offline?", fontWeight = FontWeight.Bold) },
            text = { Text("Hapus file unduhan $doaCount Doa & Dzikir offline? Daftar favorit Doa Anda tidak akan terhapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        offlineManager.deleteDoas()
                        refreshDownloads()
                        showDeleteDoasDialog = false
                        SnackbarManager.showMessage("Data berhasil diperbarui.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Offline Doa")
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
            title = { Text("Hapus Koleksi Hadits Offline?", fontWeight = FontWeight.Bold) },
            text = { Text("Hapus file unduhan $hadithCount Hadits Shahih offline?") },
            confirmButton = {
                Button(
                    onClick = {
                        offlineManager.deleteHadiths()
                        refreshDownloads()
                        showDeleteHadithsDialog = false
                        SnackbarManager.showMessage("Data berhasil diperbarui.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Offline Hadits")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteHadithsDialog = false }) { Text("Batal") }
            }
        )
    }
}

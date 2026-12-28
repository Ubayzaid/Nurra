package com.nurra.islamic.ui.screens

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.launch
import com.nurra.islamic.util.SnackbarManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditLocation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nurra.islamic.model.ImsakiyahDetailData
import com.nurra.islamic.model.ImsakiyahItemDto
import com.nurra.islamic.util.ImsakiyahBitmapGenerator
import com.nurra.islamic.viewmodel.ImsakiyahViewModel

private fun getDisplayPeriod(data: ImsakiyahDetailData?): String {
    if (data == null) return "1447 H / 2026 M"

    if (!data.tahun.isNullOrBlank()) {
        return data.tahun
    }

    val firstTanggal = data.jadwal.firstOrNull()?.tanggal ?: ""
    if (firstTanggal.contains("1447")) return "1447 H / 2026 M"
    if (firstTanggal.contains("1446")) return "1446 H / 2025 M"
    if (firstTanggal.contains("1448")) return "1448 H / 2027 M"

    if (!data.hijriah.isNullOrBlank()) {
        val masehiStr = data.masehi ?: "2026 M"
        return "${data.hijriah} / $masehiStr"
    }

    return "1447 H / 2026 M"
}

private fun formatMasehiShortDate(rawDateStr: String?): String {
    if (rawDateStr.isNullOrBlank()) return ""
    return try {
        if (rawDateStr.contains("-")) {
            val parts = rawDateStr.split("-")
            if (parts.size == 3) {
                val day = parts[2].toIntOrNull() ?: 1
                val month = parts[1].toIntOrNull() ?: 1
                val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Ags", "Sep", "Okt", "Nov", "Des")
                val mName = monthNames.getOrElse(month - 1) { "Feb" }
                "$day $mName"
            } else rawDateStr
        } else rawDateStr
    } catch (e: Exception) {
        rawDateStr
    }
}

private fun formatHijriFullDate(rawTanggal: String, data: ImsakiyahDetailData?): String {
    val clean = rawTanggal.trim()
    if (clean.isBlank()) return "1 Ramadan 1447 H"

    if (clean.contains("Ramadan", ignoreCase = true) ||
        clean.contains("Ramadhan", ignoreCase = true) ||
        clean.contains("144") ||
        clean.endsWith("H", ignoreCase = true)) {
        return clean
    }

    val dayNum = clean.toIntOrNull() ?: clean

    var hijriYear = ""
    val periodSources = listOfNotNull(data?.hijriah, data?.tahun, data?.keterangan, data?.displayPeriod)
    for (src in periodSources) {
        val yearMatch = Regex("(14\\d{2})").find(src)?.value
        if (!yearMatch.isNullOrBlank()) {
            hijriYear = yearMatch
            break
        }
    }
    if (hijriYear.isBlank()) {
        val hijriNow = com.nurra.islamic.util.HijriCalendarUtils.toHijriDateString(java.time.LocalDate.now())
        val yearMatch = Regex("(14\\d{2})").find(hijriNow)?.value
        hijriYear = yearMatch ?: "1446"
    }

    return "$dayNum Ramadan $hijriYear H"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImsakiyahScreen(
    viewModel: ImsakiyahViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    var showLocationDialog by remember { mutableStateOf(false) }

    fun openKemenagSourceUrl() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://bimasislam.kemenag.go.id/imsakiyah"))
            context.startActivity(intent)
        } catch (e: Exception) {
            SnackbarManager.showMessage("Gagal membuka sumber Kemenag.")
        }
    }

    fun downloadJpgImage() {
        uiState.scheduleData?.let { data ->
            coroutineScope.launch {
                val result = ImsakiyahBitmapGenerator.generateAndSaveImsakiyahJpg(context, data)
                result.onSuccess { path ->
                    SnackbarManager.showMessage("Jadwal Imsakiyah berhasil disimpan di $path")
                }.onFailure { err ->
                    SnackbarManager.showMessage("Gagal menyimpan JPG: ${err.message}")
                }
            }
        } ?: SnackbarManager.showMessage("Data jadwal belum tersedia.")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Jadwal Imsakiyah",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.selectedKabKota}, ${uiState.selectedProvinsi}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { downloadJpgImage() }) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Unduh JPG",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(onClick = { showLocationDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.EditLocation,
                            contentDescription = "Ganti Lokasi",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshData() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Memuat Jadwal Imsakiyah...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (uiState.errorMessage != null && uiState.scheduleData == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Jadwal Belum Tersedia",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.errorMessage ?: "Jadwal Imsakiyah untuk wilayah ini belum dirilis.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { viewModel.refreshData() },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Coba Lagi")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { openKemenagSourceUrl() }) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buka Sumber Bimas Islam Kemenag")
                            }
                        }
                    }
                }
            } else {
                val data = uiState.scheduleData
                val items = data?.jadwal ?: emptyList()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Header Information Banner Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                Text(
                                    text = "${data?.kabkota ?: uiState.selectedKabKota}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Provinsi ${data?.provinsi ?: uiState.selectedProvinsi}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Periode: ${getDisplayPeriod(data)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Sumber: Bimas Islam Kemenag RI (via EQuran.id)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Schedule Table Container (Horizontal Scrollable Table)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))
                        ) {
                            val tableScrollState = rememberScrollState()

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(tableScrollState)
                                    .padding(vertical = 12.dp)
                            ) {
                                // Table Header Row
                                Row(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                                        .padding(vertical = 10.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TableCell("Tanggal / Hari", width = 140.dp, isHeader = true)
                                    TableCell("Imsak", width = 70.dp, isHeader = true, isHighlighted = true)
                                    TableCell("Subuh", width = 70.dp, isHeader = true)
                                    TableCell("Terbit", width = 70.dp, isHeader = true)
                                    TableCell("Dhuha", width = 70.dp, isHeader = true)
                                    TableCell("Dzuhur", width = 70.dp, isHeader = true)
                                    TableCell("Ashar", width = 70.dp, isHeader = true)
                                    TableCell("Maghrib", width = 70.dp, isHeader = true, isHighlighted = true)
                                    TableCell("Isya", width = 70.dp, isHeader = true)
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                // Table Data Rows
                                if (items.isNotEmpty()) {
                                    items.forEachIndexed { index, row ->
                                        val isEven = index % 2 == 0
                                        val rowBg = if (isEven) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

                                        Row(
                                            modifier = Modifier
                                                .background(rowBg)
                                                .padding(vertical = 10.dp, horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.width(140.dp)) {
                                                Text(
                                                    text = formatHijriFullDate(row.tanggal, data),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                val masehiFormatted = formatMasehiShortDate(row.tanggalMasehi)
                                                Text(
                                                    text = "${row.hari}${if (masehiFormatted.isNotBlank()) " • $masehiFormatted" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            TableCell(row.imsak, width = 70.dp, isHighlighted = true)
                                            TableCell(row.subuh, width = 70.dp)
                                            TableCell(row.terbit, width = 70.dp)
                                            TableCell(row.dhuha, width = 70.dp)
                                            TableCell(row.dzuhur, width = 70.dp)
                                            TableCell(row.ashar, width = 70.dp)
                                            TableCell(row.maghrib, width = 70.dp, isHighlighted = true)
                                            TableCell(row.isya, width = 70.dp)
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Jadwal Imsakiyah belum tersedia dari server EQuran.id.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog for Changing Location (Provinsi & Kab/Kota Picker)
    if (showLocationDialog) {
        LocationSelectionDialog(
            provinces = uiState.provinces,
            regencies = uiState.regencies,
            selectedProvinsi = uiState.selectedProvinsi,
            selectedKabKota = uiState.selectedKabKota,
            isLocationLoading = uiState.isLocationLoading,
            onSelectProvinsi = { viewModel.onSelectProvinsi(it) },
            onSelectKabKota = { viewModel.onSelectKabKota(it) },
            onDismiss = { showLocationDialog = false }
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    isHeader: Boolean = false,
    isHighlighted: Boolean = false
) {
    Text(
        text = text,
        style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
        fontWeight = if (isHeader || isHighlighted) FontWeight.Bold else FontWeight.Normal,
        color = when {
            isHeader && isHighlighted -> MaterialTheme.colorScheme.primary
            isHeader -> MaterialTheme.colorScheme.onSurface
            isHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.Center,
        modifier = Modifier.width(width)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationSelectionDialog(
    provinces: List<String>,
    regencies: List<String>,
    selectedProvinsi: String,
    selectedKabKota: String,
    isLocationLoading: Boolean,
    onSelectProvinsi: (String) -> Unit,
    onSelectKabKota: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var expandedProv by remember { mutableStateOf(false) }
    var expandedKab by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih Wilayah Imsakiyah", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Pilih Provinsi dan Kabupaten/Kota sesuai lokasi Anda:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 1. Dropdown Provinsi
                ExposedDropdownMenuBox(
                    expanded = expandedProv,
                    onExpandedChange = { expandedProv = !expandedProv }
                ) {
                    androidx.compose.material3.OutlinedTextField(
                        value = selectedProvinsi,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Provinsi") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedProv) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = expandedProv,
                        onDismissRequest = { expandedProv = false }
                    ) {
                        provinces.forEach { prov ->
                            DropdownMenuItem(
                                text = { Text(prov, fontWeight = if (prov == selectedProvinsi) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    onSelectProvinsi(prov)
                                    expandedProv = false
                                }
                            )
                        }
                    }
                }

                // 2. Dropdown Kabupaten / Kota
                ExposedDropdownMenuBox(
                    expanded = expandedKab,
                    onExpandedChange = { if (!isLocationLoading) expandedKab = !expandedKab }
                ) {
                    androidx.compose.material3.OutlinedTextField(
                        value = if (isLocationLoading) "Memuat Kab/Kota..." else selectedKabKota,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kabupaten / Kota") },
                        trailingIcon = {
                            if (isLocationLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKab)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = expandedKab,
                        onDismissRequest = { expandedKab = false }
                    ) {
                        regencies.forEach { kab ->
                            DropdownMenuItem(
                                text = { Text(kab, fontWeight = if (kab == selectedKabKota) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    onSelectKabKota(kab)
                                    expandedKab = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Selesai")
            }
        }
    )
}

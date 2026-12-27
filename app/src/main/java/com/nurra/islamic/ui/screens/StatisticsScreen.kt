package com.nurra.islamic.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.nurra.islamic.BuildConfig
import com.nurra.islamic.repository.HistoryEntry
import com.nurra.islamic.util.SnackbarManager
import com.nurra.islamic.viewmodel.StatisticsPeriod
import com.nurra.islamic.viewmodel.StatisticsViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var selectedHistoryEntry by remember { mutableStateOf<HistoryEntry?>(null) }

    fun shareStatisticsAsJpg() {
        try {
            val width = 1080
            val height = 1350
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background
            canvas.drawColor(Color.parseColor("#0F172A"))

            val paint = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
            }

            // Title
            paint.textSize = 56f
            paint.isFakeBoldText = true
            canvas.drawText("Nurra - Statistik Ibadah", 60f, 120f, paint)

            paint.textSize = 32f
            paint.isFakeBoldText = false
            paint.color = Color.parseColor("#10B981")
            val periodTitle = when (state.period) {
                StatisticsPeriod.TODAY -> "Periode: Hari Ini"
                StatisticsPeriod.LAST_7_DAYS -> "Periode: 7 Hari Terakhir"
                StatisticsPeriod.LAST_30_DAYS -> "Periode: 30 Hari Terakhir"
            }
            canvas.drawText(periodTitle, 60f, 180f, paint)

            // Summary cards drawn on canvas
            paint.color = Color.parseColor("#1E293B")
            canvas.drawRoundRect(60f, 230f, 500f, 420f, 32f, 32f, paint)
            canvas.drawRoundRect(540f, 230f, 1020f, 420f, 32f, 32f, paint)
            canvas.drawRoundRect(60f, 460f, 500f, 650f, 32f, 32f, paint)
            canvas.drawRoundRect(540f, 460f, 1020f, 650f, 32f, 32f, paint)

            paint.color = Color.WHITE
            paint.textSize = 28f
            canvas.drawText("Salat Selesai", 90f, 280f, paint)
            canvas.drawText("Al-Quran Dibaca", 570f, 280f, paint)
            canvas.drawText("Tasbih Dzikir", 90f, 510f, paint)
            canvas.drawText("Hari Aktif", 570f, 510f, paint)

            paint.textSize = 48f
            paint.isFakeBoldText = true
            paint.color = Color.parseColor("#10B981")
            canvas.drawText("${state.totalPrayersCompleted}/${state.totalPrayersPossible}", 90f, 360f, paint)
            canvas.drawText("${state.totalQuranVersesRead} Ayat", 570f, 360f, paint)
            canvas.drawText("${state.totalTasbihCount}", 90f, 590f, paint)
            canvas.drawText("${state.activeDaysCount} Hari", 570f, 590f, paint)

            // Footer info
            paint.color = Color.GRAY
            paint.textSize = 24f
            paint.isFakeBoldText = false
            val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
            canvas.drawText("Dibuat pada: $dateStr • Nurra v${BuildConfig.VERSION_NAME}", 60f, 1260f, paint)

            val cacheDir = File(context.cacheDir, "stats_share")
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val imageFile = File(cacheDir, "statistik_nurra_${System.currentTimeMillis()}.jpg")
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }

            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan Statistik Ibadah"))
            SnackbarManager.showMessage("Membuka menu bagikan statistik...")
        } catch (e: Exception) {
            SnackbarManager.showMessage("Gagal membagikan statistik: ${e.message}")
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Statistik Ibadah",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Lihat perkembangan aktivitas ibadahmu di Nurra.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                actions = {
                    IconButton(onClick = { viewModel.refreshStatistics() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh Statistik")
                    }
                    IconButton(onClick = { shareStatisticsAsJpg() }) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Bagikan Statistik")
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Period Selector Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatisticsPeriod.entries.forEach { period ->
                        val isSelected = state.period == period
                        val label = when (period) {
                            StatisticsPeriod.TODAY -> "Hari Ini"
                            StatisticsPeriod.LAST_7_DAYS -> "7 Hari"
                            StatisticsPeriod.LAST_30_DAYS -> "30 Hari"
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setPeriod(period) },
                            label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Summary 4 Cards (Grid 2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatSummaryCard(
                            title = "Salat Selesai",
                            value = "${state.totalPrayersCompleted}/${state.totalPrayersPossible}",
                            icon = Icons.Default.CheckCircle,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            title = "Al-Quran Dibaca",
                            value = "${state.totalQuranVersesRead} Ayat",
                            icon = Icons.Default.AutoStories,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatSummaryCard(
                            title = "Tasbih Dzikir",
                            value = "${state.totalTasbihCount}",
                            icon = Icons.Default.CompassCalibration,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            title = "Hari Aktif",
                            value = "${state.activeDaysCount} Hari",
                            icon = Icons.Default.DateRange,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Activity Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Timeline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(text = "Grafik Perkembangan Ibadah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        if (state.dailyChartData.isEmpty() || state.dailyChartData.all { it.second == 0 }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Belum ada data aktivitas untuk periode ini",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val maxVal = (state.dailyChartData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                            val primaryColor = MaterialTheme.colorScheme.primary
                            val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                            ) {
                                val canvasWidth = size.width
                                val canvasHeight = size.height
                                val barCount = state.dailyChartData.size
                                val barWidth = (canvasWidth / (barCount * 1.5f)).coerceIn(8f, 40f)
                                val spacing = (canvasWidth - (barWidth * barCount)) / (barCount + 1).coerceAtLeast(1)

                                state.dailyChartData.forEachIndexed { index, (_, value) ->
                                    val barHeight = (value.toFloat() / maxVal.toFloat()) * (canvasHeight - 30f)
                                    val left = spacing + index * (barWidth + spacing)
                                    val top = canvasHeight - barHeight - 20f

                                    // Draw background track
                                    drawRect(
                                        color = surfaceVariant.copy(alpha = 0.5f),
                                        topLeft = androidx.compose.ui.geometry.Offset(left, 20f),
                                        size = androidx.compose.ui.geometry.Size(barWidth, canvasHeight - 20f)
                                    )

                                    // Draw active bar
                                    if (barHeight > 0f) {
                                        drawRect(
                                            color = primaryColor,
                                            topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Prayer Statistics Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "Statistik Salat Wajib", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val daysCount = when(state.period) { StatisticsPeriod.TODAY -> 1; StatisticsPeriod.LAST_7_DAYS -> 7; StatisticsPeriod.LAST_30_DAYS -> 30 }
                        val prayersList = listOf("Subuh", "Dzuhur", "Asar", "Maghrib", "Isya")

                        prayersList.forEach { prayer ->
                            val count = state.prayerBreakdown[prayer.lowercase()] ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = prayer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(text = "$count / $daysCount hari", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // History Section Header
            item {
                Text(
                    text = "RIWAYAT AKTIVITAS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            if (state.historyEntries.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada riwayat aktivitas tercatat",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.historyEntries,
                    key = { it.timestamp }
                ) { entry ->
                    HistoryItemCard(entry = entry, onClick = { selectedHistoryEntry = entry })
                }
            }
        }
    }

    // Detail Dialog when clicking a history item
    selectedHistoryEntry?.let { entry ->
        val fullDateStr = SimpleDateFormat("EEEE, dd MMMM yyyy - HH:mm:ss", Locale("id", "ID")).format(Date(entry.timestamp))
        AlertDialog(
            onDismissRequest = { selectedHistoryEntry = null },
            shape = RoundedCornerShape(28.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(text = "Detail Aktivitas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(text = entry.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = fullDateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedHistoryEntry = null },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun StatSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(115.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    contentColor = contentColor,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HistoryItemCard(entry: HistoryEntry, onClick: () -> Unit) {
    val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(entry.timestamp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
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
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = dateStr, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

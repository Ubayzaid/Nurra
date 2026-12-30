package com.nurra.islamic.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.nurra.islamic.BuildConfig
import com.nurra.islamic.notification.SpecialReminderReceiver
import com.nurra.islamic.util.HijriCalendarUtils
import com.nurra.islamic.util.OfflineStorageManager
import com.nurra.islamic.util.SnackbarManager
import com.nurra.islamic.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperOptionsScreen(
    settingsViewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onNavigateToLogMonitor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var showDeactivateDialog by remember { mutableStateOf(false) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }
    var isClearingCache by remember { mutableStateOf(false) }
    var apiCheckCount by remember { mutableStateOf(0) }

    // System checks
    val hasNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    val hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val isIgnoringBatteryOptimizations = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val isNetworkConnected = connectivityManager?.activeNetwork?.let { network ->
        connectivityManager.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } ?: false

    fun triggerTestNotification(title: String, message: String) {
        val intent = Intent(context, SpecialReminderReceiver::class.java).apply {
            putExtra("EXTRA_TITLE", "[UJI] $title")
            putExtra("EXTRA_MESSAGE", message)
            putExtra("EXTRA_NOTIF_ID", 99999)
        }
        context.sendBroadcast(intent)
        SnackbarManager.showMessage("Notifikasi uji '$title' dikirim.")
    }

    fun refreshApiStatus() {
        apiCheckCount++
        if (isNetworkConnected) {
            SnackbarManager.showMessage("Status API diperbarui: Online / Normal (Pemeriksaan #$apiCheckCount)")
        } else {
            SnackbarManager.showMessage("Status API diperbarui: Offline (Pemeriksaan #$apiCheckCount)")
        }
    }

    fun copyDiagnosticReport() {
        val report = buildString {
            appendLine("=== LAPORAN DIAGNOSTIK NURRA ===")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Package: ${BuildConfig.APPLICATION_ID}")
            appendLine("Build Type: ${BuildConfig.BUILD_TYPE}")
            appendLine("Android SDK: ${Build.VERSION.SDK_INT} (Release ${Build.VERSION.RELEASE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("--- STATUS SISTEM ---")
            appendLine("Izin Notifikasi: ${if (hasNotifPermission) "Diizinkan" else "Belum Diizinkan"}")
            appendLine("Izin Lokasi: ${if (hasLocationPermission) "Diizinkan" else "Belum Diizinkan"}")
            appendLine("Baterai Optimasi Diabaikan: $isIgnoringBatteryOptimizations")
            appendLine("Koneksi Internet: ${if (isNetworkConnected) "Terhubung" else "Terputus"}")
            appendLine("Zona Waktu: ${TimeZone.getDefault().id}")
            appendLine("===============================")
        }
        clipboardManager.setText(AnnotatedString(report))
        SnackbarManager.showMessage("Laporan diagnostik berhasil disalin.")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Opsi Developer",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pengujian, diagnostik, dan pemeliharaan internal Nurra.",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // A. Diagnostik Aplikasi
            item {
                DevSectionHeader("A. Diagnostik Aplikasi")
                DevCardGroup {
                    DevInfoRow(label = "Nama Aplikasi", value = "Nurra")
                    DevDivider()
                    DevInfoRow(label = "Version Name", value = BuildConfig.VERSION_NAME)
                    DevDivider()
                    DevInfoRow(label = "Version Code", value = "${BuildConfig.VERSION_CODE}")
                    DevDivider()
                    DevInfoRow(label = "Package Name", value = BuildConfig.APPLICATION_ID)
                    DevDivider()
                    DevInfoRow(label = "Build Type", value = BuildConfig.BUILD_TYPE)
                    DevDivider()
                    DevInfoRow(label = "Android SDK", value = "${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
                    DevDivider()
                    DevInfoRow(label = "Perangkat", value = "${Build.MANUFACTURER} ${Build.MODEL}")
                    DevDivider()
                    DevInfoRow(label = "Izin Notifikasi", value = if (hasNotifPermission) "Diizinkan" else "Belum Diizinkan")
                    DevDivider()
                    DevInfoRow(label = "Izin Lokasi", value = if (hasLocationPermission) "Diizinkan" else "Belum Diizinkan")
                    DevDivider()
                    DevInfoRow(label = "Koneksi Internet", value = if (isNetworkConnected) "Terhubung" else "Terputus")
                }
            }

            // B. Laboratorium Notifikasi
            item {
                DevSectionHeader("B. Laboratorium Notifikasi")
                DevCardGroup {
                    DevActionRow(
                        title = "Uji Notifikasi Salat (Subuh - Isya)",
                        subtitle = "Kirim notifikasi uji coba instan",
                        icon = Icons.Default.NotificationsActive,
                        onClick = { triggerTestNotification("Subuh", "Waktu Subuh telah tiba.") }
                    )
                    DevDivider()
                    DevActionRow(
                        title = "Uji Notifikasi Jumat Berkah",
                        subtitle = "Kirim notifikasi uji Al-Kahfi",
                        icon = Icons.Default.NotificationsActive,
                        onClick = { triggerTestNotification("Jumat Berkah", "Jangan lupa membaca Surah Al-Kahfi dan memperbanyak shalawat.") }
                    )
                    DevDivider()
                    DevActionRow(
                        title = "Uji Notifikasi Sahur & Berbuka",
                        subtitle = "Kirim notifikasi uji puasa",
                        icon = Icons.Default.NotificationsActive,
                        onClick = { triggerTestNotification("Sahur", "Waktunya bersiap untuk sahur.") }
                    )
                    DevDivider()
                    DevActionRow(
                        title = "Pantau Logcat Nurra",
                        subtitle = "Lihat logcat dan aktivitas internal aplikasi secara real-time",
                        icon = Icons.Default.BugReport,
                        onClick = onNavigateToLogMonitor
                    )
                }
            }

            // C. Kalender dan Pengingat Islam
            item {
                DevSectionHeader("C. Kalender & Pengingat Islam")
                val today = LocalDate.now()
                val hijriStr = HijriCalendarUtils.toHijriDateString(today)
                val event = HijriCalendarUtils.getIslamicEventForDate(today)

                DevCardGroup {
                    DevInfoRow(label = "Tanggal Masehi Hari Ini", value = HijriCalendarUtils.toMasehiDateString(today))
                    DevDivider()
                    DevInfoRow(label = "Tanggal Hijriah", value = hijriStr)
                    DevDivider()
                    DevInfoRow(label = "Peringatan Hari Ini", value = event ?: "Tidak ada hari besar pada tanggal ini")
                }
            }

            // D. Data dan Layanan
            item {
                DevSectionHeader("D. Status API & Data")
                DevCardGroup {
                    DevInfoRow(label = "Sumber Jadwal Salat", value = "API Kemenag / MyQuran v3")
                    DevDivider()
                    DevInfoRow(label = "Sumber Data Al-Qur'an", value = "MyQuran v3 API + Room DB")
                    DevDivider()
                    DevInfoRow(label = "Status Koneksi API", value = if (isNetworkConnected) "Online / Normal" else "Offline")
                    DevDivider()
                    DevActionRow(
                        title = "Periksa Ulang Koneksi API",
                        subtitle = "Segarkan status koneksi dan endpoint",
                        icon = Icons.Default.Refresh,
                        onClick = { refreshApiStatus() }
                    )
                }
            }

            // E. Pemeliharaan Aplikasi
            item {
                DevSectionHeader("E. Pemeliharaan Aplikasi")
                DevCardGroup {
                    DevActionRow(
                        title = "Pemeliharaan & Bersihkan Cache",
                        subtitle = "Hapus cache sementara dan segarkan alarm",
                        icon = Icons.Default.DeleteSweep,
                        onClick = { showMaintenanceDialog = true }
                    )
                }
            }

            // F. Log dan Laporan
            item {
                DevSectionHeader("F. Laporan Diagnostik")
                DevCardGroup {
                    DevActionRow(
                        title = "Salin Laporan Diagnostik",
                        subtitle = "Salin ringkasan sistem untuk pelaporan bug",
                        icon = Icons.Default.ContentCopy,
                        onClick = { copyDiagnosticReport() }
                    )
                }
            }

            // Nonaktifkan Opsi Developer
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showDeactivateDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Nonaktifkan Opsi Developer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text("Nonaktifkan Opsi Developer?", fontWeight = FontWeight.Bold) },
            text = { Text("Menu Opsi Developer akan disembunyikan dari halaman Setelan. Anda dapat mengaktifkannya kembali kapan saja melalui halaman Tentang Nurra.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeactivateDialog = false
                        settingsViewModel.toggleDeveloperOptions(false)
                        SnackbarManager.showMessage("Opsi Developer dinonaktifkan.")
                        onBackClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Nonaktifkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showMaintenanceDialog) {
        AlertDialog(
            onDismissRequest = { if (!isClearingCache) showMaintenanceDialog = false },
            title = { Text("Jalankan Pemeliharaan?", fontWeight = FontWeight.Bold) },
            text = { Text("Proses ini akan membersihkan cache sementara dan menyegarkan sistem internal Nurra.") },
            confirmButton = {
                Button(
                    onClick = {
                        if (isClearingCache) return@Button
                        coroutineScope.launch {
                            isClearingCache = true
                            val success = withContext(Dispatchers.IO) {
                                try {
                                    OfflineStorageManager(context).clearTemporaryCacheOnly()
                                } catch (_: Exception) {
                                    false
                                }
                            }
                            if (success) {
                                SnackbarManager.showMessage("Pemeliharaan & pembersihan cache berhasil dijalankan.")
                            } else {
                                SnackbarManager.showMessage("Gagal menjalankan pemeliharaan.")
                            }
                            isClearingCache = false
                            showMaintenanceDialog = false
                        }
                    },
                    enabled = !isClearingCache
                ) {
                    if (isClearingCache) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Jalankan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isClearingCache) showMaintenanceDialog = false },
                    enabled = !isClearingCache
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun DevSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.1.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun DevCardGroup(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            content = content
        )
    }
}

@Composable
private fun DevDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        thickness = 0.8.dp
    )
}

@Composable
private fun DevInfoRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DevActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

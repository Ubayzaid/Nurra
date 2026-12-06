package com.nurra.islamic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nurra.islamic.ui.components.PixelPreferenceDivider
import com.nurra.islamic.ui.components.PixelPreferenceGroup
import com.nurra.islamic.ui.components.PixelSectionHeader
import com.nurra.islamic.ui.components.PixelSwitchPreference
import com.nurra.islamic.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()

    // Android 13+ Notification Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleAdhanNotification(true)
            Toast.makeText(context, "Izin notifikasi diberikan", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Izin notifikasi ditolak", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestNotificationPermission(onGranted: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onGranted()
            }
        } else {
            onGranted()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Notifikasi & Pengingat",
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
            // Section 1: Pengingat Salat Utama & Per Waktu Salat
            item {
                PixelSectionHeader("Pengingat Waktu Salat")

                PixelPreferenceGroup {
                    // Switch Utama Pengingat Adzan
                    PixelSwitchPreference(
                        title = "Pengingat Salat Utama",
                        subtitle = "Tampilkan pengingat adzan otomatis sesuai jadwal Kemenag RI",
                        icon = Icons.Default.Mosque,
                        checked = settings.isAdhanNotificationEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                requestNotificationPermission {
                                    viewModel.toggleAdhanNotification(true)
                                }
                            } else {
                                viewModel.toggleAdhanNotification(false)
                            }
                        }
                    )

                    PixelPreferenceDivider()

                    // Per-Prayer Switches
                    val prayers = listOf(
                        Pair("Subuh", settings.isSubuhNotifEnabled),
                        Pair("Dzuhur", settings.isDzuhurNotifEnabled),
                        Pair("Ashar", settings.isAsharNotifEnabled),
                        Pair("Maghrib", settings.isMaghribNotifEnabled),
                        Pair("Isya", settings.isIsyaNotifEnabled)
                    )

                    prayers.forEachIndexed { index, (name, isEnabled) ->
                        PixelSwitchPreference(
                            title = "Salat $name",
                            checked = isEnabled && settings.isAdhanNotificationEnabled,
                            enabled = settings.isAdhanNotificationEnabled,
                            onCheckedChange = { enabled ->
                                if (settings.isAdhanNotificationEnabled) {
                                    viewModel.togglePrayerNotif(name, enabled)
                                }
                            }
                        )

                        if (index < prayers.lastIndex) {
                            PixelPreferenceDivider()
                        }
                    }
                }
            }

            // Section 2: Pengingat Sebelum Salat (Pre-Prayer Reminder)
            item {
                PixelSectionHeader("Pengingat Awal Sebelum Salat")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Ingatkan Sebelum Salat",
                        subtitle = "Beri peringatan beberapa menit sebelum waktu adzan tiba",
                        icon = Icons.Default.Schedule,
                        checked = settings.isPrePrayerReminderEnabled,
                        onCheckedChange = { viewModel.togglePrePrayerReminder(it) }
                    )

                    if (settings.isPrePrayerReminderEnabled) {
                        PixelPreferenceDivider()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Pilih Waktu Peringatan Awal",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            val minuteOptions = listOf(5, 10, 15, 30)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(minuteOptions) { minutes ->
                                    val isSelected = settings.prePrayerMinutes == minutes
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.updatePrePrayerMinutes(minutes) },
                                        label = {
                                            Text(
                                                text = "$minutes Menit",
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            labelColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Suara & Getaran
            item {
                PixelSectionHeader("Suara & Getaran Haptik")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Suara Notifikasi",
                        subtitle = "Bunyikan nada saat adzan atau pengingat shalat tiba",
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        checked = settings.isNotificationSoundEnabled,
                        onCheckedChange = { viewModel.toggleNotificationSound(it) }
                    )

                    PixelPreferenceDivider()

                    PixelSwitchPreference(
                        title = "Getaran Haptik",
                        subtitle = "Getarkan HP saat adzan dan ketukan tasbih digital",
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        checked = settings.isTasbihVibrationEnabled,
                        onCheckedChange = { viewModel.toggleTasbihVibration(it) }
                    )
                }
            }
        }
    }
}

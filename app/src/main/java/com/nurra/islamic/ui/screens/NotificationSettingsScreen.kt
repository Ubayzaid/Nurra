package com.nurra.islamic.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WbTwilight
import java.util.Locale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.nurra.islamic.model.AVAILABLE_ADHAN_SOUNDS
import com.nurra.islamic.model.AdhanSoundOption
import com.nurra.islamic.ui.components.PixelPreferenceDivider
import com.nurra.islamic.ui.components.PixelPreferenceGroup
import com.nurra.islamic.ui.components.PixelPreferenceItem
import com.nurra.islamic.ui.components.PixelSectionHeader
import com.nurra.islamic.ui.components.PixelSwitchPreference
import com.nurra.islamic.util.SnackbarManager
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
    var showAdhanSoundBottomSheet by remember { mutableStateOf(false) }

    val activeSoundOption = AVAILABLE_ADHAN_SOUNDS.find { it.id.equals(settings.notificationSoundType, ignoreCase = true) }
        ?: AVAILABLE_ADHAN_SOUNDS.first()

    // Android 13+ Notification Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleAdhanNotification(true)
            SnackbarManager.showMessage("Pengingat jadwal salat diaktifkan.")
        } else {
            SnackbarManager.showMessage("Izin notifikasi diperlukan untuk mengaktifkan pengingat.")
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
                                    SnackbarManager.showMessage("Pengingat jadwal salat diaktifkan.")
                                }
                            } else {
                                viewModel.toggleAdhanNotification(false)
                                SnackbarManager.showMessage("Pengingat jadwal salat dinonaktifkan.")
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
                                    SnackbarManager.showMessage("Pengingat $name ${if (enabled) "diaktifkan" else "dinonaktifkan"}.")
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
                        onCheckedChange = {
                            viewModel.togglePrePrayerReminder(it)
                            SnackbarManager.showMessage("Pengingat sebelum salat ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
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
                                        onClick = {
                                            viewModel.updatePrePrayerMinutes(minutes)
                                            SnackbarManager.showMessage("Pengingat jadwal salat berhasil diperbarui.")
                                        },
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

            // Section 3: Suara Adzan, Nada & Getaran
            item {
                PixelSectionHeader("Suara Adzan & Getaran")

                PixelPreferenceGroup {
                    // Pilihan Suara Adzan Muadzin (Triggers ModalBottomSheet)
                    PixelPreferenceItem(
                        title = "Suara Adzan Muadzin",
                        subtitle = activeSoundOption.name,
                        icon = Icons.Default.MusicNote,
                        onClick = { showAdhanSoundBottomSheet = true }
                    )

                    PixelPreferenceDivider()

                    PixelSwitchPreference(
                        title = "Suara Notifikasi",
                        subtitle = "Bunyikan nada saat adzan atau pengingat shalat tiba",
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        checked = settings.isNotificationSoundEnabled,
                        onCheckedChange = {
                            viewModel.toggleNotificationSound(it)
                            SnackbarManager.showMessage("Suara notifikasi ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )

                    PixelPreferenceDivider()

                    PixelSwitchPreference(
                        title = "Getaran Haptik",
                        subtitle = "Getarkan HP saat adzan dan ketukan tasbih digital",
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        checked = settings.isTasbihVibrationEnabled,
                        onCheckedChange = {
                            viewModel.toggleTasbihVibration(it)
                            SnackbarManager.showMessage("Getaran haptik ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )
                }
            }

            // Section 2: Hari Besar Islam
            item {
                PixelSectionHeader("Hari Besar Islam")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Pengingat Hari Besar Islam",
                        subtitle = "Tahun Baru Islam, Asyura, Maulid Nabi, Isra Mikraj, Nisfu Sya'ban, Ramadan, Nuzulul Qur'an, Idul Fitri, Arafah, Idul Adha, Tasyrik",
                        icon = Icons.Default.DateRange,
                        checked = settings.isIslamicHolidayReminderEnabled,
                        onCheckedChange = {
                            viewModel.toggleIslamicHolidayReminder(it)
                            SnackbarManager.showMessage("Pengingat Hari Besar Islam ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )

                    if (settings.isIslamicHolidayReminderEnabled) {
                        PixelPreferenceDivider()
                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", settings.islamicHolidayReminderHour, settings.islamicHolidayReminderMinute)
                        PixelPreferenceItem(
                            title = "Waktu Notifikasi Hari Besar",
                            subtitle = "Jam pengingat dikirim pada hari tersebut",
                            trailingText = timeStr,
                            onClick = {
                                android.app.TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        viewModel.updateIslamicHolidayReminderTime(h, m)
                                        SnackbarManager.showMessage("Waktu pengingat Hari Besar berhasil disimpan.")
                                    },
                                    settings.islamicHolidayReminderHour,
                                    settings.islamicHolidayReminderMinute,
                                    true
                                ).show()
                            }
                        )
                    }
                }
            }

            // Section 3: Puasa Sunnah
            item {
                PixelSectionHeader("Puasa Sunnah")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Pengingat Puasa Senin",
                        subtitle = "Ingatkan malam sebelum hari Senin",
                        icon = Icons.Default.NightsStay,
                        checked = settings.isMondayFastReminderEnabled,
                        onCheckedChange = {
                            viewModel.toggleMondayFastReminder(it)
                            SnackbarManager.showMessage("Pengingat Puasa Senin ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )

                    PixelPreferenceDivider()

                    PixelSwitchPreference(
                        title = "Pengingat Puasa Kamis",
                        subtitle = "Ingatkan malam sebelum hari Kamis",
                        icon = Icons.Default.NightsStay,
                        checked = settings.isThursdayFastReminderEnabled,
                        onCheckedChange = {
                            viewModel.toggleThursdayFastReminder(it)
                            SnackbarManager.showMessage("Pengingat Puasa Kamis ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )

                    if (settings.isMondayFastReminderEnabled || settings.isThursdayFastReminderEnabled) {
                        PixelPreferenceDivider()
                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", settings.fastingReminderHour, settings.fastingReminderMinute)
                        PixelPreferenceItem(
                            title = "Waktu Pengingat Malam Sebelum",
                            subtitle = "Jam notifikasi persiapan puasa sunnah",
                            trailingText = timeStr,
                            onClick = {
                                android.app.TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        viewModel.updateFastingReminderTime(h, m)
                                        SnackbarManager.showMessage("Waktu pengingat puasa sunnah berhasil disimpan.")
                                    },
                                    settings.fastingReminderHour,
                                    settings.fastingReminderMinute,
                                    true
                                ).show()
                            }
                        )
                    }
                }
            }

            // Section 4: Jumat Berkah
            item {
                PixelSectionHeader("Jumat Berkah")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Jumat Berkah (Al-Kahfi & Shalawat)",
                        subtitle = "Ingatkan membaca Surah Al-Kahfi dan shalawat setiap hari Jumat",
                        icon = Icons.Default.Star,
                        checked = settings.isFridayBlessingReminderEnabled,
                        onCheckedChange = {
                            viewModel.toggleFridayBlessingReminder(it)
                            SnackbarManager.showMessage("Pengingat Jumat Berkah ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )

                    if (settings.isFridayBlessingReminderEnabled) {
                        PixelPreferenceDivider()
                        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", settings.fridayReminderHour, settings.fridayReminderMinute)
                        PixelPreferenceItem(
                            title = "Waktu Pengingat Jumat",
                            subtitle = "Jam pengingat Jumat Berkah",
                            trailingText = timeStr,
                            onClick = {
                                android.app.TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        viewModel.updateFridayReminderTime(h, m)
                                        SnackbarManager.showMessage("Waktu pengingat Jumat Berkah berhasil disimpan.")
                                    },
                                    settings.fridayReminderHour,
                                    settings.fridayReminderMinute,
                                    true
                                ).show()
                            }
                        )
                    }
                }
            }

            // Section 5: Pengingat Puasa (Sahur & Berbuka)
            item {
                PixelSectionHeader("Pengingat Puasa")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Pengingat Sahur",
                        subtitle = "Ingatkan sahur menjelang waktu Imsak atau Subuh",
                        icon = Icons.Default.Restaurant,
                        checked = settings.isSahurReminderEnabled,
                        onCheckedChange = {
                            viewModel.toggleSahurReminder(it)
                            SnackbarManager.showMessage("Pengingat Sahur ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )

                    if (settings.isSahurReminderEnabled) {
                        PixelPreferenceDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Waktu Sebelum Imsak/Subuh",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val sahurOptions = listOf(15, 30, 45, 60)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(sahurOptions) { mins ->
                                    val isSelected = settings.sahurMinutesBefore == mins
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            viewModel.updateSahurMinutesBefore(mins)
                                            SnackbarManager.showMessage("Pengaturan sahur berhasil diperbarui.")
                                        },
                                        label = { Text("$mins Menit") },
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    PixelPreferenceDivider()

                    PixelSwitchPreference(
                        title = "Pengingat Berbuka Puasa",
                        subtitle = "Ingatkan tepat saat waktu Maghrib tiba",
                        icon = Icons.Default.WbTwilight,
                        checked = settings.isIftarReminderEnabled,
                        onCheckedChange = {
                            viewModel.toggleIftarReminder(it)
                            SnackbarManager.showMessage("Pengingat Berbuka Puasa ${if (it) "diaktifkan" else "dinonaktifkan"}.")
                        }
                    )
                }
            }
        }
    }

    // Modal Bottom Sheet for Adhan Sound / Muadzin Selection
    if (showAdhanSoundBottomSheet) {
        AdhanSoundSelectionBottomSheet(
            currentSoundId = settings.notificationSoundType,
            onSelectOption = { option ->
                viewModel.updateNotificationSoundType(option.id)
                showAdhanSoundBottomSheet = false
            },
            onDismissRequest = { showAdhanSoundBottomSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdhanSoundSelectionBottomSheet(
    currentSoundId: String,
    onSelectOption: (AdhanSoundOption) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var playingOptionId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    fun togglePreviewSound(option: AdhanSoundOption) {
        if (playingOptionId == option.id) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            playingOptionId = null
            Toast.makeText(context, "Preview adzan dihentikan", Toast.LENGTH_SHORT).show()
        } else {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null

            try {
                val player = if (option.rawResId != null) {
                    MediaPlayer.create(context, option.rawResId)
                } else {
                    val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    MediaPlayer.create(context, defaultUri)
                }

                if (player != null) {
                    mediaPlayer = player
                    playingOptionId = option.id
                    player.setOnCompletionListener {
                        playingOptionId = null
                    }
                    player.start()
                    Toast.makeText(context, "Memutar preview ${option.name}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal memuat audio ${option.name}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memutar preview adzan: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            onDismissRequest()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Pilih Suara Adzan",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Pilih suara adzan resmi yang akan dikumandangkan saat waktu salat tiba",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            AVAILABLE_ADHAN_SOUNDS.forEach { option ->
                val isSelected = currentSoundId.equals(option.id, ignoreCase = true)
                val isPlaying = playingOptionId == option.id

                Surface(
                    onClick = {
                        mediaPlayer?.stop()
                        mediaPlayer?.release()
                        mediaPlayer = null
                        onSelectOption(option)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.primary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { togglePreviewSound(option) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isPlaying) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (isPlaying) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Preview Adzan",
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

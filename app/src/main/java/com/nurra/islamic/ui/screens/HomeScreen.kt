package com.nurra.islamic.ui.screens

import androidx.activity.compose.BackHandler
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nurra.islamic.notification.NotificationScheduler
import com.nurra.islamic.util.SnackbarManager
import kotlinx.coroutines.launch
import com.nurra.islamic.ui.components.DateStepperBar
import com.nurra.islamic.ui.components.HadithCard
import com.nurra.islamic.ui.components.PrayerScheduleTable
import com.nurra.islamic.ui.components.RamadanCountdownCard
import com.nurra.islamic.ui.components.SkyHeroSection
import com.nurra.islamic.viewmodel.HomeViewModel
import com.nurra.islamic.viewmodel.LocationViewModel
import com.nurra.islamic.viewmodel.SettingsViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    locationViewModel: LocationViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateToQuran: () -> Unit,
    onNavigateToSurahDetail: (Int) -> Unit,
    onNavigateToPrayer: () -> Unit,
    onNavigateToGoa: () -> Unit,
    onNavigateToTasbih: () -> Unit,
    onNavigateToQibla: () -> Unit,
    onNavigateToImsakiyah: () -> Unit,
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToHadithDetail: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val homeLazyListState = rememberLazyListState()

    val prayerSchedule by viewModel.prayerScheduleState.collectAsState()
    val liveCountdown by viewModel.liveCountdownState.collectAsState()
    val activeLocation by locationViewModel.activeLocation.collectAsState()
    val locationState by locationViewModel.uiState.collectAsState()
    val settings by settingsViewModel.settings.collectAsState()
    val dateOffset by viewModel.selectedDateOffsetState.collectAsState()
    val isRefreshing by viewModel.isRefreshingState.collectAsState()

    val currentHadith by viewModel.currentHadithState.collectAsState()
    val isHadithLoading by viewModel.isHadithLoadingState.collectAsState()
    val hadithError by viewModel.hadithErrorState.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    var backPressCount by remember { mutableStateOf(0) }
    BackHandler {
        when (backPressCount) {
            0 -> {
                backPressCount = 1
                SnackbarManager.showMessage("Tekan kembali 2 kali lagi untuk keluar")
                coroutineScope.launch {
                    kotlinx.coroutines.delay(3000L)
                    backPressCount = 0
                }
            }
            1 -> {
                backPressCount = 2
                SnackbarManager.showMessage("Tekan kembali 1 kali lagi untuk keluar")
                coroutineScope.launch {
                    kotlinx.coroutines.delay(3000L)
                    backPressCount = 0
                }
            }
            else -> {
                (context as? android.app.Activity)?.finish()
            }
        }
    }

    val notificationScheduler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            SnackbarManager.showMessage("Izin notifikasi diperlukan.")
        }
    }

    // Schedule alarms using isolated notification config on Dispatchers.IO
    LaunchedEffect(
        prayerSchedule,
        settings.isAdhanNotificationEnabled,
        settings.isSubuhNotifEnabled,
        settings.isDzuhurNotifEnabled,
        settings.isAsharNotifEnabled,
        settings.isMaghribNotifEnabled,
        settings.isIsyaNotifEnabled,
        settings.isPrePrayerReminderEnabled,
        settings.prePrayerMinutes,
        settings.notificationSoundType,
        settings.isIslamicHolidayReminderEnabled,
        settings.islamicHolidayReminderHour,
        settings.islamicHolidayReminderMinute,
        settings.isMondayFastReminderEnabled,
        settings.isThursdayFastReminderEnabled,
        settings.fastingReminderHour,
        settings.fastingReminderMinute,
        settings.isFridayBlessingReminderEnabled,
        settings.fridayReminderHour,
        settings.fridayReminderMinute,
        settings.isSahurReminderEnabled,
        settings.sahurMinutesBefore,
        settings.isIftarReminderEnabled
    ) {
        prayerSchedule?.let { schedule ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                NotificationScheduler(context).scheduleAllReminders(schedule, settings)
            }
        }
    }

    // Real-time calculation of active/next, completed, and DataStore-synced notification status
    val nowMs = System.currentTimeMillis()
    val isToday = dateOffset == 0

    val realTimePrayerList = prayerSchedule?.prayerList?.map { item ->
        val isNext = isToday && item.name.equals(liveCountdown.nextPrayerName, ignoreCase = true)

        val timeParts = item.time.replace(" WIB", "").replace(" WITA", "").replace(" WIT", "").trim().split(":")
        val isCompleted = if (isToday && timeParts.size == 2) {
            val hour = timeParts[0].toIntOrNull() ?: 0
            val minute = timeParts[1].toIntOrNull() ?: 0
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            nowMs >= cal.timeInMillis
        } else if (dateOffset < 0) {
            true
        } else {
            false
        }

        // Sync bell notification state with DataStore Preferences in Settings
        val isNotifEnabledInSettings = when (item.name.lowercase()) {
            "subuh" -> settings.isSubuhNotifEnabled
            "dzuhur", "zuhur" -> settings.isDzuhurNotifEnabled
            "ashar", "asar" -> settings.isAsharNotifEnabled
            "maghrib", "magrib" -> settings.isMaghribNotifEnabled
            "isya" -> settings.isIsyaNotifEnabled
            else -> false
        } && settings.isAdhanNotificationEnabled

        item.copy(
            isNext = isNext,
            isCompleted = isCompleted,
            notificationEnabled = isNotifEnabledInSettings
        )
    } ?: emptyList()

    val currentSchedule = prayerSchedule?.copy(
        location = com.nurra.islamic.model.LocationInfo(
            cityName = activeLocation.cityName,
            countryName = activeLocation.countryName,
            latitude = activeLocation.latitude,
            longitude = activeLocation.longitude
        ),
        prayerList = realTimePrayerList
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.refreshAllData() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = homeLazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // 1. Dynamic Sky Hero Canvas with Live Ticker Countdown (Hours : Minutes : Seconds)
                item {
                    SkyHeroSection(
                        prayerSchedule = currentSchedule,
                        liveCountdown = liveCountdown,
                        isAnimationDisabled = settings.isAnimationDisabled,
                        onLocationClick = { locationViewModel.setSheetVisible(true) },
                        onStatisticsClick = onNavigateToStatistics,
                        onQiblaClick = onNavigateToQibla,
                        onSettingsClick = onNavigateToSettings
                    )
                }

                // 2. Date Stepper Navigation Bar (Kartu Tanggal & Refresh Jadwal Salat)
                item {
                    DateStepperBar(
                        dateMasehi = currentSchedule?.dateMasehi ?: "Rabu, 26 Februari 2025",
                        dateHijriah = currentSchedule?.dateHijriah ?: "27 Sya'ban 1446 H",
                        onPreviousDay = { viewModel.changeDateOffset(-1) },
                        onNextDay = { viewModel.changeDateOffset(1) },
                        onTodayReset = { viewModel.resetDateToToday() },
                        onRefreshSchedule = {
                            viewModel.resetDateToToday()
                            viewModel.refreshAllData()
                        }
                    )
                }

                // 3. Real-Time Prayer Times Schedule Table (Kartu Jadwal Salat)
                currentSchedule?.let { s ->
                    item {
                        PrayerScheduleTable(
                            prayerList = s.prayerList,
                            onNotificationToggle = { prayerType ->
                                val prayerItem = s.prayerList.find { it.type == prayerType }
                                if (prayerItem != null) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED

                                        if (!hasPermission) {
                                            notificationScheduler.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }

                                    val newTargetState = !prayerItem.notificationEnabled
                                    settingsViewModel.togglePrayerNotif(prayerItem.name, newTargetState)
                                    SnackbarManager.showMessage("Pengingat adzan ${prayerItem.name} ${if (newTargetState) "diaktifkan" else "dinonaktifkan"}.")
                                }
                            }
                        )
                    }
                }

                // 4. Ramadan Countdown Section Card (Kartu Imsakiyah / Menuju Ramadan - PLACED BELOW PRAYER SCHEDULE TABLE!)
                item {
                    RamadanCountdownCard(
                        onNavigateToImsakiyah = onNavigateToImsakiyah
                    )
                }

                // 5. Hadits Hari Ini (with Reload Button & Read More Navigation)
                item {
                    HadithCard(
                        hadith = currentHadith,
                        isLoading = isHadithLoading,
                        errorMessage = hadithError,
                        onRefreshClick = { viewModel.refreshRandomHadith() },
                        onReadMoreClick = { hadithId -> onNavigateToHadithDetail(hadithId) }
                    )
                }
            }
        }
    }

    // Modal Bottom Sheet for Location Picker
    if (locationState.isSheetVisible) {
        com.nurra.islamic.ui.components.LocationPickerBottomSheet(
            activeLocation = activeLocation,
            searchQuery = locationState.searchQuery,
            searchResults = locationState.searchResults,
            isSearching = locationState.isSearching,
            isGpsDetecting = locationState.isGpsDetecting,
            errorMessage = locationState.errorMessage,
            onSearchQueryChange = { locationViewModel.onSearchQueryChanged(it) },
            onSelectLocation = { location -> locationViewModel.selectLocation(location) },
            onDetectGpsLocation = { locationViewModel.detectGpsLocation() },
            onDismissRequest = { locationViewModel.setSheetVisible(false) }
        )
    }
}

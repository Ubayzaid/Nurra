package com.nurra.islamic.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nurra.islamic.repository.AppThemeColor
import com.nurra.islamic.repository.AppThemeMode
import com.nurra.islamic.ui.components.PixelPreferenceDivider
import com.nurra.islamic.ui.components.PixelPreferenceGroup
import com.nurra.islamic.ui.components.PixelPreferenceItem
import com.nurra.islamic.ui.components.PixelSectionHeader
import com.nurra.islamic.ui.components.PixelSwitchPreference
import com.nurra.islamic.ui.theme.ArabicTextStyle
import com.nurra.islamic.viewmodel.SettingsViewModel

@Composable
fun M3IconSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        thumbContent = {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Aktif",
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Nonaktif",
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    var showThemeBottomSheet by remember { mutableStateOf(false) }

    val isLightMode = settings.themeMode == AppThemeMode.LIGHT || settings.themeMode == AppThemeMode.DYNAMIC_LIGHT

    val activeThemeLabel = when (settings.themeMode) {
        AppThemeMode.SYSTEM -> "System Default (Sesuai HP)"
        AppThemeMode.LIGHT -> "Mode Terang (Light)"
        AppThemeMode.DARK -> "Mode Gelap (Dark)"
        AppThemeMode.DYNAMIC_LIGHT -> "Dynamic Light"
        AppThemeMode.DYNAMIC_DARK -> "Dynamic Dark"
        AppThemeMode.AMOLED -> "AMOLED Black (#000000)"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Tampilan",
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
            // Section 1: Warna & Efek Visual
            item {
                PixelSectionHeader("Warna & Efek Visual")

                PixelPreferenceGroup {
                    PixelSwitchPreference(
                        title = "Warna Dinamis (Dynamic Color)",
                        subtitle = "Gunakan palet warna wallpaper Android 12+ HP secara otomatis",
                        icon = Icons.Default.Palette,
                        checked = settings.isDynamicColorEnabled,
                        onCheckedChange = { viewModel.toggleDynamicColor(it) }
                    )

                    // Pilihan Warna Tema ketika Dynamic Color OFF
                    AnimatedVisibility(
                        visible = !settings.isDynamicColorEnabled,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Pilihan Palet Warna Khas Nurra",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(AppThemeColor.entries.toTypedArray()) { colorOption ->
                                    val isSelected = settings.appThemeColor == colorOption
                                    Surface(
                                        onClick = { viewModel.updateAppThemeColor(colorOption) },
                                        shape = CircleShape,
                                        color = colorOption.primaryColor,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .border(
                                                width = if (isSelected) 3.dp else 0.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.Transparent,
                                                shape = CircleShape
                                            )
                                    ) {
                                        if (isSelected) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = colorOption.displayName,
                                                    tint = androidx.compose.ui.graphics.Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PixelPreferenceDivider()

                    PixelSwitchPreference(
                        title = "AMOLED Black (#000000)",
                        subtitle = if (isLightMode) "AMOLED Black hanya berlaku saat Mode Gelap aktif" else "Latar belakang hitam murni (#000000) untuk hemat baterai layar AMOLED",
                        icon = Icons.Default.Smartphone,
                        checked = settings.isAmoledBlackEnabled && !isLightMode,
                        enabled = !isLightMode,
                        onCheckedChange = { viewModel.toggleAmoledBlack(it) }
                    )
                }
            }

            // Section 2: Mode Tema Aplikasi
            item {
                PixelSectionHeader("Sistem Tema")

                PixelPreferenceGroup {
                    PixelPreferenceItem(
                        title = "Mode Tema Aplikasi",
                        subtitle = activeThemeLabel,
                        icon = Icons.Default.Smartphone,
                        onClick = { showThemeBottomSheet = true }
                    )
                }
            }

            // Section 3: Tipografi Al-Qur'an
            item {
                PixelSectionHeader("Tipografi Al-Qur'an")

                PixelPreferenceGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TextFormat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Ukuran Teks Al-Qur'an",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = ArabicTextStyle.copy(
                                fontSize = settings.quranFontSizeSp.sp,
                                lineHeight = (settings.quranFontSizeSp * 1.8f).sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sedang (20sp)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${settings.quranFontSizeSp.toInt()} sp",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Besar (36sp)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Slider(
                            value = settings.quranFontSizeSp,
                            onValueChange = { viewModel.updateQuranFontSize(it) },
                            valueRange = 20f..36f,
                            steps = 7,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for Theme Selection with Radio Buttons inside
    if (showThemeBottomSheet) {
        ThemeSelectionBottomSheet(
            currentMode = settings.themeMode,
            onSelectMode = { mode ->
                viewModel.updateThemeMode(mode)
                showThemeBottomSheet = false
            },
            onDismissRequest = { showThemeBottomSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSelectionBottomSheet(
    currentMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Pilih Mode Tema Aplikasi",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Pilih tampilan yang paling nyaman untuk matamu saat membaca Nurra",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            val modes = listOf(
                Triple(AppThemeMode.SYSTEM, "System Default", "Mengikuti mode terang/gelap sistem HP secara otomatis"),
                Triple(AppThemeMode.LIGHT, "Mode Terang (Light)", "Tampilan terang, segar, dan bersih"),
                Triple(AppThemeMode.DARK, "Mode Gelap (Dark)", "Tampilan gelap nyaman untuk malam hari")
            )

            modes.forEach { (mode, title, desc) ->
                val isSelected = currentMode == mode
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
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
                            onClick = { onSelectMode(mode) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

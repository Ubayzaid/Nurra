package com.nurra.islamic.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nurra.islamic.audio.MurottalPlayerManager
import com.nurra.islamic.model.Surah
import com.nurra.islamic.ui.components.AyahItemCard
import com.nurra.islamic.ui.theme.ArabicHeaderTextStyle
import com.nurra.islamic.viewmodel.QuranViewModel
import com.nurra.islamic.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay

data class QariOption(
    val id: String,
    val name: String,
    val description: String,
    val baseUrl: String
)

val AVAILABLE_QARIS = listOf(
    QariOption(
        id = "misyari",
        name = "Misyari Rasyid Al-Afasi",
        description = "Lantunan merdu dan penuh tajwid dari Sheikh Misyari Al-Afasi",
        baseUrl = "https://server8.mp3quran.net/afs/"
    ),
    QariOption(
        id = "juhany",
        name = "Abdullah Al-Juhany",
        description = "Imam Masjidil Haram Makkah Sheikh Abdullah Al-Juhany",
        baseUrl = "https://server11.mp3quran.net/jhn/"
    ),
    QariOption(
        id = "sudais",
        name = "Abdul Rahman As-Sudais",
        description = "Imam Besar Masjidil Haram Sheikh Abdurrahman As-Sudais",
        baseUrl = "https://server11.mp3quran.net/sds/"
    ),
    QariOption(
        id = "ghamidi",
        name = "Saad Al-Ghamidi",
        description = "Lantunan adem dan indah Sheikh Saad Al-Ghamidi",
        baseUrl = "https://server7.mp3quran.net/s_gmd/"
    ),
    QariOption(
        id = "yasser",
        name = "Yasser Al-Dosari",
        description = "Imam Masjidil Haram Sheikh Yasser Al-Dosari",
        baseUrl = "https://server11.mp3quran.net/yasser/"
    )
)

private fun Int.toArabicNumerals(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { arabicDigits[it - '0'] }.joinToString("")
}

private fun sanitizeQuranicArabicText(rawText: String): String {
    return rawText
        .replace("ࣖ", "")
        .replace("ۙ", "")
        .replace("ۚ", "")
        .replace("ۗ", "")
        .replace("ۛ", "")
        .replace("ۜ", "")
        .replace("۠", "")
        .replace("ۡ", "")
        .replace("ۢ", "")
        .replace("[\\u08D0-\\u08FF]".toRegex(), "")
        .trim()
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahDetailScreen(
    surahId: Int,
    viewModel: QuranViewModel,
    settingsViewModel: SettingsViewModel? = null,
    quranFontSizeSp: Float = 24f,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val playerManager = remember(context) { MurottalPlayerManager.getInstance(context) }

    LaunchedEffect(surahId) {
        viewModel.selectSurah(surahId)
    }

    val surah by viewModel.currentSurahDetail.collectAsState()
    val ayahs by viewModel.currentAyahs.collectAsState()
    val settings by (settingsViewModel?.settings ?: remember { mutableStateOf(null) }).let {
        settingsViewModel?.settings?.collectAsState() ?: remember { mutableStateOf(com.nurra.islamic.repository.AppSettings()) }
    }

    val currentFontSizeSp = settings.quranFontSizeSp

    var isPureArabicMode by remember { mutableStateOf(false) }
    var showQariBottomSheet by remember { mutableStateOf(false) }
    var showFontSizeBottomSheet by remember { mutableStateOf(false) }

    val isPlayingAudio by playerManager.isPlaying.collectAsState()
    val currentPositionMs by playerManager.currentPositionMs.collectAsState()
    val totalDurationMs by playerManager.durationMs.collectAsState()
    val activeSurahId by playerManager.currentSurahId.collectAsState()
    val activeQari by playerManager.selectedQari.collectAsState()

    val selectedQari = AVAILABLE_QARIS.find { it.id == activeQari.id } ?: AVAILABLE_QARIS.first()
    val isThisSurahActive = activeSurahId == surahId

    fun toggleSurahAudio() {
        val currentSurah = surah ?: return
        playerManager.togglePlayPause(currentSurah.id, currentSurah.nameLatin)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = surah?.nameLatin ?: "Detail Surah",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${surah?.translationIndonesian ?: ""} • ${surah?.verseCount ?: 0} Ayat",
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
                    // 1. Mode Toggle Icon Button (Mode Per-Ayat vs Mode Mushaf)
                    IconButton(
                        onClick = {
                            isPureArabicMode = !isPureArabicMode
                            val statusMsg = if (isPureArabicMode) "Beralih ke Mode Mushaf (Teks Bersambung)" else "Beralih ke Mode Per-Ayat"
                            Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            imageVector = if (isPureArabicMode) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.FormatListNumbered,
                            contentDescription = if (isPureArabicMode) "Mode Mushaf" else "Mode Per-Ayat",
                            tint = if (isPureArabicMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // 2. Text Size Button (Aa)
                    IconButton(
                        onClick = { showFontSizeBottomSheet = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.TextFormat,
                            contentDescription = "Ukuran Teks Al-Qur'an",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // 3. Bookmark Surah Button
                    IconButton(
                        onClick = {
                            surah?.let { viewModel.toggleSurahBookmark(it.id) }
                        }
                    ) {
                        Icon(
                            imageVector = if (surah?.isBookmarked == true) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark Surah",
                            tint = if (surah?.isBookmarked == true) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            // INTEGRATED BOTTOM AUDIO PLAYER
            surah?.let { _ ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT SIDE: Integrated Qari Selection Pill Button ONLY
                        Surface(
                            onClick = { showQariBottomSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = selectedQari.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Pilih Qari",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // RIGHT SIDE: Duration Text + Play/Pause Button [▶]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isThisSurahActive && (totalDurationMs > 0 || isPlayingAudio)) {
                                Text(
                                    text = "${formatTime(currentPositionMs)} / ${formatTime(totalDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }

                            // Play / Pause Audio Button strictly on the RIGHT SIDE
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    .clickable { toggleSurahAudio() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isThisSurahActive && isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Putar Audio",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        var isRefreshing by remember { mutableStateOf(false) }

        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    delay(500)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                // Surah Header Bismillah Card with Stepper Arrows (< and >) at top left/right!
                item {
                    surah?.let { s ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                                MaterialTheme.colorScheme.surface
                                            )
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                // Top-Left Previous Surah Stepper Arrow (<)
                                IconButton(
                                    onClick = {
                                        if (s.id > 1) {
                                            viewModel.selectSurah(s.id - 1)
                                        }
                                    },
                                    enabled = s.id > 1,
                                    modifier = Modifier.align(Alignment.TopStart).size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                        contentDescription = "Surah Sebelumnya",
                                        tint = if (s.id > 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                // Top-Right Next Surah Stepper Arrow (>)
                                IconButton(
                                    onClick = {
                                        if (s.id < 114) {
                                            viewModel.selectSurah(s.id + 1)
                                        }
                                    },
                                    enabled = s.id < 114,
                                    modifier = Modifier.align(Alignment.TopEnd).size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                        contentDescription = "Surah Berikutnya",
                                        tint = if (s.id < 114) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                // Center Surah Info
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                ) {
                                    Text(
                                        text = s.nameArabic,
                                        style = ArabicHeaderTextStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${s.nameLatin} (${s.translationIndonesian})",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Surah Ke-${s.id} • ${s.verseCount} Ayat • ${s.revelationType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    // Bismillah Header (Except Surah 9 At-Tawbah)
                                    if (s.id != 9) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                            style = ArabicHeaderTextStyle.copy(fontSize = 26.sp, lineHeight = 48.sp),
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode Mushaf: Combined Continuous Arabic Text Block
                if (isPureArabicMode && ayahs.isNotEmpty()) {
                    item {
                        val goldColor = MaterialTheme.colorScheme.secondary

                        val combinedArabicText = buildAnnotatedString {
                            ayahs.forEach { ayah ->
                                append(sanitizeQuranicArabicText(ayah.arabicText))
                                append(" ")
                                withStyle(
                                    style = SpanStyle(
                                        color = goldColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (currentFontSizeSp * 0.9f).sp
                                    )
                                ) {
                                    append("﴿${ayah.verseNumber.toArabicNumerals()}﴾")
                                }
                                append(" ")
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 24.dp)
                            ) {
                                Text(
                                    text = combinedArabicText,
                                    style = ArabicHeaderTextStyle.copy(
                                        fontSize = (currentFontSizeSp * 1.25f).sp,
                                        lineHeight = (currentFontSizeSp * 2.3f).sp,
                                        textAlign = TextAlign.End,
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    // Mode Per-Ayat: Separate Cards for Verse-by-Verse Reading
                    items(
                        items = ayahs,
                        key = { it.id }
                    ) { ayah ->
                        AyahItemCard(
                            ayah = ayah,
                            fontSizeSp = currentFontSizeSp,
                            isPureArabicMode = false,
                            onShare = {
                                val sendIntent: Intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "${ayah.arabicText}\n\n\"${ayah.indonesianTranslation}\"\n\n(${surah?.nameLatin}: ${ayah.verseNumber}) via App Nurra")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Ayat"))
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for Qari Murottal Selection
    if (showQariBottomSheet) {
        QariSelectionBottomSheet(
            selectedQari = selectedQari,
            onSelectQari = { qari ->
                val audioQari = com.nurra.islamic.audio.AVAILABLE_QARIS.find { it.id == qari.id }
                    ?: com.nurra.islamic.audio.AVAILABLE_QARIS.first()
                playerManager.setQari(audioQari)
                showQariBottomSheet = false
                Toast.makeText(context, "Qari Murottal diubah ke ${qari.name}", Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = { showQariBottomSheet = false }
        )
    }

    // Modal Bottom Sheet for Font Size Selection
    if (showFontSizeBottomSheet) {
        FontSizeSelectionBottomSheet(
            currentSizeSp = currentFontSizeSp,
            onSizeChange = { newSize ->
                settingsViewModel?.updateQuranFontSize(newSize)
            },
            onDismissRequest = { showFontSizeBottomSheet = false }
        )
    }
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontSizeSelectionBottomSheet(
    currentSizeSp: Float,
    onSizeChange: (Float) -> Unit,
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
                text = "Ukuran Teks Al-Qur'an",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Atur besar-kecilnya tampilan tulisan Arab Al-Qur'an",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Bismillah Live Preview Box
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        style = ArabicHeaderTextStyle.copy(
                            fontSize = currentSizeSp.sp,
                            lineHeight = (currentSizeSp * 1.8f).sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Stepper Row (- / Slider / +)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val newSize = (currentSizeSp - 2f).coerceAtLeast(20f)
                        onSizeChange(newSize)
                    },
                    enabled = currentSizeSp > 20f
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Perkecil Teks",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "${currentSizeSp.toInt()} sp",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                IconButton(
                    onClick = {
                        val newSize = (currentSizeSp + 2f).coerceAtMost(36f)
                        onSizeChange(newSize)
                    },
                    enabled = currentSizeSp < 36f
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Perbesar Teks",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Slider(
                value = currentSizeSp,
                onValueChange = { onSizeChange(it) },
                valueRange = 20f..36f,
                steps = 7,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QariSelectionBottomSheet(
    selectedQari: QariOption,
    onSelectQari: (QariOption) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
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
                text = "Pilih Qari Murottal",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Pilih lantunan suara qari favorit Anda untuk pemutaran audio Al-Qur'an",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            AVAILABLE_QARIS.forEach { qari ->
                val isSelected = selectedQari.id == qari.id

                Surface(
                    onClick = { onSelectQari(qari) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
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
                            onClick = { onSelectQari(qari) }
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = qari.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = qari.description,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

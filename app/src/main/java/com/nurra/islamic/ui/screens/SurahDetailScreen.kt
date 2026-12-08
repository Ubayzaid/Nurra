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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.setValue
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
import com.nurra.islamic.model.Surah
import com.nurra.islamic.ui.components.AyahItemCard
import com.nurra.islamic.ui.theme.ArabicHeaderTextStyle
import com.nurra.islamic.viewmodel.QuranViewModel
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
        baseUrl = "https://cdn.equran.id/audio-full/Misyari-Rasyid-Al-Afasi/"
    ),
    QariOption(
        id = "juhany",
        name = "Abdullah Al-Juhany",
        description = "Imam Masjidil Haram Makkah Sheikh Abdullah Al-Juhany",
        baseUrl = "https://cdn.equran.id/audio-full/Abdullah-Al-Juhany/"
    ),
    QariOption(
        id = "sudais",
        name = "Abdul Rahman As-Sudais",
        description = "Imam Besar Masjidil Haram Sheikh Abdurrahman As-Sudais",
        baseUrl = "https://cdn.equran.id/audio-full/Abdurrahman-As-Sudais/"
    ),
    QariOption(
        id = "ghamidi",
        name = "Saad Al-Ghamidi",
        description = "Lantunan adem dan indah Sheikh Saad Al-Ghamidi",
        baseUrl = "https://cdn.equran.id/audio-full/Saad-Al-Ghamidi/"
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

private fun formatTime(millis: Int): String {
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
    quranFontSizeSp: Float = 24f,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LaunchedEffect(surahId) {
        viewModel.selectSurah(surahId)
    }

    val surah by viewModel.currentSurahDetail.collectAsState()
    val ayahs by viewModel.currentAyahs.collectAsState()

    var isPureArabicMode by remember { mutableStateOf(false) }
    var selectedQari by remember { mutableStateOf(AVAILABLE_QARIS.first()) }
    var showQariBottomSheet by remember { mutableStateOf(false) }

    var isPlayingAudio by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    var currentPositionMs by remember { mutableIntStateOf(0) }
    var totalDurationMs by remember { mutableIntStateOf(0) }

    DisposableEffect(surahId) {
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            isPlayingAudio = false
        }
    }

    // Progress update ticker
    LaunchedEffect(isPlayingAudio) {
        while (isPlayingAudio && mediaPlayer != null) {
            try {
                mediaPlayer?.let { player ->
                    if (player.isPlaying) {
                        currentPositionMs = player.currentPosition
                        totalDurationMs = player.duration.coerceAtLeast(1)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            delay(500)
        }
    }

    fun toggleSurahAudio() {
        val currentSurah = surah ?: return
        if (isPlayingAudio) {
            mediaPlayer?.pause()
            isPlayingAudio = false
            Toast.makeText(context, "Audio Murottal dijeda", Toast.LENGTH_SHORT).show()
        } else {
            try {
                if (mediaPlayer == null) {
                    val formattedNumber = "%03d".format(currentSurah.id)
                    val audioUrl = "${selectedQari.baseUrl}$formattedNumber.mp3"

                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(audioUrl)
                        setOnPreparedListener {
                            start()
                            isPlayingAudio = true
                            currentPositionMs = currentPosition
                            totalDurationMs = duration.coerceAtLeast(1)
                            Toast.makeText(context, "Memutar Murottal ${currentSurah.nameLatin} (${selectedQari.name})", Toast.LENGTH_SHORT).show()
                        }
                        setOnCompletionListener {
                            isPlayingAudio = false
                            currentPositionMs = totalDurationMs
                            Toast.makeText(context, "Audio Surah selesai", Toast.LENGTH_SHORT).show()
                        }
                        prepareAsync()
                    }
                } else {
                    mediaPlayer?.start()
                    isPlayingAudio = true
                    Toast.makeText(context, "Melanjutkan murottal", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memutar audio: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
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
                    // Mode Toggle Icon Button (Mode Per-Ayat vs Mode Mushaf)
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

                    // Bookmark Surah Button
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
            // INTEGRATED BOTTOM AUDIO PLAYER (Lifts above system gesture bar using navigationBarsPadding!)
            surah?.let { s ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding() // ZERO OVERLAP WITH ANDROID SYSTEM GESTURE BAR
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                        ),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
                    ) {
                        // 1. Seekbar Slider at Top with Time Indicators
                        if (totalDurationMs > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatTime(currentPositionMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = formatTime(totalDurationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Slider(
                                value = currentPositionMs.toFloat(),
                                onValueChange = { newPos ->
                                    currentPositionMs = newPos.toInt()
                                    mediaPlayer?.seekTo(newPos.toInt())
                                },
                                valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.fillMaxWidth().height(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // 2. Play/Pause & Surah Info Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Play / Pause Audio Button
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        .clickable { toggleSurahAudio() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Putar Audio",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.nameLatin,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Integrated Qari Selection Pill
                                    Surface(
                                        onClick = { showQariBottomSheet = true },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = selectedQari.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Pilih Qari",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp) // Generous padding so last verse is fully readable above player bar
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
                                            mediaPlayer?.stop()
                                            mediaPlayer?.release()
                                            mediaPlayer = null
                                            isPlayingAudio = false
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
                                            mediaPlayer?.stop()
                                            mediaPlayer?.release()
                                            mediaPlayer = null
                                            isPlayingAudio = false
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
                                        fontSize = (quranFontSizeSp * 0.9f).sp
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
                                        fontSize = (quranFontSizeSp * 1.25f).sp,
                                        lineHeight = (quranFontSizeSp * 2.3f).sp,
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
                    // Mode Per-Ayat: Separate Cards for Verse-by-Verse Reading (No Bookmark icon on toolbar!)
                    items(
                        items = ayahs,
                        key = { it.id }
                    ) { ayah ->
                        AyahItemCard(
                            ayah = ayah,
                            fontSizeSp = quranFontSizeSp,
                            isPureArabicMode = false,
                            onPlayAudio = {
                                Toast.makeText(context, "Memutar audio Ayat ${ayah.verseNumber}", Toast.LENGTH_SHORT).show()
                            },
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
                selectedQari = qari
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null
                isPlayingAudio = false
                showQariBottomSheet = false
                Toast.makeText(context, "Qari Murottal diubah ke ${qari.name}", Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = { showQariBottomSheet = false }
        )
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
        containerColor = MaterialTheme.colorScheme.surface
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
                fontWeight = FontWeight.Bold,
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
                            onClick = { onSelectQari(qari) }
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = qari.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = qari.description,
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

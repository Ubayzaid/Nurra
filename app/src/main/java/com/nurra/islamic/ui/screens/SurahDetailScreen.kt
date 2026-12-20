package com.nurra.islamic.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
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
import com.nurra.islamic.audio.AVAILABLE_QARIS
import com.nurra.islamic.audio.MurottalPlayerManager
import com.nurra.islamic.model.Ayah
import com.nurra.islamic.model.Surah
import com.nurra.islamic.ui.components.AyahItemCard
import com.nurra.islamic.ui.theme.ArabicHeaderTextStyle
import com.nurra.islamic.util.QuranPageMapper
import com.nurra.islamic.viewmodel.QuranViewModel
import com.nurra.islamic.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val totalSeconds = (millis / 1000).coerceAtLeast(0L)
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
    val coroutineScope = rememberCoroutineScope()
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
    var isFullscreen by remember { mutableStateOf(false) }
    var showControlsOverlay by remember { mutableStateOf(true) }

    var showQariBottomSheet by remember { mutableStateOf(false) }
    var showFontSizeBottomSheet by remember { mutableStateOf(false) }
    var showJumpToPageDialog by remember { mutableStateOf(false) }

    val isPlayingAudio by playerManager.isPlaying.collectAsState()
    val currentPositionMs by playerManager.currentPositionMs.collectAsState()
    val totalDurationMs by playerManager.durationMs.collectAsState()

    val activeSurahId by playerManager.currentSurahId.collectAsState()
    val activeAyahNumber by playerManager.currentAyahNumber.collectAsState()
    val activeQari by playerManager.selectedQari.collectAsState()
    val isFollowTilawah by playerManager.isFollowTilawah.collectAsState()

    val selectedQari = AVAILABLE_QARIS.find { it.id == activeQari.id } ?: AVAILABLE_QARIS.first()
    val isThisSurahActive = activeSurahId == surahId

    val listState = rememberLazyListState()

    // Madinah Mushaf Page calculations
    val surahStartPage = remember(surahId) { QuranPageMapper.getStartPageForSurah(surahId) }
    val surahEndPage = remember(surahId) { QuranPageMapper.getEndPageForSurah(surahId) }
    val totalSurahPages = (surahEndPage - surahStartPage + 1).coerceAtLeast(1)

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { totalSurahPages }
    )

    // Handle back button when in fullscreen
    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    // Auto scroll list in per-ayat mode when active verse changes
    LaunchedEffect(activeAyahNumber, isFollowTilawah, isPureArabicMode) {
        if (!isPureArabicMode && isFollowTilawah && isThisSurahActive && ayahs.isNotEmpty()) {
            val targetIndex = (activeAyahNumber - 1).coerceIn(0, ayahs.size - 1)
            listState.animateScrollToItem(targetIndex + 1) // +1 for surah header
        }
    }

    // Auto turn page in Mushaf mode when active verse changes
    LaunchedEffect(activeAyahNumber, isFollowTilawah, isPureArabicMode) {
        if (isPureArabicMode && isFollowTilawah && isThisSurahActive && ayahs.isNotEmpty()) {
            val targetPage = QuranPageMapper.getPageForVerse(surahId, activeAyahNumber, ayahs.size)
            val pagerIndex = (targetPage - surahStartPage).coerceIn(0, totalSurahPages - 1)
            if (pagerState.currentPage != pagerIndex) {
                pagerState.animateScrollToPage(pagerIndex)
            }
        }
    }

    fun toggleSurahAudio() {
        val currentSurah = surah ?: return
        if (playerManager.currentSurahId.value == currentSurah.id && playerManager.isAyahMode.value) {
            if (isPlayingAudio) playerManager.pause() else playerManager.resume()
        } else {
            playerManager.playAyahPlaylist(currentSurah.id, currentSurah.nameLatin, ayahs, 1)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (!isFullscreen || showControlsOverlay) {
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
                                text = if (isPureArabicMode) {
                                    val currentPageNumber = surahStartPage + pagerState.currentPage
                                    val juz = QuranPageMapper.getJuzForPage(currentPageNumber)
                                    "Halaman $currentPageNumber dari 604 • Juz $juz"
                                } else {
                                    "${surah?.translationIndonesian ?: ""} • ${surah?.verseCount ?: 0} Ayat"
                                },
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
                        // 1. Fullscreen Toggle (Only shown in Mushaf Mode)
                        if (isPureArabicMode) {
                            IconButton(onClick = { isFullscreen = !isFullscreen }) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Layar Penuh",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // 2. Mode Toggle (Mode Per-Ayat vs Mode Mushaf)
                        IconButton(
                            onClick = {
                                isPureArabicMode = !isPureArabicMode
                                val statusMsg = if (isPureArabicMode) "Mode Mushaf (Halaman Al-Qur'an)" else "Mode Per-Ayat"
                                Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = if (isPureArabicMode) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.FormatListNumbered,
                                contentDescription = if (isPureArabicMode) "Mode Mushaf" else "Mode Per-Ayat",
                                tint = if (isPureArabicMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // 3. Text Size Button (Aa)
                        IconButton(onClick = { showFontSizeBottomSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.TextFormat,
                                contentDescription = "Ukuran Teks Al-Qur'an",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // 4. Bookmark Surah Button
                        IconButton(onClick = { surah?.let { viewModel.toggleSurahBookmark(it.id) } }) {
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
            }
        },
        bottomBar = {
            if (!isFullscreen || showControlsOverlay) {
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
                        Column {
                            // Mushaf Page Scrubber Slider (Only shown in Mushaf mode)
                            if (isPureArabicMode && totalSurahPages > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${surahStartPage + pagerState.currentPage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Slider(
                                        value = pagerState.currentPage.toFloat(),
                                        onValueChange = { pageVal ->
                                            coroutineScope.launch {
                                                pagerState.scrollToPage(pageVal.toInt())
                                            }
                                        },
                                        valueRange = 0f..(totalSurahPages - 1).toFloat(),
                                        steps = (totalSurahPages - 2).coerceAtLeast(0),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary
                                        )
                                    )

                                    Text(
                                        text = "$surahEndPage",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Qari Selector Pill Button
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

                                // Duration / Verse indicator + Play/Pause Button
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isThisSurahActive && (totalDurationMs > 0 || isPlayingAudio)) {
                                        Text(
                                            text = "Ayat $activeAyahNumber • ${formatTime(currentPositionMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }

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
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullscreen) PaddingValues(0.dp) else innerPadding)
                .pointerInput(isFullscreen) {
                    detectTapGestures {
                        if (isFullscreen) {
                            showControlsOverlay = !showControlsOverlay
                        }
                    }
                }
        ) {
            if (isPureArabicMode) {
                // MODE MUSHAF: 604-PAGE MADINAH MUSHAF READER
                Column(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { pageIndex ->
                        val currentPageNum = surahStartPage + pageIndex
                        val currentJuz = QuranPageMapper.getJuzForPage(currentPageNum)

                        val verseRange = QuranPageMapper.getVerseRangeForSurahPage(
                            surahId = surahId,
                            pageIndex = pageIndex,
                            totalSurahPages = totalSurahPages,
                            totalVerses = ayahs.size
                        )

                        val pageAyahs = ayahs.filter { it.verseNumber in verseRange }

                        Card(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                            ) {
                                // Mushaf Page Header Info
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Juz $currentJuz",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = surah?.nameArabic ?: "",
                                        style = ArabicHeaderTextStyle.copy(fontSize = 20.sp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Continuous Mushaf Utsmani Text Block
                                val goldColor = MaterialTheme.colorScheme.secondary
                                val primaryGlow = MaterialTheme.colorScheme.primaryContainer

                                val pageAnnotatedString = buildAnnotatedString {
                                    pageAyahs.forEach { ayah ->
                                        val isActiveVerse = (isThisSurahActive && activeAyahNumber == ayah.verseNumber)

                                        if (isActiveVerse) {
                                            withStyle(style = SpanStyle(background = primaryGlow)) {
                                                append(sanitizeQuranicArabicText(ayah.arabicText))
                                                append(" ")
                                                withStyle(style = SpanStyle(color = goldColor, fontWeight = FontWeight.Bold)) {
                                                    append("﴿${ayah.verseNumber.toArabicNumerals()}﴾")
                                                }
                                                append(" ")
                                            }
                                        } else {
                                            append(sanitizeQuranicArabicText(ayah.arabicText))
                                            append(" ")
                                            withStyle(style = SpanStyle(color = goldColor, fontWeight = FontWeight.Bold)) {
                                                append("﴿${ayah.verseNumber.toArabicNumerals()}﴾")
                                            }
                                            append(" ")
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    Text(
                                        text = pageAnnotatedString,
                                        style = ArabicHeaderTextStyle.copy(
                                            fontSize = (currentFontSizeSp * 1.2f).sp,
                                            lineHeight = (currentFontSizeSp * 2.2f).sp,
                                            textAlign = TextAlign.End,
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Mushaf Page Footer Info
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Halaman $currentPageNum dari 604",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // MODE PER-AYAT: VERSE-BY-VERSE CARDS
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    // Surah Header Bismillah Card
                    item {
                        surah?.let { s ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                    // Stepper Arrow Prev Surah
                                    IconButton(
                                        onClick = { if (s.id > 1) viewModel.selectSurah(s.id - 1) },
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

                                    // Stepper Arrow Next Surah
                                    IconButton(
                                        onClick = { if (s.id < 114) viewModel.selectSurah(s.id + 1) },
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

                    // Verses List
                    items(
                        items = ayahs,
                        key = { it.id }
                    ) { ayah ->
                        val isCurrentPlayingVerse = (isThisSurahActive && activeAyahNumber == ayah.verseNumber)

                        AyahItemCard(
                            ayah = ayah.copy(isPlaying = isCurrentPlayingVerse),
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

    // Modal Bottom Sheet: Qari Selection
    if (showQariBottomSheet) {
        QariSelectionBottomSheet(
            selectedQari = selectedQari,
            onSelectQari = { qari ->
                playerManager.setQari(qari)
                showQariBottomSheet = false
                Toast.makeText(context, "Qari Murottal diubah ke ${qari.name}", Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = { showQariBottomSheet = false }
        )
    }

    // Modal Bottom Sheet: Font Size Selection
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QariSelectionBottomSheet(
    selectedQari: com.nurra.islamic.audio.Qari,
    onSelectQari: (com.nurra.islamic.audio.Qari) -> Unit,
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
                text = "Pilih lantunan suara Qari favorit untuk pemutaran audio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            AVAILABLE_QARIS.forEach { qari ->
                val isSelected = qari.id == selectedQari.id

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectQari(qari) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = qari.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = qari.style,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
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
        }
    }
}

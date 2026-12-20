package com.nurra.islamic.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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

    val surahs by viewModel.surahs.collectAsState()
    val currentSurah by viewModel.currentSurahDetail.collectAsState()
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

    // Global 604-Page Madinah Mushaf Pager State
    val initialSurahPage = remember(surahId) { QuranPageMapper.getStartPageForSurah(surahId) }
    val pagerState = rememberPagerState(
        initialPage = (initialSurahPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    val currentMushafPageNum = pagerState.currentPage + 1
    val currentMushafAyahs by viewModel.currentMushafAyahs.collectAsState()

    // Sync selected page with ViewModel for fetching page ayahs
    LaunchedEffect(currentMushafPageNum, isPureArabicMode) {
        if (isPureArabicMode) {
            viewModel.selectMushafPage(currentMushafPageNum)
        }
    }

    // Auto-hide controls overlay in fullscreen mode after 3.5 seconds
    LaunchedEffect(isFullscreen, showControlsOverlay) {
        if (isFullscreen && showControlsOverlay) {
            delay(3500)
            showControlsOverlay = false
        }
    }

    // Immersive System Bars handling
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(isFullscreen) {
        val window = activity?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            window?.let {
                val insetsController = WindowCompat.getInsetsController(it, it.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Handle Back Button in Fullscreen Mode
    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    // Auto scroll list in per-ayat mode when active verse changes
    LaunchedEffect(activeAyahNumber, isFollowTilawah, isPureArabicMode) {
        if (!isPureArabicMode && isFollowTilawah && isThisSurahActive && ayahs.isNotEmpty()) {
            val targetIndex = (activeAyahNumber - 1).coerceIn(0, ayahs.size - 1)
            listState.animateScrollToItem(targetIndex + 1)
        }
    }

    // Auto turn page in Mushaf mode when active verse changes during playback
    LaunchedEffect(activeSurahId, activeAyahNumber, isFollowTilawah, isPureArabicMode) {
        if (isPureArabicMode && isFollowTilawah && isPlayingAudio && activeSurahId != null) {
            val targetPage = QuranPageMapper.getPageForVerse(activeSurahId!!, activeAyahNumber)
            if (pagerState.currentPage != targetPage - 1) {
                pagerState.animateScrollToPage(targetPage - 1)
            }
        }
    }

    fun toggleSurahAudio() {
        val currentS = currentSurah ?: return
        if (playerManager.currentSurahId.value == currentS.id && playerManager.isAyahMode.value) {
            if (isPlayingAudio) playerManager.pause() else playerManager.resume()
        } else {
            playerManager.playAyahPlaylist(currentS.id, currentS.nameLatin, ayahs, 1)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (!isFullscreen || showControlsOverlay) {
                TopAppBar(
                    title = {
                        Column {
                            val activeSegments = QuranPageMapper.getSegmentsForPage(currentMushafPageNum)
                            val surahNameStr = if (isPureArabicMode && activeSegments.isNotEmpty()) {
                                val names = activeSegments.map { seg ->
                                    surahs.find { it.id == seg.surahId }?.nameLatin ?: "Surah ${seg.surahId}"
                                }.distinct()
                                names.joinToString(" & ")
                            } else {
                                currentSurah?.nameLatin ?: "Detail Surah"
                            }

                            Text(
                                text = surahNameStr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (isPureArabicMode) {
                                    val juz = QuranPageMapper.getJuzForPage(currentMushafPageNum)
                                    "Halaman $currentMushafPageNum dari 604 • Juz $juz"
                                } else {
                                    "${currentSurah?.translationIndonesian ?: ""} • ${currentSurah?.verseCount ?: 0} Ayat"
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
                        if (isPureArabicMode) {
                            // Fullscreen Toggle Button
                            IconButton(onClick = {
                                isFullscreen = !isFullscreen
                                showControlsOverlay = true
                            }) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Layar Penuh",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Mode Toggle Button
                        IconButton(
                            onClick = {
                                isPureArabicMode = !isPureArabicMode
                                val statusMsg = if (isPureArabicMode) "Mode Mushaf Cetak (604 Halaman)" else "Mode Per-Ayat"
                                Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = if (isPureArabicMode) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.FormatListNumbered,
                                contentDescription = if (isPureArabicMode) "Mode Mushaf" else "Mode Per-Ayat",
                                tint = if (isPureArabicMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // Text Size Button
                        IconButton(onClick = { showFontSizeBottomSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.TextFormat,
                                contentDescription = "Ukuran Teks Al-Qur'an",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // Bookmark Button
                        IconButton(onClick = { currentSurah?.let { viewModel.toggleSurahBookmark(it.id) } }) {
                            Icon(
                                imageVector = if (currentSurah?.isBookmarked == true) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark Surah",
                                tint = if (currentSurah?.isBookmarked == true) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground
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
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 3.dp
                ) {
                    Column {
                        // SECTION 6: GLOBAL 604-PAGE MUSHAF SCRUBBER & JUMP BUTTON
                        if (isPureArabicMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Previous Page Button
                                IconButton(
                                    onClick = {
                                        if (pagerState.currentPage > 0) {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                            }
                                        }
                                    },
                                    enabled = pagerState.currentPage > 0,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                        contentDescription = "Halaman Sebelumnya",
                                        tint = if (pagerState.currentPage > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                }

                                Text(
                                    text = "$currentMushafPageNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                // Smooth Slider: local float state updated during drag, coroutine executed on release!
                                var sliderDragPage by remember(currentMushafPageNum) { mutableFloatStateOf(currentMushafPageNum.toFloat()) }

                                Slider(
                                    value = sliderDragPage,
                                    onValueChange = { pageVal ->
                                        showControlsOverlay = true
                                        sliderDragPage = pageVal
                                    },
                                    onValueChangeFinished = {
                                        val targetPage = sliderDragPage.toInt().coerceIn(1, 604)
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(targetPage - 1)
                                        }
                                    },
                                    valueRange = 1f..604f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Text(
                                    text = "604",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.width(4.dp))

                                // Jump to Page Button (Relocated next to slider)
                                FilledTonalIconButton(
                                    onClick = { showJumpToPageDialog = true },
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Lompat Halaman",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Next Page Button
                                IconButton(
                                    onClick = {
                                        if (pagerState.currentPage < 603) {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                            }
                                        }
                                    },
                                    enabled = pagerState.currentPage < 603,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                        contentDescription = "Halaman Berikutnya",
                                        tint = if (pagerState.currentPage < 603) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }

                        // Bottom Audio Controls Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullscreen && !showControlsOverlay) PaddingValues(0.dp) else innerPadding)
                .pointerInput(isFullscreen) {
                    detectTapGestures {
                        if (isFullscreen) {
                            showControlsOverlay = !showControlsOverlay
                        }
                    }
                }
        ) {
            if (isPureArabicMode) {
                // MODE MUSHAF CETAK 604 HALAMAN
                val isDark = isSystemInDarkTheme()
                val paperBg = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFFFAF6EE)
                val paperBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant else Color(0xFFE8DCC4)

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val pageNum = pageIndex + 1
                    val juz = QuranPageMapper.getJuzForPage(pageNum)
                    val segments = QuranPageMapper.getSegmentsForPage(pageNum)

                    val goldColor = MaterialTheme.colorScheme.secondary
                    val primaryGlow = MaterialTheme.colorScheme.primaryContainer

                    Card(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = if (isFullscreen) 6.dp else 12.dp,
                                vertical = if (isFullscreen) 6.dp else 8.dp
                            ),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = paperBg),
                        border = BorderStroke(1.dp, paperBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        // ISOLATED 3-AREA MUSHAF PAGE CARD: Header (A) - Scrollable Content (B) - Footer (C)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            // AREA A: FRAME HEADER (Fixed top)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Juz $juz",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                val surahHeaderNames = segments.map { seg ->
                                    surahs.find { it.id == seg.surahId }?.nameArabic ?: ""
                                }.filter { it.isNotBlank() }.distinct()

                                Text(
                                    text = surahHeaderNames.joinToString(" • "),
                                    style = ArabicHeaderTextStyle.copy(fontSize = 18.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            // AREA B: FRAME CONTENT AREA (Scrollable Text Area, weight(1f), NEVER overlaps Footer)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 8.dp)
                            ) {
                                if (currentMushafAyahs.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                } else {
                                    segments.forEach { seg ->
                                        val segAyahs = currentMushafAyahs.filter {
                                            it.surahId == seg.surahId && it.verseNumber in seg.startAyah..seg.endAyah
                                        }

                                        val segSurah = surahs.find { it.id == seg.surahId }

                                        // Render Clean Surah Header Banner when surah starts at verse 1 on this page
                                        if (seg.startAyah == 1 && segSurah != null) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                ),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "سُورَةُ ${segSurah.nameArabic}",
                                                        style = ArabicHeaderTextStyle.copy(fontSize = 20.sp),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    if (seg.surahId != 1 && seg.surahId != 9) {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                                            style = ArabicHeaderTextStyle.copy(fontSize = 18.sp),
                                                            color = MaterialTheme.colorScheme.secondary,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }

                                        val pageAnnotatedString = buildAnnotatedString {
                                            segAyahs.forEach { ayah ->
                                                val isActiveVerse = (activeSurahId == ayah.surahId) && (activeAyahNumber == ayah.verseNumber)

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

                                        Text(
                                            text = pageAnnotatedString,
                                            style = ArabicHeaderTextStyle.copy(
                                                fontSize = (currentFontSizeSp * 1.15f).sp,
                                                lineHeight = (currentFontSizeSp * 2.1f).sp,
                                                textAlign = TextAlign.End,
                                                textDirection = TextDirection.ContentOrRtl
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            // AREA C: FRAME FOOTER (Fixed bottom outside scroll area, NEVER covered by text!)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Halaman $pageNum dari 604",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // MODE PER-AYAT: VERSE-BY-VERSE CARDS LIST
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    // Surah Header Bismillah Card
                    item {
                        currentSurah?.let { s ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(24.dp),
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
                                    putExtra(Intent.EXTRA_TEXT, "${ayah.arabicText}\n\n\"${ayah.indonesianTranslation}\"\n\n(${currentSurah?.nameLatin}: ${ayah.verseNumber}) via App Nurra")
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

    // Modal Bottom Sheet: Select Qari
    if (showQariBottomSheet) {
        QariSelectionBottomSheet(
            selectedQari = selectedQari,
            onSelectQari = { qari ->
                playerManager.setQari(qari, surahs)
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

    // Dialog: Jump to Page (1..604)
    if (showJumpToPageDialog) {
        var pageInputText by remember { mutableStateOf("$currentMushafPageNum") }

        AlertDialog(
            onDismissRequest = { showJumpToPageDialog = false },
            title = { Text("Lompat ke Halaman Mushaf") },
            text = {
                Column {
                    Text(
                        text = "Masukkan nomor halaman Al-Qur'an (1 sampai 604):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pageInputText,
                        onValueChange = { pageInputText = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = pageInputText.toIntOrNull()
                        if (target != null && target in 1..604) {
                            coroutineScope.launch {
                                pagerState.scrollToPage(target - 1)
                            }
                            showJumpToPageDialog = false
                        } else {
                            Toast.makeText(context, "Masukkan nomor halaman antara 1 dan 604", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Lompat")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpToPageDialog = false }) {
                    Text("Batal")
                }
            }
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

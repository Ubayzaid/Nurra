package com.nurra.islamic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.style.TextAlign
import com.nurra.islamic.util.SnackbarManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nurra.islamic.ui.components.ResumeQuranCard
import com.nurra.islamic.ui.components.SurahListItem
import com.nurra.islamic.viewmodel.QuranFilterTab
import com.nurra.islamic.viewmodel.QuranViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranScreen(
    viewModel: QuranViewModel,
    onNavigateToSurahDetail: (Int) -> Unit,
    onNavigateToTilawah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val surahs by viewModel.surahs.collectAsState()
    val searchQuery by viewModel.searchState.collectAsState()
    val selectedTab by viewModel.tabState.collectAsState()
    val ibadahSummary by viewModel.ibadahSummaryState.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }

    fun refreshContent() {
        coroutineScope.launch {
            isRefreshing = true
            viewModel.refreshSurahs()
            delay(500)
            isRefreshing = false
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { refreshContent() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Search Input Box & Action Column (Favorit & Tilawah FilterChips matched)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Cari nama surah atau nomor...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Cari"
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Hapus")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Column containing Favorit & Tilawah buttons using matching FilterChips
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        FilterChip(
                            selected = selectedTab == QuranFilterTab.BOOKMARKS,
                            onClick = {
                                val nextTab = if (selectedTab == QuranFilterTab.BOOKMARKS) QuranFilterTab.ALL else QuranFilterTab.BOOKMARKS
                                viewModel.setSelectedTab(nextTab)
                            },
                            label = {
                                Icon(
                                    imageVector = if (selectedTab == QuranFilterTab.BOOKMARKS) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Tersimpan",
                                    tint = if (selectedTab == QuranFilterTab.BOOKMARKS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(40.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        FilterChip(
                            selected = false,
                            onClick = onNavigateToTilawah,
                            label = {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = "Buka Tilawah",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(40.dp)
                        )
                    }
                }

                // Resume Quran Card (Terakhir Dibaca) placed right BELOW Search Bar
                ResumeQuranCard(
                    summary = ibadahSummary,
                    onResumeReading = { surahId -> onNavigateToSurahDetail(surahId) },
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Surah List or Empty State
                if (selectedTab == QuranFilterTab.BOOKMARKS && surahs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.20f))
                        ) {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Belum Ada Bookmark",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Ayat Al-Qur'an yang kamu simpan akan muncul di sini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(
                            items = surahs,
                            key = { it.id }
                        ) { surah ->
                            SurahListItem(
                                surah = surah,
                                onClick = { onNavigateToSurahDetail(surah.id) },
                                onBookmarkToggle = {
                                    viewModel.toggleSurahBookmark(surah.id)
                                    val newState = !surah.isBookmarked
                                    SnackbarManager.showMessage(if (newState) "Bookmark ayat berhasil disimpan." else "Bookmark ayat berhasil dihapus.")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

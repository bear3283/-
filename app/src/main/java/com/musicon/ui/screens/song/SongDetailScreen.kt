package com.musicon.ui.screens.song

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.ui.components.Badge
import com.musicon.ui.components.FlowLayout
import com.musicon.ui.components.PageIndicator
import com.musicon.ui.components.SectionChip
import com.musicon.ui.components.chord.ChordPreviewSheet
import com.musicon.ui.components.image.SheetMusicViewer
import com.musicon.ui.theme.Spacing
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SongDetailScreen(
    songId: UUID,
    onNavigateBack: () -> Unit,
    onEditClick: (UUID) -> Unit,
    viewModel: SongViewModel = hiltViewModel()
) {
    val uiState by viewModel.detailUiState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSheetMusicViewer by remember { mutableStateOf(false) }
    var showChordPreview by remember { mutableStateOf(false) }
    var selectedImageIndex by remember { mutableStateOf(0) }

    LaunchedEffect(songId) {
        viewModel.loadSong(songId)
    }

    // Handle back button when sheet music viewer is open
    BackHandler(enabled = showSheetMusicViewer) {
        showSheetMusicViewer = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.song?.title ?: "곡 상세") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "뒤로 가기"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showChordPreview = true }) {
                        Icon(
                            imageVector = Icons.Default.Piano,
                            contentDescription = "코드 미리 듣기"
                        )
                    }
                    IconButton(onClick = { uiState.song?.let { onEditClick(it.id) } }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "편집"
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "삭제"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.song == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text("곡을 찾을 수 없습니다")
                }
            }

            else -> {
                val song = uiState.song!!
                val context = LocalContext.current

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xl)
                ) {
                    // Title and Metadata
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.displaySmall,
                                modifier = Modifier.weight(1f)
                            )

                            // Song Info (Key, Tempo, Time Signature)
                            song.key?.let { key ->
                                Badge(
                                    text = key,
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )
                            }
                            song.tempo?.let { tempo ->
                                Badge(
                                    text = "♩ = $tempo",
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )
                            }
                            song.timeSignature?.let { ts ->
                                Badge(
                                    text = ts,
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    // Song Structure
                    if (song.sections.isNotEmpty()) {
                        item {
                            Card {
                                Column(
                                    modifier = Modifier.padding(Spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    Text(
                                        text = "구조",
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    FlowLayout(
                                        horizontalSpacing = Spacing.sm,
                                        verticalSpacing = Spacing.sm
                                    ) {
                                        song.sections.sortedBy { it.order }.forEachIndexed { index, section ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SectionChip(
                                                    sectionType = section.type,
                                                    label = section.displayLabel
                                                )
                                                if (index < song.sections.size - 1) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowForward,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // YouTube Link
                    if (!song.youtubeLink.isNullOrBlank()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(song.youtubeLink))
                                        context.startActivity(intent)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.lg),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "YouTube",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = song.youtubeLink,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = "열기",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Sheet Music Images
                    if (song.sheetMusicImages.isNotEmpty()) {
                        item {
                            Text(
                                text = "악보",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        item {
                            val pagerState = rememberPagerState(pageCount = { song.sheetMusicImages.size })

                            Column(
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                // Full-width image pager
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxWidth()
                                ) { page ->
                                    val bitmap = remember(song.sheetMusicImages[page]) {
                                        BitmapFactory.decodeByteArray(
                                            song.sheetMusicImages[page],
                                            0,
                                            song.sheetMusicImages[page].size
                                        )
                                    }

                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedImageIndex = page
                                                showSheetMusicViewer = true
                                            }
                                    ) {
                                        bitmap?.let {
                                            Image(
                                                bitmap = it.asImageBitmap(),
                                                contentDescription = "악보 ${page + 1}",
                                                modifier = Modifier.fillMaxWidth(),
                                                contentScale = ContentScale.FillWidth,
                                                alignment = Alignment.TopCenter
                                            )
                                        }
                                    }
                                }

                                // Page indicator
                                if (song.sheetMusicImages.size > 1) {
                                    PageIndicator(
                                        pageCount = song.sheetMusicImages.size,
                                        currentPage = pagerState.currentPage,
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                        activeColor = MaterialTheme.colorScheme.primary,
                                        inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    )
                                }

                                // Hint text
                                Text(
                                    text = "이미지를 탭하면 전체 화면으로 볼 수 있습니다",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Notes Section (after sheet music)
                    if (!song.notes.isNullOrBlank()) {
                        item {
                            Card {
                                Column(
                                    modifier = Modifier.padding(Spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Text(
                                        text = "노트",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = song.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Delete Confirmation Dialog
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("곡 삭제") },
                text = { Text("이 곡을 삭제하시겠습니까?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            uiState.song?.let { song ->
                                viewModel.deleteSong(song)
                                onNavigateBack()
                            }
                            showDeleteDialog = false
                        }
                    ) {
                        Text("삭제", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("취소")
                    }
                }
            )
        }

        // Sheet Music Viewer
        if (showSheetMusicViewer && uiState.song != null) {
            SheetMusicViewer(
                images = uiState.song!!.sheetMusicImages,
                initialPage = selectedImageIndex,
                onDismiss = { showSheetMusicViewer = false }
            )
        }

        // Chord Preview Sheet
        if (showChordPreview) {
            ChordPreviewSheet(
                onDismiss = { showChordPreview = false },
                initialRoot = uiState.song?.key?.takeWhile { it.isLetter() || it == '#' || it == 'b' } ?: "C"
            )
        }
    }
}

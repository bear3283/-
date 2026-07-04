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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.data.export.MusiconExporter
import com.musicon.domain.model.SectionCustomization
import com.musicon.util.ShareImageGenerator
import com.musicon.util.ShareTextBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.musicon.ui.components.Badge
import com.musicon.ui.components.FlowLayout
import com.musicon.ui.components.PageIndicator
import com.musicon.ui.components.SectionChip
import com.musicon.ui.components.SongStructureEditor
import com.musicon.ui.components.chord.ChordPreviewSheet
import com.musicon.ui.components.image.SheetMusicViewer
import com.musicon.ui.theme.BadgeKeyColor
import com.musicon.ui.theme.BadgeTempoColor
import com.musicon.ui.theme.BadgeTimeColor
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
    var showMoreMenu by remember { mutableStateOf(false) }
    var selectedImageIndex by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 이 곡을 카드 이미지 + 텍스트 + .musicon 파일로 함께 공유(서버 불필요)
    fun shareSong() {
        val song = uiState.song ?: return
        scope.launch {
            try {
                val authority = "${context.packageName}.fileprovider"
                val (imageFile, dataFile) = withContext(Dispatchers.IO) {
                    val img = ShareImageGenerator.generateSongImage(context, song, SectionCustomization.getDefaults())
                    val data = MusiconExporter(context).exportSong(song)
                    img to data
                }
                val imageUri = FileProvider.getUriForFile(context, authority, imageFile)
                val dataUri = FileProvider.getUriForFile(context, authority, dataFile)
                val text = ShareTextBuilder.build(context, song.title, null, listOfNotNull(song.youtubeLink))
                val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf<android.net.Uri>(imageUri, dataUri))
                    putExtra(Intent.EXTRA_TEXT, text)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_song)))
            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.share_failed),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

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
                title = { Text(uiState.song?.title ?: stringResource(R.string.song_detail)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    // 편집은 곡 정보 행의 편집 버튼으로 일원화. 나머지는 ⋯ 메뉴.
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.more)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) },
                                onClick = {
                                    showMoreMenu = false
                                    shareSong()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chord_preview)) },
                                onClick = {
                                    showMoreMenu = false
                                    showChordPreview = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Piano, contentDescription = null)
                                }
                            )
                            Divider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                onClick = {
                                    showMoreMenu = false
                                    showDeleteDialog = true
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            )
                        }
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
                    Text(stringResource(R.string.song_not_found))
                }
            }

            else -> {
                val song = uiState.song!!

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xl)
                ) {
                    // Title and Metadata — 정보(키/템포/박자) 인라인 편집 (iOS 스타일)
                    item {
                        // 제목은 상단 네비게이션 타이틀에 있으므로 제외.
                        // 정보(키/템포/박자) 배지 + 편집 버튼(전체 편집 열기)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            song.key?.let { key ->
                                Badge(
                                    text = key,
                                    backgroundColor = BadgeKeyColor.copy(alpha = 0.15f),
                                    textColor = BadgeKeyColor,
                                    textStyle = MaterialTheme.typography.titleMedium
                                )
                            }
                            song.tempo?.let { tempo ->
                                Badge(
                                    text = "♩ = $tempo",
                                    backgroundColor = BadgeTempoColor.copy(alpha = 0.15f),
                                    textColor = BadgeTempoColor,
                                    textStyle = MaterialTheme.typography.titleMedium
                                )
                            }
                            song.timeSignature?.let { ts ->
                                Badge(
                                    text = ts,
                                    backgroundColor = BadgeTimeColor.copy(alpha = 0.15f),
                                    textColor = BadgeTimeColor,
                                    textStyle = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(onClick = { onEditClick(song.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Song Structure — 추가 팔레트 + 순서변경(드래그)을 상세 진입 즉시 항상 표시.
                    // (별도 편집 토글 없이 상단 팔레트로 바로 추가, 칩을 드래그해 순서 변경)
                    item {
                        SongStructureEditor(
                            songId = song.id,
                            sections = song.sections,
                            onSectionsChanged = { newSections ->
                                viewModel.updateDetailSong(song.copy(sections = newSections))
                            }
                        )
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
                                        contentDescription = stringResource(R.string.open),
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
                                text = stringResource(R.string.label_sheet_music),
                                style = MaterialTheme.typography.titleLarge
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
                                                contentDescription = stringResource(R.string.sheet_music_indexed, page + 1),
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
                                    text = stringResource(R.string.sheet_fullscreen_hint),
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
                                        text = stringResource(R.string.label_notes),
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
                title = { Text(stringResource(R.string.delete_song)) },
                text = { Text(stringResource(R.string.delete_song_confirm)) },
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
                        Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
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

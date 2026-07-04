package com.musicon.ui.screens.setlist

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.musicon.R
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.data.export.MusiconExporter
import com.musicon.data.repository.SectionCustomizationRepository
import com.musicon.util.ShareImageGenerator
import com.musicon.util.ShareTextBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.musicon.ui.components.PageIndicator
import com.musicon.ui.components.SetlistSongDetailCard
import com.musicon.ui.components.chord.ChordPreviewSheet
import com.musicon.ui.screens.settings.SectionCustomizationViewModel
import com.musicon.ui.theme.Spacing
import com.musicon.domain.model.PdfLayout
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SetlistDetailScreen(
    setlistId: UUID,
    onNavigateBack: () -> Unit,
    onNavigateToSetlist: (UUID) -> Unit,
    onEditClick: (UUID) -> Unit,
    onEditSongClick: (UUID) -> Unit,
    onSheetMusicViewClick: (Int) -> Unit,
    viewModel: SetlistViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.detailUiState.collectAsState()
    val shareScope = rememberCoroutineScope()

    // Get customization repository via ViewModel
    val customizationViewModel: SectionCustomizationViewModel = hiltViewModel()
    val customizations by customizationViewModel.customizations.collectAsState()
    val customizationMap = customizations.associateBy { it.type }

    // 이 콘티를 카드 이미지 + 텍스트 + .musicon 파일로 함께 공유(서버 불필요)
    fun shareSetlist() {
        val setlist = uiState.setlist ?: return
        shareScope.launch {
            try {
                val songImages: Map<UUID, List<ByteArray>> = setlist.items
                    .mapNotNull { item ->
                        uiState.songsData[item.originalSongId]?.let { song ->
                            item.originalSongId to song.sheetMusicImages
                        }
                    }.toMap()
                val songsMap = uiState.songsData
                val youtubeLinks = setlist.items.mapNotNull { uiState.songsData[it.originalSongId]?.youtubeLink }
                val authority = "${context.packageName}.fileprovider"
                val (imageFile, dataFile) = withContext(Dispatchers.IO) {
                    val img = ShareImageGenerator.generateSetlistImage(context, setlist, songImages, songsMap, customizations)
                    val data = MusiconExporter(context).exportSetlist(setlist, songImages)
                    img to data
                }
                val imageUri = FileProvider.getUriForFile(context, authority, imageFile)
                val dataUri = FileProvider.getUriForFile(context, authority, dataFile)
                val text = ShareTextBuilder.build(context, setlist.title, setlist.performanceDate, youtubeLinks)
                val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf<android.net.Uri>(imageUri, dataUri))
                    putExtra(Intent.EXTRA_TEXT, text)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_setlist)))
            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.share_failed),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showPdfLayoutDialog by remember { mutableStateOf(false) }
    var showChordPreview by remember { mutableStateOf(false) }
    var currentSongIndex by remember { mutableStateOf(0) }
    val dateFormat = SimpleDateFormat("yyyy.MM.dd (E)", Locale.getDefault())

    LaunchedEffect(setlistId) {
        viewModel.loadSetlist(setlistId)
    }

    // Handle PDF sharing when file is generated
    LaunchedEffect(uiState.generatedPdfFile) {
        uiState.generatedPdfFile?.let { file ->
            try {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.pdf_share)))
                viewModel.clearGeneratedPdf()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Show error snackbar
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(
                message = error,
                duration = SnackbarDuration.Short
            )
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(uiState.setlist?.title ?: stringResource(R.string.setlist_detail)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    // 악보 보기 (주요 액션만 노출)
                    IconButton(
                        onClick = { onSheetMusicViewClick(currentSongIndex) },
                        enabled = uiState.setlist != null && uiState.setlist!!.items.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryMusic,
                            contentDescription = stringResource(R.string.view_sheet_music)
                        )
                    }
                    // 나머지 액션은 ⋯ 메뉴로 일원화 (iOS 스타일)
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            if (uiState.pdfGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.more)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share)) },
                                enabled = uiState.setlist != null,
                                onClick = {
                                    showMoreMenu = false
                                    shareSetlist()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chord_preview)) },
                                enabled = uiState.setlist != null,
                                onClick = {
                                    showMoreMenu = false
                                    showChordPreview = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Piano, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.pdf_export)) },
                                enabled = !uiState.pdfGenerating && uiState.setlist != null,
                                onClick = {
                                    showMoreMenu = false
                                    showPdfLayoutDialog = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit)) },
                                onClick = {
                                    showMoreMenu = false
                                    uiState.setlist?.let { onEditClick(it.id) }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                }
                            )
                            Divider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.duplicate)) },
                                onClick = {
                                    showMoreMenu = false
                                    showDuplicateDialog = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                }
                            )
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

            uiState.setlist == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.setlist_not_found))
                }
            }

            else -> {
                val setlist = uiState.setlist!!
                val sortedItems = setlist.items.sortedBy { it.order }

                if (sortedItems.isEmpty()) {
                    // Empty State
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.no_songs),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.add_songs_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // HorizontalPager for songs
                    val pagerState = rememberPagerState(pageCount = { sortedItems.size })

                    // Update current song index when page changes
                    LaunchedEffect(pagerState.currentPage) {
                        currentSongIndex = pagerState.currentPage
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        // Swipeable Songs Section (헤더 포함)
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val item = sortedItems[page]
                            val originalSong = uiState.songsData[item.originalSongId]
                            val sheetMusicImages = originalSong?.sheetMusicImages ?: emptyList()

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = Spacing.md,
                                    end = Spacing.md,
                                    top = Spacing.md,
                                    bottom = 80.dp // 페이지 인디케이터 공간
                                ),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                // 상단 정보: 날짜 · 곡 수 (한 행)
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (setlist.performanceDate != null) {
                                            Icon(
                                                imageVector = Icons.Default.Event,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = dateFormat.format(setlist.performanceDate),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "·",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.song_count, sortedItems.size),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Setlist Notes Section (if exists)
                                if (!setlist.notes.isNullOrBlank()) {
                                    item {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(Spacing.lg),
                                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Notes,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.setlist_notes),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = setlist.notes,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                // Song Detail Card
                                item {
                                    SetlistSongDetailCard(
                                        item = item,
                                        index = page,
                                        sheetMusicImages = sheetMusicImages,
                                        originalSongNotes = originalSong?.notes,
                                        onEditClick = {
                                            onEditSongClick(item.originalSongId)
                                        },
                                        customizationMap = customizationMap,
                                        customizations = customizations,
                                        onSectionsChanged = { newSections ->
                                            viewModel.updateItemSections(item.id, newSections)
                                        }
                                    )
                                }
                            }
                        }

                        // Page Indicator (하단 오버레이)
                        PageIndicator(
                            pageCount = sortedItems.size,
                            currentPage = pagerState.currentPage,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = Spacing.lg)
                        )
                    }
                }
            }
        }

        // Delete Confirmation Dialog
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(stringResource(R.string.delete_setlist)) },
                text = { Text(stringResource(R.string.delete_setlist_confirm)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            uiState.setlist?.let { setlist ->
                                viewModel.deleteSetlist(setlist)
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

        // Duplicate Confirmation Dialog
        if (showDuplicateDialog) {
            AlertDialog(
                onDismissRequest = { showDuplicateDialog = false },
                title = { Text(stringResource(R.string.duplicate_setlist)) },
                text = { Text(stringResource(R.string.duplicate_setlist_confirm)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.duplicateSetlist { newSetlistId ->
                                onNavigateToSetlist(newSetlistId)
                            }
                            showDuplicateDialog = false
                        }
                    ) {
                        Text(stringResource(R.string.duplicate))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDuplicateDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        // Chord Preview Sheet
        if (showChordPreview) {
            val currentItem = uiState.setlist?.items?.sortedBy { it.order }?.getOrNull(currentSongIndex)
            val initialRoot = currentItem?.key?.takeWhile { it.isLetter() || it == '#' || it == 'b' } ?: "C"
            ChordPreviewSheet(
                onDismiss = { showChordPreview = false },
                initialRoot = initialRoot
            )
        }

        // PDF Layout Selection Dialog
        if (showPdfLayoutDialog) {
            AlertDialog(
                onDismissRequest = { showPdfLayoutDialog = false },
                title = { Text(stringResource(R.string.pdf_layout_select)) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        PdfLayout.entries.forEach { layout ->
                            OutlinedButton(
                                onClick = {
                                    showPdfLayoutDialog = false
                                    viewModel.generatePdf(context, layout)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = when (layout) {
                                        PdfLayout.PORTRAIT_1_COLUMN -> Icons.Default.CropPortrait
                                        PdfLayout.LANDSCAPE_2_COLUMN -> Icons.Default.CropLandscape
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(Spacing.sm))
                                Text(stringResource(layout.displayNameRes))
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showPdfLayoutDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }
}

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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.data.repository.SectionCustomizationRepository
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

    // Get customization repository via ViewModel
    val customizationViewModel: SectionCustomizationViewModel = hiltViewModel()
    val customizations by customizationViewModel.customizations.collectAsState()
    val customizationMap = customizations.associateBy { it.type }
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

                context.startActivity(Intent.createChooser(shareIntent, "PDF 공유"))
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
                title = { Text(uiState.setlist?.title ?: "콘티 상세") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "뒤로 가기"
                        )
                    }
                },
                actions = {
                    // Chord Preview
                    IconButton(
                        onClick = { showChordPreview = true },
                        enabled = uiState.setlist != null
                    ) {
                        Icon(
                            imageVector = Icons.Default.Piano,
                            contentDescription = "코드 미리 듣기"
                        )
                    }
                    // Sheet Music View
                    IconButton(
                        onClick = { onSheetMusicViewClick(currentSongIndex) },
                        enabled = uiState.setlist != null && uiState.setlist!!.items.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryMusic,
                            contentDescription = "악보 보기"
                        )
                    }
                    // PDF Export
                    IconButton(
                        onClick = { showPdfLayoutDialog = true },
                        enabled = !uiState.pdfGenerating && uiState.setlist != null
                    ) {
                        if (uiState.pdfGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "PDF 내보내기"
                            )
                        }
                    }
                    IconButton(onClick = { uiState.setlist?.let { onEditClick(it.id) } }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "편집"
                        )
                    }
                    // More menu
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "더보기"
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("복제") },
                                onClick = {
                                    showMoreMenu = false
                                    showDuplicateDialog = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("삭제") },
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
                    Text("콘티를 찾을 수 없습니다")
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
                                text = "곡이 없습니다",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "편집 버튼을 눌러 곡을 추가하세요",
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
                                // Date Section (if exists)
                                if (setlist.performanceDate != null) {
                                    item {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(Spacing.lg),
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Event,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Column {
                                                    Text(
                                                        text = "공연 날짜",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Text(
                                                        text = dateFormat.format(setlist.performanceDate),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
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
                                                        text = "콘티 노트",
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
                                        customizationMap = customizationMap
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
                title = { Text("콘티 삭제") },
                text = { Text("이 콘티를 삭제하시겠습니까?") },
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

        // Duplicate Confirmation Dialog
        if (showDuplicateDialog) {
            AlertDialog(
                onDismissRequest = { showDuplicateDialog = false },
                title = { Text("콘티 복제") },
                text = { Text("이 콘티를 복제하시겠습니까?\n새 콘티가 생성됩니다.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.duplicateSetlist { newSetlistId ->
                                onNavigateToSetlist(newSetlistId)
                            }
                            showDuplicateDialog = false
                        }
                    ) {
                        Text("복제")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDuplicateDialog = false }) {
                        Text("취소")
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
                title = { Text("PDF 레이아웃 선택") },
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
                                        PdfLayout.PORTRAIT_1_COLUMN -> Icons.Default.ViewAgenda
                                        PdfLayout.LANDSCAPE_2_COLUMN -> Icons.Default.ViewColumn
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(Spacing.sm))
                                Text(layout.displayName)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showPdfLayoutDialog = false }) {
                        Text("취소")
                    }
                }
            )
        }
    }
}

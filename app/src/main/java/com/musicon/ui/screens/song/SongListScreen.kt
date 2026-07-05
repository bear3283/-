package com.musicon.ui.screens.song

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.ui.components.FilterSheet
import com.musicon.ui.components.SongCard
import com.musicon.ui.components.SongCardSkeleton
import com.musicon.ui.components.SongSortFilterBar
import com.musicon.ui.theme.Spacing
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongListScreen(
    onSongClick: (UUID) -> Unit,
    onAddSongClick: () -> Unit,
    highlightedSongId: UUID? = null,
    viewModel: SongViewModel = hiltViewModel()
) {
    val uiState by viewModel.listUiState.collectAsState()
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val filterSheetState = rememberModalBottomSheetState()

    // 다중 선택 상태
    var selectedIds by remember { mutableStateOf(emptySet<UUID>()) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val isInSelectionMode = selectedIds.isNotEmpty()

    // 선택 모드에서 뒤로가기 → 선택 해제
    BackHandler(enabled = isInSelectionMode) {
        selectedIds = emptySet()
    }

    val selectedFolder = uiState.filterState.selectedFolderId?.let { folderId ->
        uiState.availableFolders.find { it.id == folderId }
    }

    Scaffold(
        topBar = {
            if (isInSelectionMode) {
                // 선택 모드 액션바
                TopAppBar(
                    title = { Text(stringResource(R.string.selected_count, selectedIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.clear_selection)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
            // 비선택 모드: 상단 제목 바 제거(목록을 위로 붙임). 검색은 정렬바 우측으로 이동.
        },
        floatingActionButton = {
            if (!isInSelectionMode) {
                FloatingActionButton(
                    onClick = onAddSongClick,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_song)
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 검색 바 (선택 모드에서는 숨김)
            if (showSearchBar && !isInSelectionMode) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    placeholder = { Text(stringResource(R.string.search_songs_hint)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    }
                )
            }

            // 정렬/필터 바 + 검색 (선택 모드에서는 숨김)
            if (!isInSelectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SongSortFilterBar(
                        modifier = Modifier.weight(1f),
                        currentSort = uiState.sortOption,
                        onSortChange = { viewModel.updateSortOption(it) },
                        showFavoritesOnly = uiState.filterState.showFavoritesOnly,
                        onFavoritesToggle = { viewModel.toggleShowFavoritesOnly() },
                        activeFilterCount = uiState.filterState.activeFilterCount,
                        onFilterClick = { showFilterSheet = true }
                    )
                    IconButton(onClick = { showSearchBar = !showSearchBar }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search)
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = Spacing.lg,
                            end = Spacing.lg,
                            top = Spacing.lg,
                            bottom = Spacing.lg + Spacing.fabSpacing
                        ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        items(5) { SongCardSkeleton() }
                    }
                }

                uiState.error != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Text(
                                text = uiState.error ?: "Unknown error",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Button(onClick = { viewModel.clearError() }) {
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                uiState.songs.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (uiState.filterState.isActive) stringResource(R.string.no_filter_results) else stringResource(R.string.no_songs),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (uiState.filterState.isActive) stringResource(R.string.adjust_filter) else stringResource(R.string.add_song_to_start),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.filterState.isActive) {
                                TextButton(onClick = { viewModel.resetFilters() }) {
                                    Text(stringResource(R.string.filter_reset))
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Spacing.lg,
                            end = Spacing.lg,
                            top = Spacing.lg,
                            bottom = Spacing.lg + Spacing.fabSpacing
                        ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        items(
                            items = uiState.songs,
                            key = { it.id }
                        ) { song ->
                            val isSelected = song.id in selectedIds
                            SongCard(
                                song = song,
                                isSelected = isSelected,
                                isInSelectionMode = isInSelectionMode,
                                isHighlighted = song.id == highlightedSongId,
                                onClick = {
                                    if (isInSelectionMode) {
                                        // 선택 모드: 탭으로 선택/해제
                                        selectedIds = if (isSelected) {
                                            selectedIds - song.id
                                        } else {
                                            selectedIds + song.id
                                        }
                                    } else {
                                        onSongClick(song.id)
                                    }
                                },
                                onLongClick = {
                                    // 롱프레스로 선택 모드 진입
                                    selectedIds = selectedIds + song.id
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // 삭제 확인 다이얼로그
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_song)) },
            text = { Text(stringResource(R.string.delete_songs_confirm, selectedIds.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toDelete = uiState.songs.filter { it.id in selectedIds }
                        viewModel.deleteMultipleSongs(toDelete)
                        selectedIds = emptySet()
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

    // 필터 바텀 시트
    if (showFilterSheet) {
        FilterSheet(
            sheetState = filterSheetState,
            selectedTags = uiState.filterState.selectedTags,
            availableTags = uiState.availableTags,
            tagFilterMode = uiState.filterState.tagFilterMode,
            selectedFolder = selectedFolder,
            availableFolders = uiState.availableFolders,
            onTagToggle = { viewModel.toggleTagFilter(it) },
            onTagFilterModeChange = { viewModel.updateTagFilterMode(it) },
            onFolderSelect = { viewModel.selectFolder(it) },
            onApply = { viewModel.applyFilters() },
            onReset = { viewModel.resetFilters() },
            onDismiss = { showFilterSheet = false }
        )
    }
}

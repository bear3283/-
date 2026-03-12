package com.musicon.ui.screens.song

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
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
    viewModel: SongViewModel = hiltViewModel()
) {
    val uiState by viewModel.listUiState.collectAsState()
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val filterSheetState = rememberModalBottomSheetState()

    // Find selected folder from availableFolders
    val selectedFolder = uiState.filterState.selectedFolderId?.let { folderId ->
        uiState.availableFolders.find { it.id == folderId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("곡") },
                actions = {
                    IconButton(onClick = { showSearchBar = !showSearchBar }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "검색"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddSongClick,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "곡 추가"
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            if (showSearchBar) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    placeholder = { Text("곡 검색...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    }
                )
            }

            // Sort/Filter Bar
            SongSortFilterBar(
                currentSort = uiState.sortOption,
                onSortChange = { viewModel.updateSortOption(it) },
                showFavoritesOnly = uiState.filterState.showFavoritesOnly,
                onFavoritesToggle = { viewModel.toggleShowFavoritesOnly() },
                activeFilterCount = uiState.filterState.activeFilterCount,
                onFilterClick = { showFilterSheet = true }
            )

            // Content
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
                        items(5) {
                            SongCardSkeleton()
                        }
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
                                Text("다시 시도")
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
                                text = if (uiState.filterState.isActive) "필터 결과가 없습니다" else "곡이 없습니다",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (uiState.filterState.isActive) "필터를 조정해 보세요" else "새 곡을 추가하여 시작하세요",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (uiState.filterState.isActive) {
                                TextButton(onClick = { viewModel.resetFilters() }) {
                                    Text("필터 초기화")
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
                            SongCard(
                                song = song,
                                onClick = { onSongClick(song.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Filter Bottom Sheet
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

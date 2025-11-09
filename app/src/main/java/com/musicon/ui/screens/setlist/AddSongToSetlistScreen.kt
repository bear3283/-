package com.musicon.ui.screens.setlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.domain.model.SetlistItem
import com.musicon.ui.components.AddedSongCard
import com.musicon.ui.components.SongCard
import com.musicon.ui.theme.Spacing
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongToSetlistScreen(
    setlistId: UUID,
    onNavigateBack: () -> Unit,
    viewModel: SetlistViewModel = hiltViewModel()
) {
    val detailUiState by viewModel.detailUiState.collectAsState()
    val addSongUiState by viewModel.addSongUiState.collectAsState()
    var selectedSongIds by remember { mutableStateOf(setOf<UUID>()) }

    LaunchedEffect(setlistId) {
        viewModel.loadSetlist(setlistId)
        viewModel.loadAvailableSongs()
    }

    fun addSelectedSongs() {
        val setlist = detailUiState.setlist ?: return
        val selectedSongs = addSongUiState.availableSongs.filter { it.id in selectedSongIds }

        val newItems = selectedSongs.mapIndexed { index, song ->
            SetlistItem.fromSong(
                song = song,
                setlistId = setlistId,
                order = setlist.items.size + index
            )
        }

        val updatedSetlist = setlist.copy(
            items = setlist.items + newItems
        )

        viewModel.saveSetlist(updatedSetlist, isUpdate = true)
        onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("곡 추가") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "뒤로 가기"
                        )
                    }
                },
                actions = {
                    if (selectedSongIds.isNotEmpty()) {
                        IconButton(onClick = { addSelectedSongs() }) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "추가"
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            OutlinedTextField(
                value = addSongUiState.searchQuery,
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

            // Selected count
            if (selectedSongIds.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${selectedSongIds.size}개 선택됨",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(Spacing.md)
                    )
                }
            }

            // Content
            when {
                addSongUiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                addSongUiState.availableSongs.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("곡이 없습니다")
                    }
                }

                else -> {
                    val filteredSongs = if (addSongUiState.searchQuery.isBlank()) {
                        addSongUiState.availableSongs
                    } else {
                        addSongUiState.availableSongs.filter { song ->
                            song.title.contains(addSongUiState.searchQuery, ignoreCase = true) ||
                                    song.key?.contains(addSongUiState.searchQuery, ignoreCase = true) == true
                        }
                    }

                    // Separate songs: already in setlist vs available
                    val existingItems = detailUiState.setlist?.items?.sortedBy { it.order } ?: emptyList()
                    val existingSongIds = existingItems.map { it.originalSongId }.toSet()
                    val availableSongs = filteredSongs.filter { it.id !in existingSongIds }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        // Section: Songs already in setlist
                        if (existingItems.isNotEmpty()) {
                            item {
                                Text(
                                    text = "추가됨 (${existingItems.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = Spacing.sm)
                                )
                            }

                            items(
                                items = existingItems,
                                key = { it.id }
                            ) { item ->
                                AddedSongCard(
                                    item = item,
                                    index = existingItems.indexOf(item)
                                )
                            }

                            item {
                                Divider(modifier = Modifier.padding(vertical = Spacing.lg))
                            }
                        }

                        // Section: Available songs to add
                        if (availableSongs.isNotEmpty()) {
                            item {
                                Text(
                                    text = "곡 선택",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = Spacing.sm)
                                )
                            }

                            items(
                                items = availableSongs,
                                key = { it.id }
                            ) { song ->
                                val isSelected = song.id in selectedSongIds
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    tonalElevation = if (isSelected) 4.dp else 2.dp,
                                    modifier = Modifier.clickable {
                                        selectedSongIds = if (isSelected) {
                                            selectedSongIds - song.id
                                        } else {
                                            selectedSongIds + song.id
                                        }
                                    }
                                ) {
                                    SongCard(
                                        song = song,
                                        onClick = {}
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

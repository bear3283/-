package com.musicon.ui.screens.setlist

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SetlistItem
import com.musicon.ui.components.SetlistItemCard
import com.musicon.ui.components.SongCard
import com.musicon.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AddEditSetlistScreen(
    setlistId: UUID? = null,
    onNavigateBack: () -> Unit,
    viewModel: SetlistViewModel = hiltViewModel()
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var performanceDate by remember { mutableStateOf<Date?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddSongSheet by remember { mutableStateOf(false) }
    var selectedSongIds by remember { mutableStateOf(listOf<UUID>()) }  // Set에서 List로 변경하여 순서 유지
    var newSetlistSongs by remember { mutableStateOf(listOf<UUID>()) }  // 새 콘티용 곡 목록

    var titleError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val isEditMode = setlistId != null
    val detailUiState by viewModel.detailUiState.collectAsState()
    val addSongUiState by viewModel.addSongUiState.collectAsState()
    val dateFormat = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())

    // Load existing setlist data and available songs
    LaunchedEffect(setlistId) {
        setlistId?.let {
            viewModel.loadSetlist(it)
        }
        viewModel.loadAvailableSongs()
    }

    // Update fields when setlist is loaded
    LaunchedEffect(detailUiState.setlist) {
        detailUiState.setlist?.let { setlist ->
            title = setlist.title
            notes = setlist.notes ?: ""
            performanceDate = setlist.performanceDate
        }
    }

    fun validateAndSave() {
        titleError = null

        if (title.isBlank()) {
            titleError = "제목을 입력하세요"
            return
        }

        val setlist = if (isEditMode) {
            detailUiState.setlist!!.copy(
                title = title,
                notes = notes.ifBlank { null },
                performanceDate = performanceDate
            )
        } else {
            // 새 콘티 생성 시 선택한 곡들을 포함
            val newSetlist = Setlist(
                title = title,
                notes = notes.ifBlank { null },
                performanceDate = performanceDate
            )

            if (newSetlistSongs.isNotEmpty()) {
                val selectedSongs = addSongUiState.availableSongs.filter { it.id in newSetlistSongs }
                val items = selectedSongs.mapIndexed { index, song ->
                    SetlistItem.fromSong(
                        song = song,
                        setlistId = newSetlist.id,
                        order = index
                    )
                }
                newSetlist.copy(items = items)
            } else {
                newSetlist
            }
        }

        viewModel.saveSetlist(setlist, isEditMode)
        onNavigateBack()
    }

    fun addSelectedSongsToSetlist() {
        if (selectedSongIds.isEmpty()) {
            Toast.makeText(context, "곡을 선택해주세요", Toast.LENGTH_SHORT).show()
            return
        }

        if (isEditMode) {
            // 편집 모드: 기존 콘티에 곡 추가
            val currentSetlist = detailUiState.setlist

            if (currentSetlist == null) {
                Toast.makeText(context, "콘티 정보를 불러오는 중입니다. 잠시 후 다시 시도해주세요.", Toast.LENGTH_SHORT).show()
                return
            }

            val selectedSongs = addSongUiState.availableSongs.filter { it.id in selectedSongIds }

            if (selectedSongs.isEmpty()) {
                Toast.makeText(context, "선택한 곡을 찾을 수 없습니다", Toast.LENGTH_SHORT).show()
                return
            }

            val newItems = selectedSongs.mapIndexed { index, song ->
                SetlistItem.fromSong(
                    song = song,
                    setlistId = currentSetlist.id,
                    order = currentSetlist.items.size + index
                )
            }

            val updatedSetlist = currentSetlist.copy(
                items = currentSetlist.items + newItems
            )

            Toast.makeText(context, "${selectedSongs.size}개 곡 추가됨", Toast.LENGTH_SHORT).show()
            viewModel.saveSetlist(updatedSetlist, isUpdate = true)
        } else {
            // 새 콘티 생성 모드: 선택한 곡을 newSetlistSongs에 추가
            newSetlistSongs = newSetlistSongs + selectedSongIds
            Toast.makeText(context, "${selectedSongIds.size}개 곡 추가됨", Toast.LENGTH_SHORT).show()
        }

        selectedSongIds = emptyList()
        showAddSongSheet = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "콘티 편집" else "새 콘티") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "뒤로 가기"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { validateAndSave() }) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "저장"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // Title
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text("콘티 제목 *") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    singleLine = true
                )
            }

            // Performance Date
            item {
                OutlinedCard(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "공연 날짜",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = performanceDate?.let { dateFormat.format(it) } ?: "날짜 선택",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (performanceDate != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Notes
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("노트") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Spacing.xxl * 4),
                    placeholder = { Text("공연 정보나 메모를 입력하세요...") },
                    maxLines = 8
                )
            }

            // Songs Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "곡 목록",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = {
                            showAddSongSheet = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("곡 추가")
                    }
                }
            }

            // Songs List or Empty State
            if (isEditMode && detailUiState.setlist != null) {
                val sortedItems = detailUiState.setlist!!.items.sortedBy { it.order }

                if (sortedItems.isEmpty()) {
                    // Empty State
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QueueMusic,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "곡을 추가하세요",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // Songs List with reordering
                    itemsIndexed(
                        items = sortedItems,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        SetlistItemCard(
                            item = item,
                            index = index,
                            onMoveUp = if (index > 0) {
                                { viewModel.moveItem(index, index - 1) }
                            } else null,
                            onMoveDown = if (index < sortedItems.size - 1) {
                                { viewModel.moveItem(index, index + 1) }
                            } else null,
                            onDelete = {
                                viewModel.removeSongFromSetlist(item.id)
                            },
                            showSections = false,  // 편집 화면에서는 섹션 숨김
                            modifier = Modifier.animateItemPlacement()
                        )
                    }
                }
            } else {
                // New setlist - show selected songs or empty state
                if (newSetlistSongs.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QueueMusic,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "곡을 추가하세요",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // Show selected songs
                    val selectedSongs = addSongUiState.availableSongs.filter { it.id in newSetlistSongs }

                    itemsIndexed(
                        items = selectedSongs,
                        key = { _, song -> song.id }
                    ) { index, song ->
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.md),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Song number
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                // Song title
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                    ) {
                                        song.key?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                        song.tempo?.let { Text("♩ = $it", style = MaterialTheme.typography.bodySmall) }
                                    }
                                }

                                // Move up button
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val list = newSetlistSongs.toMutableList()
                                            val temp = list[index]
                                            list[index] = list[index - 1]
                                            list[index - 1] = temp
                                            newSetlistSongs = list
                                        }
                                    },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "위로"
                                    )
                                }

                                // Move down button
                                IconButton(
                                    onClick = {
                                        if (index < selectedSongs.size - 1) {
                                            val list = newSetlistSongs.toMutableList()
                                            val temp = list[index]
                                            list[index] = list[index + 1]
                                            list[index + 1] = temp
                                            newSetlistSongs = list
                                        }
                                    },
                                    enabled = index < selectedSongs.size - 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "아래로"
                                    )
                                }

                                // Delete button
                                IconButton(
                                    onClick = {
                                        newSetlistSongs = newSetlistSongs - song.id
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "삭제",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = performanceDate?.time ?: System.currentTimeMillis()
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            performanceDate = Date(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("확인")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("취소")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Add Song Bottom Sheet
    if (showAddSongSheet) {
        LaunchedEffect(Unit) {
            println("DEBUG: ModalBottomSheet opened")
            println("DEBUG: Available songs: ${addSongUiState.availableSongs.size}")
            println("DEBUG: Current setlist: ${detailUiState.setlist?.title}")
        }

        ModalBottomSheet(
            onDismissRequest = {
                println("DEBUG: ModalBottomSheet dismissed")
                showAddSongSheet = false
                selectedSongIds = emptyList()
            },
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.xl)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "곡 추가",
                        style = MaterialTheme.typography.titleLarge
                    )
                    // 더 큰 버튼으로 변경
                    Button(
                        onClick = {
                            println("DEBUG: ==================== ADD BUTTON CLICKED ====================")
                            println("DEBUG: selectedSongIds = $selectedSongIds")
                            println("DEBUG: selectedSongIds.size = ${selectedSongIds.size}")
                            println("DEBUG: selectedSongIds.isEmpty() = ${selectedSongIds.isEmpty()}")
                            Toast.makeText(context, "추가 버튼 클릭됨!", Toast.LENGTH_SHORT).show()
                            addSelectedSongsToSetlist()
                        },
                        enabled = true,  // 디버깅을 위해 항상 활성화
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("추가 (${selectedSongIds.size})")
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.md))

                // Search Bar
                OutlinedTextField(
                    value = addSongUiState.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    placeholder = { Text("곡 검색...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null
                        )
                    }
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                // Available Songs List (excluding already added songs)
                val existingSongIds = if (isEditMode) {
                    detailUiState.setlist?.items?.map { it.originalSongId }?.toSet() ?: emptySet()
                } else {
                    newSetlistSongs.toSet()
                }

                val filteredSongs = if (addSongUiState.searchQuery.isBlank()) {
                    addSongUiState.availableSongs.filter { it.id !in existingSongIds }
                } else {
                    addSongUiState.availableSongs
                        .filter { it.id !in existingSongIds }
                        .filter { song ->
                            song.title.contains(addSongUiState.searchQuery, ignoreCase = true) ||
                                    song.key?.contains(addSongUiState.searchQuery, ignoreCase = true) == true
                        }
                }

                if (filteredSongs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (addSongUiState.searchQuery.isBlank()) {
                                "추가할 수 있는 곡이 없습니다"
                            } else {
                                "검색 결과가 없습니다"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp),
                        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        items(
                            items = filteredSongs,
                            key = { it.id }
                        ) { song ->
                            val isSelected = song.id in selectedSongIds
                            val selectionOrder = if (isSelected) selectedSongIds.indexOf(song.id) + 1 else null

                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    tonalElevation = if (isSelected) 4.dp else 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SongCard(
                                        song = song,
                                        onClick = {
                                            println("DEBUG: Song clicked: ${song.title}, id: ${song.id}")
                                            selectedSongIds = if (isSelected) {
                                                println("DEBUG: Deselecting song")
                                                selectedSongIds - song.id
                                            } else {
                                                println("DEBUG: Selecting song")
                                                selectedSongIds + song.id
                                            }
                                            println("DEBUG: Updated selectedSongIds: $selectedSongIds")
                                        }
                                    )
                                }

                                // 선택 순서 숫자 표시
                                if (selectionOrder != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .padding(end = Spacing.lg)
                                            .size(32.dp)
                                            .background(
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = MaterialTheme.shapes.small
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectionOrder.toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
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
}

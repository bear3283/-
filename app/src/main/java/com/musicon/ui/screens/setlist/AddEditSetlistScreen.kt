package com.musicon.ui.screens.setlist

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SetlistItem
import com.musicon.ui.components.SetlistItemCard
import com.musicon.ui.components.SongCard
import com.musicon.ui.components.dragHandle
import com.musicon.ui.components.draggableItem
import com.musicon.ui.components.rememberDragDropListState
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
    val customizationViewModel: com.musicon.ui.screens.settings.SectionCustomizationViewModel = hiltViewModel()
    val customizations by customizationViewModel.customizations.collectAsState()
    val dateFormat = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())

    // Load existing setlist data and available songs
    LaunchedEffect(setlistId) {
        setlistId?.let {
            viewModel.loadSetlist(it)
        }
        viewModel.loadAvailableSongs()
    }

    // Update fields when setlist is loaded
    // 콘티 객체가 아니라 ID가 바뀔 때만 채운다. 곡 순서를 바꿀 때마다 setlist가 새로
    // 만들어지는데, 그때마다 다시 채우면 입력 중이던 제목·메모가 저장값으로 되돌아간다.
    LaunchedEffect(detailUiState.setlist?.id) {
        detailUiState.setlist?.let { setlist ->
            title = setlist.title
            notes = setlist.notes ?: ""
            performanceDate = setlist.performanceDate
        }
    }

    val moveUpLabel = stringResource(R.string.move_up_item)
    val moveDownLabel = stringResource(R.string.move_down_item)

    // 곡 순서 드래그 상태. 목록에 제목·날짜·메모 같은 고정 항목이 섞여 있으므로
    // 곡 항목(key가 UUID인 것)만 끌 수 있게 한다.
    val listState = rememberLazyListState()
    val dragDropState = rememberDragDropListState(
        listState = listState,
        isDraggable = { it is UUID },
        onDragEnd = { if (isEditMode) viewModel.commitItemOrder() },
        onMove = { fromKey, toKey ->
            if (isEditMode) {
                val items = viewModel.detailUiState.value.setlist?.items
                    ?.sortedBy { it.order }.orEmpty()
                val from = items.indexOfFirst { it.id == fromKey }
                val to = items.indexOfFirst { it.id == toKey }
                if (from >= 0 && to >= 0) viewModel.moveItemLocal(from, to)
            } else {
                val list = newSetlistSongs.toMutableList()
                val from = list.indexOfFirst { it == fromKey }
                val to = list.indexOfFirst { it == toKey }
                if (from >= 0 && to >= 0) {
                    list.add(to, list.removeAt(from))
                    newSetlistSongs = list
                }
            }
        }
    )

    fun validateAndSave() {
        titleError = null

        if (title.isBlank()) {
            titleError = context.getString(R.string.title_hint)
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
                // newSetlistSongs가 화면에 보이는 순서다.
                // availableSongs.filter를 쓰면 곡 목록의 원래 순서(최신순)로 저장돼
                // 사용자가 끌어서 맞춘 순서가 통째로 무시된다.
                val selectedSongs = newSetlistSongs.mapNotNull { id ->
                    addSongUiState.availableSongs.find { it.id == id }
                }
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
            Toast.makeText(context, context.getString(R.string.select_songs_prompt), Toast.LENGTH_SHORT).show()
            return
        }

        if (isEditMode) {
            // 편집 모드: 기존 콘티에 곡 추가
            val currentSetlist = detailUiState.setlist

            if (currentSetlist == null) {
                Toast.makeText(context, context.getString(R.string.loading_setlist), Toast.LENGTH_SHORT).show()
                return
            }

            // 고른 순서대로 붙인다(selectedSongIds가 선택 순서를 담고 있다)
            val selectedSongs = selectedSongIds.mapNotNull { id ->
                addSongUiState.availableSongs.find { it.id == id }
            }

            if (selectedSongs.isEmpty()) {
                Toast.makeText(context, context.getString(R.string.selected_song_not_found), Toast.LENGTH_SHORT).show()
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

            Toast.makeText(context, context.getString(R.string.songs_added, selectedSongs.size), Toast.LENGTH_SHORT).show()
            viewModel.saveSetlist(updatedSetlist, isUpdate = true)
        } else {
            // 새 콘티 생성 모드: 선택한 곡을 newSetlistSongs에 추가
            newSetlistSongs = newSetlistSongs + selectedSongIds
            Toast.makeText(context, context.getString(R.string.songs_added, selectedSongIds.size), Toast.LENGTH_SHORT).show()
        }

        selectedSongIds = emptyList()
        showAddSongSheet = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) stringResource(R.string.edit_setlist) else stringResource(R.string.new_setlist)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { validateAndSave() }) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.action_save)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            state = listState,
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
                    label = { Text(stringResource(R.string.setlist_title_required)) },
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
                                text = stringResource(R.string.performance_date),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = performanceDate?.let { dateFormat.format(it) } ?: stringResource(R.string.select_date),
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
                    label = { Text(stringResource(R.string.label_notes)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Spacing.xxl * 4),
                    placeholder = { Text(stringResource(R.string.setlist_notes_hint)) },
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
                        text = stringResource(R.string.song_list),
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
                        Text(stringResource(R.string.add_song))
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
                                    text = stringResource(R.string.add_songs_prompt),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // Songs List — 손잡이를 끌어서 순서 변경
                    itemsIndexed(
                        items = sortedItems,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        SetlistItemCard(
                            item = item,
                            index = index,
                            customizations = customizations,
                            onMoveUp = if (index > 0) {
                                { viewModel.moveItem(index, index - 1) }
                            } else null,
                            onMoveDown = if (index < sortedItems.size - 1) {
                                { viewModel.moveItem(index, index + 1) }
                            } else null,
                            onDelete = {
                                viewModel.removeSongFromSetlist(item.id)
                            },
                            dragHandleModifier = Modifier.dragHandle(dragDropState, item.id),
                            showSections = false,  // 편집 화면에서는 섹션 숨김
                            modifier = draggableItem(dragDropState, item.id)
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
                                    text = stringResource(R.string.add_songs_prompt),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // Show selected songs in the order they were added (preserving newSetlistSongs order)
                    val selectedSongs = newSetlistSongs.mapNotNull { id ->
                        addSongUiState.availableSongs.find { it.id == id }
                    }

                    itemsIndexed(
                        items = selectedSongs,
                        key = { _, song -> song.id }
                    ) { index, song ->
                        // 순서 바꾸기 접근성 동작(TalkBack) — 화면에는 손잡이만 보인다
                        fun moveTo(target: Int) {
                            if (target !in newSetlistSongs.indices) return
                            val list = newSetlistSongs.toMutableList()
                            list.add(target, list.removeAt(index))
                            newSetlistSongs = list
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(draggableItem(dragDropState, song.id))
                                .semantics {
                                    customActions = buildList {
                                        if (index > 0) add(
                                            CustomAccessibilityAction(moveUpLabel) { moveTo(index - 1); true }
                                        )
                                        if (index < selectedSongs.size - 1) add(
                                            CustomAccessibilityAction(moveDownLabel) { moveTo(index + 1); true }
                                        )
                                    }
                                }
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

                                // Delete button
                                IconButton(
                                    onClick = {
                                        newSetlistSongs = newSetlistSongs - song.id
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }

                                // Drag handle — 끌어서 순서 변경
                                Box(
                                    modifier = Modifier
                                        .dragHandle(dragDropState, song.id)
                                        .size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = stringResource(R.string.drag_to_reorder),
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
                    Text(stringResource(R.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Add Song Bottom Sheet
    if (showAddSongSheet) {
        ModalBottomSheet(
            onDismissRequest = {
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
                        text = stringResource(R.string.add_song),
                        style = MaterialTheme.typography.titleLarge
                    )
                    // 더 큰 버튼으로 변경
                    Button(
                        onClick = {
                            addSelectedSongsToSetlist()
                        },
                        enabled = selectedSongIds.isNotEmpty(),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.add_count, selectedSongIds.size))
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
                    placeholder = { Text(stringResource(R.string.search_songs_hint)) },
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
                                stringResource(R.string.no_songs_to_add)
                            } else {
                                stringResource(R.string.no_search_results)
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
                                            selectedSongIds = if (isSelected) {
                                                selectedSongIds - song.id
                                            } else {
                                                selectedSongIds + song.id
                                            }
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

package com.musicon.ui.screens.setlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.musicon.R
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.domain.model.SetlistItem
import com.musicon.domain.model.SetlistItemSection
import com.musicon.domain.model.Song
import com.musicon.domain.model.SongSection
import com.musicon.ui.components.SongStructureEditor
import com.musicon.ui.components.image.SheetMusicImagePicker
import com.musicon.ui.screens.song.KeyPickerField
import com.musicon.ui.screens.song.TempoPickerField
import com.musicon.ui.screens.song.TimeSignaturePickerField
import com.musicon.ui.screens.settings.SectionCustomizationViewModel
import com.musicon.ui.theme.Spacing
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSetlistItemScreen(
    setlistId: UUID,
    itemId: UUID,
    onNavigateBack: () -> Unit,
    viewModel: SetlistViewModel = hiltViewModel(),
    sectionCustomizationViewModel: SectionCustomizationViewModel = hiltViewModel()
) {
    var title by remember { mutableStateOf("") }
    var tempo by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var timeSignature by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var youtubeLink by remember { mutableStateOf("") }
    var sections by remember { mutableStateOf<List<SongSection>>(emptyList()) }
    var sheetMusicImages by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var originalSongId by remember { mutableStateOf<UUID?>(null) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var tempoError by remember { mutableStateOf<String?>(null) }

    val detailUiState by viewModel.detailUiState.collectAsState()
    val customizations by sectionCustomizationViewModel.customizations.collectAsState()
    val context = LocalContext.current

    // Load setlist
    LaunchedEffect(setlistId) {
        viewModel.loadSetlist(setlistId)
    }

    // Load item data
    LaunchedEffect(detailUiState.setlist) {
        detailUiState.setlist?.items?.find { it.id == itemId }?.let { item ->
            title = item.title
            tempo = item.tempo?.toString() ?: ""
            key = item.key ?: ""
            timeSignature = item.timeSignature ?: ""
            notes = item.notes ?: ""
            youtubeLink = item.youtubeLink ?: ""
            originalSongId = item.originalSongId

            // Convert SetlistItemSection to SongSection for editing
            sections = item.sections.map { itemSection ->
                SongSection(
                    songId = UUID.randomUUID(), // Dummy ID, not used
                    type = itemSection.type,
                    order = itemSection.order,
                    customLabel = itemSection.customLabel,
                    customName = itemSection.customName
                )
            }

            // Load sheet music images from original song (read-only)
            originalSongId?.let { songId ->
                detailUiState.songsData[songId]?.let { song ->
                    sheetMusicImages = song.sheetMusicImages
                }
            }
        }
    }

    fun validateAndSave() {
        titleError = null
        tempoError = null

        if (title.isBlank()) {
            titleError = context.getString(R.string.title_hint)
            return
        }

        val tempoInt = tempo.toIntOrNull()
        if (tempo.isNotBlank() && (tempoInt == null || tempoInt !in Song.MIN_TEMPO..Song.MAX_TEMPO)) {
            tempoError = context.getString(R.string.tempo_range, Song.MIN_TEMPO, Song.MAX_TEMPO)
            return
        }

        val setlist = detailUiState.setlist ?: return
        val currentItem = setlist.items.find { it.id == itemId } ?: return

        // Convert SongSection back to SetlistItemSection
        val updatedSections = sections.map { songSection ->
            SetlistItemSection(
                setlistItemId = itemId,
                type = songSection.type,
                order = songSection.order,
                customLabel = songSection.customLabel,
                customName = songSection.customName
            )
        }

        // Update the specific item
        val updatedItem = currentItem.copy(
            title = title,
            tempo = tempoInt,
            key = key.ifBlank { null },
            timeSignature = timeSignature.ifBlank { null },
            notes = notes.ifBlank { null },
            youtubeLink = youtubeLink.ifBlank { null },
            sections = updatedSections
        )

        // Update setlist with modified item
        val updatedItems = setlist.items.map { item ->
            if (item.id == itemId) updatedItem else item
        }

        val updatedSetlist = setlist.copy(items = updatedItems)

        viewModel.saveSetlist(updatedSetlist, isUpdate = true)
        onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_setlist_song)) },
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
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                Text(
                    text = stringResource(R.string.setlist_item_edit_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.sm)
                )
            }

            // Title
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = null
                    },
                    label = { Text(stringResource(R.string.song_title_required)) },
                    modifier = Modifier.fillMaxWidth(),
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    singleLine = true
                )
            }

            // Music Info: Tempo, Key, Time Signature in one row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    // Tempo Picker
                    TempoPickerField(
                        value = tempo,
                        onValueChange = {
                            tempo = it
                            tempoError = null
                        },
                        isError = tempoError != null,
                        errorText = tempoError,
                        modifier = Modifier.weight(1f)
                    )

                    // Key Picker
                    KeyPickerField(
                        value = key,
                        onValueChange = { key = it },
                        modifier = Modifier.weight(1f)
                    )

                    // Time Signature Picker
                    TimeSignaturePickerField(
                        value = timeSignature,
                        onValueChange = { timeSignature = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Song Structure
            item {
                SongStructureEditor(
                    songId = itemId,
                    sections = sections,
                    onSectionsChanged = { sections = it },
                    customizations = customizations
                )
            }

            // YouTube Link
            item {
                OutlinedTextField(
                    value = youtubeLink,
                    onValueChange = { youtubeLink = it },
                    label = { Text(stringResource(R.string.youtube_link)) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://youtube.com/watch?v=...") },
                    singleLine = true
                )
            }

            // Sheet Music Images (read-only from original song)
            if (sheetMusicImages.isNotEmpty()) {
                item {
                    SheetMusicImagePicker(
                        images = sheetMusicImages,
                        onImagesChanged = { } // Read-only - buttons will be visible but non-functional
                    )
                }
            }

            // Notes
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.memo)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    placeholder = { Text(stringResource(R.string.memo_hint)) },
                    maxLines = 5
                )
            }

            // Bottom spacing
            item {
                Spacer(modifier = Modifier.height(Spacing.xl))
            }
        }
    }
}

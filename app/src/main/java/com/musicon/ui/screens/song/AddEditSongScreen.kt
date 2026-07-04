package com.musicon.ui.screens.song

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.domain.model.Song
import com.musicon.domain.model.SongSection
import com.musicon.ui.components.SongStructureEditor
import com.musicon.ui.components.TapTempoButton
import com.musicon.ui.components.image.SheetMusicImagePicker
import com.musicon.ui.screens.settings.SectionCustomizationViewModel
import com.musicon.ui.theme.Spacing
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSongScreen(
    songId: UUID? = null,
    onNavigateBack: () -> Unit,
    viewModel: SongViewModel = hiltViewModel(),
    sectionCustomizationViewModel: SectionCustomizationViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    // Generate stable song ID for new songs
    val stableSongId = remember { songId ?: UUID.randomUUID() }

    var title by remember { mutableStateOf("") }
    var tempo by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var timeSignature by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var youtubeLink by remember { mutableStateOf("") }
    var sections by remember { mutableStateOf<List<SongSection>>(emptyList()) }
    var sheetMusicImages by remember { mutableStateOf<List<ByteArray>>(emptyList()) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var tempoError by remember { mutableStateOf<String?>(null) }

    val isEditMode = songId != null
    val uiState by viewModel.detailUiState.collectAsState()
    val customizations by sectionCustomizationViewModel.customizations.collectAsState()

    // Load existing song data
    LaunchedEffect(songId) {
        songId?.let {
            viewModel.loadSong(it)
        }
    }

    // Update fields when song is loaded
    LaunchedEffect(uiState.song) {
        uiState.song?.let { song ->
            title = song.title
            tempo = song.tempo?.toString() ?: ""
            key = song.key ?: ""
            timeSignature = song.timeSignature ?: ""
            notes = song.notes ?: ""
            youtubeLink = song.youtubeLink ?: ""
            sections = song.sections
            sheetMusicImages = song.sheetMusicImages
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

        val song = if (isEditMode) {
            uiState.song!!.copy(
                title = title,
                tempo = tempoInt,
                key = key.ifBlank { null },
                timeSignature = timeSignature.ifBlank { null },
                notes = notes.ifBlank { null },
                youtubeLink = youtubeLink.ifBlank { null },
                sections = sections,
                sheetMusicImages = sheetMusicImages
            )
        } else {
            Song(
                id = stableSongId,
                title = title,
                tempo = tempoInt,
                key = key.ifBlank { null },
                timeSignature = timeSignature.ifBlank { null },
                notes = notes.ifBlank { null },
                youtubeLink = youtubeLink.ifBlank { null },
                sections = sections,
                sheetMusicImages = sheetMusicImages
            )
        }

        viewModel.saveSong(song, isEditMode)
        onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) stringResource(R.string.edit_song) else stringResource(R.string.new_song)) },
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
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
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

            // Tempo, Key, Time Signature in one row with pickers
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
                    songId = stableSongId,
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

            // Sheet Music Images
            item {
                SheetMusicImagePicker(
                    images = sheetMusicImages,
                    onImagesChanged = { sheetMusicImages = it }
                )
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
                    placeholder = { Text(stringResource(R.string.notes_hint)) },
                    maxLines = 8
                )
            }

            // Help Text
            item {
                Text(
                    text = stringResource(R.string.required_fields),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TempoPickerField(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean = false,
    errorText: String? = null,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = if (value.isBlank()) "" else "$value BPM",
        onValueChange = { },
        label = { Text(stringResource(R.string.label_tempo)) },
        modifier = modifier
            .fillMaxWidth()
            .clickable { showDialog = true },
        readOnly = true,
        enabled = false,
        isError = isError,
        supportingText = errorText?.let { { Text(it) } },
        colors = OutlinedTextFieldDefaults.colors(
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledBorderColor = MaterialTheme.colorScheme.outline,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        singleLine = true
    )

    if (showDialog) {
        TempoPickerDialog(
            initialTempo = value.toIntOrNull() ?: 100,
            onDismiss = { showDialog = false },
            onConfirm = { tempo ->
                onValueChange(tempo.toString())
                showDialog = false
            }
        )
    }
}

@Composable
private fun TempoPickerDialog(
    initialTempo: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedTempo by remember { mutableStateOf(initialTempo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tempo_select)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 탭 템포 버튼 + 안내 문구
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TapTempoButton(
                        onBpmCommit = { selectedTempo = it },
                        size = 56.dp
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.tap_tempo),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.tap_tempo_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.md))

                Text(
                    text = "$selectedTempo BPM",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(Spacing.md))
                TempoWheelPicker(
                    value = selectedTempo,
                    onValueChange = { selectedTempo = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedTempo) }) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun TempoWheelPicker(
    value: Int,
    onValueChange: (Int) -> Unit
) {
    AndroidView(
        factory = { context ->
            android.widget.NumberPicker(context).apply {
                minValue = Song.MIN_TEMPO
                maxValue = Song.MAX_TEMPO
                this.value = value.coerceIn(Song.MIN_TEMPO, Song.MAX_TEMPO)
                wrapSelectorWheel = false
                setOnValueChangedListener { _, _, newVal ->
                    onValueChange(newVal)
                }
            }
        },
        update = { picker ->
            // 탭 템포로 값이 변경될 때 NumberPicker도 동기화
            val clamped = value.coerceIn(Song.MIN_TEMPO, Song.MAX_TEMPO)
            if (picker.value != clamped) {
                picker.value = clamped
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyPickerField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    // Common musical keys (major keys with sharps and flats)
    val keyOptions = listOf(
        "C", "C#", "D♭", "D", "D#", "E♭", "E", "F", "F#", "G♭", "G", "G#", "A♭", "A", "A#", "B♭", "B"
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(R.string.label_key)) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            readOnly = false,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            singleLine = true
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            keyOptions.forEach { key ->
                DropdownMenuItem(
                    text = { Text(key) },
                    onClick = {
                        onValueChange(key)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSignaturePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    // Common time signatures
    val timeSignatureOptions = listOf(
        "2/4", "3/4", "4/4", "5/4", "6/8", "7/8", "9/8", "12/8"
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(R.string.label_time_signature)) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            readOnly = false,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            singleLine = true
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            timeSignatureOptions.forEach { signature ->
                DropdownMenuItem(
                    text = { Text(signature) },
                    onClick = {
                        onValueChange(signature)
                        expanded = false
                    }
                )
            }
        }
    }
}

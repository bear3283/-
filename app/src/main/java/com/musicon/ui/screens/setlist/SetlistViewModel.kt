package com.musicon.ui.screens.setlist

import android.content.Context
import com.musicon.ui.screens.settings.pdfExportDataStore
import com.musicon.ui.screens.settings.PDFExportSettingsViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.repository.SetlistRepository
import com.musicon.data.repository.SongRepository
import com.musicon.data.repository.SectionCustomizationRepository
import com.musicon.data.repository.TagRepository
import com.musicon.data.repository.FolderRepository
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SetlistItemSection
import com.musicon.domain.model.SongSection
import com.musicon.domain.model.Song
import com.musicon.domain.model.Tag
import com.musicon.domain.model.Folder
import com.musicon.domain.model.SetlistSortOption
import com.musicon.domain.model.SetlistFilterState
import com.musicon.domain.model.FilterMode
import com.musicon.domain.model.PdfLayout
import com.musicon.domain.usecase.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import com.musicon.util.PdfDocumentGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class SetlistListUiState(
    val setlists: List<Setlist> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val sortOption: SetlistSortOption = SetlistSortOption.NEWEST,
    val filterState: SetlistFilterState = SetlistFilterState(),
    val availableTags: List<Tag> = emptyList(),
    val availableFolders: List<Folder> = emptyList(),
    val setlistTags: Map<UUID, List<Tag>> = emptyMap()
)

data class SetlistDetailUiState(
    val setlist: Setlist? = null,
    val songsData: Map<UUID, Song> = emptyMap(), // originalSongId -> Song
    val isLoading: Boolean = false,
    val error: String? = null,
    val pdfGenerating: Boolean = false,
    val generatedPdfFile: File? = null
)

data class AddSongToSetlistUiState(
    val availableSongs: List<Song> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SetlistViewModel @Inject constructor(
    private val getAllSetlistsUseCase: GetAllSetlistsUseCase,
    private val getSetlistByIdUseCase: GetSetlistByIdUseCase,
    private val saveSetlistUseCase: SaveSetlistUseCase,
    private val deleteSetlistUseCase: DeleteSetlistUseCase,
    private val getAllSongsUseCase: GetAllSongsUseCase,
    private val songRepository: SongRepository,
    private val setlistRepository: SetlistRepository,
    private val sectionCustomizationRepository: SectionCustomizationRepository,
    private val tagRepository: TagRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    private val _listUiState = MutableStateFlow(SetlistListUiState())
    val listUiState: StateFlow<SetlistListUiState> = _listUiState.asStateFlow()

    private val _detailUiState = MutableStateFlow(SetlistDetailUiState())
    val detailUiState: StateFlow<SetlistDetailUiState> = _detailUiState.asStateFlow()

    private val _addSongUiState = MutableStateFlow(AddSongToSetlistUiState())
    val addSongUiState: StateFlow<AddSongToSetlistUiState> = _addSongUiState.asStateFlow()

    // Raw data from database
    private val _allSetlists = MutableStateFlow<List<Setlist>>(emptyList())
    private val _setlistTagsMap = MutableStateFlow<Map<UUID, List<Tag>>>(emptyMap())

    init {
        loadSetlists()
        loadTagsAndFolders()
    }

    private fun loadTagsAndFolders() {
        viewModelScope.launch {
            tagRepository.getAllTags().collect { tags ->
                _listUiState.update { it.copy(availableTags = tags) }
            }
        }
        viewModelScope.launch {
            folderRepository.getAllFolders().collect { folders ->
                _listUiState.update { it.copy(availableFolders = folders) }
            }
        }
    }

    private fun loadSetlistTags(setlists: List<Setlist>) {
        viewModelScope.launch {
            val tagsMap = mutableMapOf<UUID, List<Tag>>()
            setlists.forEach { setlist ->
                tagRepository.getTagsForSetlist(setlist.id).first().let { tags ->
                    tagsMap[setlist.id] = tags
                }
            }
            _setlistTagsMap.value = tagsMap
            _listUiState.update { it.copy(setlistTags = tagsMap) }
        }
    }

    private fun loadSetlists() {
        viewModelScope.launch {
            _listUiState.update { it.copy(isLoading = true) }
            getAllSetlistsUseCase()
                .catch { e ->
                    _listUiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unknown error"
                        )
                    }
                }
                .collect { setlists ->
                    _allSetlists.value = setlists
                    loadSetlistTags(setlists)
                    updateFilteredSetlists()
                    _listUiState.update { it.copy(isLoading = false, error = null) }
                }
        }
    }

    private fun updateFilteredSetlists() {
        val setlists = _allSetlists.value
        val state = _listUiState.value
        val setlistTags = _setlistTagsMap.value

        // Apply filters
        var filteredSetlists = setlists

        // Filter by favorites
        if (state.filterState.showFavoritesOnly) {
            filteredSetlists = filteredSetlists.filter { it.isFavorite }
        }

        // Filter by folder
        state.filterState.selectedFolderId?.let { folderId ->
            filteredSetlists = filteredSetlists.filter { it.folderId == folderId }
        }

        // Filter by tags
        if (state.filterState.selectedTags.isNotEmpty()) {
            val selectedTagIds = state.filterState.selectedTags.map { it.id }.toSet()
            filteredSetlists = when (state.filterState.tagFilterMode) {
                FilterMode.OR -> filteredSetlists.filter { setlist ->
                    val tags = setlistTags[setlist.id] ?: emptyList()
                    tags.any { it.id in selectedTagIds }
                }
                FilterMode.AND -> filteredSetlists.filter { setlist ->
                    val tags = setlistTags[setlist.id] ?: emptyList()
                    val tagIds = tags.map { it.id }.toSet()
                    selectedTagIds.all { it in tagIds }
                }
            }
        }

        // Apply search query
        if (state.searchQuery.isNotBlank()) {
            filteredSetlists = filteredSetlists.filter { setlist ->
                setlist.title.contains(state.searchQuery, ignoreCase = true) ||
                        setlist.notes?.contains(state.searchQuery, ignoreCase = true) == true
            }
        }

        // Apply sorting
        val sortedSetlists = when (state.sortOption) {
            SetlistSortOption.NEWEST -> filteredSetlists.sortedByDescending { it.createdAt }
            SetlistSortOption.OLDEST -> filteredSetlists.sortedBy { it.createdAt }
            SetlistSortOption.TITLE_ASC -> filteredSetlists.sortedBy { it.title.lowercase() }
            SetlistSortOption.TITLE_DESC -> filteredSetlists.sortedByDescending { it.title.lowercase() }
            SetlistSortOption.PERFORMANCE_DATE -> filteredSetlists.sortedByDescending { it.performanceDate ?: it.createdAt }
            SetlistSortOption.FAVORITES_FIRST -> filteredSetlists.sortedByDescending { it.isFavorite }
        }

        _listUiState.update { it.copy(setlists = sortedSetlists) }
    }

    fun loadSetlist(setlistId: UUID) {
        viewModelScope.launch {
            _detailUiState.update { it.copy(isLoading = true) }
            getSetlistByIdUseCase(setlistId)
                .catch { e ->
                    _detailUiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unknown error"
                        )
                    }
                }
                .collect { setlist ->
                    // Load original songs data for all items
                    val songsData = mutableMapOf<UUID, Song>()
                    setlist?.items?.forEach { item ->
                        songRepository.getSongById(item.originalSongId)?.let { song ->
                            songsData[item.originalSongId] = song
                        }
                    }

                    _detailUiState.update {
                        it.copy(
                            setlist = setlist,
                            songsData = songsData,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun loadAvailableSongs() {
        viewModelScope.launch {
            _addSongUiState.update { it.copy(isLoading = true) }
            getAllSongsUseCase()
                .catch { e ->
                    _addSongUiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unknown error"
                        )
                    }
                }
                .collect { songs ->
                    _addSongUiState.update {
                        it.copy(
                            availableSongs = songs,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun saveSetlist(setlist: Setlist, isUpdate: Boolean = false) {
        viewModelScope.launch {
            try {
                saveSetlistUseCase(setlist, isUpdate)
                // Immediately update UI with the saved data
                if (isUpdate) {
                    // Load complete setlist with sections from database
                    val updatedSetlist = getSetlistByIdUseCase.invoke(setlist.id).first()

                    // Load song data
                    val songsData = mutableMapOf<UUID, Song>()
                    updatedSetlist?.items?.forEach { item ->
                        songRepository.getSongById(item.originalSongId)?.let { song ->
                            songsData[item.originalSongId] = song
                        }
                    }

                    _detailUiState.update {
                        it.copy(
                            setlist = updatedSetlist,
                            songsData = songsData
                        )
                    }
                }
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(error = e.message ?: "Failed to save setlist")
                }
            }
        }
    }

    /** 콘티 상세에서 특정 곡(아이템)의 구조를 곡 상세처럼 인라인 편집 → 저장. */
    fun updateItemSections(itemId: UUID, newSections: List<SongSection>) {
        val setlist = _detailUiState.value.setlist ?: return
        val converted = newSections.mapIndexed { idx, s ->
            SetlistItemSection(
                setlistItemId = itemId,
                type = s.type,
                order = idx,
                customLabel = s.customLabel,
                customName = s.customName
            )
        }
        val updatedItems = setlist.items.map { item ->
            if (item.id == itemId) item.copy(sections = converted) else item
        }
        saveSetlist(setlist.copy(items = updatedItems), isUpdate = true)
    }

    fun deleteSetlist(setlist: Setlist) {
        viewModelScope.launch {
            try {
                deleteSetlistUseCase(setlist)
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "Failed to delete setlist")
                }
            }
        }
    }

    fun deleteMultipleSetlists(setlists: List<Setlist>) {
        viewModelScope.launch {
            try {
                setlists.forEach { deleteSetlistUseCase(it) }
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "Failed to delete setlists")
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _addSongUiState.update { it.copy(searchQuery = query) }
    }

    fun updateListSearchQuery(query: String) {
        _listUiState.update { it.copy(searchQuery = query) }
        updateFilteredSetlists()
    }

    fun updateSortOption(option: SetlistSortOption) {
        _listUiState.update { it.copy(sortOption = option) }
        updateFilteredSetlists()
    }

    fun toggleTagFilter(tag: Tag) {
        val currentTags = _listUiState.value.filterState.selectedTags.toMutableList()
        if (currentTags.any { it.id == tag.id }) {
            currentTags.removeAll { it.id == tag.id }
        } else {
            currentTags.add(tag)
        }
        _listUiState.update {
            it.copy(filterState = it.filterState.copy(selectedTags = currentTags))
        }
    }

    fun updateTagFilterMode(mode: FilterMode) {
        _listUiState.update {
            it.copy(filterState = it.filterState.copy(tagFilterMode = mode))
        }
    }

    fun selectFolder(folder: Folder?) {
        _listUiState.update {
            it.copy(filterState = it.filterState.copy(selectedFolderId = folder?.id))
        }
    }

    fun toggleShowFavoritesOnly() {
        _listUiState.update {
            it.copy(filterState = it.filterState.copy(
                showFavoritesOnly = !it.filterState.showFavoritesOnly
            ))
        }
        updateFilteredSetlists()
    }

    fun applyFilters() {
        updateFilteredSetlists()
    }

    fun resetFilters() {
        _listUiState.update {
            it.copy(filterState = SetlistFilterState())
        }
        updateFilteredSetlists()
    }

    fun clearError() {
        _listUiState.update { it.copy(error = null) }
        _detailUiState.update { it.copy(error = null) }
        _addSongUiState.update { it.copy(error = null) }
    }

    fun generatePdf(context: Context, layout: PdfLayout = PdfLayout.LANDSCAPE_2_COLUMN) {
        viewModelScope.launch {
            val setlist = _detailUiState.value.setlist ?: return@launch

            _detailUiState.update { it.copy(pdfGenerating = true) }

            try {
                // Collect song images and song data for all items in the setlist
                val songImages = mutableMapOf<String, List<ByteArray>>()
                val songsMap = mutableMapOf<String, Song>()

                setlist.items.forEach { item ->
                    val song = songRepository.getSongById(item.originalSongId)
                    song?.let {
                        songImages[item.originalSongId.toString()] = it.sheetMusicImages
                        songsMap[item.originalSongId.toString()] = it
                    }
                }

                // Get customizations
                val customizations = sectionCustomizationRepository.customizations.first()

                // PDF 설정: 전체 글자 크기 배율 읽기(설정 화면과 동일 DataStore)
                val textScale = context.pdfExportDataStore.data.first()[
                    PDFExportSettingsViewModel.KEY_TEXT_SCALE
                ] ?: 1f

                // Generate PDF with selected layout
                val pdfFile = PdfDocumentGenerator.generateSetlistPdf(
                    context = context,
                    setlist = setlist,
                    songImages = songImages,
                    songs = songsMap,
                    customizations = customizations,
                    layout = layout,
                    textScale = textScale
                )

                _detailUiState.update {
                    it.copy(
                        pdfGenerating = false,
                        generatedPdfFile = pdfFile
                    )
                }
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(
                        pdfGenerating = false,
                        error = "PDF 생성 실패: ${e.message}"
                    )
                }
            }
        }
    }

    fun clearGeneratedPdf() {
        _detailUiState.update { it.copy(generatedPdfFile = null) }
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            val currentSetlist = _detailUiState.value.setlist ?: return@launch

            // Create a mutable list and swap items
            val items = currentSetlist.items.sortedBy { it.order }.toMutableList()
            if (fromIndex in items.indices && toIndex in items.indices) {
                // Swap items
                val temp = items[fromIndex]
                items[fromIndex] = items[toIndex]
                items[toIndex] = temp

                // Update order for all items
                val updatedItems = items.mapIndexed { index, item ->
                    item.copy(order = index)
                }

                // Update setlist with new order
                val updatedSetlist = currentSetlist.copy(items = updatedItems)

                // Save to database
                saveSetlistUseCase(updatedSetlist, isUpdate = true)

                // Update UI state immediately for responsiveness
                _detailUiState.update { it.copy(setlist = updatedSetlist) }
            }
        }
    }

    fun removeSongFromSetlist(itemId: UUID) {
        viewModelScope.launch {
            val currentSetlist = _detailUiState.value.setlist ?: return@launch

            // Remove the item
            val updatedItems = currentSetlist.items
                .filter { it.id != itemId }
                .sortedBy { it.order }
                .mapIndexed { index, item ->
                    item.copy(order = index)
                }

            // Update setlist
            val updatedSetlist = currentSetlist.copy(items = updatedItems)

            // Save to database
            try {
                saveSetlistUseCase(updatedSetlist, isUpdate = true)
                _detailUiState.update { it.copy(setlist = updatedSetlist) }
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(error = "곡 삭제 실패: ${e.message}")
                }
            }
        }
    }

    fun toggleFavorite(setlistId: UUID) {
        viewModelScope.launch {
            try {
                setlistRepository.toggleFavorite(setlistId)
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "Failed to toggle favorite")
                }
            }
        }
    }

    fun duplicateSetlist(onSuccess: (UUID) -> Unit) {
        viewModelScope.launch {
            val currentSetlist = _detailUiState.value.setlist ?: return@launch
            try {
                val newSetlist = setlistRepository.duplicateSetlist(currentSetlist)
                onSuccess(newSetlist.id)
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(error = "콘티 복제 실패: ${e.message}")
                }
            }
        }
    }
}

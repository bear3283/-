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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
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
            // 태그는 비동기로 채워지므로, 다 읽은 뒤 한 번 더 걸러야
            // 태그 필터가 직전 상태로 한 박자 늦게 적용되지 않는다.
            updateFilteredSetlists()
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
                // 비트맵 디코딩 + 렌더링 + 파일 쓰기라 메인 스레드에서 하면 화면이 멈춘다
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfDocumentGenerator.generateSetlistPdf(
                        context = context,
                        setlist = setlist,
                        songImages = songImages,
                        songs = songsMap,
                        customizations = customizations,
                        layout = layout,
                        textScale = textScale
                    )
                }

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

    /**
     * 곡 순서를 화면에서만 바꾼다(저장하지 않음).
     *
     * 드래그로 순서를 바꾸는 동안에는 한 칸 넘어갈 때마다 호출되므로,
     * 여기서 DB에 쓰면 드래그 한 번에 수십 번 쓰기가 일어난다.
     * 저장은 손을 뗐을 때 [commitItemOrder]에서 한 번만 한다.
     */
    fun moveItemLocal(fromIndex: Int, toIndex: Int) {
        val currentSetlist = _detailUiState.value.setlist ?: return
        val items = currentSetlist.items.sortedBy { it.order }.toMutableList()
        if (fromIndex !in items.indices || toIndex !in items.indices) return
        if (fromIndex == toIndex) return

        // 자리 교환(swap)이 아니라 뽑아서 끼워넣기(move).
        // 두 칸 이상 건너뛰어도 사이 항목들의 상대 순서가 유지된다.
        items.add(toIndex, items.removeAt(fromIndex))

        val updatedItems = items.mapIndexed { index, item -> item.copy(order = index) }
        _detailUiState.update { it.copy(setlist = currentSetlist.copy(items = updatedItems)) }
    }

    /** 드래그가 끝난 뒤 현재 화면의 곡 순서를 저장한다. */
    fun commitItemOrder() {
        val currentSetlist = _detailUiState.value.setlist ?: return
        viewModelScope.launch {
            try {
                saveSetlistUseCase(currentSetlist, isUpdate = true)
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(error = e.message ?: "Failed to save order")
                }
            }
        }
    }

    /** 한 번에 옮기고 바로 저장(접근성 동작 등 단발 이동용). */
    fun moveItem(fromIndex: Int, toIndex: Int) {
        moveItemLocal(fromIndex, toIndex)
        commitItemOrder()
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

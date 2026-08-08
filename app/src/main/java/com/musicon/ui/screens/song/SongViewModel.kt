package com.musicon.ui.screens.song

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.domain.model.Song
import com.musicon.domain.model.SongSection
import com.musicon.domain.model.Tag
import com.musicon.domain.model.Folder
import com.musicon.domain.model.SongSortOption
import com.musicon.domain.model.SongFilterState
import com.musicon.domain.model.FilterMode
import com.musicon.data.repository.SongRepository
import com.musicon.data.repository.TagRepository
import com.musicon.data.repository.FolderRepository
import com.musicon.domain.usecase.DeleteSongUseCase
import com.musicon.domain.usecase.GetAllSongsUseCase
import com.musicon.domain.usecase.GetSongByIdUseCase
import com.musicon.domain.usecase.SaveSongUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SongListUiState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val sortOption: SongSortOption = SongSortOption.NEWEST,
    val filterState: SongFilterState = SongFilterState(),
    val availableTags: List<Tag> = emptyList(),
    val availableFolders: List<Folder> = emptyList(),
    val songTags: Map<UUID, List<Tag>> = emptyMap()
)

data class SongDetailUiState(
    val song: Song? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isEditing: Boolean = false
)

@HiltViewModel
class SongViewModel @Inject constructor(
    private val getAllSongsUseCase: GetAllSongsUseCase,
    private val getSongByIdUseCase: GetSongByIdUseCase,
    private val saveSongUseCase: SaveSongUseCase,
    private val deleteSongUseCase: DeleteSongUseCase,
    private val songRepository: SongRepository,
    private val tagRepository: TagRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    private val _listUiState = MutableStateFlow(SongListUiState())
    val listUiState: StateFlow<SongListUiState> = _listUiState.asStateFlow()

    private val _detailUiState = MutableStateFlow(SongDetailUiState())
    val detailUiState: StateFlow<SongDetailUiState> = _detailUiState.asStateFlow()

    // Raw data from database
    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    private val _songTagsMap = MutableStateFlow<Map<UUID, List<Tag>>>(emptyMap())

    init {
        loadSongs()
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

    private fun loadSongTags(songs: List<Song>) {
        viewModelScope.launch {
            val tagsMap = mutableMapOf<UUID, List<Tag>>()
            songs.forEach { song ->
                tagRepository.getTagsForSong(song.id).first().let { tags ->
                    tagsMap[song.id] = tags
                }
            }
            _songTagsMap.value = tagsMap
            _listUiState.update { it.copy(songTags = tagsMap) }
            // 태그는 비동기로 채워지므로, 다 읽은 뒤 한 번 더 걸러야
            // 태그 필터가 직전 상태로 한 박자 늦게 적용되지 않는다.
            updateFilteredSongs()
        }
    }

    private fun loadSongs() {
        viewModelScope.launch {
            _listUiState.update { it.copy(isLoading = true) }
            getAllSongsUseCase()
                .catch { e ->
                    _listUiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unknown error"
                        )
                    }
                }
                .collect { songs ->
                    _allSongs.value = songs
                    loadSongTags(songs)
                    updateFilteredSongs()
                    _listUiState.update { it.copy(isLoading = false, error = null) }
                }
        }
    }

    private fun updateFilteredSongs() {
        val songs = _allSongs.value
        val state = _listUiState.value
        val songTags = _songTagsMap.value

        // Apply filters
        var filteredSongs = songs

        // Filter by favorites
        if (state.filterState.showFavoritesOnly) {
            filteredSongs = filteredSongs.filter { it.isFavorite }
        }

        // Filter by folder
        state.filterState.selectedFolderId?.let { folderId ->
            filteredSongs = filteredSongs.filter { it.folderId == folderId }
        }

        // Filter by tags
        if (state.filterState.selectedTags.isNotEmpty()) {
            val selectedTagIds = state.filterState.selectedTags.map { it.id }.toSet()
            filteredSongs = when (state.filterState.tagFilterMode) {
                FilterMode.OR -> filteredSongs.filter { song ->
                    val tags = songTags[song.id] ?: emptyList()
                    tags.any { it.id in selectedTagIds }
                }
                FilterMode.AND -> filteredSongs.filter { song ->
                    val tags = songTags[song.id] ?: emptyList()
                    val tagIds = tags.map { it.id }.toSet()
                    selectedTagIds.all { it in tagIds }
                }
            }
        }

        // Apply search query
        if (state.searchQuery.isNotBlank()) {
            filteredSongs = filteredSongs.filter { song ->
                song.title.contains(state.searchQuery, ignoreCase = true) ||
                        song.key?.contains(state.searchQuery, ignoreCase = true) == true
            }
        }

        // Apply sorting
        val sortedSongs = when (state.sortOption) {
            SongSortOption.NEWEST -> filteredSongs.sortedByDescending { it.createdAt }
            SongSortOption.OLDEST -> filteredSongs.sortedBy { it.createdAt }
            SongSortOption.TITLE_ASC -> filteredSongs.sortedBy { it.title.lowercase() }
            SongSortOption.TITLE_DESC -> filteredSongs.sortedByDescending { it.title.lowercase() }
            SongSortOption.TEMPO_ASC -> filteredSongs.sortedBy { it.tempo ?: Int.MAX_VALUE }
            SongSortOption.TEMPO_DESC -> filteredSongs.sortedByDescending { it.tempo ?: Int.MIN_VALUE }
            SongSortOption.FAVORITES_FIRST -> filteredSongs.sortedByDescending { it.isFavorite }
        }

        _listUiState.update { it.copy(songs = sortedSongs) }
    }

    fun loadSong(songId: UUID) {
        viewModelScope.launch {
            _detailUiState.update { it.copy(isLoading = true) }
            getSongByIdUseCase(songId)
                .catch { e ->
                    _detailUiState.update {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unknown error"
                        )
                    }
                }
                .collect { song ->
                    _detailUiState.update {
                        it.copy(
                            song = song,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun saveSong(song: Song, isUpdate: Boolean = false) {
        viewModelScope.launch {
            try {
                saveSongUseCase(song, isUpdate)
            } catch (e: Exception) {
                _detailUiState.update {
                    it.copy(error = e.message ?: "Failed to save song")
                }
            }
        }
    }

    /** 곡 상세에서 인라인 편집(정보·구조)한 결과를 저장하고 화면에 즉시 반영. */
    fun updateDetailSong(updated: Song) {
        _detailUiState.update { it.copy(song = updated) }
        viewModelScope.launch {
            try {
                saveSongUseCase(updated, isUpdate = true)
            } catch (e: Exception) {
                _detailUiState.update { it.copy(error = e.message ?: "Failed to save song") }
            }
        }
    }

    fun deleteSong(song: Song) {
        viewModelScope.launch {
            try {
                deleteSongUseCase(song)
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "Failed to delete song")
                }
            }
        }
    }

    fun deleteMultipleSongs(songs: List<Song>) {
        viewModelScope.launch {
            try {
                songs.forEach { deleteSongUseCase(it) }
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "Failed to delete songs")
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _listUiState.update { it.copy(searchQuery = query) }
        updateFilteredSongs()
    }

    fun updateSortOption(option: SongSortOption) {
        _listUiState.update { it.copy(sortOption = option) }
        updateFilteredSongs()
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
        updateFilteredSongs()
    }

    fun applyFilters() {
        updateFilteredSongs()
    }

    fun resetFilters() {
        _listUiState.update {
            it.copy(filterState = SongFilterState())
        }
        updateFilteredSongs()
    }

    fun toggleEditMode() {
        _detailUiState.update { it.copy(isEditing = !it.isEditing) }
    }

    fun clearError() {
        _listUiState.update { it.copy(error = null) }
        _detailUiState.update { it.copy(error = null) }
    }

    fun toggleFavorite(songId: UUID) {
        viewModelScope.launch {
            try {
                songRepository.toggleFavorite(songId)
            } catch (e: Exception) {
                _listUiState.update {
                    it.copy(error = e.message ?: "Failed to toggle favorite")
                }
            }
        }
    }
}

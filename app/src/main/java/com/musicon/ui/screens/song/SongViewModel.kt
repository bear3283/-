package com.musicon.ui.screens.song

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.domain.model.Song
import com.musicon.domain.model.SongSection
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
    val searchQuery: String = ""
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
    private val deleteSongUseCase: DeleteSongUseCase
) : ViewModel() {

    private val _listUiState = MutableStateFlow(SongListUiState())
    val listUiState: StateFlow<SongListUiState> = _listUiState.asStateFlow()

    private val _detailUiState = MutableStateFlow(SongDetailUiState())
    val detailUiState: StateFlow<SongDetailUiState> = _detailUiState.asStateFlow()

    init {
        loadSongs()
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
                    _listUiState.update {
                        it.copy(
                            songs = songs,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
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

    fun updateSearchQuery(query: String) {
        _listUiState.update { it.copy(searchQuery = query) }
    }

    fun toggleEditMode() {
        _detailUiState.update { it.copy(isEditing = !it.isEditing) }
    }

    fun clearError() {
        _listUiState.update { it.copy(error = null) }
        _detailUiState.update { it.copy(error = null) }
    }
}

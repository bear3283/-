package com.musicon.ui.screens.setlist

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.repository.SongRepository
import com.musicon.data.repository.SectionCustomizationRepository
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.Song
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
    val error: String? = null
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
    private val sectionCustomizationRepository: SectionCustomizationRepository
) : ViewModel() {

    private val _listUiState = MutableStateFlow(SetlistListUiState())
    val listUiState: StateFlow<SetlistListUiState> = _listUiState.asStateFlow()

    private val _detailUiState = MutableStateFlow(SetlistDetailUiState())
    val detailUiState: StateFlow<SetlistDetailUiState> = _detailUiState.asStateFlow()

    private val _addSongUiState = MutableStateFlow(AddSongToSetlistUiState())
    val addSongUiState: StateFlow<AddSongToSetlistUiState> = _addSongUiState.asStateFlow()

    init {
        loadSetlists()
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
                    _listUiState.update {
                        it.copy(
                            setlists = setlists,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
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

    fun updateSearchQuery(query: String) {
        _addSongUiState.update { it.copy(searchQuery = query) }
    }

    fun clearError() {
        _listUiState.update { it.copy(error = null) }
        _detailUiState.update { it.copy(error = null) }
        _addSongUiState.update { it.copy(error = null) }
    }

    fun generatePdf(context: Context) {
        viewModelScope.launch {
            val setlist = _detailUiState.value.setlist ?: return@launch

            _detailUiState.update { it.copy(pdfGenerating = true) }

            try {
                // Collect song images for all items in the setlist
                val songImages = mutableMapOf<String, List<ByteArray>>()

                setlist.items.forEach { item ->
                    val song = songRepository.getSongById(item.originalSongId)
                    song?.let {
                        songImages[item.originalSongId.toString()] = it.sheetMusicImages
                    }
                }

                // Get customizations
                val customizations = sectionCustomizationRepository.customizations.first()

                // Generate PDF
                val pdfFile = PdfDocumentGenerator.generateSetlistPdf(
                    context = context,
                    setlist = setlist,
                    songImages = songImages,
                    customizations = customizations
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
}

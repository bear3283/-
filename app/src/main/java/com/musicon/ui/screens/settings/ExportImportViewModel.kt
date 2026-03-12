package com.musicon.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.export.MusiconExporter
import com.musicon.data.export.MusiconImporter
import com.musicon.data.repository.SetlistRepository
import com.musicon.data.repository.SongRepository
import com.musicon.domain.usecase.GetAllSetlistsUseCase
import com.musicon.domain.usecase.GetAllSongsUseCase
import com.musicon.domain.usecase.SaveSetlistUseCase
import com.musicon.domain.usecase.SaveSongUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ExportImportUiState(
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val exportedFile: File? = null,
    val importResult: ImportResultState? = null,
    val error: String? = null
)

sealed class ImportResultState {
    data class Success(val songCount: Int, val setlistCount: Int) : ImportResultState()
    data class Error(val message: String) : ImportResultState()
}

@HiltViewModel
class ExportImportViewModel @Inject constructor(
    private val getAllSongsUseCase: GetAllSongsUseCase,
    private val getAllSetlistsUseCase: GetAllSetlistsUseCase,
    private val saveSongUseCase: SaveSongUseCase,
    private val saveSetlistUseCase: SaveSetlistUseCase,
    private val songRepository: SongRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExportImportUiState())
    val uiState: StateFlow<ExportImportUiState> = _uiState.asStateFlow()

    fun exportLibrary(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, error = null) }

            try {
                val exporter = MusiconExporter(context)
                val songs = getAllSongsUseCase().first()
                val setlists = getAllSetlistsUseCase().first()

                val file = exporter.exportLibrary(songs, setlists)

                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportedFile = file
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        error = "내보내기 실패: ${e.message}"
                    )
                }
            }
        }
    }

    fun importFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, error = null) }

            try {
                val importer = MusiconImporter(context)
                val result = importer.importFromUri(uri)

                when (result) {
                    is MusiconImporter.ImportResult.Success -> {
                        // Save imported songs
                        var savedSongs = 0
                        result.songs.forEach { song ->
                            try {
                                saveSongUseCase(song, isUpdate = false)
                                savedSongs++
                            } catch (e: Exception) {
                                // Song might already exist, try update
                                try {
                                    saveSongUseCase(song, isUpdate = true)
                                    savedSongs++
                                } catch (e2: Exception) {
                                    // Skip if both fail
                                }
                            }
                        }

                        // Save imported setlists
                        var savedSetlists = 0
                        result.setlists.forEach { setlist ->
                            try {
                                saveSetlistUseCase(setlist, isUpdate = false)
                                savedSetlists++
                            } catch (e: Exception) {
                                // Setlist might already exist, try update
                                try {
                                    saveSetlistUseCase(setlist, isUpdate = true)
                                    savedSetlists++
                                } catch (e2: Exception) {
                                    // Skip if both fail
                                }
                            }
                        }

                        _uiState.update {
                            it.copy(
                                isImporting = false,
                                importResult = ImportResultState.Success(savedSongs, savedSetlists)
                            )
                        }
                    }
                    is MusiconImporter.ImportResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isImporting = false,
                                importResult = ImportResultState.Error(result.message)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        error = "가져오기 실패: ${e.message}"
                    )
                }
            }
        }
    }

    fun clearExportedFile() {
        _uiState.update { it.copy(exportedFile = null) }
    }

    fun clearImportResult() {
        _uiState.update { it.copy(importResult = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}

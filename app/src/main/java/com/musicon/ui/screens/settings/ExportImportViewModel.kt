package com.musicon.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.export.MusiconExporter
import com.musicon.data.export.MusiconImporter
import com.musicon.data.repository.SetlistRepository
import com.musicon.data.repository.SongRepository
import com.musicon.domain.model.SetlistItem
import com.musicon.domain.model.Song
import com.musicon.domain.model.SongSection
import com.musicon.domain.usecase.GetAllSetlistsUseCase
import com.musicon.domain.usecase.GetAllSongsUseCase
import com.musicon.domain.usecase.SaveSetlistUseCase
import com.musicon.domain.usecase.SaveSongUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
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
                // 내보내기는 악보 원본이 필요하므로 이미지까지 함께 읽는다
                // (목록용 getAllSongsUseCase는 이미지를 싣지 않는다)
                val songs = songRepository.getAllSongsWithImages()
                val setlists = getAllSetlistsUseCase().first()

                // ZIP 압축 + 파일 쓰기는 메인 스레드에서 하면 안 된다
                val file = withContext(Dispatchers.IO) {
                    exporter.exportLibrary(songs, setlists)
                }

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
                // ZIP 전체를 읽어 메모리에 푸는 작업 — 메인 스레드에서 하면 ANR
                val result = withContext(Dispatchers.IO) {
                    importer.importFromUri(uri)
                }

                when (result) {
                    is MusiconImporter.ImportResult.Success -> {
                        val existingSongs = getAllSongsUseCase().first()
                        // 기존 제목 수집 — 이름 충돌 시 "(N)"을 붙여 덮어쓰지 않고 항상 새로 추가
                        val usedSongTitles = existingSongs.map { it.title }.toMutableSet()
                        val usedSetlistTitles = getAllSetlistsUseCase().first().map { it.title }.toMutableSet()
                        val existingSongIds = existingSongs.map { it.id }.toSet()

                        // 가져온 곡의 옛 ID → 새로 저장된 ID.
                        // 콘티 항목의 originalSongId를 이 표로 다시 이어줘야
                        // 복원한 콘티에서 악보·곡 정보가 그대로 보인다.
                        val songIdMap = mutableMapOf<UUID, UUID>()

                        // Save imported songs — 항상 새 ID로 추가(덮어쓰기 방지)
                        var savedSongs = 0
                        result.songs.forEach { song ->
                            val newTitle = uniqueTitle(song.title, usedSongTitles)
                            usedSongTitles.add(newTitle)
                            val newId = UUID.randomUUID()
                            val copy = song.copy(
                                id = newId,
                                title = newTitle,
                                sections = song.sections.map { it.copy(id = UUID.randomUUID(), songId = newId) }
                            )
                            try {
                                saveSongUseCase(copy, isUpdate = false)
                                songIdMap[song.id] = newId
                                savedSongs++
                            } catch (e: Exception) {
                                // Skip if save fails
                            }
                        }

                        // Save imported setlists — 항상 새 ID로 추가(덮어쓰기 방지)
                        var savedSetlists = 0
                        result.setlists.forEach { setlist ->
                            val newTitle = uniqueTitle(setlist.title, usedSetlistTitles)
                            usedSetlistTitles.add(newTitle)
                            val newSetlistId = UUID.randomUUID()

                            val newItems = setlist.items.map { item ->
                                val newItemId = UUID.randomUUID()
                                val resolved = resolveSongId(
                                    item = item,
                                    songIdMap = songIdMap,
                                    existingSongIds = existingSongIds,
                                    images = result.setlistSongImages[item.originalSongId.toString()],
                                    usedSongTitles = usedSongTitles
                                )
                                if (resolved.created) savedSongs++
                                item.copy(
                                    id = newItemId,
                                    setlistId = newSetlistId,
                                    originalSongId = resolved.id,
                                    sections = item.sections.map { it.copy(id = UUID.randomUUID(), setlistItemId = newItemId) }
                                )
                            }

                            try {
                                saveSetlistUseCase(
                                    setlist.copy(id = newSetlistId, title = newTitle, items = newItems),
                                    isUpdate = false
                                )
                                savedSetlists++
                            } catch (e: Exception) {
                                // Skip if save fails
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

    private data class ResolvedSong(val id: UUID, val created: Boolean)

    /**
     * 콘티 항목이 가리키는 곡을 이 기기의 곡 ID로 잇는다.
     *
     * 1. 방금 같이 가져온 곡이면 그 새 ID로
     * 2. 이미 기기에 있는 곡이면 그대로
     * 3. 둘 다 아니면(콘티만 공유받은 경우) 항목에 담긴 정보와 ZIP 속 악보로 곡을 새로 만들어 연결
     *
     * 3번이 없으면 공유받은 콘티에서 악보가 한 장도 보이지 않는다.
     */
    private suspend fun resolveSongId(
        item: SetlistItem,
        songIdMap: MutableMap<UUID, UUID>,
        existingSongIds: Set<UUID>,
        images: List<ByteArray>?,
        usedSongTitles: MutableSet<String>
    ): ResolvedSong {
        val originalId = item.originalSongId
        songIdMap[originalId]?.let { return ResolvedSong(it, created = false) }
        if (originalId in existingSongIds) return ResolvedSong(originalId, created = false)

        val newSongId = UUID.randomUUID()
        val title = uniqueTitle(item.title, usedSongTitles)
        usedSongTitles.add(title)

        val song = Song(
            id = newSongId,
            title = title,
            tempo = item.tempo,
            key = item.key,
            timeSignature = item.timeSignature,
            notes = item.notes,
            youtubeLink = item.youtubeLink,
            sheetMusicImages = images.orEmpty(),
            sections = item.sections.sortedBy { it.order }.mapIndexed { index, section ->
                SongSection(
                    songId = newSongId,
                    type = section.type,
                    order = index,
                    customLabel = section.customLabel,
                    customName = section.customName
                )
            }
        )

        return try {
            saveSongUseCase(song, isUpdate = false)
            songIdMap[originalId] = newSongId
            ResolvedSong(newSongId, created = true)
        } catch (e: Exception) {
            // 곡 생성이 실패해도 콘티 자체는 살린다(악보만 안 보임)
            ResolvedSong(originalId, created = false)
        }
    }

    // 이름 충돌 시 "제목 (1)", "제목 (2)" ... 로 고유 제목 생성
    private fun uniqueTitle(base: String, used: Set<String>): String {
        if (base !in used) return base
        var n = 1
        while ("$base ($n)" in used) n++
        return "$base ($n)"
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

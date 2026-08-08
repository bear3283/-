package com.musicon.data.export

import android.content.Context
import android.net.Uri
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SetlistItem
import com.musicon.domain.model.SetlistItemSection
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.Song
import com.musicon.domain.model.SongSection
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.util.*
import java.util.zip.ZipInputStream

/**
 * Imports songs and setlists from ZIP files
 */
class MusiconImporter(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    sealed class ImportResult {
        data class Success(
            val songs: List<Song>,
            val setlists: List<Setlist>,
            val metadata: ExportMetadata?,
            /**
             * 콘티에 담긴 곡의 원본 ID → 악보 이미지.
             *
             * 콘티만 내보낼 때도 악보는 ZIP에 함께 담기므로(images/{originalSongId}/…),
             * 받는 쪽에 그 곡이 없으면 이 이미지로 곡을 새로 만들어 연결한다.
             */
            val setlistSongImages: Map<String, List<ByteArray>> = emptyMap()
        ) : ImportResult()

        data class Error(val message: String) : ImportResult()
    }

    /**
     * Import from a URI (from file picker)
     */
    fun importFromUri(uri: Uri): ImportResult {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                importFromStream(inputStream)
            } ?: ImportResult.Error("파일을 열 수 없습니다")
        } catch (e: Exception) {
            ImportResult.Error("가져오기 실패: ${e.message}")
        }
    }

    /**
     * Import from an InputStream
     */
    fun importFromStream(inputStream: InputStream): ImportResult {
        try {
            val zipData = mutableMapOf<String, ByteArray>()

            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        zipData[entry.name] = zis.readBytes()
                    }
                    entry = zis.nextEntry
                }
            }

            // Parse metadata if exists
            val metadata = zipData["metadata.json"]?.let {
                try {
                    json.decodeFromString<ExportMetadata>(String(it))
                } catch (e: Exception) {
                    null
                }
            }

            // Parse songs
            val songs = mutableListOf<Song>()

            // Check for single song
            zipData["song.json"]?.let { songJson ->
                val songData = json.decodeFromString<SongExportData>(String(songJson))
                // 단일 곡 내보내기는 images/sheet_N.jpg(ID 폴더 없음) 형식이므로
                // ID 폴더 형식이 비면 기본 형식으로 폴백
                val images = extractImagesForSong(songData.id, zipData)
                    .ifEmpty { extractImagesDefault(zipData) }
                songs.add(songData.toSong(images))
            }

            // Check for multiple songs
            zipData["songs.json"]?.let { songsJson ->
                val songsWrapper = json.decodeFromString<SongsExportWrapper>(String(songsJson))
                songsWrapper.songs.forEach { songData ->
                    val images = extractImagesForSong(songData.id, zipData)
                    songs.add(songData.toSong(images))
                }
            }

            // Parse setlists
            val setlists = mutableListOf<Setlist>()

            // Check for single setlist
            zipData["setlist.json"]?.let { setlistJson ->
                val setlistData = json.decodeFromString<SetlistExportData>(String(setlistJson))
                setlists.add(setlistData.toSetlist())
            }

            // Check for multiple setlists
            zipData["setlists.json"]?.let { setlistsJson ->
                val setlistsWrapper = json.decodeFromString<SetlistsExportWrapper>(String(setlistsJson))
                setlistsWrapper.setlists.forEach { setlistData ->
                    setlists.add(setlistData.toSetlist())
                }
            }

            // 콘티 항목이 가리키는 곡의 악보 — 곡 정보가 따로 없어도 살려낼 수 있게 함께 넘긴다
            val setlistSongImages = setlists
                .flatMap { it.items }
                .map { it.originalSongId.toString() }
                .distinct()
                .associateWith { songId -> extractImagesForSong(songId, zipData) }
                .filterValues { it.isNotEmpty() }

            return ImportResult.Success(songs, setlists, metadata, setlistSongImages)
        } catch (e: Exception) {
            return ImportResult.Error("파일 파싱 실패: ${e.message}")
        }
    }

    private fun extractImagesForSong(songId: String, zipData: Map<String, ByteArray>): List<ByteArray> {
        val images = mutableListOf<ByteArray>()
        var index = 0
        while (true) {
            val imageData = zipData["images/$songId/sheet_$index.jpg"]
            if (imageData != null) {
                images.add(imageData)
                index++
            } else {
                break
            }
        }
        return images
    }

    private fun extractImagesDefault(zipData: Map<String, ByteArray>): List<ByteArray> {
        val images = mutableListOf<ByteArray>()
        var index = 0
        while (true) {
            val imageData = zipData["images/sheet_$index.jpg"]
            if (imageData != null) {
                images.add(imageData)
                index++
            } else {
                break
            }
        }
        return images
    }

    private fun SongExportData.toSong(images: List<ByteArray>): Song {
        val songId = UUID.fromString(this.id)
        return Song(
            id = songId,
            title = this.title,
            tempo = this.tempo,
            key = this.key,
            timeSignature = this.timeSignature,
            notes = this.notes,
            youtubeLink = this.youtubeLink,
            isFavorite = this.isFavorite,
            sheetMusicImages = images,
            sections = this.sections.map { it.toSection(songId) },
            createdAt = Date(this.createdAt),
            updatedAt = Date(this.updatedAt)
        )
    }

    private fun SectionExportData.toSection(songId: UUID): SongSection {
        return SongSection(
            id = UUID.fromString(this.id),
            songId = songId,
            type = try { SectionType.valueOf(this.type) } catch (e: Exception) { SectionType.CUSTOM },
            customLabel = this.customLabel,
            customName = this.customName,
            order = this.order
        )
    }

    private fun SetlistExportData.toSetlist(): Setlist {
        val setlistId = UUID.fromString(this.id)
        return Setlist(
            id = setlistId,
            title = this.title,
            notes = this.notes,
            performanceDate = this.performanceDate?.let { Date(it) },
            isFavorite = this.isFavorite,
            items = this.items.map { it.toItem(setlistId) },
            createdAt = Date(this.createdAt),
            updatedAt = Date(this.updatedAt)
        )
    }

    private fun SetlistItemExportData.toItem(setlistId: UUID): SetlistItem {
        val itemId = UUID.fromString(this.id)
        return SetlistItem(
            id = itemId,
            setlistId = setlistId,
            originalSongId = UUID.fromString(this.originalSongId),
            title = this.title,
            tempo = this.tempo,
            key = this.key,
            timeSignature = this.timeSignature,
            notes = this.notes,
            youtubeLink = this.youtubeLink,
            order = this.order,
            sections = this.sections.map { it.toSection(itemId) }
        )
    }

    private fun SetlistItemSectionExportData.toSection(setlistItemId: UUID): SetlistItemSection {
        return SetlistItemSection(
            id = UUID.fromString(this.id),
            setlistItemId = setlistItemId,
            type = try { SectionType.valueOf(this.type) } catch (e: Exception) { SectionType.CUSTOM },
            customLabel = this.customLabel,
            customName = this.customName,
            order = this.order
        )
    }
}

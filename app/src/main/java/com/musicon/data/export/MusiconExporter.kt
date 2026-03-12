package com.musicon.data.export

import android.content.Context
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.Song
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exports songs and setlists to ZIP files containing JSON data and images
 */
class MusiconExporter(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    /**
     * Export a single song to a ZIP file
     */
    fun exportSong(song: Song): File {
        val timestamp = dateFormat.format(Date())
        val fileName = "song_${song.title.sanitizeFileName()}_$timestamp.musicon"
        val file = File(context.cacheDir, fileName)

        ZipOutputStream(FileOutputStream(file)).use { zos ->
            // Write song JSON
            val exportData = SongExportData.fromSong(song)
            val jsonData = json.encodeToString(exportData)
            zos.putNextEntry(ZipEntry("song.json"))
            zos.write(jsonData.toByteArray())
            zos.closeEntry()

            // Write sheet music images
            song.sheetMusicImages.forEachIndexed { index, imageData ->
                zos.putNextEntry(ZipEntry("images/sheet_$index.jpg"))
                zos.write(imageData)
                zos.closeEntry()
            }
        }

        return file
    }

    /**
     * Export multiple songs to a ZIP file
     */
    fun exportSongs(songs: List<Song>): File {
        val timestamp = dateFormat.format(Date())
        val fileName = "songs_${songs.size}_$timestamp.musicon"
        val file = File(context.cacheDir, fileName)

        ZipOutputStream(FileOutputStream(file)).use { zos ->
            // Write songs list JSON
            val exportData = songs.map { SongExportData.fromSong(it) }
            val jsonData = json.encodeToString(SongsExportWrapper(exportData))
            zos.putNextEntry(ZipEntry("songs.json"))
            zos.write(jsonData.toByteArray())
            zos.closeEntry()

            // Write images for each song
            songs.forEachIndexed { songIndex, song ->
                song.sheetMusicImages.forEachIndexed { imageIndex, imageData ->
                    zos.putNextEntry(ZipEntry("images/${song.id}/sheet_$imageIndex.jpg"))
                    zos.write(imageData)
                    zos.closeEntry()
                }
            }
        }

        return file
    }

    /**
     * Export a setlist with all its songs to a ZIP file
     */
    fun exportSetlist(setlist: Setlist, songImages: Map<UUID, List<ByteArray>>): File {
        val timestamp = dateFormat.format(Date())
        val fileName = "setlist_${setlist.title.sanitizeFileName()}_$timestamp.musicon"
        val file = File(context.cacheDir, fileName)

        ZipOutputStream(FileOutputStream(file)).use { zos ->
            // Write setlist JSON
            val exportData = SetlistExportData.fromSetlist(setlist)
            val jsonData = json.encodeToString(exportData)
            zos.putNextEntry(ZipEntry("setlist.json"))
            zos.write(jsonData.toByteArray())
            zos.closeEntry()

            // Write images for each song in the setlist
            setlist.items.forEach { item ->
                val images = songImages[item.originalSongId] ?: emptyList()
                images.forEachIndexed { imageIndex, imageData ->
                    zos.putNextEntry(ZipEntry("images/${item.originalSongId}/sheet_$imageIndex.jpg"))
                    zos.write(imageData)
                    zos.closeEntry()
                }
            }
        }

        return file
    }

    /**
     * Export entire library (all songs and setlists) to a ZIP file
     */
    fun exportLibrary(songs: List<Song>, setlists: List<Setlist>): File {
        val timestamp = dateFormat.format(Date())
        val fileName = "musicon_backup_$timestamp.musicon"
        val file = File(context.cacheDir, fileName)

        ZipOutputStream(FileOutputStream(file)).use { zos ->
            // Write songs JSON
            val songsExportData = songs.map { SongExportData.fromSong(it) }
            val songsJsonData = json.encodeToString(SongsExportWrapper(songsExportData))
            zos.putNextEntry(ZipEntry("songs.json"))
            zos.write(songsJsonData.toByteArray())
            zos.closeEntry()

            // Write setlists JSON
            val setlistsExportData = setlists.map { SetlistExportData.fromSetlist(it) }
            val setlistsJsonData = json.encodeToString(SetlistsExportWrapper(setlistsExportData))
            zos.putNextEntry(ZipEntry("setlists.json"))
            zos.write(setlistsJsonData.toByteArray())
            zos.closeEntry()

            // Write images for each song
            songs.forEach { song ->
                song.sheetMusicImages.forEachIndexed { imageIndex, imageData ->
                    zos.putNextEntry(ZipEntry("images/${song.id}/sheet_$imageIndex.jpg"))
                    zos.write(imageData)
                    zos.closeEntry()
                }
            }

            // Write metadata
            val metadata = ExportMetadata(
                version = 1,
                exportDate = System.currentTimeMillis(),
                songCount = songs.size,
                setlistCount = setlists.size
            )
            val metadataJson = json.encodeToString(metadata)
            zos.putNextEntry(ZipEntry("metadata.json"))
            zos.write(metadataJson.toByteArray())
            zos.closeEntry()
        }

        return file
    }

    private fun String.sanitizeFileName(): String {
        return this.replace(Regex("[^a-zA-Z0-9가-힣]"), "_").take(50)
    }
}

// Export data classes
@Serializable
data class ExportMetadata(
    val version: Int,
    val exportDate: Long,
    val songCount: Int,
    val setlistCount: Int
)

@Serializable
data class SongsExportWrapper(
    val songs: List<SongExportData>
)

@Serializable
data class SetlistsExportWrapper(
    val setlists: List<SetlistExportData>
)

@Serializable
data class SongExportData(
    val id: String,
    val title: String,
    val tempo: Int?,
    val key: String?,
    val timeSignature: String?,
    val notes: String?,
    val youtubeLink: String?,
    val isFavorite: Boolean,
    val sections: List<SectionExportData>,
    val createdAt: Long,
    val updatedAt: Long,
    val imageCount: Int
) {
    companion object {
        fun fromSong(song: Song): SongExportData {
            return SongExportData(
                id = song.id.toString(),
                title = song.title,
                tempo = song.tempo,
                key = song.key,
                timeSignature = song.timeSignature,
                notes = song.notes,
                youtubeLink = song.youtubeLink,
                isFavorite = song.isFavorite,
                sections = song.sections.map { SectionExportData.fromSection(it) },
                createdAt = song.createdAt.time,
                updatedAt = song.updatedAt.time,
                imageCount = song.sheetMusicImages.size
            )
        }
    }
}

@Serializable
data class SectionExportData(
    val id: String,
    val type: String,
    val customLabel: String?,
    val customName: String?,
    val order: Int
) {
    companion object {
        fun fromSection(section: com.musicon.domain.model.SongSection): SectionExportData {
            return SectionExportData(
                id = section.id.toString(),
                type = section.type.name,
                customLabel = section.customLabel,
                customName = section.customName,
                order = section.order
            )
        }
    }
}

@Serializable
data class SetlistExportData(
    val id: String,
    val title: String,
    val notes: String?,
    val performanceDate: Long?,
    val isFavorite: Boolean,
    val items: List<SetlistItemExportData>,
    val createdAt: Long,
    val updatedAt: Long
) {
    companion object {
        fun fromSetlist(setlist: Setlist): SetlistExportData {
            return SetlistExportData(
                id = setlist.id.toString(),
                title = setlist.title,
                notes = setlist.notes,
                performanceDate = setlist.performanceDate?.time,
                isFavorite = setlist.isFavorite,
                items = setlist.items.map { SetlistItemExportData.fromItem(it) },
                createdAt = setlist.createdAt.time,
                updatedAt = setlist.updatedAt.time
            )
        }
    }
}

@Serializable
data class SetlistItemExportData(
    val id: String,
    val originalSongId: String,
    val title: String,
    val tempo: Int?,
    val key: String?,
    val timeSignature: String?,
    val notes: String?,
    val youtubeLink: String?,
    val order: Int,
    val sections: List<SetlistItemSectionExportData>
) {
    companion object {
        fun fromItem(item: com.musicon.domain.model.SetlistItem): SetlistItemExportData {
            return SetlistItemExportData(
                id = item.id.toString(),
                originalSongId = item.originalSongId.toString(),
                title = item.title,
                tempo = item.tempo,
                key = item.key,
                timeSignature = item.timeSignature,
                notes = item.notes,
                youtubeLink = item.youtubeLink,
                order = item.order,
                sections = item.sections.map { SetlistItemSectionExportData.fromSection(it) }
            )
        }
    }
}

@Serializable
data class SetlistItemSectionExportData(
    val id: String,
    val type: String,
    val customLabel: String?,
    val customName: String?,
    val order: Int
) {
    companion object {
        fun fromSection(section: com.musicon.domain.model.SetlistItemSection): SetlistItemSectionExportData {
            return SetlistItemSectionExportData(
                id = section.id.toString(),
                type = section.type.name,
                customLabel = section.customLabel,
                customName = section.customName,
                order = section.order
            )
        }
    }
}

package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.musicon.domain.model.Song
import java.util.Date
import java.util.UUID

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val tempo: Int?,
    val key: String?,
    val timeSignature: String?,
    val notes: String?,
    val youtubeLink: String?,
    val folderId: String?,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(
        sections: List<SongSectionEntity> = emptyList(),
        images: List<ByteArray> = emptyList()
    ): Song {
        return Song(
            id = UUID.fromString(id),
            title = title,
            tempo = tempo,
            key = key,
            timeSignature = timeSignature,
            notes = notes,
            youtubeLink = youtubeLink,
            folderId = folderId?.let { UUID.fromString(it) },
            isFavorite = isFavorite,
            sheetMusicImages = images,
            sections = sections.map { it.toDomain() },
            createdAt = Date(createdAt),
            updatedAt = Date(updatedAt)
        )
    }

    companion object {
        fun fromDomain(song: Song): SongEntity {
            return SongEntity(
                id = song.id.toString(),
                title = song.title,
                tempo = song.tempo,
                key = song.key,
                timeSignature = song.timeSignature,
                notes = song.notes,
                youtubeLink = song.youtubeLink,
                folderId = song.folderId?.toString(),
                isFavorite = song.isFavorite,
                createdAt = song.createdAt.time,
                updatedAt = song.updatedAt.time
            )
        }
    }
}

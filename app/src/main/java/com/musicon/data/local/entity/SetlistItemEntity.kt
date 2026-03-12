package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.musicon.domain.model.SetlistItem
import java.util.UUID

@Entity(
    tableName = "setlist_items",
    foreignKeys = [
        ForeignKey(
            entity = SetlistEntity::class,
            parentColumns = ["id"],
            childColumns = ["setlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("setlistId"),
        Index(value = ["setlistId", "order"])  // ✅ Composite index for ORDER BY queries
    ]
)
data class SetlistItemEntity(
    @PrimaryKey
    val id: String,
    val setlistId: String,
    val order: Int,
    val originalSongId: String,
    val title: String,
    val tempo: Int?,
    val key: String?,
    val timeSignature: String?,
    val notes: String?,
    val youtubeLink: String?
) {
    fun toDomain(sections: List<SetlistItemSectionEntity> = emptyList()): SetlistItem {
        return SetlistItem(
            id = UUID.fromString(id),
            setlistId = UUID.fromString(setlistId),
            order = order,
            originalSongId = UUID.fromString(originalSongId),
            title = title,
            tempo = tempo,
            key = key,
            timeSignature = timeSignature,
            notes = notes,
            youtubeLink = youtubeLink,
            sections = sections.map { it.toDomain() }
        )
    }

    companion object {
        fun fromDomain(item: SetlistItem): SetlistItemEntity {
            return SetlistItemEntity(
                id = item.id.toString(),
                setlistId = item.setlistId.toString(),
                order = item.order,
                originalSongId = item.originalSongId.toString(),
                title = item.title,
                tempo = item.tempo,
                key = item.key,
                timeSignature = item.timeSignature,
                notes = item.notes,
                youtubeLink = item.youtubeLink
            )
        }
    }
}

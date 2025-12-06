package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.SongSection
import java.util.UUID

@Entity(
    tableName = "song_sections",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("songId"),
        Index(value = ["songId", "order"])  // ✅ Composite index for ORDER BY queries
    ]
)
data class SongSectionEntity(
    @PrimaryKey
    val id: String,
    val songId: String,
    val typeCode: String,
    val order: Int,
    val customLabel: String?,
    val customName: String?
) {
    fun toDomain(): SongSection {
        return SongSection(
            id = UUID.fromString(id),
            songId = UUID.fromString(songId),
            type = SectionType.fromCode(typeCode),
            order = order,
            customLabel = customLabel,
            customName = customName
        )
    }

    companion object {
        fun fromDomain(section: SongSection): SongSectionEntity {
            return SongSectionEntity(
                id = section.id.toString(),
                songId = section.songId.toString(),
                typeCode = section.type.code,
                order = section.order,
                customLabel = section.customLabel,
                customName = section.customName
            )
        }
    }
}

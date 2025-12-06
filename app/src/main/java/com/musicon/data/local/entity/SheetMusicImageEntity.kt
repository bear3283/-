package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sheet_music_images",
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
data class SheetMusicImageEntity(
    @PrimaryKey
    val id: String,
    val songId: String,
    val imageData: ByteArray,
    val order: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as SheetMusicImageEntity

        if (id != other.id) return false
        if (songId != other.songId) return false
        if (!imageData.contentEquals(other.imageData)) return false
        if (order != other.order) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + songId.hashCode()
        result = 31 * result + imageData.contentHashCode()
        result = 31 * result + order
        return result
    }
}

package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SetlistItem
import java.util.Date
import java.util.UUID

@Entity(tableName = "setlists")
data class SetlistEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val performanceDate: Long?,
    val notes: String?,
    val folderId: String?,
    val isFavorite: Boolean
) {
    fun toDomain(items: List<SetlistItem> = emptyList()): Setlist {
        return Setlist(
            id = UUID.fromString(id),
            title = title,
            createdAt = Date(createdAt),
            updatedAt = Date(updatedAt),
            performanceDate = performanceDate?.let { Date(it) },
            notes = notes,
            folderId = folderId?.let { UUID.fromString(it) },
            isFavorite = isFavorite,
            items = items
        )
    }

    companion object {
        fun fromDomain(setlist: Setlist): SetlistEntity {
            return SetlistEntity(
                id = setlist.id.toString(),
                title = setlist.title,
                createdAt = setlist.createdAt.time,
                updatedAt = setlist.updatedAt.time,
                performanceDate = setlist.performanceDate?.time,
                notes = setlist.notes,
                folderId = setlist.folderId?.toString(),
                isFavorite = setlist.isFavorite
            )
        }
    }
}

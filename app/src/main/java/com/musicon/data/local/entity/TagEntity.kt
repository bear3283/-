package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.musicon.domain.model.Tag
import java.util.Date
import java.util.UUID

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val colorHex: String,
    val createdAt: Long
) {
    fun toDomain(): Tag {
        return Tag(
            id = UUID.fromString(id),
            name = name,
            colorHex = colorHex,
            createdAt = Date(createdAt)
        )
    }

    companion object {
        fun fromDomain(tag: Tag): TagEntity {
            return TagEntity(
                id = tag.id.toString(),
                name = tag.name,
                colorHex = tag.colorHex,
                createdAt = tag.createdAt.time
            )
        }
    }
}

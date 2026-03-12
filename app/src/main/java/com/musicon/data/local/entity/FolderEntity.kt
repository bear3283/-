package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.musicon.domain.model.Folder
import java.util.Date
import java.util.UUID

@Entity(
    tableName = "folders",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("parentId"),
        Index("sortOrder")
    ]
)
data class FolderEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val parentId: String?,
    val sortOrder: Int,
    val createdAt: Long
) {
    fun toDomain(): Folder {
        return Folder(
            id = UUID.fromString(id),
            name = name,
            iconName = iconName,
            colorHex = colorHex,
            parentId = parentId?.let { UUID.fromString(it) },
            sortOrder = sortOrder,
            createdAt = Date(createdAt)
        )
    }

    companion object {
        fun fromDomain(folder: Folder): FolderEntity {
            return FolderEntity(
                id = folder.id.toString(),
                name = folder.name,
                iconName = folder.iconName,
                colorHex = folder.colorHex,
                parentId = folder.parentId?.toString(),
                sortOrder = folder.sortOrder,
                createdAt = folder.createdAt.time
            )
        }
    }
}

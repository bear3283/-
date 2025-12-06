package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.SetlistItemSection
import java.util.UUID

@Entity(
    tableName = "setlist_item_sections",
    foreignKeys = [
        ForeignKey(
            entity = SetlistItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["setlistItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("setlistItemId"),
        Index(value = ["setlistItemId", "order"])  // ✅ Composite index for ORDER BY queries
    ]
)
data class SetlistItemSectionEntity(
    @PrimaryKey
    val id: String,
    val setlistItemId: String,
    val typeCode: String,
    val order: Int,
    val customLabel: String?,
    val customName: String?
) {
    fun toDomain(): SetlistItemSection {
        return SetlistItemSection(
            id = UUID.fromString(id),
            setlistItemId = UUID.fromString(setlistItemId),
            type = SectionType.fromCode(typeCode),
            order = order,
            customLabel = customLabel,
            customName = customName
        )
    }

    companion object {
        fun fromDomain(section: SetlistItemSection): SetlistItemSectionEntity {
            return SetlistItemSectionEntity(
                id = section.id.toString(),
                setlistItemId = section.setlistItemId.toString(),
                typeCode = section.type.code,
                order = section.order,
                customLabel = section.customLabel,
                customName = section.customName
            )
        }
    }
}

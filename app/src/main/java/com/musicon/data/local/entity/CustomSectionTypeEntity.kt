package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.musicon.domain.model.CustomSectionType
import java.util.Date
import java.util.UUID

@Entity(tableName = "custom_section_types")
data class CustomSectionTypeEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val colorHex: String,
    val order: Int,
    val createdAt: Long
) {
    fun toDomain(): CustomSectionType {
        return CustomSectionType(
            id = UUID.fromString(id),
            name = name,
            colorHex = colorHex,
            order = order,
            createdAt = Date(createdAt)
        )
    }

    companion object {
        fun fromDomain(customType: CustomSectionType): CustomSectionTypeEntity {
            return CustomSectionTypeEntity(
                id = customType.id.toString(),
                name = customType.name,
                colorHex = customType.colorHex,
                order = customType.order,
                createdAt = customType.createdAt.time
            )
        }
    }
}

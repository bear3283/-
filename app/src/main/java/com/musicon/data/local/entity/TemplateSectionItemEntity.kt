package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "template_section_items",
    foreignKeys = [
        ForeignKey(
            entity = SectionTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("templateId")]
)
data class TemplateSectionItemEntity(
    @PrimaryKey
    val id: String,
    val templateId: String,
    val order: Int,
    val type: String,  // SectionType enum name
    val customLabel: String? = null
)

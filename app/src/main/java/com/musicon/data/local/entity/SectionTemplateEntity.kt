package com.musicon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "section_templates")
data class SectionTemplateEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val order: Int,
    val createdAt: Long
)

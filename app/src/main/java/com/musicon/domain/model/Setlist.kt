package com.musicon.domain.model

import java.util.Date
import java.util.UUID

data class Setlist(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val performanceDate: Date? = null,
    val notes: String? = null,
    val items: List<SetlistItem> = emptyList()
)

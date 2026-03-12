package com.musicon.domain.model

import java.util.Date
import java.util.UUID

data class Tag(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val colorHex: String = "#D9A521",
    val createdAt: Date = Date()
) {
    companion object {
        val DEFAULT_COLORS = listOf(
            "#D9A521", // Gold (primary)
            "#E57373", // Red
            "#81C784", // Green
            "#64B5F6", // Blue
            "#FFB74D", // Orange
            "#BA68C8", // Purple
            "#4DD0E1", // Cyan
            "#F06292", // Pink
            "#AED581", // Light Green
            "#7986CB"  // Indigo
        )
    }
}

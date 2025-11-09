package com.musicon.domain.model

import androidx.compose.ui.graphics.Color
import java.util.Date
import java.util.UUID

data class CustomSectionType(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val colorHex: String,
    val order: Int,
    val createdAt: Date = Date()
) {
    val color: Color
        get() = Color(android.graphics.Color.parseColor(colorHex))
}

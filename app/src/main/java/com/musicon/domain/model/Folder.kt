package com.musicon.domain.model

import java.util.Date
import java.util.UUID

data class Folder(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val iconName: String = "folder",
    val colorHex: String = "#D9A521",
    val parentId: UUID? = null,
    val sortOrder: Int = 0,
    val createdAt: Date = Date()
) {
    companion object {
        val DEFAULT_ICONS = listOf(
            "folder",
            "music_note",
            "star",
            "favorite",
            "bookmark",
            "label",
            "work",
            "school",
            "home",
            "celebration"
        )
    }
}

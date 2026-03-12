package com.musicon.domain.model

import java.util.UUID

data class SetlistItem(
    val id: UUID = UUID.randomUUID(),
    val setlistId: UUID,
    val order: Int,
    val originalSongId: UUID,
    val title: String,
    val tempo: Int? = null,
    val key: String? = null,
    val timeSignature: String? = null,
    val notes: String? = null,
    val youtubeLink: String? = null,
    val sections: List<SetlistItemSection> = emptyList()
) {
    companion object {
        fun fromSong(song: Song, setlistId: UUID, order: Int): SetlistItem {
            val itemId = UUID.randomUUID()
            return SetlistItem(
                id = itemId,
                setlistId = setlistId,
                order = order,
                originalSongId = song.id,
                title = song.title,
                tempo = song.tempo,
                key = song.key,
                timeSignature = song.timeSignature,
                notes = song.notes,
                youtubeLink = song.youtubeLink,
                sections = song.sections.map { section ->
                    SetlistItemSection(
                        setlistItemId = itemId,  // Use the item's ID, not a random UUID
                        type = section.type,
                        order = section.order,
                        customLabel = section.customLabel,
                        customName = section.customName
                    )
                }
            )
        }
    }
}

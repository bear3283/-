package com.musicon.domain.model

import java.util.Date
import java.util.UUID

data class Song(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val tempo: Int? = null,
    val key: String? = null,
    val timeSignature: String? = null,
    val notes: String? = null,
    val youtubeLink: String? = null,
    val folderId: UUID? = null,
    val isFavorite: Boolean = false,
    val sheetMusicImages: List<ByteArray> = emptyList(),
    val sections: List<SongSection> = emptyList(),
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
) {
    companion object {
        const val MAX_IMAGES = 10
        const val MIN_TEMPO = 1
        const val MAX_TEMPO = 300
    }

    fun validateTempo(): Boolean {
        return tempo == null || tempo in MIN_TEMPO..MAX_TEMPO
    }

    fun canAddImage(): Boolean {
        return sheetMusicImages.size < MAX_IMAGES
    }
}

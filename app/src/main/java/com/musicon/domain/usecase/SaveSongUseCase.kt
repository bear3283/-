package com.musicon.domain.usecase

import com.musicon.data.repository.SongRepository
import com.musicon.domain.model.Song
import java.util.Date
import javax.inject.Inject

class SaveSongUseCase @Inject constructor(
    private val repository: SongRepository
) {
    suspend operator fun invoke(song: Song, isUpdate: Boolean) {
        val updatedSong = song.copy(updatedAt = Date())
        if (isUpdate) {
            repository.updateSong(updatedSong)
        } else {
            repository.insertSong(updatedSong)
        }
    }
}

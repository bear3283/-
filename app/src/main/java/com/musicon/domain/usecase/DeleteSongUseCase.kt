package com.musicon.domain.usecase

import com.musicon.data.repository.SongRepository
import com.musicon.domain.model.Song
import javax.inject.Inject

class DeleteSongUseCase @Inject constructor(
    private val repository: SongRepository
) {
    suspend operator fun invoke(song: Song) {
        repository.deleteSong(song)
    }
}

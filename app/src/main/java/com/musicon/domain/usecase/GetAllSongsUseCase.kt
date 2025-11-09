package com.musicon.domain.usecase

import com.musicon.data.repository.SongRepository
import com.musicon.domain.model.Song
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetAllSongsUseCase @Inject constructor(
    private val repository: SongRepository
) {
    operator fun invoke(): Flow<List<Song>> {
        return repository.getAllSongs()
    }
}

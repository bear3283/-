package com.musicon.domain.usecase

import com.musicon.data.repository.SongRepository
import com.musicon.domain.model.Song
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

class GetSongByIdUseCase @Inject constructor(
    private val repository: SongRepository
) {
    operator fun invoke(id: UUID): Flow<Song?> {
        return repository.observeSongById(id)
    }
}

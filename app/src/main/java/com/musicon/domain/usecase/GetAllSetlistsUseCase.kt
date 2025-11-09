package com.musicon.domain.usecase

import com.musicon.data.repository.SetlistRepository
import com.musicon.domain.model.Setlist
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetAllSetlistsUseCase @Inject constructor(
    private val repository: SetlistRepository
) {
    operator fun invoke(): Flow<List<Setlist>> {
        return repository.getAllSetlists()
    }
}

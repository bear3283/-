package com.musicon.domain.usecase

import com.musicon.data.repository.SetlistRepository
import com.musicon.domain.model.Setlist
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

class GetSetlistByIdUseCase @Inject constructor(
    private val repository: SetlistRepository
) {
    operator fun invoke(id: UUID): Flow<Setlist?> {
        return repository.observeSetlistById(id)
    }
}

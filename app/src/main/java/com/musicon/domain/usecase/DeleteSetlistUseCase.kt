package com.musicon.domain.usecase

import com.musicon.data.repository.SetlistRepository
import com.musicon.domain.model.Setlist
import javax.inject.Inject

class DeleteSetlistUseCase @Inject constructor(
    private val repository: SetlistRepository
) {
    suspend operator fun invoke(setlist: Setlist) {
        repository.deleteSetlist(setlist)
    }
}

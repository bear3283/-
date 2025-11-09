package com.musicon.domain.usecase

import com.musicon.data.repository.SetlistRepository
import com.musicon.domain.model.Setlist
import java.util.Date
import javax.inject.Inject

class SaveSetlistUseCase @Inject constructor(
    private val repository: SetlistRepository
) {
    suspend operator fun invoke(setlist: Setlist, isUpdate: Boolean) {
        val updatedSetlist = setlist.copy(updatedAt = Date())
        if (isUpdate) {
            repository.updateSetlist(updatedSetlist)
        } else {
            repository.insertSetlist(updatedSetlist)
        }
    }
}

package com.musicon.domain.model

import java.util.UUID

data class SongFilterState(
    val selectedTags: List<Tag> = emptyList(),
    val tagFilterMode: FilterMode = FilterMode.OR,
    val selectedFolderId: UUID? = null,
    val showFavoritesOnly: Boolean = false
) {
    val isActive: Boolean
        get() = selectedTags.isNotEmpty() || selectedFolderId != null || showFavoritesOnly

    val activeFilterCount: Int
        get() {
            var count = 0
            if (selectedTags.isNotEmpty()) count++
            if (selectedFolderId != null) count++
            if (showFavoritesOnly) count++
            return count
        }
}

data class SetlistFilterState(
    val selectedTags: List<Tag> = emptyList(),
    val tagFilterMode: FilterMode = FilterMode.OR,
    val selectedFolderId: UUID? = null,
    val showFavoritesOnly: Boolean = false
) {
    val isActive: Boolean
        get() = selectedTags.isNotEmpty() || selectedFolderId != null || showFavoritesOnly

    val activeFilterCount: Int
        get() {
            var count = 0
            if (selectedTags.isNotEmpty()) count++
            if (selectedFolderId != null) count++
            if (showFavoritesOnly) count++
            return count
        }
}

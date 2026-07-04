package com.musicon.domain.model

import androidx.annotation.StringRes
import com.musicon.R

enum class SongSortOption(@StringRes val displayNameRes: Int) {
    NEWEST(R.string.sort_newest),
    OLDEST(R.string.sort_oldest),
    TITLE_ASC(R.string.sort_title_asc),
    TITLE_DESC(R.string.sort_title_desc),
    TEMPO_ASC(R.string.sort_tempo_asc),
    TEMPO_DESC(R.string.sort_tempo_desc),
    FAVORITES_FIRST(R.string.sort_favorites_first)
}

enum class SetlistSortOption(@StringRes val displayNameRes: Int) {
    NEWEST(R.string.sort_newest),
    OLDEST(R.string.sort_oldest),
    TITLE_ASC(R.string.sort_title_asc),
    TITLE_DESC(R.string.sort_title_desc),
    PERFORMANCE_DATE(R.string.sort_performance_date),
    FAVORITES_FIRST(R.string.sort_favorites_first)
}

enum class FilterMode(@StringRes val displayNameRes: Int) {
    OR(R.string.filter_mode_or),
    AND(R.string.filter_mode_and)
}

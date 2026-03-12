package com.musicon.domain.model

enum class SongSortOption(val displayName: String) {
    NEWEST("최신순"),
    OLDEST("오래된순"),
    TITLE_ASC("제목 오름차순"),
    TITLE_DESC("제목 내림차순"),
    TEMPO_ASC("템포 오름차순"),
    TEMPO_DESC("템포 내림차순"),
    FAVORITES_FIRST("즐겨찾기 먼저")
}

enum class SetlistSortOption(val displayName: String) {
    NEWEST("최신순"),
    OLDEST("오래된순"),
    TITLE_ASC("제목 오름차순"),
    TITLE_DESC("제목 내림차순"),
    PERFORMANCE_DATE("공연일순"),
    FAVORITES_FIRST("즐겨찾기 먼저")
}

enum class FilterMode(val displayName: String) {
    OR("하나라도 포함"),
    AND("모두 포함")
}

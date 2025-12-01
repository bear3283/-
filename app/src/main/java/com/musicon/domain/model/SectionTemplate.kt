package com.musicon.domain.model

import java.util.UUID

/**
 * 섹션 세트 (자주 사용하는 곡 구조 패턴)
 */
data class SectionTemplate(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val order: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val items: List<TemplateSectionItem> = emptyList()
) {
    /**
     * 미리보기 텍스트 (예: "I - V - C - V - C - O")
     */
    val previewText: String
        get() = items.sortedBy { it.order }
            .joinToString(" - ") { it.displayName }

    /**
     * 섹션 개수
     */
    val itemCount: Int
        get() = items.size
}

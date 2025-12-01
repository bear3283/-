package com.musicon.domain.model

import java.util.UUID

/**
 * 세트 내 섹션 항목
 */
data class TemplateSectionItem(
    val id: UUID = UUID.randomUUID(),
    val templateId: UUID,
    val order: Int,
    val type: SectionType,
    val customLabel: String? = null
) {
    /**
     * 표시할 이름
     */
    val displayName: String
        get() = customLabel ?: type.name
}

package com.musicon.domain.model

import java.util.UUID

data class SongSection(
    val id: UUID = UUID.randomUUID(),
    val songId: UUID,
    val type: SectionType,
    val order: Int,
    val customLabel: String? = null,
    val customName: String? = null
) {
    val displayLabel: String
        get() {
            // 커스텀 타입만 사용자 지정 이름 사용, 그 외(프리셋)는 항상 약어(type.code)로 짧게 표시.
            // 기존에 저장된 customName(예: "Verse")도 약어("V")로 보이도록 함.
            val baseName = if (type == SectionType.CUSTOM && !customName.isNullOrEmpty()) {
                customName
            } else {
                type.code
            }
            return if (customLabel.isNullOrEmpty()) {
                baseName
            } else {
                "$baseName$customLabel"
            }
        }
}

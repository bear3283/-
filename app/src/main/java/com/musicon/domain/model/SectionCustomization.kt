package com.musicon.domain.model

import androidx.compose.ui.graphics.Color

data class SectionCustomization(
    val type: SectionType,
    val buttonText: String, // 버튼에 나타나는 텍스트 (code)
    val displayText: String, // 생성되는 텍스트 (기본: 약어 code)
    val color: Color,
    /**
     * 사용자가 섹션 관리에서 직접 추가한 섹션의 식별 이름.
     * 기본(프리셋) 섹션은 null이며, 사용자 추가 섹션은 type = CUSTOM + 고유한 이름을 갖는다.
     * SongSection.customName / SetlistItemSection.customName 과 매칭된다.
     */
    val customName: String? = null,
    val order: Int = 0
) {
    /** 사용자가 섹션 관리에서 추가한 섹션인지 */
    val isUserAdded: Boolean get() = customName != null

    /** 리스트 key / 맵 key 용 고유 식별자 */
    val key: String get() = "${type.name}:${customName ?: ""}"

    companion object {
        fun fromSectionType(type: SectionType): SectionCustomization {
            return SectionCustomization(
                type = type,
                buttonText = type.code,
                displayText = type.code,
                color = type.color
            )
        }

        fun getDefaults(): List<SectionCustomization> {
            return SectionType.entries.filter { it != SectionType.CUSTOM }
                .mapIndexed { index, type -> fromSectionType(type).copy(order = index) }
        }
    }
}

package com.musicon.domain.model

import androidx.compose.ui.graphics.Color

data class SectionCustomization(
    val type: SectionType,
    val buttonText: String, // 버튼에 나타나는 텍스트 (code)
    val displayText: String, // 생성되는 텍스트 (displayName)
    val color: Color
) {
    companion object {
        fun fromSectionType(type: SectionType): SectionCustomization {
            return SectionCustomization(
                type = type,
                buttonText = type.code,
                displayText = type.displayName,
                color = type.color
            )
        }

        fun getDefaults(): List<SectionCustomization> {
            return SectionType.entries.filter { it != SectionType.CUSTOM }.map { fromSectionType(it) }
        }
    }
}

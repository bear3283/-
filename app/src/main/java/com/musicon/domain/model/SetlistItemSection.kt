package com.musicon.domain.model

import java.util.UUID

data class SetlistItemSection(
    val id: UUID = UUID.randomUUID(),
    val setlistItemId: UUID,
    val type: SectionType,
    val order: Int,
    val customLabel: String? = null,
    val customName: String? = null
) {
    val displayLabel: String
        get() {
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

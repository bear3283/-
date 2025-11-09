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
            // Use customName if available (for any type), otherwise use type.code
            val baseName = if (!customName.isNullOrEmpty()) {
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

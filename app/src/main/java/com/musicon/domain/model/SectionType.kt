package com.musicon.domain.model

import androidx.compose.ui.graphics.Color

enum class SectionType(val code: String, val displayName: String, val color: Color) {
    VERSE("V", "Verse", Color(0xFF4A90E2)),
    CHORUS("C", "Chorus", Color(0xFFE24A4A)),
    PRE_CHORUS("P", "Pre-Chorus", Color(0xFFF5A623)),
    BRIDGE("B", "Bridge", Color(0xFF7B68EE)),
    INTRO("I", "Intro", Color(0xFF50C878)),
    OUTRO("O", "Outro", Color(0xFF8B4513)),
    INSTRUMENTAL("Inst", "Instrumental", Color(0xFF20B2AA)),
    CUSTOM("Custom", "Custom", Color(0xFF9B59B6));

    companion object {
        fun fromCode(code: String): SectionType {
            return entries.find { it.code == code } ?: VERSE
        }
    }
}

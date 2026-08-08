package com.musicon.util

import androidx.compose.ui.graphics.Color
import com.musicon.domain.model.SectionType

/**
 * 순서(곡 구조) 표시용 — 연속 동일 라벨 섹션을 하나로 묶고 횟수를 셈 (iOS와 동일).
 * 예) V, V, V, V, Inst, V, V, V → [V ×4, Inst, V ×3]
 */
data class SectionRun(
    val type: SectionType,
    val label: String,
    val count: Int,
    /** 사용자 추가 섹션 색상까지 반영된 실제 표시 색상. null이면 타입 기본색. */
    val color: Color? = null
) {
    val displayColor: Color get() = color ?: type.color

    /** 표시 라벨: 2회 이상이면 "라벨 ×N", 아니면 라벨 그대로. */
    val displayText: String get() = if (count > 1) "$label ×$count" else label
}

/**
 * 섹션 리스트를 연속 동일 라벨 기준으로 묶는다.
 * @param typeOf  섹션의 타입 추출
 * @param labelOf 표시 라벨 추출(묶음 기준)
 */
fun <T> groupConsecutiveSections(
    sections: List<T>,
    typeOf: (T) -> SectionType,
    labelOf: (T) -> String,
    colorOf: ((T) -> Color)? = null
): List<SectionRun> {
    val runs = mutableListOf<SectionRun>()
    for (section in sections) {
        val label = labelOf(section)
        val last = runs.lastOrNull()
        if (last != null && last.label == label) {
            runs[runs.size - 1] = last.copy(count = last.count + 1)
        } else {
            runs.add(SectionRun(typeOf(section), label, 1, colorOf?.invoke(section)))
        }
    }
    return runs
}

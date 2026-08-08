package com.musicon.util

import androidx.compose.ui.graphics.Color
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.SetlistItemSection
import com.musicon.domain.model.SongSection

/**
 * 섹션 표시 라벨/색상 계산의 단일 소스.
 *
 * 라벨 = 기준 이름 + 번호(customLabel)
 * - 기준 이름: 사용자 추가 섹션이면 그 섹션의 표시 텍스트, 프리셋이면 섹션 관리의 표시 텍스트(없으면 약어)
 * - 번호: 섹션 편집에서 입력한 "번호(선택사항)" — 화면/PDF/공유 이미지 모두 동일하게 붙는다.
 */

/** (타입, 커스텀 이름)에 해당하는 커스터마이징을 찾는다. */
fun List<SectionCustomization>.resolveFor(
    type: SectionType,
    customName: String?
): SectionCustomization? {
    if (type == SectionType.CUSTOM) {
        if (customName.isNullOrEmpty()) return null
        return firstOrNull { it.type == SectionType.CUSTOM && it.customName == customName }
    }
    // 프리셋 타입은 customName(구버전에 저장된 값)을 무시하고 타입 기준으로 찾는다.
    return firstOrNull { it.type == type && it.customName == null }
}

/** 프리셋(사용자 추가 제외) 커스터마이징만 타입으로 맵핑 — 타입 단위 조회용. */
fun List<SectionCustomization>.builtInMap(): Map<SectionType, SectionCustomization> =
    filter { !it.isUserAdded }.associateBy { it.type }

/** 사용자가 섹션 관리에서 추가한 섹션 목록 (표시 순서대로) */
fun List<SectionCustomization>.userAdded(): List<SectionCustomization> =
    filter { it.isUserAdded }.sortedBy { it.order }

fun sectionDisplayLabel(
    type: SectionType,
    customName: String?,
    customLabel: String?,
    customizations: List<SectionCustomization>
): String {
    val customization = customizations.resolveFor(type, customName)
    val base = customization?.displayText?.takeIf { it.isNotEmpty() }
        ?: customName?.takeIf { type == SectionType.CUSTOM && it.isNotEmpty() }
        ?: type.code
    return if (customLabel.isNullOrEmpty()) base else "$base$customLabel"
}

fun sectionColor(
    type: SectionType,
    customName: String?,
    customizations: List<SectionCustomization>
): Color = customizations.resolveFor(type, customName)?.color ?: type.color

fun SongSection.labelWith(customizations: List<SectionCustomization>): String =
    sectionDisplayLabel(type, customName, customLabel, customizations)

fun SongSection.colorWith(customizations: List<SectionCustomization>): Color =
    sectionColor(type, customName, customizations)

fun SetlistItemSection.labelWith(customizations: List<SectionCustomization>): String =
    sectionDisplayLabel(type, customName, customLabel, customizations)

fun SetlistItemSection.colorWith(customizations: List<SectionCustomization>): Color =
    sectionColor(type, customName, customizations)

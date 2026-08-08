package com.musicon.util

import androidx.compose.ui.graphics.Color
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.SetlistItemSection
import com.musicon.domain.model.SongSection
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

/**
 * 섹션 표시 라벨 계산 — 화면/PDF/공유 이미지가 모두 이 로직을 쓴다.
 *
 * 핵심: 섹션 편집에서 입력한 "번호(선택사항)"는 커스터마이징 여부와 무관하게 항상 붙어야 한다.
 * (예전에는 섹션 관리 표시 텍스트가 있으면 PDF에서 번호가 통째로 사라졌다.)
 */
class SectionLabelTest {

    private val defaults = SectionCustomization.getDefaults()

    private fun songSection(
        type: SectionType,
        customLabel: String? = null,
        customName: String? = null
    ) = SongSection(
        songId = UUID.randomUUID(),
        type = type,
        order = 0,
        customLabel = customLabel,
        customName = customName
    )

    @Test
    fun `번호가 없으면 약어만 표시한다`() {
        assertEquals("V", songSection(SectionType.VERSE).labelWith(defaults))
    }

    @Test
    fun `번호를 입력하면 약어 뒤에 붙는다`() {
        assertEquals("V2", songSection(SectionType.VERSE, customLabel = "2").labelWith(defaults))
    }

    @Test
    fun `섹션 관리에서 표시 텍스트를 바꿔도 번호는 유지된다`() {
        val customized = defaults.map {
            if (it.type == SectionType.VERSE) it.copy(displayText = "Vs") else it
        }
        assertEquals("Vs2", songSection(SectionType.VERSE, customLabel = "2").labelWith(customized))
    }

    @Test
    fun `구버전에 저장된 customName이 있어도 프리셋 타입은 표시 텍스트를 따른다`() {
        // 예전 빠른 추가는 프리셋 섹션에도 customName("V")을 저장했다.
        val section = songSection(SectionType.VERSE, customLabel = "2", customName = "V")
        assertEquals("V2", section.labelWith(defaults))
    }

    @Test
    fun `콘티 섹션도 같은 라벨을 만든다`() {
        val itemSection = SetlistItemSection(
            setlistItemId = UUID.randomUUID(),
            type = SectionType.CHORUS,
            order = 0,
            customLabel = "3"
        )
        assertEquals("C3", itemSection.labelWith(defaults))
    }

    @Test
    fun `이름을 직접 입력한 커스텀 섹션은 그 이름에 번호가 붙는다`() {
        val section = songSection(SectionType.CUSTOM, customLabel = "2", customName = "Drop")
        assertEquals("Drop2", section.labelWith(defaults))
    }

    @Test
    fun `섹션 관리에서 추가한 섹션은 표시 텍스트와 색상을 따른다`() {
        val added = SectionCustomization(
            type = SectionType.CUSTOM,
            buttonText = "So",
            displayText = "Solo",
            color = Color.Red,
            customName = "Solo"
        )
        val customizations = defaults + added
        val section = songSection(SectionType.CUSTOM, customLabel = "1", customName = "Solo")

        assertEquals("Solo1", section.labelWith(customizations))
        assertEquals(Color.Red, section.colorWith(customizations))
    }

    @Test
    fun `삭제된 사용자 추가 섹션은 저장된 이름으로 계속 표시된다`() {
        val section = songSection(SectionType.CUSTOM, customName = "Solo")
        assertEquals("Solo", section.labelWith(defaults))
        assertEquals(SectionType.CUSTOM.color, section.colorWith(defaults))
    }

    @Test
    fun `색상은 섹션 관리 설정을 따른다`() {
        val customized = defaults.map {
            if (it.type == SectionType.BRIDGE) it.copy(color = Color.Green) else it
        }
        assertEquals(Color.Green, songSection(SectionType.BRIDGE).colorWith(customized))
    }

    @Test
    fun `연속 그룹은 번호가 다르면 따로 묶인다`() {
        val sections = listOf(
            songSection(SectionType.VERSE, customLabel = "1"),
            songSection(SectionType.VERSE, customLabel = "1"),
            songSection(SectionType.VERSE, customLabel = "2")
        )
        val runs = groupConsecutiveSections(
            sections,
            typeOf = { it.type },
            labelOf = { it.labelWith(defaults) },
            colorOf = { it.colorWith(defaults) }
        )

        assertEquals(2, runs.size)
        assertEquals("V1 ×2", runs[0].displayText)
        assertEquals("V2", runs[1].displayText)
    }
}

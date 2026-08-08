package com.musicon.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 악보를 가로 띠로 나누는 순수 로직 테스트.
 *
 * 비트맵 분석(안드로이드 의존)은 빼고, 잉크 프로파일 → 여백/단 경계 계산만 검증한다.
 */
class SheetMusicAnalyzerTest {

    /** 단(잉크) 구간과 빈 줄로 이루어진 세로 프로파일을 만든다. */
    private fun profile(vararg runs: Pair<Int, Boolean>): FloatArray {
        val out = mutableListOf<Float>()
        runs.forEach { (length, hasInk) ->
            repeat(length) { out += if (hasInk) 0.5f else 0f }
        }
        return out.toFloatArray()
    }

    @Test
    fun `contentRange finds first and last inked row`() {
        // 위아래 여백 10줄, 내용 30줄
        val ink = profile(10 to false, 30 to true, 10 to false)

        val range = contentRange(ink, threshold = 0.01f)

        assertEquals(10, range?.first)
        assertEquals(39, range?.last)
    }

    @Test
    fun `contentRange returns null for a blank page`() {
        assertNull(contentRange(profile(50 to false), threshold = 0.01f))
    }

    @Test
    fun `gapCenters finds the middle of each blank run between systems`() {
        // 단(10) · 빈줄(10) · 단(10) — 빈 줄의 중앙은 14 언저리
        val ink = profile(10 to true, 10 to false, 10 to true)

        val gaps = gapCenters(ink, threshold = 0.01f, range = 0..29)

        assertEquals(1, gaps.size)
        assertTrue("gap=${gaps[0]}", gaps[0] in 13..16)
    }

    @Test
    fun `single band returns the whole content range`() {
        val bands = bandRangesOf(top = 0.1f, bottom = 0.9f, gaps = listOf(0.5f), bandCount = 1)

        assertEquals(1, bands.size)
        assertEquals(0.1f, bands[0].start, 1e-4f)
        assertEquals(0.9f, bands[0].endInclusive, 1e-4f)
    }

    @Test
    fun `bands snap to the blank line nearest the even split`() {
        // 균등 분할이면 0.5에서 잘리지만, 실제 단 사이 빈 줄은 0.55에 있다
        val bands = bandRangesOf(top = 0.0f, bottom = 1.0f, gaps = listOf(0.2f, 0.55f, 0.9f), bandCount = 2)

        assertEquals(2, bands.size)
        // 0.5가 아니라 단 경계인 0.55에서 잘려야 단이 반토막 나지 않는다
        assertEquals(0.55f, bands[0].endInclusive, 1e-4f)
        assertEquals(0.55f, bands[1].start, 1e-4f)
    }

    @Test
    fun `bands are contiguous and cover the whole content`() {
        val bands = bandRangesOf(top = 0.05f, bottom = 0.95f, gaps = listOf(0.3f, 0.62f), bandCount = 3)

        assertEquals(3, bands.size)
        assertEquals(0.05f, bands.first().start, 1e-4f)
        assertEquals(0.95f, bands.last().endInclusive, 1e-4f)
        // 띠 사이에 빈틈이나 겹침이 없어야 한다
        bands.zipWithNext().forEach { (a, b) ->
            assertEquals(a.endInclusive, b.start, 1e-4f)
        }
    }

    @Test
    fun `falls back to an even split when there is no usable blank line`() {
        val bands = bandRangesOf(top = 0f, bottom = 1f, gaps = emptyList(), bandCount = 2)

        assertEquals(2, bands.size)
        assertEquals(0.5f, bands[0].endInclusive, 1e-4f)
    }

    @Test
    fun `bands never collapse even when every gap sits at one end`() {
        // 빈 줄이 전부 맨 위에 몰려 있어도 띠가 0 높이가 되면 안 된다
        val bands = bandRangesOf(top = 0f, bottom = 1f, gaps = listOf(0.01f, 0.02f), bandCount = 3)

        assertEquals(3, bands.size)
        bands.forEach { assertTrue("band=$it", it.endInclusive > it.start) }
    }

    @Test
    fun `band count follows how much wider the sheet is than the screen`() {
        // A4 세로 악보(1240x1754)를 여백 없이 꽉 채운 경우
        val a4 = SheetAnalysis(
            imageWidth = 1240, imageHeight = 1754,
            left = 0f, top = 0f, right = 1f, bottom = 1f,
            gaps = emptyList()
        )

        // 세로 화면(1080x1857): 폭에 맞추면 세로가 남으므로 나누지 않는다
        assertEquals(1, a4.bandCountFor(viewportWidth = 1080, viewportHeight = 1857))

        // 가로 화면(2400x1080): 폭을 꽉 채우면 세로로 3화면쯤 필요하다
        assertEquals(3, a4.bandCountFor(viewportWidth = 2400, viewportHeight = 1080))
    }

    @Test
    fun `band count is clamped to a usable number of page turns`() {
        val tall = SheetAnalysis(
            imageWidth = 100, imageHeight = 100_000,
            left = 0f, top = 0f, right = 1f, bottom = 1f,
            gaps = emptyList()
        )

        assertEquals(SheetAnalysis.MAX_BANDS, tall.bandCountFor(2400, 1080))
    }
}

package com.musicon.ui.screens.setlist

import com.musicon.domain.model.SetlistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class PerformancePagesTest {

    private val setlistId = UUID.randomUUID()

    private fun item(order: Int, title: String) = SetlistItem(
        setlistId = setlistId,
        order = order,
        originalSongId = UUID.randomUUID(),
        title = title
    )

    @Test
    fun `each sheet music image becomes its own page`() {
        val items = listOf(item(0, "A"), item(1, "B"))
        val imageCounts = mapOf("A" to 3, "B" to 2)

        val pages = buildPerformancePages(items) { imageCounts.getValue(it.title) }

        assertEquals(5, pages.size)
        assertEquals(listOf(0, 0, 0, 1, 1), pages.map { it.songIndex })
        assertEquals(listOf(0, 1, 2, 0, 1), pages.map { it.imageIndex })
    }

    @Test
    fun `song without sheet music still occupies one page`() {
        val items = listOf(item(0, "A"), item(1, "B"), item(2, "C"))
        val imageCounts = mapOf("A" to 2, "B" to 0, "C" to 1)

        val pages = buildPerformancePages(items) { imageCounts.getValue(it.title) }

        assertEquals(4, pages.size)
        assertEquals(listOf(0, 0, 1, 2), pages.map { it.songIndex })

        val noSheetPage = pages[2]
        assertEquals("B", noSheetPage.item.title)
        assertEquals(false, noSheetPage.hasSheetMusic)
        assertEquals(0, noSheetPage.imageCount)
    }

    @Test
    fun `first page of a song is reachable by song index`() {
        val items = listOf(item(0, "A"), item(1, "B"), item(2, "C"))
        val imageCounts = mapOf("A" to 3, "B" to 0, "C" to 2)

        val pages = buildPerformancePages(items) { imageCounts.getValue(it.title) }

        // 진입 시 initialSongIndex 로 해당 곡의 첫 장을 찾는 방식과 동일
        assertEquals(0, pages.indexOfFirst { it.songIndex == 0 })
        assertEquals(3, pages.indexOfFirst { it.songIndex == 1 })
        assertEquals(4, pages.indexOfFirst { it.songIndex == 2 })
    }

    @Test
    fun `empty setlist produces no pages`() {
        assertTrue(buildPerformancePages(emptyList()) { 0 }.isEmpty())
    }

    @Test
    fun `each band of a sheet becomes its own page`() {
        val items = listOf(item(0, "A"), item(1, "B"))
        val imageCounts = mapOf("A" to 2, "B" to 1)
        val bandCounts = mapOf("A" to 3, "B" to 2)

        val pages = buildPerformancePages(
            items = items,
            imageCountOf = { imageCounts.getValue(it.title) },
            bandCountOf = { item, _ -> bandCounts.getValue(item.title) }
        )

        // A: 2장 × 3띠 = 6, B: 1장 × 2띠 = 2
        assertEquals(8, pages.size)
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 1, 1), pages.map { it.songIndex })
        assertEquals(listOf(0, 0, 0, 1, 1, 1, 0, 0), pages.map { it.imageIndex })
        assertEquals(listOf(0, 1, 2, 0, 1, 2, 0, 1), pages.map { it.bandIndex })
        assertTrue(pages.all { it.isBanded })
    }

    @Test
    fun `band count of one keeps a sheet as a single page`() {
        val items = listOf(item(0, "A"))

        val pages = buildPerformancePages(
            items = items,
            imageCountOf = { 2 },
            bandCountOf = { _, _ -> 1 }
        )

        assertEquals(2, pages.size)
        assertTrue(pages.none { it.isBanded })
    }

    @Test
    fun `songs without sheet music are unaffected by banding`() {
        val items = listOf(item(0, "A"), item(1, "B"))

        val pages = buildPerformancePages(
            items = items,
            imageCountOf = { if (it.title == "A") 1 else 0 },
            bandCountOf = { _, _ -> 3 }
        )

        // A는 3띠, B는 악보가 없어 정보 한 장
        assertEquals(4, pages.size)
        assertEquals(3, pages.count { it.songIndex == 0 })
        val noSheet = pages.last()
        assertEquals(false, noSheet.hasSheetMusic)
        assertEquals(false, noSheet.isBanded)
    }

    @Test
    fun `first page of a song is still reachable by song index when banded`() {
        val items = listOf(item(0, "A"), item(1, "B"), item(2, "C"))

        val pages = buildPerformancePages(
            items = items,
            imageCountOf = { 1 },
            bandCountOf = { _, _ -> 3 }
        )

        // 모드를 바꿔도 보고 있던 곡의 첫 장으로 되돌아갈 수 있어야 한다
        assertEquals(0, pages.indexOfFirst { it.songIndex == 0 })
        assertEquals(3, pages.indexOfFirst { it.songIndex == 1 })
        assertEquals(6, pages.indexOfFirst { it.songIndex == 2 })
    }

    @Test
    fun `image count is carried on every page of the song`() {
        val items = listOf(item(0, "A"))

        val pages = buildPerformancePages(items) { 3 }

        assertTrue(pages.all { it.imageCount == 3 })
        assertTrue(pages.all { it.hasSheetMusic })
    }
}

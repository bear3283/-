package com.musicon.data.repository

import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.entity.SetlistEntity
import com.musicon.data.local.entity.SetlistItemEntity
import com.musicon.data.local.entity.SetlistItemSectionEntity
import com.musicon.domain.model.Setlist
import com.musicon.domain.model.SetlistItem
import com.musicon.domain.model.SetlistItemSection
import com.musicon.domain.model.SectionType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Date
import java.util.UUID

/**
 * Unit tests for SetlistRepository
 *
 * Tests the repository layer's data transformation and DAO coordination
 */
class SetlistRepositoryTest {

    private lateinit var setlistDao: SetlistDao
    private lateinit var repository: SetlistRepository

    @Before
    fun setup() {
        setlistDao = mockk()
        repository = SetlistRepository(setlistDao)
    }

    @Test
    fun `getAllSetlists returns mapped domain models with items and sections`() = runTest {
        // Given: Mock DAO returns setlists with items and sections
        val setlistId = UUID.randomUUID().toString()
        val itemId = UUID.randomUUID().toString()
        val sectionId = UUID.randomUUID().toString()

        val setlistEntity = SetlistEntity(
            id = setlistId,
            title = "Test Setlist",
            performanceDate = Date().time,
            notes = "Test notes",
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )

        val itemEntity = SetlistItemEntity(
            id = itemId,
            setlistId = setlistId,
            order = 0,
            originalSongId = UUID.randomUUID().toString(),
            title = "Test Song",
            tempo = 120,
            key = "C",
            timeSignature = "4/4",
            notes = null,
            youtubeLink = null
        )

        val sectionEntity = SetlistItemSectionEntity(
            id = sectionId,
            setlistItemId = itemId,
            typeCode = "VERSE",
            order = 0,
            customLabel = null,
            customName = null
        )

        // 목록은 콘티/항목/구조를 각각 한 번씩만 읽는다
        every { setlistDao.getAllSetlists() } returns flowOf(listOf(setlistEntity))
        every { setlistDao.observeAllItems() } returns flowOf(listOf(itemEntity))
        every { setlistDao.observeAllItemSections() } returns flowOf(listOf(sectionEntity))

        // When: Get all setlists
        val result = repository.getAllSetlists().first()

        // Then: Verify mapping and structure
        assertEquals(1, result.size)
        assertEquals("Test Setlist", result[0].title)
        assertEquals(1, result[0].items.size)
        assertEquals("Test Song", result[0].items[0].title)
        assertEquals(1, result[0].items[0].sections.size)
        assertEquals(SectionType.VERSE, result[0].items[0].sections[0].type)
    }

    @Test
    fun `getAllSetlists returns empty list when no setlists exist`() = runTest {
        // Given: Empty database
        every { setlistDao.getAllSetlists() } returns flowOf(emptyList())
        every { setlistDao.observeAllItems() } returns flowOf(emptyList())
        every { setlistDao.observeAllItemSections() } returns flowOf(emptyList())

        // When: Get all setlists
        val result = repository.getAllSetlists().first()

        // Then: Return empty list
        assertEquals(0, result.size)
    }

    @Test
    fun `getSetlistById returns domain model with nested data`() = runTest {
        // Given: Mock DAO returns setlist with items
        val setlistId = UUID.randomUUID()
        val itemId = UUID.randomUUID().toString()

        val setlistEntity = SetlistEntity(
            id = setlistId.toString(),
            title = "Test Setlist",
            performanceDate = null,
            notes = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )

        val itemEntity = SetlistItemEntity(
            id = itemId,
            setlistId = setlistId.toString(),
            order = 0,
            originalSongId = UUID.randomUUID().toString(),
            title = "Test Song",
            tempo = null,
            key = null,
            timeSignature = null,
            notes = null,
            youtubeLink = null
        )

        coEvery { setlistDao.getSetlistById(setlistId.toString()) } returns setlistEntity
        coEvery { setlistDao.getItemsBySetlistId(setlistId.toString()) } returns listOf(itemEntity)
        coEvery { setlistDao.getSectionsByItemId(itemId) } returns emptyList()

        // When: Get setlist by ID
        val result = repository.getSetlistById(setlistId)

        // Then: Verify domain model mapping
        assertEquals("Test Setlist", result?.title)
        assertEquals(1, result?.items?.size)
    }

    @Test
    fun `getSetlistById returns null when setlist not found`() = runTest {
        // Given: Setlist doesn't exist
        val nonExistentId = UUID.randomUUID()
        coEvery { setlistDao.getSetlistById(nonExistentId.toString()) } returns null

        // When: Get non-existent setlist
        val result = repository.getSetlistById(nonExistentId)

        // Then: Return null
        assertNull(result)
    }

    @Test
    fun `observeSetlistById emits updates when setlist changes`() = runTest {
        // Given: Observable setlist
        val setlistId = UUID.randomUUID()
        val setlistEntity = SetlistEntity(
            id = setlistId.toString(),
            title = "Observable Setlist",
            performanceDate = null,
            notes = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )

        every { setlistDao.observeSetlistById(setlistId.toString()) } returns flowOf(setlistEntity)
        coEvery { setlistDao.getItemsBySetlistId(setlistId.toString()) } returns emptyList()

        // When: Observe setlist
        val result = repository.observeSetlistById(setlistId).first()

        // Then: Receive domain model
        assertEquals("Observable Setlist", result?.title)
    }

    @Test
    fun `observeSetlistById emits null when setlist doesn't exist`() = runTest {
        // Given: Non-existent setlist
        val nonExistentId = UUID.randomUUID()
        every { setlistDao.observeSetlistById(nonExistentId.toString()) } returns flowOf(null)

        // When: Observe non-existent setlist
        val result = repository.observeSetlistById(nonExistentId).first()

        // Then: Receive null
        assertNull(result)
    }

    @Test
    fun `insertSetlist delegates to DAO with mapped entities`() = runTest {
        // Given: Domain setlist with items and sections
        val setlist = createTestSetlist()

        coEvery {
            setlistDao.insertSetlistWithRelations(any(), any(), any())
        } returns Unit

        // When: Insert setlist
        repository.insertSetlist(setlist)

        // Then: DAO method called with correct entities
        coVerify {
            setlistDao.insertSetlistWithRelations(
                match { it.title == "Test Setlist" },
                match { it.size == 1 },
                match { it.isNotEmpty() }
            )
        }
    }

    @Test
    fun `updateSetlist delegates to DAO with mapped entities`() = runTest {
        // Given: Updated setlist
        val setlist = createTestSetlist().copy(title = "Updated Name")

        coEvery {
            setlistDao.updateSetlistWithRelations(any(), any(), any())
        } returns Unit

        // When: Update setlist
        repository.updateSetlist(setlist)

        // Then: DAO method called
        coVerify {
            setlistDao.updateSetlistWithRelations(
                match { it.title == "Updated Name" },
                any(),
                any()
            )
        }
    }

    @Test
    fun `deleteSetlist delegates to DAO with mapped entity`() = runTest {
        // Given: Setlist to delete
        val setlist = createTestSetlist()

        coEvery { setlistDao.deleteSetlistWithRelations(any()) } returns Unit

        // When: Delete setlist
        repository.deleteSetlist(setlist)

        // Then: DAO method called
        coVerify {
            setlistDao.deleteSetlistWithRelations(
                match { it.title == "Test Setlist" }
            )
        }
    }

    @Test
    fun `duplicateSetlist rewires sections to the new items`() = runTest {
        // Given: 구조가 달린 콘티
        val original = createTestSetlist()
        coEvery { setlistDao.insertSetlistWithRelations(any(), any(), any()) } returns Unit

        // When: 복제
        val copy = repository.duplicateSetlist(original)

        // Then: 콘티·항목·구조 ID가 모두 새로 발급된다
        val originalItem = original.items.first()
        val copiedItem = copy.items.first()
        assertNotEquals(original.id, copy.id)
        assertNotEquals(originalItem.id, copiedItem.id)
        assertNotEquals(originalItem.sections.first().id, copiedItem.sections.first().id)

        // 그리고 구조가 새 항목에 붙어야 한다.
        // 예전 항목 ID를 그대로 두면 복제본은 구조가 비고 원본에 구조가 중복으로 쌓였다.
        assertEquals(copiedItem.id, copiedItem.sections.first().setlistItemId)
        assertEquals(copy.id, copiedItem.setlistId)

        // 저장되는 엔티티도 새 항목 ID를 가리켜야 한다
        coVerify {
            setlistDao.insertSetlistWithRelations(
                any(),
                any(),
                match { sections ->
                    sections.values.flatten().all { it.setlistItemId == copiedItem.id.toString() }
                }
            )
        }
    }

    private fun createTestSetlist(): Setlist {
        val setlistId = UUID.randomUUID()
        val itemId = UUID.randomUUID()
        val sectionId = UUID.randomUUID()

        return Setlist(
            id = setlistId,
            title = "Test Setlist",
            performanceDate = null,
            notes = "Test notes",
            folderId = null,
            isFavorite = false,
            items = listOf(
                SetlistItem(
                    id = itemId,
                    setlistId = setlistId,
                    order = 0,
                    originalSongId = UUID.randomUUID(),
                    title = "Test Song",
                    tempo = 120,
                    key = "C",
                    timeSignature = "4/4",
                    notes = null,
                    youtubeLink = null,
                    sections = listOf(
                        SetlistItemSection(
                            id = sectionId,
                            setlistItemId = itemId,
                            type = SectionType.VERSE,
                            order = 0,
                            customLabel = null,
                            customName = null
                        )
                    )
                )
            ),
            createdAt = Date(),
            updatedAt = Date()
        )
    }
}

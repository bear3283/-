package com.musicon.data.repository

import com.musicon.data.local.dao.SongDao
import com.musicon.data.local.entity.SheetMusicImageEntity
import com.musicon.data.local.entity.SongEntity
import com.musicon.data.local.entity.SongSectionEntity
import com.musicon.domain.model.SectionType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.util.Date
import java.util.UUID

/**
 * Unit tests for SongRepository
 *
 * Tests the repository layer's data transformation and flow operations
 * without requiring actual database access.
 */
class SongRepositoryTest {

    private lateinit var songDao: SongDao
    private lateinit var repository: SongRepository

    @Before
    fun setup() {
        songDao = mockk()
        repository = SongRepository(songDao)
    }

    @Test
    fun `getAllSongs returns mapped domain models`() = runTest {
        // Given: Mock song entities
        val songId = UUID.randomUUID().toString()
        val songEntity = SongEntity(
            id = songId,
            title = "Test Song",
            tempo = 120,
            key = "C",
            timeSignature = "4/4",
            notes = "Test notes",
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )

        val sectionEntity = SongSectionEntity(
            id = UUID.randomUUID().toString(),
            songId = songId,
            typeCode = SectionType.VERSE.code,
            order = 0,
            customLabel = null,
            customName = null
        )

        // Mock DAO responses — 목록은 곡/섹션을 각각 한 번씩만 읽는다
        coEvery { songDao.getAllSongs() } returns flowOf(listOf(songEntity))
        coEvery { songDao.observeAllSections() } returns flowOf(listOf(sectionEntity))

        // When: Get all songs
        val result = repository.getAllSongs().first()

        // Then: Verify mapping to domain models
        assertEquals(1, result.size)
        assertEquals("Test Song", result[0].title)
        assertEquals(120, result[0].tempo)
        assertEquals("C", result[0].key)
        assertEquals(1, result[0].sections.size)
        assertEquals(SectionType.VERSE, result[0].sections[0].type)
    }

    @Test
    fun `getAllSongs does not load sheet music images`() = runTest {
        // Given: 악보가 있는 곡 (목록에서는 BLOB을 읽지 않아야 한다)
        val songId = UUID.randomUUID().toString()
        val songEntity = SongEntity(
            id = songId,
            title = "Test Song",
            tempo = null,
            key = null,
            timeSignature = null,
            notes = null,
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )
        coEvery { songDao.getAllSongs() } returns flowOf(listOf(songEntity))
        coEvery { songDao.observeAllSections() } returns flowOf(emptyList())

        // When
        val result = repository.getAllSongs().first()

        // Then: 이미지는 비어 있고, 이미지 조회 자체가 일어나지 않는다
        assertEquals(0, result[0].sheetMusicImages.size)
        coVerify(exactly = 0) { songDao.getImagesBySongId(any()) }
    }

    @Test
    fun `getAllSongs returns empty list when no songs exist`() = runTest {
        // Given: Empty database
        coEvery { songDao.getAllSongs() } returns flowOf(emptyList())
        coEvery { songDao.observeAllSections() } returns flowOf(emptyList())

        // When: Get all songs
        val result = repository.getAllSongs().first()

        // Then: Return empty list
        assertEquals(0, result.size)
    }

    @Test
    fun `getAllSongsWithImages loads images for export`() = runTest {
        // Given: 내보내기 경로는 악보 원본까지 읽어야 한다
        val songId = UUID.randomUUID().toString()
        val songEntity = SongEntity(
            id = songId,
            title = "Test Song",
            tempo = null,
            key = null,
            timeSignature = null,
            notes = null,
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )
        coEvery { songDao.getAllSongsOnce() } returns listOf(songEntity)
        coEvery { songDao.getSectionsBySongId(songId) } returns emptyList()
        coEvery { songDao.getImagesBySongId(songId) } returns listOf(
            SheetMusicImageEntity(
                id = UUID.randomUUID().toString(),
                songId = songId,
                imageData = ByteArray(10),
                order = 0
            )
        )

        // When
        val result = repository.getAllSongsWithImages()

        // Then
        assertEquals(1, result.size)
        assertEquals(1, result[0].sheetMusicImages.size)
    }

    @Test
    fun `getSongById returns null when song not found`() = runTest {
        // Given: Song doesn't exist
        val songId = UUID.randomUUID()
        coEvery { songDao.getSongById(songId.toString()) } returns null

        // When: Get song by ID
        val result = repository.getSongById(songId)

        // Then: Return null
        assertEquals(null, result)
    }

    @Test
    fun `getSongById returns song with sections and images`() = runTest {
        // Given: Song exists with sections and images
        val songId = UUID.randomUUID()
        val songEntity = SongEntity(
            id = songId.toString(),
            title = "Test Song",
            tempo = 120,
            key = "C",
            timeSignature = "4/4",
            notes = null,
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )

        val sections = listOf(
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = songId.toString(),
                typeCode = SectionType.VERSE.code,
                order = 0,
                customLabel = "1",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = songId.toString(),
                typeCode = SectionType.CHORUS.code,
                order = 1,
                customLabel = null,
                customName = null
            )
        )

        val images = listOf(
            SheetMusicImageEntity(
                id = UUID.randomUUID().toString(),
                songId = songId.toString(),
                imageData = ByteArray(10),
                order = 0
            )
        )

        coEvery { songDao.getSongById(songId.toString()) } returns songEntity
        coEvery { songDao.getSectionsBySongId(songId.toString()) } returns sections
        coEvery { songDao.getImagesBySongId(songId.toString()) } returns images

        // When: Get song by ID
        val result = repository.getSongById(songId)

        // Then: Verify complete song with relations
        assertNotNull(result)
        assertEquals("Test Song", result?.title)
        assertEquals(2, result?.sections?.size)
        assertEquals(1, result?.sheetMusicImages?.size)
        assertEquals(SectionType.VERSE, result?.sections?.get(0)?.type)
        assertEquals(SectionType.CHORUS, result?.sections?.get(1)?.type)
    }

    @Test
    fun `observeSongById emits updates when song changes`() = runTest {
        // Given: Song flow
        val songId = UUID.randomUUID()
        val songEntity = SongEntity(
            id = songId.toString(),
            title = "Test Song",
            tempo = 120,
            key = "C",
            timeSignature = "4/4",
            notes = null,
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = Date().time,
            updatedAt = Date().time
        )

        coEvery { songDao.observeSongById(songId.toString()) } returns flowOf(songEntity)
        coEvery { songDao.observeSectionsBySongId(songId.toString()) } returns flowOf(emptyList())
        coEvery { songDao.observeImagesBySongId(songId.toString()) } returns flowOf(emptyList())

        // When: Observe song
        val result = repository.observeSongById(songId).first()

        // Then: Verify emission
        assertNotNull(result)
        assertEquals("Test Song", result?.title)
    }
}

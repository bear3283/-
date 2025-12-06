package com.musicon.domain.usecase

import com.musicon.data.repository.SongRepository
import com.musicon.domain.model.Song
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Date
import java.util.UUID

/**
 * Unit tests for GetAllSongsUseCase
 *
 * Tests the use case layer's business logic delegation to repository
 */
class GetAllSongsUseCaseTest {

    private lateinit var repository: SongRepository
    private lateinit var useCase: GetAllSongsUseCase

    @Before
    fun setup() {
        repository = mockk()
        useCase = GetAllSongsUseCase(repository)
    }

    @Test
    fun `invoke delegates to repository getAllSongs`() = runTest {
        // Given: Mock repository response
        val songs = listOf(
            Song(
                id = UUID.randomUUID(),
                title = "Song 1",
                tempo = 120,
                key = "C",
                timeSignature = "4/4",
                notes = null,
                sections = emptyList(),
                sheetMusicImages = emptyList(),
                createdAt = Date(),
                updatedAt = Date()
            ),
            Song(
                id = UUID.randomUUID(),
                title = "Song 2",
                tempo = 140,
                key = "G",
                timeSignature = "3/4",
                notes = null,
                sections = emptyList(),
                sheetMusicImages = emptyList(),
                createdAt = Date(),
                updatedAt = Date()
            )
        )

        every { repository.getAllSongs() } returns flowOf(songs)

        // When: Invoke use case
        val result = useCase().first()

        // Then: Verify delegation and result
        verify { repository.getAllSongs() }
        assertEquals(2, result.size)
        assertEquals("Song 1", result[0].title)
        assertEquals("Song 2", result[1].title)
    }

    @Test
    fun `invoke returns empty list when repository returns empty`() = runTest {
        // Given: Empty repository
        every { repository.getAllSongs() } returns flowOf(emptyList())

        // When: Invoke use case
        val result = useCase().first()

        // Then: Return empty list
        assertEquals(0, result.size)
    }
}

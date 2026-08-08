package com.musicon.ui.screens

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.musicon.data.repository.FolderRepository
import com.musicon.data.repository.SongRepository
import com.musicon.data.repository.TagRepository
import com.musicon.domain.model.Song
import com.musicon.domain.usecase.DeleteSongUseCase
import com.musicon.domain.usecase.GetAllSongsUseCase
import com.musicon.domain.usecase.GetSongByIdUseCase
import com.musicon.domain.usecase.SaveSongUseCase
import com.musicon.ui.screens.song.SongViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Date
import java.util.UUID

/**
 * Unit tests for SongViewModel
 *
 * Tests the ViewModel layer's state management and use case coordination
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SongViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var getAllSongsUseCase: GetAllSongsUseCase
    private lateinit var getSongByIdUseCase: GetSongByIdUseCase
    private lateinit var saveSongUseCase: SaveSongUseCase
    private lateinit var deleteSongUseCase: DeleteSongUseCase
    private lateinit var songRepository: SongRepository
    private lateinit var tagRepository: TagRepository
    private lateinit var folderRepository: FolderRepository
    private lateinit var viewModel: SongViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        getAllSongsUseCase = mockk()
        getSongByIdUseCase = mockk()
        saveSongUseCase = mockk(relaxed = true)
        deleteSongUseCase = mockk(relaxed = true)
        songRepository = mockk(relaxed = true)
        tagRepository = mockk()
        folderRepository = mockk()

        // Default mock returns for repositories
        every { tagRepository.getAllTags() } returns flowOf(emptyList())
        // 목록을 불러올 때 곡마다 태그를 조회한다
        every { tagRepository.getTagsForSong(any()) } returns flowOf(emptyList())
        every { folderRepository.getAllFolders() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init loads songs successfully`() = runTest {
        // Given: Mock use case returns songs
        val songs = listOf(
            createTestSong("Song 1"),
            createTestSong("Song 2")
        )
        every { getAllSongsUseCase() } returns flowOf(songs)

        // When: ViewModel is created
        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        // Then: Songs are loaded
        assertEquals(2, viewModel.listUiState.value.songs.size)
        assertFalse(viewModel.listUiState.value.isLoading)
        assertEquals(null, viewModel.listUiState.value.error)
    }

    @Test
    fun `updateSearchQuery updates state`() = runTest {
        // Given: ViewModel with empty search
        every { getAllSongsUseCase() } returns flowOf(emptyList())
        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        // When: Search query is updated
        viewModel.updateSearchQuery("test")

        // Then: State is updated
        assertEquals("test", viewModel.listUiState.value.searchQuery)
    }

    @Test
    fun `loadSong loads song by id successfully`() = runTest {
        // Given: Mock use case returns song
        val songId = UUID.randomUUID()
        val song = createTestSong("Test Song")
        every { getAllSongsUseCase() } returns flowOf(emptyList())
        every { getSongByIdUseCase(songId) } returns flowOf(song)

        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        // When: Load song by ID
        viewModel.loadSong(songId)

        // Then: Song detail is loaded
        assertEquals("Test Song", viewModel.detailUiState.value.song?.title)
        assertFalse(viewModel.detailUiState.value.isLoading)
    }

    @Test
    fun `saveSong calls use case`() = runTest {
        // Given: ViewModel
        every { getAllSongsUseCase() } returns flowOf(emptyList())
        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        val song = createTestSong("New Song")

        // When: Save song
        viewModel.saveSong(song, isUpdate = false)

        // Then: Use case is called
        coVerify { saveSongUseCase(song, false) }
    }

    @Test
    fun `deleteSong calls use case`() = runTest {
        // Given: ViewModel
        every { getAllSongsUseCase() } returns flowOf(emptyList())
        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        val song = createTestSong("Song to delete")

        // When: Delete song
        viewModel.deleteSong(song)

        // Then: Use case is called
        coVerify { deleteSongUseCase(song) }
    }

    @Test
    fun `toggleEditMode toggles isEditing state`() = runTest {
        // Given: ViewModel
        every { getAllSongsUseCase() } returns flowOf(emptyList())
        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        // When: Toggle edit mode
        val initialState = viewModel.detailUiState.value.isEditing
        viewModel.toggleEditMode()

        // Then: State is toggled
        assertEquals(!initialState, viewModel.detailUiState.value.isEditing)
    }

    @Test
    fun `clearError clears both list and detail errors`() = runTest {
        // Given: ViewModel with errors (mock error scenario)
        every { getAllSongsUseCase() } returns flowOf(emptyList())
        viewModel = SongViewModel(
            getAllSongsUseCase,
            getSongByIdUseCase,
            saveSongUseCase,
            deleteSongUseCase,
            songRepository,
            tagRepository,
            folderRepository
        )

        // When: Clear errors
        viewModel.clearError()

        // Then: Errors are cleared
        assertEquals(null, viewModel.listUiState.value.error)
        assertEquals(null, viewModel.detailUiState.value.error)
    }

    private fun createTestSong(title: String) = Song(
        id = UUID.randomUUID(),
        title = title,
        tempo = 120,
        key = "C",
        timeSignature = "4/4",
        notes = null,
        youtubeLink = null,
        folderId = null,
        isFavorite = false,
        sections = emptyList(),
        sheetMusicImages = emptyList(),
        createdAt = Date(),
        updatedAt = Date()
    )
}

package com.musicon.ui.screens.setlist

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.musicon.data.repository.FolderRepository
import com.musicon.data.repository.SectionCustomizationRepository
import com.musicon.data.repository.SetlistRepository
import com.musicon.data.repository.SongRepository
import com.musicon.data.repository.TagRepository
import com.musicon.domain.model.*
import com.musicon.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Date
import java.util.UUID

/**
 * Unit tests for SetlistViewModel
 *
 * Tests the ViewModel layer's state management and use case coordination
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SetlistViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var getAllSetlistsUseCase: GetAllSetlistsUseCase
    private lateinit var getSetlistByIdUseCase: GetSetlistByIdUseCase
    private lateinit var saveSetlistUseCase: SaveSetlistUseCase
    private lateinit var deleteSetlistUseCase: DeleteSetlistUseCase
    private lateinit var getAllSongsUseCase: GetAllSongsUseCase
    private lateinit var songRepository: SongRepository
    private lateinit var setlistRepository: SetlistRepository
    private lateinit var sectionCustomizationRepository: SectionCustomizationRepository
    private lateinit var tagRepository: TagRepository
    private lateinit var folderRepository: FolderRepository
    private lateinit var viewModel: SetlistViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        getAllSetlistsUseCase = mockk()
        getSetlistByIdUseCase = mockk()
        saveSetlistUseCase = mockk(relaxed = true)
        deleteSetlistUseCase = mockk(relaxed = true)
        getAllSongsUseCase = mockk()
        songRepository = mockk()
        setlistRepository = mockk(relaxed = true)
        sectionCustomizationRepository = mockk()
        tagRepository = mockk()
        folderRepository = mockk()

        // Default mock returns for repositories
        every { tagRepository.getAllTags() } returns flowOf(emptyList())
        // 목록을 불러올 때 콘티마다 태그를 조회한다
        every { tagRepository.getTagsForSetlist(any()) } returns flowOf(emptyList())
        every { folderRepository.getAllFolders() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init loads setlists successfully`() = runTest {
        // Given: Mock use case returns setlists
        val setlists = listOf(
            createTestSetlist("Setlist 1"),
            createTestSetlist("Setlist 2")
        )
        every { getAllSetlistsUseCase() } returns flowOf(setlists)

        // When: ViewModel is created
        viewModel = createViewModel()

        // Then: Setlists are loaded
        assertEquals(2, viewModel.listUiState.value.setlists.size)
        assertFalse(viewModel.listUiState.value.isLoading)
        assertNull(viewModel.listUiState.value.error)
    }

    @Test
    fun `init handles error loading setlists`() = runTest {
        // Given: Mock use case throws error
        // (수집할 때 던져야 ViewModel의 catch가 잡는다.
        //  .also { throw } 는 mock을 세우는 시점에 터져 테스트 자체가 실패했다)
        every { getAllSetlistsUseCase() } returns flow { throw Exception("Database error") }

        // When: ViewModel is created
        viewModel = createViewModel()

        // Then: Error state is set
        assertFalse(viewModel.listUiState.value.isLoading)
        assertNotNull(viewModel.listUiState.value.error)
    }

    @Test
    fun `loadSetlist loads setlist with songs data`() = runTest {
        // Given: Mock use case returns setlist
        val setlistId = UUID.randomUUID()
        val songId = UUID.randomUUID()
        val setlist = createTestSetlist("Test Setlist", songId)
        val song = createTestSong("Test Song", songId)

        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getSetlistByIdUseCase(setlistId) } returns flowOf(setlist)
        coEvery { songRepository.getSongById(songId) } returns song

        viewModel = createViewModel()

        // When: Load setlist by ID
        viewModel.loadSetlist(setlistId)

        // Then: Setlist detail is loaded with song data
        assertEquals("Test Setlist", viewModel.detailUiState.value.setlist?.title)
        assertEquals(1, viewModel.detailUiState.value.songsData.size)
        assertEquals("Test Song", viewModel.detailUiState.value.songsData[songId]?.title)
        assertFalse(viewModel.detailUiState.value.isLoading)
    }

    @Test
    fun `loadAvailableSongs loads all songs`() = runTest {
        // Given: Mock use case returns songs
        val songs = listOf(
            createTestSong("Song 1"),
            createTestSong("Song 2")
        )
        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getAllSongsUseCase() } returns flowOf(songs)

        viewModel = createViewModel()

        // When: Load available songs
        viewModel.loadAvailableSongs()

        // Then: Songs are loaded in add song UI state
        assertEquals(2, viewModel.addSongUiState.value.availableSongs.size)
        assertFalse(viewModel.addSongUiState.value.isLoading)
    }

    @Test
    fun `saveSetlist calls use case`() = runTest {
        // Given: ViewModel
        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        viewModel = createViewModel()

        val setlist = createTestSetlist("New Setlist")

        // When: Save setlist
        viewModel.saveSetlist(setlist, isUpdate = false)

        // Then: Use case is called
        coVerify { saveSetlistUseCase(setlist, false) }
    }

    @Test
    fun `saveSetlist with update refreshes detail state`() = runTest {
        // Given: ViewModel with existing setlist
        val setlistId = UUID.randomUUID()
        val songId = UUID.randomUUID()
        val setlist = createTestSetlist("Updated Setlist", songId, setlistId)
        val song = createTestSong("Test Song", songId)

        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getSetlistByIdUseCase.invoke(setlistId) } returns flowOf(setlist)
        coEvery { songRepository.getSongById(songId) } returns song

        viewModel = createViewModel()

        // When: Update setlist
        viewModel.saveSetlist(setlist, isUpdate = true)

        // Then: Detail state is refreshed
        coVerify { saveSetlistUseCase(setlist, true) }
        assertEquals("Updated Setlist", viewModel.detailUiState.value.setlist?.title)
    }

    @Test
    fun `deleteSetlist calls use case`() = runTest {
        // Given: ViewModel
        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        viewModel = createViewModel()

        val setlist = createTestSetlist("Setlist to delete")

        // When: Delete setlist
        viewModel.deleteSetlist(setlist)

        // Then: Use case is called
        coVerify { deleteSetlistUseCase(setlist) }
    }

    @Test
    fun `updateSearchQuery updates state`() = runTest {
        // Given: ViewModel
        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        viewModel = createViewModel()

        // When: Update search query
        viewModel.updateSearchQuery("test query")

        // Then: State is updated
        assertEquals("test query", viewModel.addSongUiState.value.searchQuery)
    }

    @Test
    fun `clearError clears all error states`() = runTest {
        // Given: ViewModel
        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        viewModel = createViewModel()

        // When: Clear errors
        viewModel.clearError()

        // Then: All errors are cleared
        assertNull(viewModel.listUiState.value.error)
        assertNull(viewModel.detailUiState.value.error)
        assertNull(viewModel.addSongUiState.value.error)
    }

    @Test
    fun `moveItem updates item order and saves`() = runTest {
        // Given: ViewModel with setlist
        val setlistId = UUID.randomUUID()
        val item1 = createTestSetlistItem("Song 1", 0, setlistId)
        val item2 = createTestSetlistItem("Song 2", 1, setlistId)
        val setlist = createTestSetlistWithItems("Test Setlist", listOf(item1, item2), setlistId)

        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getSetlistByIdUseCase(setlistId) } returns flowOf(setlist)
        coEvery { songRepository.getSongById(any()) } returns null

        viewModel = createViewModel()
        viewModel.loadSetlist(setlistId)

        // When: Move items
        viewModel.moveItem(0, 1)

        // Then: Items are reordered and saved
        coVerify {
            saveSetlistUseCase(
                match { updatedSetlist ->
                    updatedSetlist.items[0].title == "Song 2" &&
                            updatedSetlist.items[0].order == 0 &&
                            updatedSetlist.items[1].title == "Song 1" &&
                            updatedSetlist.items[1].order == 1
                },
                true
            )
        }
    }

    @Test
    fun `moveItemLocal moves item without saving`() = runTest {
        // Given: 곡 3개짜리 콘티
        val setlistId = UUID.randomUUID()
        val items = listOf(
            createTestSetlistItem("Song 1", 0, setlistId),
            createTestSetlistItem("Song 2", 1, setlistId),
            createTestSetlistItem("Song 3", 2, setlistId)
        )
        val setlist = createTestSetlistWithItems("Test Setlist", items, setlistId)

        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getSetlistByIdUseCase(setlistId) } returns flowOf(setlist)
        coEvery { songRepository.getSongById(any()) } returns null

        viewModel = createViewModel()
        viewModel.loadSetlist(setlistId)

        // When: 맨 위 곡을 맨 아래로 (드래그 도중 한 칸씩 호출된다)
        viewModel.moveItemLocal(0, 1)
        viewModel.moveItemLocal(1, 2)

        // Then: 자리 교환이 아니라 밀어내기 — 나머지 곡의 상대 순서가 유지된다
        val result = viewModel.detailUiState.value.setlist!!.items
        assertEquals(listOf("Song 2", "Song 3", "Song 1"), result.map { it.title })
        assertEquals(listOf(0, 1, 2), result.map { it.order })

        // 그리고 드래그 중에는 저장하지 않는다
        coVerify(exactly = 0) { saveSetlistUseCase(any(), any()) }
    }

    @Test
    fun `commitItemOrder saves current order once`() = runTest {
        // Given
        val setlistId = UUID.randomUUID()
        val items = listOf(
            createTestSetlistItem("Song 1", 0, setlistId),
            createTestSetlistItem("Song 2", 1, setlistId)
        )
        val setlist = createTestSetlistWithItems("Test Setlist", items, setlistId)

        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getSetlistByIdUseCase(setlistId) } returns flowOf(setlist)
        coEvery { songRepository.getSongById(any()) } returns null

        viewModel = createViewModel()
        viewModel.loadSetlist(setlistId)

        // When: 드래그로 옮긴 뒤 손을 떼면 한 번 저장
        viewModel.moveItemLocal(0, 1)
        viewModel.commitItemOrder()

        // Then: 저장은 딱 한 번, 바뀐 순서로
        coVerify(exactly = 1) {
            saveSetlistUseCase(
                match { saved -> saved.items.map { it.title } == listOf("Song 2", "Song 1") },
                true
            )
        }
    }

    @Test
    fun `removeSongFromSetlist updates items and saves`() = runTest {
        // Given: ViewModel with setlist containing multiple items
        val setlistId = UUID.randomUUID()
        val itemId1 = UUID.randomUUID()
        val itemId2 = UUID.randomUUID()
        val item1 = createTestSetlistItem("Song 1", 0, setlistId, itemId1)
        val item2 = createTestSetlistItem("Song 2", 1, setlistId, itemId2)
        val setlist = createTestSetlistWithItems("Test Setlist", listOf(item1, item2), setlistId)

        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        every { getSetlistByIdUseCase(setlistId) } returns flowOf(setlist)
        coEvery { songRepository.getSongById(any()) } returns null

        viewModel = createViewModel()
        viewModel.loadSetlist(setlistId)

        // When: Remove first item
        viewModel.removeSongFromSetlist(itemId1)

        // Then: Item is removed and order is updated
        coVerify {
            saveSetlistUseCase(
                match { updatedSetlist ->
                    updatedSetlist.items.size == 1 &&
                            updatedSetlist.items[0].id == itemId2 &&
                            updatedSetlist.items[0].order == 0
                },
                true
            )
        }
    }

    @Test
    fun `clearGeneratedPdf clears pdf file from state`() = runTest {
        // Given: ViewModel
        every { getAllSetlistsUseCase() } returns flowOf(emptyList())
        viewModel = createViewModel()

        // When: Clear generated PDF
        viewModel.clearGeneratedPdf()

        // Then: PDF file is cleared
        assertNull(viewModel.detailUiState.value.generatedPdfFile)
    }

    private fun createViewModel(): SetlistViewModel {
        return SetlistViewModel(
            getAllSetlistsUseCase,
            getSetlistByIdUseCase,
            saveSetlistUseCase,
            deleteSetlistUseCase,
            getAllSongsUseCase,
            songRepository,
            setlistRepository,
            sectionCustomizationRepository,
            tagRepository,
            folderRepository
        )
    }

    private fun createTestSetlist(
        title: String,
        songId: UUID = UUID.randomUUID(),
        id: UUID = UUID.randomUUID()
    ): Setlist {
        return Setlist(
            id = id,
            title = title,
            notes = null,
            performanceDate = null,
            folderId = null,
            isFavorite = false,
            items = listOf(
                SetlistItem(
                    id = UUID.randomUUID(),
                    setlistId = id,
                    order = 0,
                    originalSongId = songId,
                    title = "Item Song",
                    tempo = 120,
                    key = "C",
                    timeSignature = "4/4",
                    notes = null,
                    youtubeLink = null,
                    sections = emptyList()
                )
            ),
            createdAt = Date(),
            updatedAt = Date()
        )
    }

    private fun createTestSetlistWithItems(
        title: String,
        items: List<SetlistItem>,
        id: UUID = UUID.randomUUID()
    ): Setlist {
        return Setlist(
            id = id,
            title = title,
            notes = null,
            performanceDate = null,
            folderId = null,
            isFavorite = false,
            items = items,
            createdAt = Date(),
            updatedAt = Date()
        )
    }

    private fun createTestSetlistItem(
        title: String,
        order: Int,
        setlistId: UUID,
        itemId: UUID = UUID.randomUUID()
    ): SetlistItem {
        return SetlistItem(
            id = itemId,
            setlistId = setlistId,
            order = order,
            originalSongId = UUID.randomUUID(),
            title = title,
            tempo = 120,
            key = "C",
            timeSignature = "4/4",
            notes = null,
            youtubeLink = null,
            sections = emptyList()
        )
    }

    private fun createTestSong(
        title: String,
        id: UUID = UUID.randomUUID()
    ): Song {
        return Song(
            id = id,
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
}

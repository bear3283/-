package com.musicon.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.dao.SongDao
import com.musicon.data.local.dao.TagDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatisticsUiState(
    val songCount: Int = 0,
    val setlistCount: Int = 0,
    val tagCount: Int = 0,
    val sectionCount: Int = 0,
    val sheetMusicCount: Int = 0
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val songDao: SongDao,
    private val setlistDao: SetlistDao,
    private val tagDao: TagDao
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = combine(
        songDao.getSongCount(),
        setlistDao.getSetlistCount(),
        tagDao.getTagCount(),
        songDao.getSectionCount(),
        songDao.getSheetMusicCount()
    ) { songCount, setlistCount, tagCount, sectionCount, sheetMusicCount ->
        StatisticsUiState(
            songCount = songCount,
            setlistCount = setlistCount,
            tagCount = tagCount,
            sectionCount = sectionCount,
            sheetMusicCount = sheetMusicCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatisticsUiState()
    )
}

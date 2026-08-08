package com.musicon.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.musicon.R
import com.musicon.ui.screens.setlist.SetlistDetailScreen
import com.musicon.ui.screens.setlist.SetlistListScreen
import com.musicon.ui.screens.song.SongDetailScreen
import com.musicon.ui.screens.song.SongListScreen
import com.musicon.ui.theme.Spacing
import com.musicon.ui.theme.WindowSize
import com.musicon.ui.theme.WindowSizeUtils
import java.util.UUID

/**
 * 곡 탭: EXPANDED(태블릿)에서는 좌 리스트 + 우 상세 2-pane, 그 외에는 기존 단일 화면.
 * iPad NavigationSplitView 대응.
 */
@Composable
fun SongsPane(
    windowSize: WindowSize,
    onSongClick: (UUID) -> Unit,
    onAddSong: () -> Unit,
    onEditSong: (UUID) -> Unit
) {
    if (!WindowSizeUtils.shouldShowMasterDetail(windowSize)) {
        SongListScreen(onSongClick = onSongClick, onAddSongClick = onAddSong)
        return
    }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedUuid = selectedId?.let { runCatching { UUID.fromString(it) }.getOrNull() }

    TwoPaneLayout(
        list = {
            SongListScreen(
                onSongClick = { selectedId = it.toString() },
                onAddSongClick = onAddSong,
                highlightedSongId = selectedUuid
            )
        },
        detail = {
            if (selectedUuid != null) {
                key(selectedUuid) {
                    SongDetailScreen(
                        songId = selectedUuid,
                        onNavigateBack = { selectedId = null },
                        onEditClick = onEditSong
                    )
                }
            } else {
                EmptyDetailPane(text = stringResource(R.string.select_a_song))
            }
        }
    )
}

/**
 * 콘티 탭: EXPANDED(태블릿)에서는 좌 리스트 + 우 상세 2-pane, 그 외에는 기존 단일 화면.
 */
@Composable
fun SetlistsPane(
    windowSize: WindowSize,
    onSetlistClick: (UUID) -> Unit,
    onAddSetlist: () -> Unit,
    onEditSetlist: (UUID) -> Unit,
    onEditSong: (UUID) -> Unit,
    onSheetMusicView: (setlistId: UUID, songIndex: Int) -> Unit
) {
    if (!WindowSizeUtils.shouldShowMasterDetail(windowSize)) {
        SetlistListScreen(onSetlistClick = onSetlistClick, onAddSetlistClick = onAddSetlist)
        return
    }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedUuid = selectedId?.let { runCatching { UUID.fromString(it) }.getOrNull() }

    TwoPaneLayout(
        list = {
            SetlistListScreen(
                onSetlistClick = { selectedId = it.toString() },
                onAddSetlistClick = onAddSetlist,
                highlightedSetlistId = selectedUuid
            )
        },
        detail = {
            if (selectedUuid != null) {
                key(selectedUuid) {
                    SetlistDetailScreen(
                        setlistId = selectedUuid,
                        onNavigateBack = { selectedId = null },
                        onNavigateToSetlist = { selectedId = it.toString() },
                        onEditClick = onEditSetlist,
                        onEditSongClick = onEditSong,
                        onSheetMusicViewClick = { songIndex -> onSheetMusicView(selectedUuid, songIndex) }
                    )
                }
            } else {
                EmptyDetailPane(text = stringResource(R.string.select_a_setlist))
            }
        }
    )
}

/**
 * 좌(리스트) : 우(상세) = 38 : 62 분할 2-pane 컨테이너.
 */
@Composable
private fun TwoPaneLayout(
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
        ) { list() }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.outlineVariant)
        )

        Box(
            modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight()
        ) { detail() }
    }
}

/**
 * 상세 pane에 아직 아무것도 선택되지 않았을 때의 안내 화면.
 */
@Composable
private fun EmptyDetailPane(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.padding(Spacing.xl)
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

package com.musicon.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.musicon.ui.screens.settings.ExportImportViewModel
import com.musicon.ui.screens.settings.ImportResultState
import com.musicon.ui.screens.song.AddEditSongScreen
import com.musicon.ui.screens.song.SongDetailScreen
import com.musicon.ui.screens.song.SongListScreen
import com.musicon.ui.screens.setlist.AddEditSetlistScreen
import com.musicon.ui.screens.setlist.AddSongToSetlistScreen
import com.musicon.ui.screens.setlist.SetlistDetailScreen
import com.musicon.ui.screens.setlist.SetlistListScreen
import com.musicon.ui.screens.settings.SettingsScreen
import com.musicon.ui.theme.rememberWindowSizeClass
import java.util.UUID

@Composable
fun MusiconNavHost(
    navController: NavHostController = rememberNavController(),
    pendingImportUri: Uri? = null
) {
    val context = LocalContext.current
    val windowSize = rememberWindowSizeClass()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Songs.route

    // 외부에서 .musicon 파일이 들어왔을 때 처리
    val importViewModel: ExportImportViewModel = hiltViewModel()
    val importUiState by importViewModel.uiState.collectAsState()
    var showImportConfirmDialog by remember { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf(pendingImportUri) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingUri) {
        if (pendingUri != null) showImportConfirmDialog = true
    }

    // 상단 탭(곡/콘티/설정)으로 이동하는 헬퍼
    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // 파일 열기(ACTION_VIEW) 경로의 가져오기 결과 — 성공 시 해당 목록으로 이동
    LaunchedEffect(importUiState.importResult) {
        importUiState.importResult?.let { result ->
            when (result) {
                is ImportResultState.Success -> {
                    importViewModel.clearImportResult()
                    when {
                        result.setlistCount > 0 -> navigateToTab(Screen.Setlists.route)
                        result.songCount > 0 -> navigateToTab(Screen.Songs.route)
                        else -> snackbarHostState.showSnackbar(
                            context.getString(R.string.import_success, result.songCount, result.setlistCount)
                        )
                    }
                }
                is ImportResultState.Error -> {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.import_failed, result.message)
                    )
                    importViewModel.clearImportResult()
                }
            }
        }
    }

    // 파일 가져오기 확인 다이얼로그
    if (showImportConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showImportConfirmDialog = false
                pendingUri = null
            },
            title = { Text(stringResource(R.string.import_dialog_title)) },
            text = { Text(stringResource(R.string.import_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUri?.let { importViewModel.importFromUri(context, it) }
                        showImportConfirmDialog = false
                        pendingUri = null
                    }
                ) {
                    Text(stringResource(R.string.import_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportConfirmDialog = false
                        pendingUri = null
                    }
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    AdaptiveNavigationScaffold(
        windowSize = windowSize,
        currentRoute = currentRoute,
        onNavigate = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Songs.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Song List (태블릿: 리스트+상세 2-pane / 폰: 단일)
            composable(Screen.Songs.route) {
                SongsPane(
                    windowSize = windowSize,
                    onSongClick = { songId ->
                        navController.navigate(Screen.SongDetail.createRoute(songId.toString()))
                    },
                    onAddSong = {
                        navController.navigate(Screen.AddSong.route)
                    },
                    onEditSong = { songId ->
                        navController.navigate(Screen.EditSong.createRoute(songId.toString()))
                    }
                )
            }

            // Song Detail
            composable(
                route = Screen.SongDetail.route,
                arguments = listOf(navArgument("songId") { type = NavType.StringType })
            ) { backStackEntry ->
                val songId = backStackEntry.arguments?.getString("songId")?.let { UUID.fromString(it) }
                songId?.let {
                    SongDetailScreen(
                        songId = it,
                        onNavigateBack = { navController.popBackStack() },
                        onEditClick = { id ->
                            navController.navigate(Screen.EditSong.createRoute(id.toString()))
                        }
                    )
                }
            }

            // Add Song
            composable(Screen.AddSong.route) {
                AddEditSongScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Edit Song
            composable(
                route = Screen.EditSong.route,
                arguments = listOf(navArgument("songId") { type = NavType.StringType })
            ) { backStackEntry ->
                val songId = backStackEntry.arguments?.getString("songId")?.let { UUID.fromString(it) }
                songId?.let {
                    AddEditSongScreen(
                        songId = it,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // Setlist List (태블릿: 리스트+상세 2-pane / 폰: 단일)
            composable(Screen.Setlists.route) {
                SetlistsPane(
                    windowSize = windowSize,
                    onSetlistClick = { setlistId ->
                        navController.navigate(Screen.SetlistDetail.createRoute(setlistId.toString()))
                    },
                    onAddSetlist = {
                        navController.navigate(Screen.AddSetlist.route)
                    },
                    onEditSetlist = { setlistId ->
                        navController.navigate(Screen.EditSetlist.createRoute(setlistId.toString()))
                    },
                    onEditSong = { songId ->
                        navController.navigate(Screen.EditSong.createRoute(songId.toString()))
                    },
                    onSheetMusicView = { setlistId, songIndex ->
                        navController.navigate(Screen.SetlistSheetMusicView.createRoute(setlistId.toString(), songIndex))
                    }
                )
            }

            // Setlist Detail
            composable(
                route = Screen.SetlistDetail.route,
                arguments = listOf(navArgument("setlistId") { type = NavType.StringType })
            ) { backStackEntry ->
                val setlistId = backStackEntry.arguments?.getString("setlistId")?.let { UUID.fromString(it) }
                setlistId?.let {
                    SetlistDetailScreen(
                        setlistId = it,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToSetlist = { newSetlistId ->
                            navController.navigate(Screen.SetlistDetail.createRoute(newSetlistId.toString())) {
                                popUpTo(Screen.SetlistDetail.createRoute(it.toString())) { inclusive = true }
                            }
                        },
                        onEditClick = { id ->
                            navController.navigate(Screen.EditSetlist.createRoute(id.toString()))
                        },
                        onEditSongClick = { songId ->
                            navController.navigate(Screen.EditSong.createRoute(songId.toString()))
                        },
                        onSheetMusicViewClick = { songIndex ->
                            navController.navigate(Screen.SetlistSheetMusicView.createRoute(it.toString(), songIndex))
                        }
                    )
                }
            }

            // Setlist Sheet Music View
            composable(
                route = Screen.SetlistSheetMusicView.route,
                arguments = listOf(
                    navArgument("setlistId") { type = NavType.StringType },
                    navArgument("songIndex") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val setlistId = backStackEntry.arguments?.getString("setlistId")?.let { UUID.fromString(it) }
                val songIndex = backStackEntry.arguments?.getInt("songIndex") ?: 0
                setlistId?.let {
                    com.musicon.ui.screens.setlist.SetlistSheetMusicViewScreen(
                        setlistId = it,
                        initialSongIndex = songIndex,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // Add Setlist
            composable(Screen.AddSetlist.route) {
                AddEditSetlistScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Edit Setlist
            composable(
                route = Screen.EditSetlist.route,
                arguments = listOf(navArgument("setlistId") { type = NavType.StringType })
            ) { backStackEntry ->
                val setlistId = backStackEntry.arguments?.getString("setlistId")?.let { UUID.fromString(it) }
                setlistId?.let {
                    AddEditSetlistScreen(
                        setlistId = it,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // Add Song to Setlist
            composable(
                route = Screen.AddSongToSetlist.route,
                arguments = listOf(navArgument("setlistId") { type = NavType.StringType })
            ) { backStackEntry ->
                val setlistId = backStackEntry.arguments?.getString("setlistId")?.let { UUID.fromString(it) }
                setlistId?.let {
                    AddSongToSetlistScreen(
                        setlistId = it,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // Settings
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToSectionCustomization = {
                        navController.navigate(Screen.SectionCustomization.route)
                    },
                    onNavigateToTagManagement = {
                        navController.navigate(Screen.TagManagement.route)
                    },
                    onNavigateToFolderManagement = {
                        navController.navigate(Screen.FolderManagement.route)
                    },
                    onNavigateToStatistics = {
                        navController.navigate(Screen.Statistics.route)
                    },
                    onNavigateToPDFExportSettings = {
                        navController.navigate(Screen.PDFExportSettings.route)
                    },
                    onNavigateToUserGuide = {
                        navController.navigate(Screen.UserGuide.route)
                    },
                    onImportedSongs = { navigateToTab(Screen.Songs.route) },
                    onImportedSetlists = { navigateToTab(Screen.Setlists.route) }
                )
            }

            // User Guide
            composable(Screen.UserGuide.route) {
                com.musicon.ui.screens.settings.UserGuideScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Section Customization
            composable(Screen.SectionCustomization.route) {
                com.musicon.ui.screens.settings.SectionCustomizationScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Tag Management
            composable(Screen.TagManagement.route) {
                com.musicon.ui.screens.settings.TagManagementScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Folder Management
            composable(Screen.FolderManagement.route) {
                com.musicon.ui.screens.settings.FolderManagementScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Statistics
            composable(Screen.Statistics.route) {
                com.musicon.ui.screens.settings.StatisticsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // PDF Export Settings
            composable(Screen.PDFExportSettings.route) {
                com.musicon.ui.screens.settings.PDFExportSettingsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

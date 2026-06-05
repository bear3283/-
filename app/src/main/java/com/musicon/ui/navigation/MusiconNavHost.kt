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
import androidx.hilt.navigation.compose.hiltViewModel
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

sealed class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
) {
    object Songs : BottomNavItem(
        route = Screen.Songs.route,
        icon = Icons.Default.LibraryMusic,
        label = "곡"
    )

    object Setlists : BottomNavItem(
        route = Screen.Setlists.route,
        icon = Icons.Default.QueueMusic,
        label = "콘티"
    )

    object Settings : BottomNavItem(
        route = Screen.Settings.route,
        icon = Icons.Default.Settings,
        label = "설정"
    )
}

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

    LaunchedEffect(importUiState.importResult) {
        importUiState.importResult?.let { result ->
            val message = when (result) {
                is ImportResultState.Success ->
                    "가져오기 완료: 곡 ${result.songCount}개, 콘티 ${result.setlistCount}개"
                is ImportResultState.Error ->
                    "가져오기 실패: ${result.message}"
            }
            snackbarHostState.showSnackbar(message)
            importViewModel.clearImportResult()
        }
    }

    // 파일 가져오기 확인 다이얼로그
    if (showImportConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showImportConfirmDialog = false
                pendingUri = null
            },
            title = { Text("Musicon 파일 가져오기") },
            text = { Text("공유받은 .musicon 파일을 가져오시겠습니까?\n기존 데이터와 병합됩니다.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUri?.let { importViewModel.importFromUri(context, it) }
                        showImportConfirmDialog = false
                        pendingUri = null
                    }
                ) {
                    Text("가져오기")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportConfirmDialog = false
                        pendingUri = null
                    }
                ) {
                    Text("취소")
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
            // Song List
            composable(Screen.Songs.route) {
                SongListScreen(
                    onSongClick = { songId ->
                        navController.navigate(Screen.SongDetail.createRoute(songId.toString()))
                    },
                    onAddSongClick = {
                        navController.navigate(Screen.AddSong.route)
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

            // Setlist List
            composable(Screen.Setlists.route) {
                SetlistListScreen(
                    onSetlistClick = { setlistId ->
                        navController.navigate(Screen.SetlistDetail.createRoute(setlistId.toString()))
                    },
                    onAddSetlistClick = {
                        navController.navigate(Screen.AddSetlist.route)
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
                    }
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

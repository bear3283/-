package com.musicon.ui.navigation

sealed class Screen(val route: String) {
    // Main Tabs
    object Songs : Screen("songs")
    object Setlists : Screen("setlists")
    object Settings : Screen("settings")

    // Song Screens
    object SongDetail : Screen("song/{songId}") {
        fun createRoute(songId: String) = "song/$songId"
    }
    object AddSong : Screen("song/add")
    object EditSong : Screen("song/edit/{songId}") {
        fun createRoute(songId: String) = "song/edit/$songId"
    }

    // Setlist Screens
    object SetlistDetail : Screen("setlist/{setlistId}") {
        fun createRoute(setlistId: String) = "setlist/$setlistId"
    }
    object AddSetlist : Screen("setlist/add")
    object EditSetlist : Screen("setlist/edit/{setlistId}") {
        fun createRoute(setlistId: String) = "setlist/edit/$setlistId"
    }
    object AddSongToSetlist : Screen("setlist/{setlistId}/add-song") {
        fun createRoute(setlistId: String) = "setlist/$setlistId/add-song"
    }
    object SetlistSheetMusicView : Screen("setlist/{setlistId}/sheet-music/{songIndex}") {
        fun createRoute(setlistId: String, songIndex: Int) = "setlist/$setlistId/sheet-music/$songIndex"
    }

    // Settings Screens
    object SectionCustomization : Screen("settings/section-customization")
    object TagManagement : Screen("settings/tag-management")
    object FolderManagement : Screen("settings/folder-management")
    object Statistics : Screen("settings/statistics")
    object PDFExportSettings : Screen("settings/pdf-export-settings")
    object UserGuide : Screen("settings/user-guide")
}

package com.musicon.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.musicon.ui.theme.WindowSize
import com.musicon.ui.theme.WindowSizeUtils

/**
 * 적응형 네비게이션 컴포넌트
 * 화면 크기에 따라 Bottom Navigation 또는 Navigation Rail을 표시합니다.
 *
 * @param windowSize 현재 화면 크기
 * @param currentRoute 현재 선택된 라우트
 * @param onNavigate 네비게이션 콜백
 * @param content 메인 콘텐츠
 */
@Composable
fun AdaptiveNavigationScaffold(
    windowSize: WindowSize,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    if (WindowSizeUtils.shouldShowNavigationRail(windowSize)) {
        // Expanded: NavigationRail (좌측 사이드바)
        NavigationRailLayout(
            currentRoute = currentRoute,
            onNavigate = onNavigate,
            content = content
        )
    } else {
        // Compact/Medium: Bottom Navigation
        BottomNavigationLayout(
            currentRoute = currentRoute,
            onNavigate = onNavigate,
            content = content
        )
    }
}

/**
 * Bottom Navigation 레이아웃 (스마트폰)
 */
@Composable
private fun BottomNavigationLayout(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    // 악보보기 모드에서는 하단 탭바를 숨김
    val shouldHideBottomBar = currentRoute.contains("/sheet-music/")
    val isDarkTheme = isSystemInDarkTheme()

    // 다크모드 대응 배경색
    val navBarColor = if (isDarkTheme) {
        Color(0xFF1C1B1F).copy(alpha = 0.85f)  // Material 3 dark surface
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            if (!shouldHideBottomBar) {
                NavigationBar(
                    windowInsets = WindowInsets(0.dp),
                    containerColor = navBarColor,
                    tonalElevation = 0.dp
                ) {
                    NavigationDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute.startsWith(destination.route),
                            onClick = { onNavigate(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        content(paddingValues)
    }
}

/**
 * Navigation Rail 레이아웃 (태블릿)
 */
@Composable
private fun NavigationRailLayout(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    // 악보보기 모드에서는 네비게이션 레일을 숨김
    val shouldHideNavigationRail = currentRoute.contains("/sheet-music/")
    val isDarkTheme = isSystemInDarkTheme()

    // 다크모드 대응 배경색
    val navRailColor = if (isDarkTheme) {
        Color(0xFF1C1B1F).copy(alpha = 0.85f)  // Material 3 dark surface
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    if (shouldHideNavigationRail) {
        // 악보보기 모드: 네비게이션 없이 전체 화면
        Box(modifier = Modifier.fillMaxSize()) {
            content(PaddingValues(0.dp))
        }
    } else {
        // 일반 모드: Navigation Rail 표시
        Row(modifier = Modifier.fillMaxSize()) {
            // Left: Navigation Rail
            NavigationRail(
                modifier = Modifier.fillMaxHeight(),
                windowInsets = WindowInsets(0.dp),
                containerColor = navRailColor
            ) {
                Spacer(Modifier.height(16.dp))

                NavigationDestinations.forEach { destination ->
                    NavigationRailItem(
                        selected = currentRoute.startsWith(destination.route),
                        onClick = { onNavigate(destination.route) },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }

            // Right: Content
            Box(modifier = Modifier.weight(1f)) {
                content(PaddingValues(0.dp))
            }
        }
    }
}

/**
 * 네비게이션 목적지 데이터 클래스
 */
private data class NavigationDestination(
    val route: String,
    val icon: ImageVector,
    val label: String
)

/**
 * 네비게이션 목적지 목록
 */
private val NavigationDestinations = listOf(
    NavigationDestination(
        route = Screen.Songs.route,
        icon = Icons.Default.LibraryMusic,
        label = "곡"
    ),
    NavigationDestination(
        route = Screen.Setlists.route,
        icon = Icons.Default.QueueMusic,
        label = "콘티"
    ),
    NavigationDestination(
        route = Screen.Settings.route,
        icon = Icons.Default.Settings,
        label = "설정"
    )
)

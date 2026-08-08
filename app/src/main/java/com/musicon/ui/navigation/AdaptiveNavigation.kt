package com.musicon.ui.navigation

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.musicon.R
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
    // 악보보기(공연) 모드에서는 네비게이션을 숨기고 전체 화면을 쓴다
    val hideNavigation = currentRoute.contains("/sheet-music/")
    val useRail = WindowSizeUtils.shouldShowNavigationRail(windowSize)

    val isDarkTheme = isSystemInDarkTheme()
    // 다크모드 대응 배경색
    val navColor = if (isDarkTheme) {
        Color(0xFF1C1B1F).copy(alpha = 0.85f)  // Material 3 dark surface
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    // 레일/하단바를 갈아끼우더라도 [content]는 항상 같은 자리에서 호출해야 한다.
    // 예전처럼 최상위 if/else로 레이아웃을 통째로 나누면, 화면을 돌려 크기 등급이 바뀔 때
    // NavHost가 통째로 파괴됐다가 다시 만들어져 열려 있던 화면의 상태가 전부 날아간다.
    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            if (!hideNavigation && !useRail) {
                NavigationBar(
                    containerColor = navColor,
                    tonalElevation = 0.dp
                ) {
                    NavigationDestinations.forEach { destination ->
                        val label = stringResource(destination.labelRes)
                        NavigationBarItem(
                            selected = currentRoute.startsWith(destination.route),
                            onClick = { onNavigate(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Row(modifier = Modifier.fillMaxSize()) {
            if (!hideNavigation && useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = navColor
                ) {
                    Spacer(Modifier.height(16.dp))

                    NavigationDestinations.forEach { destination ->
                        val label = stringResource(destination.labelRes)
                        NavigationRailItem(
                            selected = currentRoute.startsWith(destination.route),
                            onClick = { onNavigate(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                content(paddingValues)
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
    @StringRes val labelRes: Int
)

/**
 * 네비게이션 목적지 목록
 */
private val NavigationDestinations = listOf(
    NavigationDestination(
        route = Screen.Songs.route,
        icon = Icons.Default.LibraryMusic,
        labelRes = R.string.nav_songs
    ),
    NavigationDestination(
        route = Screen.Setlists.route,
        icon = Icons.Default.QueueMusic,
        labelRes = R.string.nav_setlists
    ),
    NavigationDestination(
        route = Screen.Settings.route,
        icon = Icons.Default.Settings,
        labelRes = R.string.settings
    )
)

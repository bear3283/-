package com.musicon.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 화면 크기 분류
 * Material Design 3의 Window Size Class 기준 사용
 */
enum class WindowSize {
    /** 600dp 미만 (스마트폰 세로) */
    COMPACT,

    /** 600dp ~ 840dp (스마트폰 가로, 작은 태블릿) */
    MEDIUM,

    /** 840dp 이상 (태블릿, 폴더블 펼침) */
    EXPANDED
}

/**
 * 현재 화면 크기 클래스를 계산합니다.
 *
 * @return 현재 화면의 WindowSize
 */
@Composable
fun rememberWindowSizeClass(): WindowSize {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    return when {
        screenWidth < 600.dp -> WindowSize.COMPACT
        screenWidth < 840.dp -> WindowSize.MEDIUM
        else -> WindowSize.EXPANDED
    }
}


/**
 * 화면 크기별 유틸리티 함수
 */
object WindowSizeUtils {
    fun contentPadding(windowSize: WindowSize): Dp = when (windowSize) {
        WindowSize.COMPACT -> 16.dp
        WindowSize.MEDIUM -> 20.dp
        WindowSize.EXPANDED -> 24.dp
    }

    fun cardPadding(windowSize: WindowSize): Dp = when (windowSize) {
        WindowSize.COMPACT -> 12.dp
        WindowSize.MEDIUM -> 16.dp
        WindowSize.EXPANDED -> 20.dp
    }

    fun gridColumns(windowSize: WindowSize): Int = when (windowSize) {
        WindowSize.COMPACT -> 1
        WindowSize.MEDIUM -> 2
        WindowSize.EXPANDED -> 3
    }

    /**
     * NavigationRail 표시 여부
     */
    fun shouldShowNavigationRail(windowSize: WindowSize): Boolean =
        windowSize == WindowSize.EXPANDED

    /**
     * Master-Detail 레이아웃 사용 여부
     */
    fun shouldShowMasterDetail(windowSize: WindowSize): Boolean =
        windowSize == WindowSize.EXPANDED
}

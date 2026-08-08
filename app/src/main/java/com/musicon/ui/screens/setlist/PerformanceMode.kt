package com.musicon.ui.screens.setlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.musicon.domain.model.SetlistItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 공연 모드에서 실제로 넘겨지는 한 장.
 *
 * 곡 페이저 + 악보 페이저의 2중 구조를 하나의 평면 목록으로 펼쳐서
 * 스와이프 / 탭 / (추후) 페달·키보드 입력이 전부 인덱스 하나만 다루도록 한다.
 * 악보가 없는 곡도 곡 정보만 보여주는 페이지 한 장을 차지한다.
 */
data class PerformancePage(
    val songIndex: Int,
    val item: SetlistItem,
    val imageIndex: Int,
    val imageCount: Int,
    /**
     * 악보 한 장을 가로 띠로 나눠 볼 때 이 페이지가 몇 번째 띠인지.
     * 나누지 않을 때(세로 보기)는 항상 0, [bandCount]는 1이다.
     */
    val bandIndex: Int = 0,
    val bandCount: Int = 1
) {
    val hasSheetMusic: Boolean get() = imageCount > 0

    /** 악보 한 장을 여러 띠로 나눠 보고 있는가. */
    val isBanded: Boolean get() = bandCount > 1
}

/**
 * 콘티 항목 목록을 공연 모드 페이지 목록으로 펼친다.
 *
 * 곡 → 악보장 → (가로 띠) 순으로 평면화하므로, 화면은 인덱스 하나만 다루면 된다.
 *
 * @param bandCountOf 악보 한 장을 가로로 몇 개의 띠로 나눌지(기본 1 = 나누지 않음)
 * @param imageCountOf 해당 항목의 악보 이미지 장수.
 *   후행 람다로 넘길 수 있도록 마지막에 둔다.
 */
fun buildPerformancePages(
    items: List<SetlistItem>,
    bandCountOf: (item: SetlistItem, imageIndex: Int) -> Int = { _, _ -> 1 },
    imageCountOf: (SetlistItem) -> Int
): List<PerformancePage> {
    val pages = mutableListOf<PerformancePage>()
    items.forEachIndexed { songIndex, item ->
        val imageCount = imageCountOf(item)
        if (imageCount == 0) {
            pages += PerformancePage(songIndex, item, imageIndex = 0, imageCount = 0)
        } else {
            repeat(imageCount) { imageIndex ->
                val bandCount = bandCountOf(item, imageIndex).coerceAtLeast(1)
                repeat(bandCount) { bandIndex ->
                    pages += PerformancePage(
                        songIndex = songIndex,
                        item = item,
                        imageIndex = imageIndex,
                        imageCount = imageCount,
                        bandIndex = bandIndex,
                        bandCount = bandCount
                    )
                }
            }
        }
    }
    return pages
}

/**
 * 공연 모드의 페이지 이동 진입점.
 *
 * 화면의 모든 조작(탭, 그리고 추후 블루투스 페달·키보드·볼륨키 등 외부 입력)은
 * 여기 있는 [next] / [previous] 만 호출한다. 새로운 입력 수단을 추가할 때
 * 화면 코드가 아니라 입력을 이 두 함수에 연결하기만 하면 된다.
 */
@Stable
@OptIn(ExperimentalFoundationApi::class)
class PerformanceNavigator(
    private val pagerState: PagerState,
    private val scope: CoroutineScope
) {
    val currentPage: Int get() = pagerState.currentPage

    /**
     * 이동 기준은 [PagerState.currentPage]가 아니라 [PagerState.targetPage].
     * 애니메이션 도중 연달아 탭해도 눌린 횟수만큼 정확히 넘어가게 하기 위함.
     */
    private val basePage: Int get() = pagerState.targetPage

    val canGoNext: Boolean get() = basePage < pagerState.pageCount - 1

    val canGoPrevious: Boolean get() = basePage > 0

    fun next() {
        if (!canGoNext) return
        val target = basePage + 1
        scope.launch { pagerState.animateScrollToPage(target) }
    }

    fun previous() {
        if (!canGoPrevious) return
        val target = basePage - 1
        scope.launch { pagerState.animateScrollToPage(target) }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun rememberPerformanceNavigator(pagerState: PagerState): PerformanceNavigator {
    val scope = rememberCoroutineScope()
    return remember(pagerState, scope) { PerformanceNavigator(pagerState, scope) }
}

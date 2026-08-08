package com.musicon.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * LazyColumn 안에서 항목을 끌어서 순서를 바꾸는 상태 홀더.
 *
 * 헤더·입력폼 같은 고정 항목이 섞여 있는 목록에서도 쓸 수 있도록,
 * 이동은 인덱스가 아니라 **항목 key**로 주고받는다. 화면 쪽은 드래그 대상이
 * LazyColumn 안에서 몇 번째인지 신경 쓰지 않아도 된다.
 *
 * 드래그 도중에는 [onMove]가 한 칸씩 여러 번 호출되고, 손을 떼면 [onDragEnd]가
 * 한 번 호출된다. 저장(DB 쓰기)은 [onDragEnd]에서 하고 [onMove]는 화면 상태만
 * 바꾸게 하면 드래그 한 번에 쓰기가 한 번만 일어난다.
 */
@Stable
class DragDropListState(
    val listState: LazyListState,
    private val scope: CoroutineScope,
    private val isDraggable: (key: Any?) -> Boolean,
    private val onMove: (fromKey: Any, toKey: Any) -> Unit,
    private val onDragEnd: () -> Unit
) {
    /** 드래그 시작 이후 손가락이 움직인 누적 거리(px). */
    private var draggedDistance by mutableStateOf(0f)

    /** 드래그를 시작한 순간의 항목 정보(위치·높이 기준점). */
    private var initialElement by mutableStateOf<LazyListItemInfo?>(null)

    /** 지금 끌고 있는 항목의 key. 화면은 이 값으로 "떠 있는" 항목을 구분한다. */
    var draggingKey by mutableStateOf<Any?>(null)
        private set

    private var overscrollJob: Job? = null

    private val currentElement: LazyListItemInfo?
        get() = draggingKey?.let { key ->
            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
        }

    /** 끌고 있는 항목을 원래 자리에서 얼마나 띄워 그릴지(px). */
    val draggingItemOffset: Float
        get() {
            val initial = initialElement ?: return 0f
            val current = currentElement ?: return 0f
            return initial.offset + draggedDistance - current.offset
        }

    fun onDragStart(key: Any) {
        val item = listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == key } ?: return
        if (!isDraggable(item.key)) return
        draggedDistance = 0f
        initialElement = item
        draggingKey = item.key
    }

    fun onDrag(deltaY: Float) {
        draggedDistance += deltaY

        val initial = initialElement ?: return
        val current = currentElement ?: return

        val startOffset = initial.offset + draggedDistance
        val endOffset = startOffset + initial.size

        // 끌고 있는 항목이 이웃 항목의 중심선을 넘어서면 자리를 바꾼다.
        val movingDown = startOffset > current.offset
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            if (item.key == current.key || !isDraggable(item.key)) return@firstOrNull false
            val itemCenter = item.offset + item.size / 2f
            if (movingDown) endOffset > itemCenter && startOffset < itemCenter
            else startOffset < itemCenter && endOffset > itemCenter
        }
        if (target != null) {
            onMove(current.key, target.key)
        }

        // 화면 위/아래 끝에 닿으면 목록을 따라 스크롤한다.
        val overscroll = when {
            draggedDistance > 0 ->
                (endOffset - listState.layoutInfo.viewportEndOffset).takeIf { it > 0f }
            draggedDistance < 0 ->
                (startOffset - listState.layoutInfo.viewportStartOffset).takeIf { it < 0f }
            else -> null
        }
        if (overscroll != null) {
            if (overscrollJob?.isActive != true) {
                overscrollJob = scope.launch { listState.scrollBy(overscroll) }
            }
        } else {
            overscrollJob?.cancel()
        }
    }

    fun onDragInterrupted() {
        val wasDragging = draggingKey != null
        draggedDistance = 0f
        initialElement = null
        draggingKey = null
        overscrollJob?.cancel()
        if (wasDragging) onDragEnd()
    }
}

@Composable
fun rememberDragDropListState(
    listState: LazyListState = rememberLazyListState(),
    isDraggable: (key: Any?) -> Boolean = { true },
    onDragEnd: () -> Unit = {},
    onMove: (fromKey: Any, toKey: Any) -> Unit
): DragDropListState {
    val scope = rememberCoroutineScope()
    return remember(listState) {
        DragDropListState(
            listState = listState,
            scope = scope,
            isDraggable = isDraggable,
            onMove = onMove,
            onDragEnd = onDragEnd
        )
    }
}

/**
 * 드래그 핸들에 붙이는 제스처. 핸들을 누른 채 움직이면 바로 드래그가 시작된다.
 * (길게 누르기를 기다리지 않으므로 순서 바꾸기가 한 동작으로 끝난다.)
 */
fun Modifier.dragHandle(state: DragDropListState, key: Any): Modifier =
    this.pointerInput(key) {
        detectDragGestures(
            onDragStart = { state.onDragStart(key) },
            onDrag = { change, dragAmount ->
                change.consume()
                state.onDrag(dragAmount.y)
            },
            onDragEnd = { state.onDragInterrupted() },
            onDragCancel = { state.onDragInterrupted() }
        )
    }

/**
 * 목록 항목에 붙인다. 끌고 있는 항목은 손가락을 따라 떠오르고,
 * 나머지 항목은 애니메이션으로 부드럽게 자리를 옮긴다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LazyItemScope.draggableItem(state: DragDropListState, key: Any): Modifier =
    if (state.draggingKey == key) {
        Modifier
            .zIndex(1f)
            .graphicsLayer { translationY = state.draggingItemOffset }
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(12.dp))
    } else {
        Modifier.animateItemPlacement()
    }

package com.musicon.ui.screens.setlist

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.ui.components.Badge
import com.musicon.ui.components.FlowLayout
import com.musicon.ui.components.PageIndicator
import com.musicon.ui.components.SectionChip
import com.musicon.ui.screens.settings.SectionCustomizationViewModel
import com.musicon.ui.theme.Spacing
import com.musicon.util.ImageUtils
import com.musicon.util.colorWith
import com.musicon.util.labelWith
import com.musicon.util.SheetAnalysis
import com.musicon.util.SheetMusicAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/** 화면 좌/우 끝에서 이 비율만큼이 페이지 넘김 탭 영역. 가운데는 UI 표시/숨기기. */
private const val TAP_ZONE_FRACTION = 0.3f

/** 아래쪽 위치 표시 영역 높이. 악보가 이 영역을 침범하지 않도록 비워 둔다. */
private val BOTTOM_CHROME_HEIGHT = 64.dp

/** 화면 위/아래에서 이만큼은 오버레이 버튼 영역이라 페이지 넘김 탭으로 치지 않는다. */
private val CHROME_TOUCH_HEIGHT = 80.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SetlistSheetMusicViewScreen(
    setlistId: UUID,
    initialSongIndex: Int,
    onNavigateBack: () -> Unit,
    viewModel: SetlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.detailUiState.collectAsState()

    // Load customizations
    val customizationViewModel: SectionCustomizationViewModel = hiltViewModel()
    val customizations by customizationViewModel.customizations.collectAsState()

    LaunchedEffect(setlistId) {
        viewModel.loadSetlist(setlistId)
    }

    val setlist = uiState.setlist
    val songsData = uiState.songsData
    val sortedItems = remember(setlist) { setlist?.items?.sortedBy { it.order } ?: emptyList() }

    // 가로로 눕혀 악보를 크게 보는 모드. 켜면 화면을 가로로 고정하고
    // 악보 한 장을 가로 띠 여러 장으로 나눠 넘긴다.
    var bandMode by rememberSaveable { mutableStateOf(false) }

    // 악보 여백/단 경계 분석. 화면 크기와 무관하므로 한 번만 하고 재사용한다.
    val analyses by produceState(initialValue = emptyMap<String, SheetAnalysis>(), songsData) {
        value = withContext(Dispatchers.Default) {
            buildMap {
                songsData.forEach { (songId, song) ->
                    song.sheetMusicImages.forEachIndexed { index, bytes ->
                        SheetMusicAnalyzer.analyze(bytes)?.let { put(analysisKey(songId, index), it) }
                    }
                }
            }
        }
    }

    // 공연 중에는 화면이 꺼지면 안 되고, 시스템 막대도 비켜줘야 한다.
    //
    // 상태표시줄을 그대로 두면 그 아래 그려지는 닫기 버튼이 상태표시줄에 가려 눌리지 않고,
    // 연주 중에 잘못 쓸어내려 알림창이 열리기도 한다. 악보에 쓸 수 있는 높이도 그만큼 줄어든다.
    // 막대는 화면 끝에서 쓸어내리면 잠시 다시 나타난다.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }

        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insetsController?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // 밴드 모드일 때만 가로로 고정한다.
    //
    // 자동 회전에 맡기면 무대에서 폰을 들었다 놨다 할 때 의도치 않게 모드가 바뀌므로
    // 버튼으로만 바뀌게 한다. 센서(SENSOR_LANDSCAPE)가 아니라 고정 방향을 쓰는 이유도 같다 —
    // 자동 회전이 꺼진 기기에서도 동작해야 하고, 연주 중에 화면이 돌아가면 안 된다.
    DisposableEffect(bandMode) {
        val activity = view.context as? Activity
        activity?.requestedOrientation = if (bandMode) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val viewportWidth = constraints.maxWidth
        val viewportHeight = constraints.maxHeight

        // 곡 페이저 + 악보 페이저의 2중 구조를 평면 목록 하나로 펼친다.
        // 밴드 모드에서는 악보 한 장이 다시 여러 띠로 펼쳐진다.
        // 스와이프/탭/(추후) 외부 입력이 모두 인덱스 하나만 다루게 하기 위함.
        val pages = remember(sortedItems, songsData, analyses, bandMode, viewportWidth, viewportHeight) {
            buildPerformancePages(
                items = sortedItems,
                imageCountOf = { songsData[it.originalSongId]?.sheetMusicImages?.size ?: 0 },
                bandCountOf = { item, imageIndex ->
                    if (!bandMode) 1
                    else analyses[analysisKey(item.originalSongId, imageIndex)]
                        ?.bandCountFor(viewportWidth, viewportHeight) ?: 1
                }
            )
        }

        if (pages.isEmpty()) {
            // 아직 불러오는 중이거나(setlist == null), 곡이 하나도 없는 콘티.
            // 곡이 없으면 계속 기다려도 페이지가 생기지 않으므로 나갈 수 있게 해준다.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isLoading || setlist == null) {
                    CircularProgressIndicator()
                } else {
                    Text(
                        text = stringResource(R.string.add_songs_prompt),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.md)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = Color.White
                    )
                }
            }
            return@BoxWithConstraints
        }

    val initialPage = remember(pages) {
        pages.indexOfFirst { it.songIndex == initialSongIndex }.coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { pages.size }
    )

        // 페이지 이동의 단일 진입점. 탭도, 나중에 붙일 페달/키보드 입력도 여기만 호출한다.
        val navigator = rememberPerformanceNavigator(pagerState)

        // 가운데 탭으로 켜고 끄는 오버레이 UI(닫기 버튼 + 위치 표시)
        var chromeVisible by remember { mutableStateOf(true) }
        val chromeTouchHeightPx = with(LocalDensity.current) { CHROME_TOUCH_HEIGHT.toPx() }

        // 모드를 바꾸면 페이지 수가 달라진다. 보고 있던 곡의 첫 장으로 다시 맞춰준다.
        var pendingSongIndex by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(pages) {
            pendingSongIndex?.let { target ->
                val index = pages.indexOfFirst { it.songIndex == target }
                if (index >= 0) pagerState.scrollToPage(index)
                pendingSongIndex = null
            }
        }

        // 아래쪽 위치 표시가 악보를 가리지 않도록 그만큼 비워 둔다.
        // (표시를 껐다 켜도 악보 크기가 흔들리지 않게 항상 같은 값을 쓴다.)
        val bottomInset = if (sortedItems.size > 1 || pages.any { it.imageCount > 1 }) {
            BOTTOM_CHROME_HEIGHT
        } else {
            Spacing.lg
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                // 탭은 자식(스크롤/스와이프)이 소비하지 않으므로 여기까지 올라온다.
                // 드래그로 넘기거나 세로로 스크롤할 때는 탭으로 인식되지 않아 오작동하지 않는다.
                .pointerInput(navigator, chromeVisible, chromeTouchHeightPx) {
                    detectTapGestures { offset ->
                        // 오버레이(닫기·가로보기·위치 표시)가 떠 있는 위아래 띠는 넘김 영역에서 뺀다.
                        // 버튼을 누르려다 페이지가 넘어가지 않게 하기 위함.
                        val inChrome = chromeVisible &&
                            (offset.y < chromeTouchHeightPx || offset.y > size.height - chromeTouchHeightPx)
                        if (inChrome) return@detectTapGestures

                        when {
                            offset.x < size.width * TAP_ZONE_FRACTION -> navigator.previous()
                            offset.x > size.width * (1f - TAP_ZONE_FRACTION) -> navigator.next()
                            else -> chromeVisible = !chromeVisible
                        }
                    }
                }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val page = pages[pageIndex]
                val imageBytes = songsData[page.item.originalSongId]
                    ?.sheetMusicImages
                    ?.getOrNull(page.imageIndex)
                val analysis = analyses[analysisKey(page.item.originalSongId, page.imageIndex)]

                // 가로 보기에서는 나누지 않는 악보(가로로 넓은 원본)도 전체화면으로 그린다.
                // 곡 정보는 위쪽 오버레이에 있으므로 악보가 폭을 끝까지 쓸 수 있다.
                if (bandMode && imageBytes != null && analysis != null) {
                    // 가로 띠 한 장 — 화면 폭을 끝까지 쓰고 곡 정보는 오버레이로 뺀다
                    SheetBandPage(
                        imageBytes = imageBytes,
                        analysis = analysis,
                        band = remember(analysis, page.bandCount, page.bandIndex) {
                            analysis.bandRanges(page.bandCount).getOrNull(page.bandIndex)
                        },
                        contentDescription = stringResource(
                            R.string.sheet_music_indexed,
                            page.imageIndex + 1
                        )
                    )
                } else {
                    SheetMusicPage(
                        item = page.item,
                        imageBytes = imageBytes,
                        analysis = analysis,
                        imageLabelIndex = page.imageIndex,
                        bottomInset = bottomInset,
                        customizations = customizations
                    )
                }
            }

            val currentPage = pages[pagerState.currentPage.coerceIn(pages.indices)]

            // 닫기 + 가로 크게보기 전환
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White
                        )
                    }

                    // 밴드 모드에서는 곡 정보가 화면을 차지하지 않도록 여기에 얹는다
                    if (bandMode) {
                        Text(
                            text = currentPage.item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = Spacing.md)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    IconButton(
                        onClick = {
                            pendingSongIndex = currentPage.songIndex
                            bandMode = !bandMode
                        }
                    ) {
                        Icon(
                            imageVector = if (bandMode) {
                                Icons.Default.StayCurrentPortrait
                            } else {
                                Icons.Default.StayCurrentLandscape
                            },
                            contentDescription = stringResource(
                                if (bandMode) R.string.sheet_view_page else R.string.sheet_view_wide
                            ),
                            tint = Color.White
                        )
                    }
                }
            }

            // 현재 위치: 곡 순서 점 + 곡 안에서의 악보 장수(밴드 모드면 띠 번호까지)
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    val position = when {
                        currentPage.isBanded && currentPage.imageCount > 1 -> stringResource(
                            R.string.sheet_pager_band,
                            currentPage.imageIndex + 1,
                            currentPage.imageCount,
                            currentPage.bandIndex + 1,
                            currentPage.bandCount
                        )
                        currentPage.isBanded -> stringResource(
                            R.string.sheet_band,
                            currentPage.bandIndex + 1,
                            currentPage.bandCount
                        )
                        currentPage.imageCount > 1 -> stringResource(
                            R.string.sheet_pager,
                            currentPage.imageIndex + 1,
                            currentPage.imageCount
                        )
                        else -> null
                    }
                    if (position != null) {
                        Text(
                            text = position,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    if (sortedItems.size > 1) {
                        PageIndicator(
                            pageCount = sortedItems.size,
                            currentPage = currentPage.songIndex,
                            autoHide = false,
                            activeColor = Color.White,
                            inactiveColor = Color.White.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 가로 띠 한 장. 악보의 좌우 여백을 뺀 폭이 화면 폭을 꽉 채운다.
 *
 * 음표 크기는 표시되는 악보 폭에만 비례하므로, 폰을 눕혀 긴 변을 악보 폭으로 쓰는 이 모드가
 * 화면에서 악보를 가장 크게 보는 방법이다. 넘치는 세로는 여러 띠로 나눠 넘긴다.
 */
@Composable
private fun SheetBandPage(
    imageBytes: ByteArray,
    analysis: SheetAnalysis,
    band: ClosedFloatingPointRange<Float>?,
    contentDescription: String
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val reqWidth = constraints.maxWidth
        val bitmap by produceState<ImageBitmap?>(
            initialValue = null,
            imageBytes, analysis, band, reqWidth
        ) {
            value = if (band == null) null else withContext(Dispatchers.Default) {
                SheetMusicAnalyzer.decodeBand(imageBytes, analysis, band, reqWidth)?.asImageBitmap()
            }
        }

        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

/** 곡의 악보 한 장을 가리키는 키(곡 ID + 장 번호). */
private fun analysisKey(songId: UUID, imageIndex: Int): String = "$songId:$imageIndex"

/**
 * 공연 모드의 한 장. 곡 정보 + 곡 구조 + 악보가 **스크롤 없이** 한 화면에 모두 들어간다.
 *
 * 위쪽은 정보 영역(내용만큼만 차지), 남는 공간 전부를 악보가 채운다.
 * 악보는 잘리면 안 되므로 [ContentScale.Fit]으로 비율을 지킨 채 최대 크기로 그린다.
 */
@Composable
private fun SheetMusicPage(
    item: com.musicon.domain.model.SetlistItem,
    imageBytes: ByteArray?,
    analysis: SheetAnalysis?,
    imageLabelIndex: Int,
    bottomInset: Dp,
    customizations: List<com.musicon.domain.model.SectionCustomization> = emptyList()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = Spacing.lg, bottom = bottomInset)
    ) {
        // 글자는 여백을 두되, 악보는 화면 폭을 끝까지 쓴다.
        // 가로로 넓은 악보는 폭이 크기를 결정하므로 좌우 여백이 그대로 손해다.
        Column(modifier = Modifier.padding(horizontal = Spacing.lg)) {
            SongInfoHeader(item, customizations)
        }

        Spacer(modifier = Modifier.height(Spacing.md))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (imageBytes == null) {
                Text(
                    text = stringResource(R.string.no_sheet_music),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.6f)
                )
            } else {
                SheetMusicImage(
                    imageBytes = imageBytes,
                    analysis = analysis,
                    contentDescription = stringResource(
                        R.string.sheet_music_indexed,
                        imageLabelIndex + 1
                    )
                )
            }
        }
    }
}

/**
 * 악보 이미지. 표시 영역 크기를 먼저 잰 뒤 그 크기에 맞춰 축소 디코딩한다.
 *
 * [analysis]가 있으면 스캔 여백을 잘라내고 내용만 그린다 — 잘려나가는 건 흰 여백뿐인데
 * 그만큼 악보가 커지므로, 손실 없이 얻는 이득이다.
 *
 * 공연 중에는 넘김이 끊기지 않는 게 가장 중요하므로 디코딩은 백그라운드에서 하고,
 * 끝나기 전까지는 빈 화면 대신 아무것도 그리지 않는다(직전 장이 그대로 보인다).
 */
@Composable
private fun SheetMusicImage(
    imageBytes: ByteArray,
    analysis: SheetAnalysis?,
    contentDescription: String
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val reqWidth = with(density) { maxWidth.roundToPx() }
        val reqHeight = with(density) { maxHeight.roundToPx() }

        val bitmap by produceState<ImageBitmap?>(
            initialValue = null,
            imageBytes, analysis, reqWidth, reqHeight
        ) {
            value = withContext(Dispatchers.Default) {
                val trimmed = analysis?.let {
                    SheetMusicAnalyzer.decodeBand(imageBytes, it, it.top..it.bottom, reqWidth)
                }
                (trimmed ?: ImageUtils.decodeSampled(imageBytes, reqWidth, reqHeight))?.asImageBitmap()
            }
        }

        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun SongInfoHeader(
    item: com.musicon.domain.model.SetlistItem,
    customizations: List<com.musicon.domain.model.SectionCustomization> = emptyList()
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        // Spacer for close button area (빈 공간 - X 버튼 영역)
        Spacer(modifier = Modifier.height(36.dp))

        // Title and Info in one row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f, fill = false)
            )

            Spacer(modifier = Modifier.width(Spacing.md))

            // Song info badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                item.key?.let { key ->
                    Badge(
                        text = key,
                        textStyle = MaterialTheme.typography.titleMedium,
                        backgroundColor = Color.White.copy(alpha = 0.2f),
                        textColor = Color.White
                    )
                }
                item.tempo?.let { tempo ->
                    Badge(
                        text = "♩ = $tempo",
                        textStyle = MaterialTheme.typography.titleMedium,
                        backgroundColor = Color.White.copy(alpha = 0.2f),
                        textColor = Color.White
                    )
                }
                item.timeSignature?.let { ts ->
                    Badge(
                        text = ts,
                        textStyle = MaterialTheme.typography.titleMedium,
                        backgroundColor = Color.White.copy(alpha = 0.2f),
                        textColor = Color.White
                    )
                }
            }
        }

        // Song structure with arrows
        if (item.sections.isNotEmpty()) {
            FlowLayout(
                horizontalSpacing = Spacing.sm,
                verticalSpacing = Spacing.sm
            ) {
                item.sections.sortedBy { it.order }.forEachIndexed { index, section ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionChip(
                            sectionType = section.type,
                            label = section.labelWith(customizations),
                            color = section.colorWith(customizations)
                        )
                        // Arrow after each section except the last one
                        if (index < item.sections.size - 1) {
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

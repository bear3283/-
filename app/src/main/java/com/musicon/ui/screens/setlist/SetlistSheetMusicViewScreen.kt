package com.musicon.ui.screens.setlist

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import com.musicon.ui.components.Badge
import com.musicon.ui.components.FlowLayout
import com.musicon.ui.components.PageIndicator
import com.musicon.ui.components.SectionChip
import com.musicon.ui.screens.settings.SectionCustomizationViewModel
import com.musicon.ui.theme.Spacing
import java.util.UUID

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
    val customizationMap = customizations.associateBy { it.type }

    LaunchedEffect(setlistId) {
        viewModel.loadSetlist(setlistId)
    }

    val setlist = uiState.setlist
    val sortedItems = setlist?.items?.sortedBy { it.order } ?: emptyList()

    if (sortedItems.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialSongIndex.coerceIn(0, sortedItems.size - 1),
        pageCount = { sortedItems.size }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = sortedItems[page]
            val sheetMusicImages = uiState.songsData[item.originalSongId]?.sheetMusicImages ?: emptyList()

            SheetMusicPage(
                item = item,
                sheetMusicImages = sheetMusicImages,
                customizationMap = customizationMap
            )
        }

        // Close button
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

        // Page indicator
        if (sortedItems.size > 1) {
            PageIndicator(
                pageCount = sortedItems.size,
                currentPage = pagerState.currentPage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(Spacing.md),
                activeColor = Color.White,
                inactiveColor = Color.White.copy(alpha = 0.3f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SheetMusicPage(
    item: com.musicon.domain.model.SetlistItem,
    sheetMusicImages: List<ByteArray>,
    customizationMap: Map<com.musicon.domain.model.SectionType, com.musicon.domain.model.SectionCustomization> = emptyMap()
) {
    if (sheetMusicImages.isEmpty()) {
        // No sheet music - show song info only
        SongInfoOnly(item, customizationMap)
    } else {
        // Has sheet music - swipeable pages with header and image
        val imagePagerState = rememberPagerState(pageCount = { sheetMusicImages.size })

        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = imagePagerState,
                modifier = Modifier.fillMaxSize()
            ) { imageIndex ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Top,
                    contentPadding = PaddingValues(
                        top = Spacing.lg,
                        bottom = 80.dp // 인디케이터 공간 확보
                    )
                ) {
                    // Song info header
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.lg)
                        ) {
                            SongInfoHeader(item, customizationMap)
                        }
                        Spacer(modifier = Modifier.height(Spacing.lg))
                    }

                    // Sheet music image
                    item {
                        val bitmap = BitmapFactory.decodeByteArray(
                            sheetMusicImages[imageIndex],
                            0,
                            sheetMusicImages[imageIndex].size
                        )
                        bitmap?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = stringResource(R.string.sheet_music_indexed, imageIndex + 1),
                                modifier = Modifier.fillMaxWidth(),
                                contentScale = ContentScale.FillWidth,
                                alignment = Alignment.TopCenter
                            )
                        }
                    }
                }
            }

            // Image page indicator (하단에 오버레이)
            if (sheetMusicImages.size > 1) {
                PageIndicator(
                    pageCount = sheetMusicImages.size,
                    currentPage = imagePagerState.currentPage,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = Spacing.lg),
                    activeColor = Color.White,
                    inactiveColor = Color.White.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
private fun SongInfoOnly(
    item: com.musicon.domain.model.SetlistItem,
    customizationMap: Map<com.musicon.domain.model.SectionType, com.musicon.domain.model.SectionCustomization> = emptyMap()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.Center
    ) {
        SongInfoHeader(item, customizationMap)

        Spacer(modifier = Modifier.height(Spacing.xl))

        Text(
            text = stringResource(R.string.no_sheet_music),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun SongInfoHeader(
    item: com.musicon.domain.model.SetlistItem,
    customizationMap: Map<com.musicon.domain.model.SectionType, com.musicon.domain.model.SectionCustomization> = emptyMap()
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        // Spacer for close button area (빈 공간 - X 버튼 영역)
        Spacer(modifier = Modifier.height(40.dp))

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
                            label = section.displayLabel,
                            customization = customizationMap[section.type]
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

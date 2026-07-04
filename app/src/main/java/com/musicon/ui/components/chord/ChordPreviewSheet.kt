package com.musicon.ui.components.chord

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.musicon.R
import com.musicon.ui.theme.Spacing
import com.musicon.util.ChordSoundPlayer
import com.musicon.util.GuitarChordDatabase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordPreviewSheet(
    onDismiss: () -> Unit,
    initialRoot: String = "C"
) {
    val context = LocalContext.current

    var selectedRoot by remember { mutableStateOf(initialRoot) }
    var selectedQuality by remember { mutableStateOf("") }
    var showExtended by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var intervalSeconds by remember { mutableFloatStateOf(2.5f) }

    // 코드 진행 목록: (root, quality) 쌍
    val progression = remember { mutableStateListOf<Pair<String, String>>() }

    val roots = GuitarChordDatabase.allRoots
    val qualities = if (showExtended)
        GuitarChordDatabase.basicQualities + GuitarChordDatabase.extendedQualities
    else
        GuitarChordDatabase.basicQualities

    // 현재 선택된 코드 레이블
    fun chordLabel(root: String, quality: String): String {
        val qLabel = GuitarChordDatabase.allQualities.find { it.first == quality }?.second ?: quality
        return if (quality.isEmpty()) root else "$root $qLabel"
    }

    // Sheet 닫힐 때 정지
    DisposableEffect(Unit) {
        onDispose {
            ChordSoundPlayer.stop()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            ChordSoundPlayer.stop()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            // ── 타이틀 ────────────────────────────────────────────────────
            Text(
                text = stringResource(R.string.chord_preview),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // ── 근음 선택 ─────────────────────────────────────────────────
            Text(
                text = stringResource(R.string.chord_root),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(roots) { root ->
                    val isSelected = root == selectedRoot
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedRoot = root }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = root,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── 코드 종류 선택 ─────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.chord_type),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { showExtended = !showExtended }) {
                    Text(
                        text = if (showExtended) stringResource(R.string.chord_basic_only) else stringResource(R.string.chord_extended),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(qualities) { (key, label) ->
                    val isSelected = key == selectedQuality
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedQuality = key }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── 코드 추가 버튼 ─────────────────────────────────────────────
            Button(
                onClick = { progression.add(selectedRoot to selectedQuality) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.sm))
                Text("\"${chordLabel(selectedRoot, selectedQuality)}\" " + stringResource(R.string.action_add))
            }

            // ── 코드 진행 목록 ─────────────────────────────────────────────
            if (progression.isNotEmpty()) {
                Divider()

                Text(
                    text = stringResource(R.string.chord_progression, progression.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 코드 칩 목록 (감싸기 레이아웃)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    // 행별로 감싸기 위해 청크 분할
                    val rows = progression.chunked(4)
                    rows.forEachIndexed { rowIdx, rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            rowItems.forEachIndexed { colIdx, (root, quality) ->
                                val idx = rowIdx * 4 + colIdx
                                ChordChip(
                                    label = chordLabel(root, quality),
                                    index = idx + 1,
                                    onRemove = { progression.removeAt(idx) }
                                )
                            }
                        }
                    }
                }

                // ── 간격 선택 ─────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = stringResource(R.string.chord_interval),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(60.dp)
                    )
                    listOf(2f, 2.5f, 3f).forEach { sec ->
                        val isSelected = intervalSeconds == sec
                        FilterChip(
                            selected = isSelected,
                            onClick = { intervalSeconds = sec },
                            label = {
                                Text(
                                    text = stringResource(R.string.seconds_format, if (sec == 2.5f) "2.5" else sec.toInt().toString()),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                // ── 재생 / 정지 버튼 ──────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Button(
                        onClick = {
                            if (isPlaying) {
                                ChordSoundPlayer.stop()
                                isPlaying = false
                            } else {
                                ChordSoundPlayer.playProgression(
                                    context = context,
                                    chords = progression.toList(),
                                    intervalSeconds = intervalSeconds
                                )
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPlaying) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(if (isPlaying) stringResource(R.string.stop) else stringResource(R.string.play_all))
                    }

                    OutlinedButton(
                        onClick = {
                            ChordSoundPlayer.stop()
                            isPlaying = false
                            progression.clear()
                        },
                        modifier = Modifier.wrapContentWidth()
                    ) {
                        Text(stringResource(R.string.clear_all))
                    }
                }
            } else {
                // 빈 상태 안내
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.chord_progression_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ChordChip(
    label: String,
    index: Int,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$index. $label",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.remove),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

package com.musicon.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.musicon.R
import com.musicon.domain.model.SetlistItem
import com.musicon.util.colorWith
import com.musicon.util.labelWith
import com.musicon.ui.theme.BadgeKeyColor
import com.musicon.ui.theme.BadgeTempoColor
import com.musicon.ui.theme.BadgeTimeColor
import com.musicon.ui.theme.Spacing

@Composable
fun SetlistSongDetailCard(
    item: SetlistItem,
    index: Int,
    sheetMusicImages: List<ByteArray> = emptyList(),
    originalSongNotes: String? = null,
    modifier: Modifier = Modifier,
    onImageClick: ((Int) -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    customizations: List<com.musicon.domain.model.SectionCustomization> = emptyList(),
    onSectionsChanged: ((List<com.musicon.domain.model.SongSection>) -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        // Card with song info
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Song Number, Title, Info, and Edit Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )

                    // Song Info (Key, Tempo, Time Signature) — iOS 참고 선명한 색
                    item.key?.let { key ->
                        Badge(
                            text = key,
                            backgroundColor = BadgeKeyColor.copy(alpha = 0.15f),
                            textColor = BadgeKeyColor,
                            textStyle = MaterialTheme.typography.titleMedium
                        )
                    }
                    item.tempo?.let { tempo ->
                        Badge(
                            text = "♩ = $tempo",
                            backgroundColor = BadgeTempoColor.copy(alpha = 0.15f),
                            textColor = BadgeTempoColor,
                            textStyle = MaterialTheme.typography.titleMedium
                        )
                    }
                    item.timeSignature?.let { ts ->
                        Badge(
                            text = ts,
                            backgroundColor = BadgeTimeColor.copy(alpha = 0.15f),
                            textColor = BadgeTimeColor,
                            textStyle = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (onEditClick != null) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit_song),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 구조는 카드 밖으로 이동 — 곡 상세화면과 동일하게 표시(아래 참조)
            }
        }

        // 구조 — 곡 상세화면과 동일. 콜백이 있으면 편집 가능(추가 팔레트 + 순서변경 토글).
        if (onSectionsChanged != null) {
            SongStructureEditor(
                songId = item.id,
                sections = item.sections.sortedBy { it.order }.map { s ->
                    com.musicon.domain.model.SongSection(
                        id = s.id,
                        songId = item.id,
                        type = s.type,
                        order = s.order,
                        customLabel = s.customLabel,
                        customName = s.customName
                    )
                },
                onSectionsChanged = onSectionsChanged,
                customizations = customizations.ifEmpty { com.musicon.domain.model.SectionCustomization.getDefaults() }
            )
        } else if (item.sections.isNotEmpty()) {
            // 읽기 전용(콜백 없을 때): ×N 압축 표시
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.label_structure),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                val effectiveCustomizations = customizations.ifEmpty {
                    com.musicon.domain.model.SectionCustomization.getDefaults()
                }
                val runs = com.musicon.util.groupConsecutiveSections(
                    item.sections.sortedBy { it.order },
                    typeOf = { it.type },
                    labelOf = { it.labelWith(effectiveCustomizations) },
                    colorOf = { it.colorWith(effectiveCustomizations) }
                )
                FlowLayout(
                    horizontalSpacing = Spacing.sm,
                    verticalSpacing = Spacing.sm
                ) {
                    runs.forEachIndexed { runIndex, run ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionChip(
                                sectionType = run.type,
                                label = run.displayText,
                                color = run.displayColor
                            )
                            if (runIndex < runs.size - 1) {
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sheet Music Images - Outside Card, Full Width
        if (sheetMusicImages.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_sheet_music),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.sheet_count, sheetMusicImages.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                sheetMusicImages.forEachIndexed { imageIndex, imageData ->
                    val bitmap = BitmapFactory.decodeByteArray(imageData, 0, imageData.size)
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = stringResource(R.string.sheet_music_indexed, imageIndex + 1),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (onImageClick != null) {
                                        Modifier.clickable { onImageClick(imageIndex) }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentScale = ContentScale.FillWidth,
                            alignment = Alignment.TopCenter
                        )
                    }
                }
            }
        }

        // Notes section - After sheet music (fallback to original song notes if setlist item has no notes)
        val effectiveNotes = item.notes ?: originalSongNotes
        if (!effectiveNotes.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = stringResource(R.string.label_notes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = effectiveNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

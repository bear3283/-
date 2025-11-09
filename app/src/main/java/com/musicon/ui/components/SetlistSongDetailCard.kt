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
import androidx.compose.ui.unit.dp
import com.musicon.domain.model.SetlistItem
import com.musicon.ui.theme.Spacing

@Composable
fun SetlistSongDetailCard(
    item: SetlistItem,
    index: Int,
    sheetMusicImages: List<ByteArray> = emptyList(),
    modifier: Modifier = Modifier,
    onImageClick: ((Int) -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    customizationMap: Map<com.musicon.domain.model.SectionType, com.musicon.domain.model.SectionCustomization> = emptyMap()
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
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
                // Song Number, Title, and Edit Button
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

                    if (onEditClick != null) {
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "곡 수정",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Divider()

                // Song Info (Key, Tempo, Time Signature)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    item.key?.let { key ->
                        Badge(
                            text = key,
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    }
                    item.tempo?.let { tempo ->
                        Badge(
                            text = "♩ = $tempo",
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    }
                    item.timeSignature?.let { ts ->
                        Badge(
                            text = ts,
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                // Song Structure
                if (item.sections.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Text(
                            text = "구조",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FlowLayout(
                            horizontalSpacing = Spacing.sm,
                            verticalSpacing = Spacing.sm
                        ) {
                            item.sections.sortedBy { it.order }.forEachIndexed { sectionIndex, section ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionChip(
                                        sectionType = section.type,
                                        label = section.displayLabel,
                                        customization = customizationMap[section.type]
                                    )
                                    if (sectionIndex < item.sections.size - 1) {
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
                        text = "악보",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${sheetMusicImages.size}개",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                sheetMusicImages.forEachIndexed { imageIndex, imageData ->
                    val bitmap = BitmapFactory.decodeByteArray(imageData, 0, imageData.size)
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "악보 ${imageIndex + 1}",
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

        // Notes section - After sheet music
        if (!item.notes.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = "노트",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

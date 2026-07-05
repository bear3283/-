package com.musicon.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.musicon.R
import com.musicon.domain.model.Song
import com.musicon.ui.theme.BadgeKeyColor
import com.musicon.ui.theme.BadgeTempoColor
import com.musicon.ui.theme.BadgeTimeColor
import com.musicon.ui.theme.IconSize
import com.musicon.ui.theme.Spacing

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongCard(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isInSelectionMode: Boolean = false,
    isHighlighted: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        isHighlighted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isHighlighted && !isInSelectionMode)
                    Modifier.border(
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        MaterialTheme.shapes.medium
                    )
                else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 0.dp else 2.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 선택 모드: 체크박스 아이콘, 일반 모드: 음악 아이콘
            if (isInSelectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = if (isSelected) stringResource(R.string.selected) else stringResource(R.string.not_selected),
                    modifier = Modifier.size(IconSize.large),
                    tint = if (isSelected)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        modifier = Modifier
                            .size(IconSize.large)
                            .padding(Spacing.sm),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Song Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(Spacing.sm))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        song.tempo?.let { tempo ->
                            Badge(
                                text = "♩ = $tempo",
                                backgroundColor = BadgeTempoColor.copy(alpha = 0.15f),
                                textColor = BadgeTempoColor,
                                textStyle = MaterialTheme.typography.bodyMedium
                            )
                        }
                        song.key?.let { key ->
                            Badge(
                                text = key,
                                backgroundColor = BadgeKeyColor.copy(alpha = 0.15f),
                                textColor = BadgeKeyColor,
                                textStyle = MaterialTheme.typography.bodyMedium
                            )
                        }
                        song.timeSignature?.let { ts ->
                            Badge(
                                text = ts,
                                backgroundColor = BadgeTimeColor.copy(alpha = 0.15f),
                                textColor = BadgeTimeColor,
                                textStyle = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (song.sections.isNotEmpty()) {
                    Text(
                        text = "${song.sections.size} sections",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

package com.musicon.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicon.domain.model.SetlistItem
import com.musicon.util.colorWith
import com.musicon.util.labelWith
import com.musicon.ui.theme.Spacing

@Composable
fun AddedSongCard(
    item: SetlistItem,
    index: Int,
    customizations: List<com.musicon.domain.model.SectionCustomization> = emptyList(),
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Order Number Badge
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Song Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    item.tempo?.let { tempo ->
                        Badge(text = "♩ = $tempo")
                    }
                    item.key?.let { key ->
                        Badge(text = key)
                    }
                }

                // Sections preview
                if (item.sections.isNotEmpty()) {
                    val effectiveCustomizations = customizations.ifEmpty {
                        com.musicon.domain.model.SectionCustomization.getDefaults()
                    }
                    FlowLayout(
                        horizontalSpacing = 4.dp,
                        verticalSpacing = 4.dp
                    ) {
                        item.sections.sortedBy { it.order }.take(5).forEach { section ->
                            SectionChip(
                                sectionType = section.type,
                                label = section.labelWith(effectiveCustomizations),
                                color = section.colorWith(effectiveCustomizations),
                                modifier = Modifier.height(24.dp)
                            )
                        }
                        if (item.sections.size > 5) {
                            Text(
                                text = "+${item.sections.size - 5}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

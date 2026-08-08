package com.musicon.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicon.R
import com.musicon.domain.model.SetlistItem
import com.musicon.util.colorWith
import com.musicon.util.labelWith
import com.musicon.ui.theme.Spacing

/**
 * 콘티 항목 카드.
 *
 * 순서 변경은 [dragHandleModifier]가 주어졌을 때 오른쪽 손잡이를 끌어서 한다.
 * 끌기를 쓸 수 없는 접근성 환경을 위해 [onMoveUp]/[onMoveDown]은 화면에 버튼으로
 * 노출하지 않고 TalkBack 커스텀 동작으로만 제공한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistItemCard(
    item: SetlistItem,
    index: Int,
    onClick: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    dragHandleModifier: Modifier? = null,
    showSections: Boolean = true,
    customizations: List<com.musicon.domain.model.SectionCustomization> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accessibilityActions = remember(onMoveUp, onMoveDown, context) {
        buildList {
            onMoveUp?.let {
                add(CustomAccessibilityAction(context.getString(R.string.move_up_item)) { it(); true })
            }
            onMoveDown?.let {
                add(CustomAccessibilityAction(context.getString(R.string.move_down_item)) { it(); true })
            }
        }
    }

    Card(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (accessibilityActions.isEmpty()) Modifier
                else Modifier.semantics { customActions = accessibilityActions }
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Order Number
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
                if (showSections && item.sections.isNotEmpty()) {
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

            // Action Buttons (Delete, Drag Handle)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Delete Button
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Drag Handle — 끌어서 순서 변경
                if (dragHandleModifier != null) {
                    Box(
                        modifier = dragHandleModifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = stringResource(R.string.drag_to_reorder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

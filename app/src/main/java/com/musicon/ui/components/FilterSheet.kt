package com.musicon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.musicon.R
import com.musicon.domain.model.FilterMode
import com.musicon.domain.model.Folder
import com.musicon.domain.model.Tag
import com.musicon.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    sheetState: SheetState,
    selectedTags: List<Tag>,
    availableTags: List<Tag>,
    tagFilterMode: FilterMode,
    selectedFolder: Folder?,
    availableFolders: List<Folder>,
    onTagToggle: (Tag) -> Unit,
    onTagFilterModeChange: (FilterMode) -> Unit,
    onFolderSelect: (Folder?) -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.filter),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = Spacing.lg)
            )

            // Tags Section
            if (availableTags.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.label_tag),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = Spacing.sm)
                )

                // Tag Filter Mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    FilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = tagFilterMode == mode,
                            onClick = { onTagFilterModeChange(mode) },
                            label = { Text(stringResource(mode.displayNameRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableTags.forEach { tag ->
                        TagChipSelectable(
                            tag = tag,
                            isSelected = selectedTags.any { it.id == tag.id },
                            onClick = { onTagToggle(tag) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            // Folders Section
            if (availableFolders.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.label_folder),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = Spacing.sm)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // "All" option
                    FilterChip(
                        selected = selectedFolder == null,
                        onClick = { onFolderSelect(null) },
                        label = { Text(stringResource(R.string.all)) }
                    )

                    availableFolders.forEach { folder ->
                        FilterChip(
                            selected = selectedFolder?.id == folder.id,
                            onClick = { onFolderSelect(folder) },
                            label = { Text(folder.name) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_reset))
                }

                Button(
                    onClick = {
                        onApply()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.apply))
                }
            }
        }
    }
}

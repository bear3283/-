package com.musicon.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.musicon.R
import com.musicon.domain.model.SetlistSortOption
import com.musicon.domain.model.SongSortOption
import com.musicon.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongSortFilterBar(
    currentSort: SongSortOption,
    onSortChange: (SongSortOption) -> Unit,
    showFavoritesOnly: Boolean,
    onFavoritesToggle: () -> Unit,
    activeFilterCount: Int,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sort Chip
        FilterChip(
            selected = false,
            onClick = { showSortMenu = true },
            label = { Text(stringResource(currentSort.displayNameRes)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        DropdownMenu(
            expanded = showSortMenu,
            onDismissRequest = { showSortMenu = false }
        ) {
            SongSortOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.displayNameRes)) },
                    onClick = {
                        onSortChange(option)
                        showSortMenu = false
                    },
                    leadingIcon = if (option == currentSort) {
                        { Text("✓") }
                    } else null
                )
            }
        }

        // Favorites Chip
        FilterChip(
            selected = showFavoritesOnly,
            onClick = onFavoritesToggle,
            label = { Text(stringResource(R.string.favorites)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
            )
        )

        // Filter Chip
        FilterChip(
            selected = activeFilterCount > 0,
            onClick = onFilterClick,
            label = {
                Text(
                    if (activeFilterCount > 0) stringResource(R.string.filter_count, activeFilterCount)
                    else stringResource(R.string.filter)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistSortFilterBar(
    currentSort: SetlistSortOption,
    onSortChange: (SetlistSortOption) -> Unit,
    showFavoritesOnly: Boolean,
    onFavoritesToggle: () -> Unit,
    activeFilterCount: Int,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sort Chip
        FilterChip(
            selected = false,
            onClick = { showSortMenu = true },
            label = { Text(stringResource(currentSort.displayNameRes)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        DropdownMenu(
            expanded = showSortMenu,
            onDismissRequest = { showSortMenu = false }
        ) {
            SetlistSortOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.displayNameRes)) },
                    onClick = {
                        onSortChange(option)
                        showSortMenu = false
                    },
                    leadingIcon = if (option == currentSort) {
                        { Text("✓") }
                    } else null
                )
            }
        }

        // Favorites Chip
        FilterChip(
            selected = showFavoritesOnly,
            onClick = onFavoritesToggle,
            label = { Text(stringResource(R.string.favorites)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
            )
        )

        // Filter Chip
        FilterChip(
            selected = activeFilterCount > 0,
            onClick = onFilterClick,
            label = {
                Text(
                    if (activeFilterCount > 0) stringResource(R.string.filter_count, activeFilterCount)
                    else stringResource(R.string.filter)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        )
    }
}

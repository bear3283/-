package com.musicon.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.musicon.R
import com.musicon.util.builtInMap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.domain.model.SectionType
import com.musicon.ui.theme.Spacing
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AddEditSectionTemplateScreen(
    templateId: UUID? = null,
    onNavigateBack: () -> Unit,
    viewModel: SectionTemplateViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var items by remember { mutableStateOf(listOf<Pair<SectionType, String?>>()) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val isEditMode = templateId != null
    val detailUiState by viewModel.detailUiState.collectAsState()

    // Load existing template data
    LaunchedEffect(templateId) {
        templateId?.let {
            viewModel.loadTemplate(it)
        }
    }

    // Update fields when template is loaded
    LaunchedEffect(detailUiState.template) {
        detailUiState.template?.let { template ->
            name = template.name
            items = template.items
                .sortedBy { it.order }
                .map { it.type to it.customLabel }
        }
    }

    fun validateAndSave() {
        nameError = null

        if (name.isBlank()) {
            nameError = context.getString(R.string.template_name_hint)
            return
        }

        if (items.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.min_one_section), Toast.LENGTH_SHORT).show()
            return
        }

        if (isEditMode) {
            viewModel.updateTemplate(templateId!!, name, items)
        } else {
            viewModel.createTemplate(name, items)
        }

        onNavigateBack()
    }

    fun addSection(type: SectionType, customLabel: String?) {
        items = items + (type to customLabel)
    }

    fun removeSection(index: Int) {
        items = items.filterIndexed { i, _ -> i != index }
    }

    fun moveSection(fromIndex: Int, toIndex: Int) {
        if (fromIndex in items.indices && toIndex in items.indices) {
            val mutableItems = items.toMutableList()
            val temp = mutableItems[fromIndex]
            mutableItems[fromIndex] = mutableItems[toIndex]
            mutableItems[toIndex] = temp
            items = mutableItems
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) stringResource(R.string.edit_template) else stringResource(R.string.new_template)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { validateAndSave() }) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.action_save)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // Template Name
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text(stringResource(R.string.template_name_required)) },
                    modifier = Modifier.fillMaxWidth(),
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    singleLine = true
                )
            }

            // Section List Header
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = stringResource(R.string.section_config, items.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Quick Add Section Type Buttons (horizontal scroll)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        items(SectionType.values().size) { index ->
                            val type = SectionType.values()[index]
                            val customizationMap = detailUiState.customizations.builtInMap()
                            val customization = customizationMap[type]
                            val buttonText = customization?.buttonText ?: type.code
                            val sectionColor = customization?.color ?: type.color

                            FilterChip(
                                selected = false,
                                onClick = {
                                    // 바로 섹션 추가
                                    items = items + (type to null)
                                },
                                label = { Text(buttonText) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(sectionColor)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Section Items
            if (items.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.section_add_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = items,
                    key = { index, _ -> index }
                ) { index, (type, customLabel) ->
                    val customizationMap = detailUiState.customizations.builtInMap()
                    val displayName = customLabel ?: customizationMap[type]?.displayText ?: type.displayName

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItemPlacement()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.md),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Order Number
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            // Section Info
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                if (customLabel == null && customizationMap[type] != null) {
                                    Text(
                                        text = "(${type.displayName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Move Up Button
                            IconButton(
                                onClick = { moveSection(index, index - 1) },
                                enabled = index > 0
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = stringResource(R.string.move_up_item)
                                )
                            }

                            // Move Down Button
                            IconButton(
                                onClick = { moveSection(index, index + 1) },
                                enabled = index < items.size - 1
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.move_down_item)
                                )
                            }

                            // Delete Button
                            IconButton(
                                onClick = { removeSection(index) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSectionDialog(
    customizations: List<com.musicon.domain.model.SectionCustomization>,
    onDismiss: () -> Unit,
    onAdd: (SectionType, String?) -> Unit
) {
    var selectedType by remember { mutableStateOf(SectionType.VERSE) }
    var customLabel by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // 커스터마이징 맵 생성
    val customizationMap = customizations.builtInMap()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.section_add)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Section Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = customizationMap[selectedType]?.displayText ?: selectedType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.section_type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        SectionType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(customizationMap[type]?.displayText ?: type.displayName) },
                                onClick = {
                                    selectedType = type
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                // Custom Label (only for CUSTOM type)
                if (selectedType == SectionType.CUSTOM) {
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text(stringResource(R.string.custom_label_required)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (selectedType == SectionType.CUSTOM && customLabel.isBlank()) {
                        return@TextButton
                    }
                    onAdd(
                        selectedType,
                        if (selectedType == SectionType.CUSTOM) customLabel else null
                    )
                }
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

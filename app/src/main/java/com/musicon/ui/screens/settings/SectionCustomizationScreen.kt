package com.musicon.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.musicon.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicon.data.repository.SectionCustomizationRepository
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.ui.components.FlowLayout
import com.musicon.ui.components.SectionChip
import com.musicon.ui.theme.CornerRadius
import com.musicon.ui.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SectionCustomizationViewModel @Inject constructor(
    private val repository: SectionCustomizationRepository
) : ViewModel() {

    val customizations: StateFlow<List<SectionCustomization>> = repository.customizations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SectionCustomization.getDefaults()
        )

    fun updateCustomization(customization: SectionCustomization) {
        viewModelScope.launch {
            val current = customizations.value.toMutableList()
            val index = current.indexOfFirst { it.key == customization.key }
            if (index != -1) {
                current[index] = customization
            } else {
                current.add(customization)
            }
            repository.saveCustomizations(current)
        }
    }

    fun addUserSection(buttonText: String, displayText: String, color: Color) {
        viewModelScope.launch {
            repository.addUserSection(buttonText, displayText, color)
        }
    }

    fun deleteUserSection(customization: SectionCustomization) {
        viewModelScope.launch {
            repository.deleteUserSection(customization)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            repository.resetToDefaults()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionCustomizationScreen(
    onNavigateBack: () -> Unit,
    viewModel: SectionCustomizationViewModel = hiltViewModel()
) {
    val customizations by viewModel.customizations.collectAsState()
    var editingCustomization by remember { mutableStateOf<SectionCustomization?>(null) }
    var deletingCustomization by remember { mutableStateOf<SectionCustomization?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.section_management)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.action_reset)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.section_add)) }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // Customization List
            items(
                items = customizations,
                key = { it.key }
            ) { customization ->
                SectionCustomizationItem(
                    customization = customization,
                    onEditClick = { editingCustomization = customization },
                    onDeleteClick = if (customization.isUserAdded) {
                        { deletingCustomization = customization }
                    } else {
                        null
                    }
                )
            }
        }
    }

    // Edit Dialog
    if (editingCustomization != null) {
        EditSectionDialog(
            customization = editingCustomization!!,
            onDismiss = { editingCustomization = null },
            onConfirm = { updated ->
                viewModel.updateCustomization(updated)
                editingCustomization = null
            }
        )
    }

    // Add Dialog — 섹션 관리에서 새 섹션 추가
    if (showAddDialog) {
        AddSectionCustomizationDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { buttonText, displayText, color ->
                viewModel.addUserSection(buttonText, displayText, color)
                showAddDialog = false
            }
        )
    }

    // Delete Confirmation Dialog — 사용자 추가 섹션만
    deletingCustomization?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCustomization = null },
            title = { Text(stringResource(R.string.section_delete)) },
            text = { Text(stringResource(R.string.section_user_delete_confirm, target.displayText)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteUserSection(target)
                        deletingCustomization = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCustomization = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.action_reset)) },
            text = { Text(stringResource(R.string.reset_sections_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PreviewSection(customizations: List<SectionCustomization>) {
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
            Text(
                text = stringResource(R.string.preview),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Show chips in a flow layout
            FlowLayout(
                horizontalSpacing = Spacing.sm,
                verticalSpacing = Spacing.sm
            ) {
                customizations.forEach { customization ->
                    CustomSectionChip(
                        customization = customization
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomSectionChip(
    customization: SectionCustomization,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(CornerRadius.small))
            .background(customization.color.copy(alpha = 0.15f))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Text(
            text = customization.displayText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = customization.color
        )
    }
}

@Composable
private fun SectionCustomizationItem(
    customization: SectionCustomization,
    onEditClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEditClick)
                .padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Color indicator
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(customization.color)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (customization.isUserAdded) {
                        customization.customName ?: customization.displayText
                    } else {
                        customization.type.displayName
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.section_button_display, customization.buttonText, customization.displayText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = stringResource(R.string.action_edit),
                tint = MaterialTheme.colorScheme.primary
            )

            if (onDeleteClick != null) {
                IconButton(onClick = onDeleteClick) {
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

/**
 * 섹션 관리에서 새 섹션을 추가하는 다이얼로그.
 * 여기서 만든 섹션은 곡 구조 편집의 빠른 추가 버튼과 섹션 편집 목록에 함께 나타난다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSectionCustomizationDialog(
    onDismiss: () -> Unit,
    onConfirm: (buttonText: String, displayText: String, color: Color) -> Unit
) {
    var displayText by remember { mutableStateOf("") }
    var buttonText by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(SectionType.CUSTOM.color) }

    // 버튼 텍스트를 비워두면 표시 텍스트를 그대로 쓴다.
    val effectiveButtonText = buttonText.ifBlank { displayText }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.section_add)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                OutlinedTextField(
                    value = displayText,
                    onValueChange = { displayText = it },
                    label = { Text(stringResource(R.string.display_text)) },
                    placeholder = { Text(stringResource(R.string.section_custom_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = buttonText,
                    onValueChange = { buttonText = it },
                    label = { Text(stringResource(R.string.button_text)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                ColorPickerRow(
                    selectedColor = selectedColor,
                    onColorSelected = { selectedColor = it }
                )

                Text(
                    text = stringResource(R.string.preview),
                    style = MaterialTheme.typography.labelMedium
                )

                CustomSectionChip(
                    customization = SectionCustomization(
                        type = SectionType.CUSTOM,
                        buttonText = effectiveButtonText,
                        displayText = displayText.ifBlank { stringResource(R.string.section_custom_name) },
                        color = selectedColor
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = displayText.isNotBlank(),
                onClick = { onConfirm(effectiveButtonText, displayText.trim(), selectedColor) }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSectionDialog(
    customization: SectionCustomization,
    onDismiss: () -> Unit,
    onConfirm: (SectionCustomization) -> Unit
) {
    var buttonText by remember { mutableStateOf(customization.buttonText) }
    var displayText by remember { mutableStateOf(customization.displayText) }
    var selectedColor by remember { mutableStateOf(customization.color) }

    // 초기화 함수
    fun resetToDefault() {
        val default = SectionCustomization.fromSectionType(customization.type)
        buttonText = default.buttonText
        displayText = default.displayText
        selectedColor = default.color
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    R.string.edit_named,
                    if (customization.isUserAdded) {
                        customization.customName ?: customization.displayText
                    } else {
                        customization.type.displayName
                    }
                )
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Button Text Input
                OutlinedTextField(
                    value = buttonText,
                    onValueChange = { buttonText = it },
                    label = { Text(stringResource(R.string.button_text)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Display Text Input
                OutlinedTextField(
                    value = displayText,
                    onValueChange = { displayText = it },
                    label = { Text(stringResource(R.string.display_text)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Color Picker
                ColorPickerRow(
                    selectedColor = selectedColor,
                    onColorSelected = { selectedColor = it }
                )

                // Preview
                Text(
                    text = stringResource(R.string.preview),
                    style = MaterialTheme.typography.labelMedium
                )

                CustomSectionChip(
                    customization = SectionCustomization(
                        type = customization.type,
                        buttonText = buttonText,
                        displayText = displayText.ifEmpty { customization.type.displayName },
                        color = selectedColor
                    )
                )
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                // 초기화 버튼
                TextButton(
                    onClick = { resetToDefault() }
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_reset))
                }

                Spacer(modifier = Modifier.weight(1f))

                // 취소 버튼
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }

                // 확인 버튼
                TextButton(
                    onClick = {
                        onConfirm(
                            customization.copy(
                                buttonText = buttonText,
                                displayText = displayText,
                                color = selectedColor
                            )
                        )
                    }
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        },
        dismissButton = null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorPickerRow(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    var showColorDialog by remember { mutableStateOf(false) }

    // 색상 선택 버튼
    OutlinedCard(
        onClick = { showColorDialog = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(selectedColor)
            )

            Text(
                text = stringResource(R.string.color_select),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = stringResource(R.string.color_change),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // 색상 선택 다이얼로그
    if (showColorDialog) {
        ColorPickerDialog(
            selectedColor = selectedColor,
            onDismiss = { showColorDialog = false },
            onColorSelected = { color ->
                onColorSelected(color)
                showColorDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerDialog(
    selectedColor: Color,
    onDismiss: () -> Unit,
    onColorSelected: (Color) -> Unit
) {
    // 무지개 순서로 정렬된 색상 (빨주노초파남보)
    val colors = listOf(
        Color(0xFFE24A4A), // 빨강 - Red
        Color(0xFFFF6B6B), // 빨강 (밝은)
        Color(0xFFF5A623), // 주황 - Orange
        Color(0xFFFFB84D), // 주황 (밝은)
        Color(0xFFFFD700), // 노랑 - Gold
        Color(0xFFFFF176), // 노랑 (밝은)
        Color(0xFF50C878), // 초록 - Green
        Color(0xFF32CD32), // 초록 (밝은) - Lime Green
        Color(0xFF20B2AA), // 청록 - Teal
        Color(0xFF4A90E2), // 파랑 - Blue
        Color(0xFF4169E1), // 파랑 (진한) - Royal Blue
        Color(0xFF7B68EE), // 남색 - Medium Slate Blue
        Color(0xFF9B59B6), // 보라 - Violet
        Color(0xFFFF69B4), // 분홍 - Pink
        Color(0xFF8B4513), // 갈색 - Brown
        Color(0xFF757575)  // 회색 - Gray
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.color_select)) },
        text = {
            FlowLayout(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = Spacing.sm,
                verticalSpacing = Spacing.sm
            ) {
                colors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { onColorSelected(color) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (color.toArgb() == selectedColor.toArgb()) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.selected),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

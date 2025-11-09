package com.musicon.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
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
            val index = current.indexOfFirst { it.type == customization.type }
            if (index != -1) {
                current[index] = customization
            } else {
                current.add(customization)
            }
            repository.saveCustomizations(current)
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
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("섹션 관리") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "뒤로 가기"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "초기화"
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
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // Customization List
            items(
                items = customizations,
                key = { it.type }
            ) { customization ->
                SectionCustomizationItem(
                    customization = customization,
                    onEditClick = { editingCustomization = customization }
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

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("초기화") },
            text = { Text("모든 섹션 설정을 초기 상태로 되돌리시겠습니까?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetToDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text("초기화")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("취소")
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
                text = "미리보기",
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
    onEditClick: () -> Unit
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
                    text = customization.type.displayName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "버튼: ${customization.buttonText} | 표시: ${customization.displayText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "수정",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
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
        title = { Text("${customization.type.displayName} 수정") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Button Text Input
                OutlinedTextField(
                    value = buttonText,
                    onValueChange = { buttonText = it },
                    label = { Text("버튼 텍스트") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // Display Text Input
                OutlinedTextField(
                    value = displayText,
                    onValueChange = { displayText = it },
                    label = { Text("표시 텍스트") },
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
                    text = "미리보기",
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
                    Text("초기화")
                }

                Spacer(modifier = Modifier.weight(1f))

                // 취소 버튼
                TextButton(onClick = onDismiss) {
                    Text("취소")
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
                    Text("확인")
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
                text = "색상 선택",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "색상 변경",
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
        title = { Text("색상 선택") },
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
                                contentDescription = "선택됨",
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
                Text("닫기")
            }
        }
    )
}

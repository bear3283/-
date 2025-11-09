package com.musicon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.domain.model.SongSection
import com.musicon.ui.theme.Spacing
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SongStructureEditor(
    songId: UUID,
    sections: List<SongSection>,
    onSectionsChanged: (List<SongSection>) -> Unit,
    modifier: Modifier = Modifier,
    customizations: List<SectionCustomization> = SectionCustomization.getDefaults()
) {

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        // Header with Quick Add Buttons
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Text(
                text = "곡 구조",
                style = MaterialTheme.typography.titleMedium
            )

            // Quick Add Section Type Buttons (horizontal scroll)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                items(SectionType.values().size) { index ->
                    val type = SectionType.values()[index]
                    val customization = customizations.find { it.type == type }
                    val buttonText = customization?.buttonText ?: type.code
                    val sectionColor = customization?.color ?: type.color

                    FilterChip(
                        selected = false,
                        onClick = {
                            // 바로 섹션 추가
                            val customName = customization?.displayText
                            val newSection = SongSection(
                                id = UUID.randomUUID(),
                                songId = songId,
                                type = type,
                                order = sections.size,
                                customLabel = null,
                                customName = customName
                            )
                            onSectionsChanged(sections + newSection)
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

        // Sections List
        if (sections.isEmpty()) {
            Card {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "위 버튼을 눌러 섹션을 추가하세요",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Get ordered sections
            val orderedSections = sections.sortedBy { it.order }

            // 편집 다이얼로그 상태
            var editingSection by remember { mutableStateOf<SongSection?>(null) }

            // 삭제 확인 다이얼로그 상태
            var deletingSection by remember { mutableStateOf<SongSection?>(null) }

            // 드래그 앤 드롭 상태
            var draggingSection by remember { mutableStateOf<SongSection?>(null) }
            var dragOverIndex by remember { mutableStateOf<Int?>(null) }
            var dragOffset by remember { mutableStateOf(Offset.Zero) }

            // 각 드롭 존의 위치 저장 (index -> position)
            val dropZonePositions = remember { mutableStateMapOf<Int, Pair<Offset, Offset>>() }

            // FlowLayout으로 섹션 + 화살표 표시
            Card {
                FlowLayout(
                    modifier = Modifier.padding(Spacing.md),
                    horizontalSpacing = 0.dp,
                    verticalSpacing = Spacing.sm
                ) {
                    orderedSections.forEachIndexed { index, section ->
                        // 섹션 아이템
                        DraggableSectionChip(
                            section = section,
                            isDragging = draggingSection?.id == section.id,
                            onClick = {
                                editingSection = section
                            },
                            onDragStart = {
                                draggingSection = section
                            },
                            onDrag = { offset ->
                                dragOffset = offset

                                // 현재 드래그 위치에 해당하는 드롭 존 찾기
                                var targetIndex: Int? = null
                                dropZonePositions.forEach { (zoneIndex, positions) ->
                                    val (topLeft, bottomRight) = positions
                                    if (offset.x >= topLeft.x && offset.x <= bottomRight.x &&
                                        offset.y >= topLeft.y && offset.y <= bottomRight.y) {
                                        targetIndex = zoneIndex
                                    }
                                }
                                dragOverIndex = targetIndex
                            },
                            onDragEnd = {
                                // 드래그 종료 시 섹션 재배치
                                if (draggingSection != null && dragOverIndex != null) {
                                    val fromIndex = orderedSections.indexOfFirst { it.id == draggingSection!!.id }
                                    val toIndex = dragOverIndex!!

                                    if (fromIndex != toIndex && fromIndex != toIndex - 1) {
                                        // 섹션 이동
                                        val mutableList = orderedSections.toMutableList()
                                        val movedSection = mutableList.removeAt(fromIndex)
                                        val adjustedToIndex = if (fromIndex < toIndex) toIndex - 1 else toIndex
                                        mutableList.add(adjustedToIndex, movedSection)

                                        // order 재정렬
                                        val reorderedSections = mutableList.mapIndexed { idx, s ->
                                            s.copy(order = idx)
                                        }
                                        onSectionsChanged(reorderedSections)
                                    }
                                }
                                draggingSection = null
                                dragOverIndex = null
                                dragOffset = Offset.Zero
                            },
                            onDelete = {
                                deletingSection = section
                            },
                            customizations = customizations
                        )

                        // 화살표 (마지막이 아닐 때)
                        if (index < orderedSections.size - 1) {
                            ArrowDropZone(
                                isHighlighted = dragOverIndex == index + 1 && draggingSection != null,
                                onPositionChanged = { topLeft, bottomRight ->
                                    dropZonePositions[index + 1] = topLeft to bottomRight
                                }
                            )
                        }
                    }
                }
            }

            // Section Edit Dialog
            if (editingSection != null) {
                EditSectionDialog(
                    section = editingSection!!,
                    customizations = customizations,
                    onDismiss = { editingSection = null },
                    onConfirm = { updatedSection ->
                        val newSections = sections.toMutableList()
                        val sectionIndex = newSections.indexOfFirst { it.id == editingSection!!.id }
                        if (sectionIndex != -1) {
                            newSections[sectionIndex] = updatedSection
                            onSectionsChanged(newSections)
                        }
                        editingSection = null
                    },
                    onDelete = {
                        deletingSection = editingSection
                        editingSection = null
                    }
                )
            }

            // Delete Confirmation Dialog (from X button or edit dialog)
            if (deletingSection != null) {
                AlertDialog(
                    onDismissRequest = { deletingSection = null },
                    title = { Text("섹션 삭제") },
                    text = { Text("이 섹션을 삭제하시겠습니까?") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val newSections = sections.filter { it.id != deletingSection!!.id }
                                    .mapIndexed { idx, s -> s.copy(order = idx) }
                                onSectionsChanged(newSections)
                                deletingSection = null
                            }
                        ) {
                            Text("삭제", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { deletingSection = null }) {
                            Text("취소")
                        }
                    }
                )
            }
        }
    }
}

// 드래그 가능한 섹션 칩 (가이드의 55x44dp 크기)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DraggableSectionChip(
    section: SongSection,
    isDragging: Boolean,
    onClick: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDelete: () -> Unit,
    customizations: List<SectionCustomization>,
    modifier: Modifier = Modifier
) {
    var chipPosition by remember { mutableStateOf(Offset.Zero) }

    // 커스터마이징 색상 찾기
    val customization = customizations.find { it.type == section.type }
    val sectionColor = customization?.color ?: section.type.color

    Box(
        modifier = modifier
            .width(55.dp)
            .height(44.dp)
            .alpha(if (isDragging) 0.4f else 1f)
            .onGloballyPositioned { coordinates ->
                chipPosition = coordinates.positionInRoot()
            }
            .clickable { onClick() }
            .pointerInput(section.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        onDragStart()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        // 전체 화면 기준 드래그 위치 계산
                        val currentPosition = chipPosition + Offset(
                            change.position.x,
                            change.position.y
                        )
                        onDrag(currentPosition)
                    },
                    onDragEnd = {
                        onDragEnd()
                    },
                    onDragCancel = {
                        onDragEnd()
                    }
                )
            }
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = sectionColor.copy(alpha = 0.15f),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isDragging) {
                        Modifier.border(
                            width = 2.dp,
                            color = sectionColor,
                            shape = MaterialTheme.shapes.small
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = section.displayLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = sectionColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 삭제 버튼 (우측 상단)
        Surface(
            onClick = onDelete,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 6.dp, y = (-6).dp)
                .size(18.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "삭제",
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

// 화살표 드롭 영역 - 개선된 시각적 피드백
@Composable
private fun ArrowDropZone(
    isHighlighted: Boolean = false,
    onPositionChanged: (topLeft: Offset, bottomRight: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(48.dp)
            .height(44.dp)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                val size = coordinates.size
                onPositionChanged(
                    position,
                    Offset(position.x + size.width, position.y + size.height)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 하이라이트 시 배경 표시
        if (isHighlighted) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ) {}
        }

        Icon(
            imageVector = Icons.Default.ArrowForward,
            contentDescription = null,
            tint = if (isHighlighted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            },
            modifier = Modifier.size(if (isHighlighted) 32.dp else 20.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditSectionDialog(
    section: SongSection,
    customizations: List<SectionCustomization>,
    onDismiss: () -> Unit,
    onConfirm: (SongSection) -> Unit,
    onDelete: () -> Unit
) {
    var selectedType by remember { mutableStateOf(section.type) }
    var customLabel by remember { mutableStateOf(section.customLabel ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("섹션 편집") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Section Type Selection
                Text(
                    text = "섹션 타입",
                    style = MaterialTheme.typography.labelMedium
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    SectionType.values().forEach { type ->
                        val customization = customizations.find { it.type == type }
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(customization?.buttonText ?: type.code) }
                        )
                    }
                }

                // Custom Label
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("커스텀 라벨 (선택)") },
                    placeholder = { Text("예: 1, 2, A, B") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                // 삭제 버튼
                TextButton(
                    onClick = onDelete
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("삭제", color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.weight(1f))

                // 취소 버튼
                TextButton(onClick = onDismiss) {
                    Text("취소")
                }

                // 저장 버튼
                TextButton(
                    onClick = {
                        // 커스터마이징된 displayText 찾기
                        val customization = customizations.find { it.type == selectedType }
                        val customName = customization?.displayText

                        val updatedSection = section.copy(
                            type = selectedType,
                            customLabel = customLabel.ifBlank { null },
                            customName = customName
                        )
                        onConfirm(updatedSection)
                    }
                ) {
                    Text("저장")
                }
            }
        },
        dismissButton = null
    )
}

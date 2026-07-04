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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musicon.R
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
        // 구조 편집 모드 토글 (기본 꺼짐 = 보기 전용, 추가는 항상 가능)
        var isEditing by remember { mutableStateOf(false) }
        // 커스텀/상세 섹션 추가 다이얼로그
        var showAddDialog by remember { mutableStateOf(false) }

        // Header: "구조" 라벨 + 빠른 추가 버튼 + 편집 토글 (한 행)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.label_structure),
                style = MaterialTheme.typography.headlineSmall
            )

            // 빠른 추가 버튼 — Custom 제외(커스텀은 아래 + 버튼으로), 가로 스크롤
            val quickTypes = SectionType.values().filter { it != SectionType.CUSTOM }
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                items(quickTypes.size) { index ->
                    val type = quickTypes[index]
                    val customization = customizations.find { it.type == type }
                    val buttonText = customization?.buttonText ?: type.code
                    val sectionColor = customization?.color ?: type.color

                    FilterChip(
                        selected = false,
                        modifier = Modifier.height(44.dp),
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
                        label = {
                            Text(
                                text = buttonText,
                                style = MaterialTheme.typography.titleMedium
                            )
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(sectionColor)
                            )
                        }
                    )
                }

                // + 버튼: 커스텀/상세 섹션 추가 다이얼로그 열기
                item {
                    FilterChip(
                        selected = false,
                        modifier = Modifier.height(44.dp),
                        onClick = { showAddDialog = true },
                        label = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.section_add),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                }
            }

            // 순서변경 토글 버튼 (가장 우측) — 하단 구조 편집(순서변경/삭제/수정) 켜고 끄기
            IconButton(onClick = { isEditing = !isEditing }) {
                Icon(
                    imageVector = if (isEditing) Icons.Default.Check else Icons.Default.SwapVert,
                    contentDescription = if (isEditing) stringResource(R.string.edit_done) else stringResource(R.string.section_reorder),
                    tint = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 섹션 추가 다이얼로그 (커스텀 포함) — + 버튼으로 열림
        if (showAddDialog) {
            AddSectionDialog(
                songId = songId,
                order = sections.size,
                customizations = customizations,
                onDismiss = { showAddDialog = false },
                onConfirm = { newSection ->
                    onSectionsChanged(sections + newSection)
                    showAddDialog = false
                }
            )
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
                        text = stringResource(R.string.section_add_hint),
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

            if (!isEditing) {
                // 비편집: 반복 섹션을 ×N으로 묶어 압축 표시 (읽기 전용, 작게)
                val runs = com.musicon.util.groupConsecutiveSections(
                    orderedSections,
                    typeOf = { it.type },
                    labelOf = { it.displayLabel }
                )
                Card {
                    FlowLayout(
                        modifier = Modifier.padding(Spacing.md),
                        horizontalSpacing = Spacing.xs,
                        verticalSpacing = Spacing.sm
                    ) {
                        runs.forEachIndexed { runIndex, run ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val chipColor = customizations.find { it.type == run.type }?.color ?: run.type.color
                                // 이 그룹(×N)의 첫 섹션 — 비편집 상태에서 탭하면 편집 다이얼로그를 연다
                                val firstSection = orderedSections.getOrNull(runs.take(runIndex).sumOf { it.count })
                                Box(
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .background(chipColor.copy(alpha = 0.15f))
                                        .then(
                                            if (firstSection != null) {
                                                Modifier.clickable { editingSection = firstSection }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = Spacing.md, vertical = Spacing.sm)
                                ) {
                                    Text(
                                        text = run.displayText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = chipColor
                                    )
                                }
                                if (runIndex < runs.size - 1) {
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
            } else {
            // 편집: 개별 칩(반복 펼침) + × 삭제 + 길게 눌러 순서 변경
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
                            isEditing = isEditing,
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
                    title = { Text(stringResource(R.string.section_delete)) },
                    text = { Text(stringResource(R.string.section_delete_confirm)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val newSections = sections.filter { it.id != deletingSection!!.id }
                                    .mapIndexed { idx, s -> s.copy(order = idx) }
                                onSectionsChanged(newSections)
                                deletingSection = null
                            }
                        ) {
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { deletingSection = null }) {
                            Text(stringResource(R.string.action_cancel))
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
    isEditing: Boolean,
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
            .width(64.dp)
            .height(52.dp)
            .alpha(if (isDragging) 0.4f else 1f)
            .onGloballyPositioned { coordinates ->
                chipPosition = coordinates.positionInRoot()
            }
            .then(
                // 편집 모드일 때만 탭 수정 + 길게 눌러 순서 변경 활성화
                if (isEditing) {
                    Modifier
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
                } else {
                    Modifier
                }
            )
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
                    style = MaterialTheme.typography.titleMedium,
                    color = sectionColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 삭제 버튼 (우측 상단) — 편집 모드일 때만 표시
        if (isEditing) {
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
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(12.dp)
                    )
                }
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
    var customName by remember { mutableStateOf(section.customName ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.section_edit)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Section Type Selection
                Text(
                    text = stringResource(R.string.section_type),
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

                // 커스텀 이름 (커스텀 타입일 때만)
                if (selectedType == SectionType.CUSTOM) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(stringResource(R.string.section_custom_name)) },
                        placeholder = { Text(stringResource(R.string.section_custom_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 번호 (선택)
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text(stringResource(R.string.section_number_optional)) },
                    placeholder = { Text(stringResource(R.string.section_number_hint)) },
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
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.weight(1f))

                // 취소 버튼
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }

                // 저장 버튼
                TextButton(
                    onClick = {
                        val customization = customizations.find { it.type == selectedType }
                        // 커스텀 타입은 사용자가 입력한 이름, 그 외는 커스터마이징 displayText
                        val finalCustomName = if (selectedType == SectionType.CUSTOM) {
                            customName.ifBlank { "Custom" }
                        } else {
                            customization?.displayText
                        }

                        val updatedSection = section.copy(
                            type = selectedType,
                            customLabel = customLabel.ifBlank { null },
                            customName = finalCustomName
                        )
                        onConfirm(updatedSection)
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        },
        dismissButton = null
    )
}

// 섹션 추가 다이얼로그 — + 버튼으로 열림(커스텀 이름/번호 지정 가능)
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddSectionDialog(
    songId: UUID,
    order: Int,
    customizations: List<SectionCustomization>,
    onDismiss: () -> Unit,
    onConfirm: (SongSection) -> Unit
) {
    var selectedType by remember { mutableStateOf(SectionType.CUSTOM) }
    var customLabel by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.section_add)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(
                    text = stringResource(R.string.section_type),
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

                // 커스텀 이름 (커스텀 타입일 때만)
                if (selectedType == SectionType.CUSTOM) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(stringResource(R.string.section_custom_name)) },
                        placeholder = { Text(stringResource(R.string.section_custom_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 번호 (선택)
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text(stringResource(R.string.section_number_optional)) },
                    placeholder = { Text(stringResource(R.string.section_number_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val customization = customizations.find { it.type == selectedType }
                    val finalCustomName = if (selectedType == SectionType.CUSTOM) {
                        customName.ifBlank { "Custom" }
                    } else {
                        customization?.displayText
                    }
                    onConfirm(
                        SongSection(
                            id = UUID.randomUUID(),
                            songId = songId,
                            type = selectedType,
                            order = order,
                            customLabel = customLabel.ifBlank { null },
                            customName = finalCustomName
                        )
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

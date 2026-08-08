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
import androidx.compose.ui.graphics.Color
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
import com.musicon.util.colorWith
import com.musicon.util.labelWith
import com.musicon.util.resolveFor
import com.musicon.util.userAdded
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

            // 빠른 추가 버튼 — 기본 섹션 + 섹션 관리에서 추가한 섹션, 가로 스크롤
            // (이름을 직접 입력하는 커스텀 섹션은 아래 + 버튼으로)
            val quickOptions = buildSectionOptions(customizations)
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                items(quickOptions.size) { index ->
                    val option = quickOptions[index]
                    val buttonText = option.buttonText
                    val sectionColor = option.color

                    FilterChip(
                        selected = false,
                        modifier = Modifier.height(44.dp),
                        onClick = {
                            // 바로 섹션 추가
                            val newSection = SongSection(
                                id = UUID.randomUUID(),
                                songId = songId,
                                type = option.type,
                                order = sections.size,
                                customLabel = null,
                                customName = option.presetName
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
                    labelOf = { it.labelWith(customizations) },
                    colorOf = { it.colorWith(customizations) }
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
                                val chipColor = run.displayColor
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

    // 커스터마이징 색상 찾기 (사용자 추가 섹션 포함)
    val sectionColor = section.colorWith(customizations)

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
                    text = section.labelWith(customizations),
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
    val directOption = directCustomOption()
    val options = remember(customizations, directOption) { buildSectionOptions(customizations) + directOption }
    // 현재 섹션에 해당하는 선택지 — 사용자 추가 섹션이면 그 섹션, 아니면 타입/직접 입력
    var selectedKey by remember(section.id) {
        mutableStateOf(optionKeyFor(section.type, section.customName, options))
    }
    val selectedOption = options.firstOrNull { it.key == selectedKey } ?: options.first()
    var customLabel by remember { mutableStateOf(section.customLabel ?: "") }
    var customName by remember { mutableStateOf(if (section.type == SectionType.CUSTOM) section.customName ?: "" else "") }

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
                    options.forEach { option ->
                        FilterChip(
                            selected = selectedKey == option.key,
                            onClick = { selectedKey = option.key },
                            label = { Text(option.buttonText) }
                        )
                    }
                }

                // 커스텀 이름 (커스텀 타입일 때만)
                if (selectedOption.isDirectCustom) {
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
                        val updatedSection = section.copy(
                            type = selectedOption.type,
                            customLabel = customLabel.ifBlank { null },
                            customName = finalCustomNameFor(selectedOption, customName)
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
    val directOption = directCustomOption()
    val options = remember(customizations, directOption) { buildSectionOptions(customizations) + directOption }
    var selectedKey by remember { mutableStateOf(directOption.key) }
    val selectedOption = options.firstOrNull { it.key == selectedKey } ?: options.first()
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
                    options.forEach { option ->
                        FilterChip(
                            selected = selectedKey == option.key,
                            onClick = { selectedKey = option.key },
                            label = { Text(option.buttonText) }
                        )
                    }
                }

                // 커스텀 이름 (커스텀 타입일 때만)
                if (selectedOption.isDirectCustom) {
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
                    onConfirm(
                        SongSection(
                            id = UUID.randomUUID(),
                            songId = songId,
                            type = selectedOption.type,
                            order = order,
                            customLabel = customLabel.ifBlank { null },
                            customName = finalCustomNameFor(selectedOption, customName)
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

// ── 섹션 선택지 ──────────────────────────────────────────────────
// 기본 섹션(V/C/P/B/I/O/Inst) + 섹션 관리에서 사용자가 추가한 섹션 + 이름 직접 입력.
// 사용자 추가 섹션은 type=CUSTOM + customName(섹션 이름)으로 저장되어 색상/표시 텍스트가 따라온다.

private data class SectionOption(
    val type: SectionType,
    /** 사용자 추가 섹션 이름. null이면 기본 섹션이거나 직접 입력. */
    val presetName: String?,
    val buttonText: String,
    val color: Color
) {
    val key: String get() = "${type.name}:${presetName ?: ""}"

    /** 이름을 직접 입력하는 커스텀 섹션인지 */
    val isDirectCustom: Boolean get() = type == SectionType.CUSTOM && presetName == null
}

private fun buildSectionOptions(customizations: List<SectionCustomization>): List<SectionOption> {
    val builtIns = SectionType.entries.filter { it != SectionType.CUSTOM }.map { type ->
        val customization = customizations.resolveFor(type, null)
        SectionOption(
            type = type,
            presetName = null,
            buttonText = customization?.buttonText?.takeIf { it.isNotEmpty() } ?: type.code,
            color = customization?.color ?: type.color
        )
    }
    val userAdded = customizations.userAdded().map { customization ->
        SectionOption(
            type = SectionType.CUSTOM,
            presetName = customization.customName,
            buttonText = customization.buttonText.takeIf { it.isNotEmpty() }
                ?: customization.displayText,
            color = customization.color
        )
    }
    return builtIns + userAdded
}

@Composable
private fun directCustomOption(): SectionOption = SectionOption(
    type = SectionType.CUSTOM,
    presetName = null,
    buttonText = stringResource(R.string.section_custom_direct),
    color = SectionType.CUSTOM.color
)

/** 이미 저장된 섹션이 어떤 선택지에 해당하는지 */
private fun optionKeyFor(
    type: SectionType,
    customName: String?,
    options: List<SectionOption>
): String {
    if (type == SectionType.CUSTOM && !customName.isNullOrEmpty()) {
        options.firstOrNull { it.type == SectionType.CUSTOM && it.presetName == customName }
            ?.let { return it.key }
    }
    return SectionOption(type, null, "", Color.Unspecified).key
}

/** 선택지 + 직접 입력값 → 저장할 customName */
private fun finalCustomNameFor(option: SectionOption, typedName: String): String? =
    if (option.isDirectCustom) typedName.ifBlank { "Custom" } else option.presetName

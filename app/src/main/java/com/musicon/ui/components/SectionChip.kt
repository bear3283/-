package com.musicon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicon.domain.model.SectionCustomization
import com.musicon.domain.model.SectionType
import com.musicon.ui.theme.CornerRadius
import com.musicon.ui.theme.Spacing

@Composable
fun SectionChip(
    sectionType: SectionType,
    label: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    customization: SectionCustomization? = null,
    color: Color? = null
) {
    // 라벨(표시 텍스트 + 번호)은 호출부에서 계산된 값을 그대로 사용하고,
    // 커스터마이징은 색상에만 반영한다. (번호가 지워지지 않도록)
    val displayText = label
    val chipColor = color ?: customization?.color ?: sectionType.color

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(CornerRadius.small))
            .background(
                chipColor.copy(
                    alpha = if (isSelected) 0.3f else 0.15f
                )
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = chipColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

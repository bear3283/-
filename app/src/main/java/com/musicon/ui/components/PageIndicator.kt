package com.musicon.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun PageIndicator(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
    autoHide: Boolean = true,
    autoHideDelay: Long = 2000L,
    activeColor: Color? = null,
    inactiveColor: Color? = null,
    backgroundColor: Color? = null
) {
    val defaultActiveColor = activeColor ?: MaterialTheme.colorScheme.primary
    val defaultInactiveColor = inactiveColor ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
    val defaultBackgroundColor = backgroundColor ?: MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)

    var visible by remember { mutableStateOf(true) }

    // Auto-hide after delay
    LaunchedEffect(currentPage) {
        if (autoHide) {
            visible = true
            delay(autoHideDelay)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .background(
                    color = defaultBackgroundColor,
                    shape = MaterialTheme.shapes.medium
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                Box(
                    modifier = Modifier
                        .size(if (index == currentPage) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == currentPage)
                                defaultActiveColor
                            else
                                defaultInactiveColor
                        )
                )
            }
        }
    }
}

package com.musicon.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musicon.R
import com.musicon.domain.model.Song
import com.musicon.ui.theme.AccentGold
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 드럼 패드형 탭 템포 버튼.
 * 리듬에 맞춰 탭하면 BPM을 실시간으로 계산해 표시하고,
 * 1.8초 무입력 후 [onBpmCommit]으로 자동 반영한다.
 */
@Composable
fun TapTempoButton(
    onBpmCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    val scope = rememberCoroutineScope()
    val tapTempoA11y = stringResource(R.string.tap_tempo_a11y)

    val tapTimes = remember { mutableListOf<Long>() }
    var liveBpm by remember { mutableStateOf<Int?>(null) }
    var pressed by remember { mutableStateOf(false) }
    var commitJob by remember { mutableStateOf<Job?>(null) }

    val cornerFraction = 0.28f
    val cornerRadius = size * cornerFraction

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tap_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        // 라이브 BPM 배지
        AnimatedVisibility(
            visible = liveBpm != null,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut() + scaleOut(targetScale = 0.7f)
        ) {
            Surface(
                shape = CircleShape,
                color = AccentGold,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = "${liveBpm ?: ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(if (liveBpm != null) 6.dp else 0.dp))

        // 드럼 패드
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentGold,
                            AccentGold.copy(alpha = 0.55f)
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    val now = System.currentTimeMillis()

                    // 2초 이상 쉬었으면 새 측정 시작
                    if (tapTimes.isNotEmpty() && now - tapTimes.last() > 2000L) {
                        tapTimes.clear()
                    }
                    tapTimes.add(now)
                    if (tapTimes.size > 8) tapTimes.removeAt(0)

                    // 2회 이상이면 평균 간격으로 BPM 계산
                    if (tapTimes.size >= 2) {
                        val intervals = (1 until tapTimes.size)
                            .map { (tapTimes[it] - tapTimes[it - 1]).toDouble() }
                        val avgMs = intervals.average()
                        if (avgMs > 0) {
                            val computed = (60000.0 / avgMs).roundToInt()
                            liveBpm = computed.coerceIn(Song.MIN_TEMPO, Song.MAX_TEMPO)
                        }
                    }

                    // 탭 애니메이션
                    pressed = true
                    scope.launch {
                        delay(90)
                        pressed = false
                    }

                    // 1.8초 후 자동 반영
                    commitJob?.cancel()
                    commitJob = scope.launch {
                        delay(1800L)
                        liveBpm?.let { onBpmCommit(it) }
                        liveBpm = null
                        tapTimes.clear()
                    }
                }
                .semantics { contentDescription = tapTempoA11y }
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.36f)
            )
        }
    }
}
